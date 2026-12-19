package com.autoheal.robo.git;

import com.autoheal.robo.heal.PatchResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GitPatchServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldSkipPatchWhenModeIsOffOrConfidenceBelowMinimum() {
        GitCommandRunner runner = mock(GitCommandRunner.class);
        GitHubPrClient prClient = mock(GitHubPrClient.class);

        GitPatchService offService = new GitPatchService(
                runner, new SelectorsYamlUpdater(), prClient,
                "off", "dev", tempDir.toString(), "selectors.yml", 0.7);

        assertThat(offService.applyPatch("form.hostname", "#hostname", "#campo_host_02", "gemini", 0.95, "ok"))
                .isEmpty();
        verifyNoInteractions(runner, prClient);

        GitPatchService lowConfService = new GitPatchService(
                runner, new SelectorsYamlUpdater(), prClient,
                "commit", "dev", tempDir.toString(), "selectors.yml", 0.7);

        assertThat(lowConfService.applyPatch("form.hostname", "#hostname", "#campo_host_02", "gemini", 0.50, "unsure"))
                .isEmpty();
        verifyNoInteractions(runner, prClient);
    }

    @Test
    void shouldCreateAutoHealBranchAndCommitOnlySelectorsYmlInRealGitRepo() throws Exception {
        ProcessGitCommandRunner realGit = new ProcessGitCommandRunner();
        GitHubPrClient prClient = mock(GitHubPrClient.class);

        // Initialize a real temporary git repo with main and dev branches
        realGit.run(tempDir, "git", "init", "-b", "main");
        realGit.run(tempDir, "git", "config", "user.name", "Test Bot");
        realGit.run(tempDir, "git", "config", "user.email", "bot@example.com");

        Path roboDir = tempDir.resolve("robo-api");
        Files.createDirectories(roboDir);
        Path selectorsFile = roboDir.resolve("selectors.yml");
        Files.writeString(selectorsFile, """
                selectors:
                  form.hostname: "#hostname"
                  form.submit: "#btn-salvar"
                """);
        Files.writeString(tempDir.resolve("README.md"), "# Test Repo\n");

        realGit.run(tempDir, "git", "add", ".");
        realGit.run(tempDir, "git", "commit", "-m", "chore: initial commit");
        realGit.run(tempDir, "git", "checkout", "-b", "dev");

        String devHashBefore = realGit.run(tempDir, "git", "rev-parse", "dev").trim();
        String mainHashBefore = realGit.run(tempDir, "git", "rev-parse", "main").trim();

        GitPatchService service = new GitPatchService(
                realGit,
                new SelectorsYamlUpdater(),
                prClient,
                "commit",
                "dev",
                tempDir.toString(),
                "robo-api/selectors.yml",
                0.7
        );

        Optional<PatchResult> resultOpt = service.applyPatch(
                "form.hostname",
                "#hostname",
                "#campo_host_02",
                "gemini",
                0.96,
                "Hostname field id renamed to campo_host_02"
        );

        assertThat(resultOpt).isPresent();
        PatchResult result = resultOpt.get();
        assertThat(result.branchName()).startsWith("autoheal/form-hostname-");
        assertThat(result.commitHash()).hasSize(40);
        assertThat(result.prUrl()).isNull();

        // Verify dev and main were NEVER modified
        assertThat(realGit.run(tempDir, "git", "rev-parse", "dev").trim()).isEqualTo(devHashBefore);
        assertThat(realGit.run(tempDir, "git", "rev-parse", "main").trim()).isEqualTo(mainHashBefore);

        // Verify commit message format & only selectors.yml was changed
        String commitMsg = realGit.run(tempDir, "git", "log", "-1", "--pretty=%B", result.branchName());
        assertThat(commitMsg).contains("fix(selector): form.hostname #hostname -> #campo_host_02 (auto-heal)");
        assertThat(commitMsg).contains("Hostname field id renamed to campo_host_02");

        String changedFiles = realGit.run(tempDir, "git", "diff", "--name-only", "dev.." + result.branchName()).trim();
        assertThat(changedFiles).isEqualTo("robo-api/selectors.yml");
    }

    @Test
    void shouldOpenPullRequestToDevWhenModeIsPr() throws Exception {
        ProcessGitCommandRunner realGit = new ProcessGitCommandRunner();
        Path bareRemote = tempDir.resolve("remote.git");
        Path localRepo = tempDir.resolve("local");
        Files.createDirectories(bareRemote);
        Files.createDirectories(localRepo);

        realGit.run(bareRemote, "git", "init", "--bare");
        realGit.run(localRepo, "git", "init", "-b", "dev");
        realGit.run(localRepo, "git", "config", "user.name", "Test Bot");
        realGit.run(localRepo, "git", "config", "user.email", "bot@example.com");
        realGit.run(localRepo, "git", "remote", "add", "origin", bareRemote.toAbsolutePath().toString());

        Files.writeString(localRepo.resolve("selectors.yml"), "selectors:\n  form.submit: \"#btn-salvar\"\n");
        realGit.run(localRepo, "git", "add", ".");
        realGit.run(localRepo, "git", "commit", "-m", "chore: init dev");
        realGit.run(localRepo, "git", "push", "-u", "origin", "dev");

        GitHubPrClient prClient = mock(GitHubPrClient.class);
        when(prClient.createPullRequest(anyString(), eq("dev"), anyString(), anyString()))
                .thenReturn("https://github.com/org/repo/pull/7");

        GitPatchService service = new GitPatchService(
                realGit,
                new SelectorsYamlUpdater(),
                prClient,
                "pr",
                "dev",
                localRepo.toString(),
                "selectors.yml",
                0.7
        );

        Optional<PatchResult> resultOpt = service.applyPatch(
                "form.submit", "#btn-salvar", "#btn-gravar", "ollama", 0.91, "Submit button changed");

        assertThat(resultOpt).isPresent();
        assertThat(resultOpt.get().prUrl()).isEqualTo("https://github.com/org/repo/pull/7");
        verify(prClient).createPullRequest(eq(resultOpt.get().branchName()), eq("dev"), anyString(), anyString());
    }
}
