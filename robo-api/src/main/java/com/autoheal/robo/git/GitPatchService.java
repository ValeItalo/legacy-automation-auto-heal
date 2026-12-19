package com.autoheal.robo.git;

import com.autoheal.robo.heal.PatchResult;
import com.autoheal.robo.heal.SelectorPatchHook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class GitPatchService implements SelectorPatchHook {

    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC);

    private final GitCommandRunner gitRunner;
    private final SelectorsYamlUpdater yamlUpdater;
    private final GitHubPrClient prClient;
    private final String mode;
    private final String baseBranch;
    private final Path repoPath;
    private final String selectorsRelativePath;
    private final double minConfidence;

    public GitPatchService(
            GitCommandRunner gitRunner,
            SelectorsYamlUpdater yamlUpdater,
            GitHubPrClient prClient,
            @Value("${autoheal.git.mode:commit}") String mode,
            @Value("${autoheal.git.base-branch:dev}") String baseBranch,
            @Value("${autoheal.git.repo-path:..}") String repoPath,
            @Value("${autoheal.selectors-path:robo-api/selectors.yml}") String selectorsRelativePath,
            @Value("${autoheal.min-confidence:0.7}") double minConfidence) {
        this.gitRunner = gitRunner;
        this.yamlUpdater = yamlUpdater;
        this.prClient = prClient;
        this.mode = mode != null ? mode.trim().toLowerCase() : "off";
        this.baseBranch = baseBranch != null && !baseBranch.isBlank() ? baseBranch.trim() : "dev";
        this.repoPath = Path.of(repoPath).toAbsolutePath().normalize();
        this.selectorsRelativePath = selectorsRelativePath;
        this.minConfidence = minConfidence;
    }

    @Override
    public Optional<PatchResult> applyPatch(
            String selectorKey,
            String oldSelector,
            String newSelector,
            String provider,
            double confidence,
            String reasoning) {

        if ("off".equals(mode)) {
            return Optional.empty();
        }
        if (confidence < minConfidence) {
            return Optional.empty();
        }

        String sanitizedKey = selectorKey.replaceAll("[^a-zA-Z0-9_-]", "-");
        String branchName = "autoheal/" + sanitizedKey + "-" + TS_FORMAT.format(Instant.now());
        if ("main".equals(branchName) || "dev".equals(branchName) || !branchName.startsWith("autoheal/")) {
            throw new IllegalStateException("Security guard: refusing to commit on non-autoheal branch: " + branchName);
        }

        Path worktreeDir = null;
        try {
            worktreeDir = Files.createTempDirectory("autoheal-wt-");
            gitRunner.run(repoPath, "git", "worktree", "add", "-b", branchName, worktreeDir.toString(), baseBranch);

            Path targetSelectorsFile = resolveSelectorsPathInWorktree(worktreeDir);
            yamlUpdater.updateSelector(targetSelectorsFile, selectorKey, newSelector);

            String relativeToWorktree = worktreeDir.relativize(targetSelectorsFile).toString().replace('\\', '/');
            gitRunner.run(worktreeDir, "git", "add", relativeToWorktree);

            String commitTitle = String.format("fix(selector): %s %s -> %s (auto-heal)",
                    selectorKey, oldSelector, newSelector);
            String commitBody = String.format(
                    "Auto-heal applied for selector key '%s'.%nProvider: %s | Confidence: %.2f%nReasoning: %s",
                    selectorKey, provider, confidence, reasoning);

            gitRunner.run(worktreeDir, "git", "commit", "-m", commitTitle, "-m", commitBody);
            String commitHash = gitRunner.run(worktreeDir, "git", "rev-parse", "HEAD").trim();

            String prUrl = null;
            if ("pr".equals(mode)) {
                gitRunner.run(worktreeDir, "git", "push", "-u", "origin", branchName);
                prUrl = prClient.createPullRequest(branchName, baseBranch, commitTitle, commitBody);
            }

            return Optional.of(new PatchResult(commitHash, branchName, prUrl));
        } catch (IOException ex) {
            throw new IllegalStateException("Failed creating temporary git worktree: " + ex.getMessage(), ex);
        } finally {
            cleanupWorktree(worktreeDir);
        }
    }

    private Path resolveSelectorsPathInWorktree(Path worktreeDir) {
        Path direct = worktreeDir.resolve(selectorsRelativePath).normalize();
        if (Files.exists(direct) && "selectors.yml".equals(direct.getFileName().toString())) {
            return direct;
        }
        Path inModule = worktreeDir.resolve("robo-api").resolve("selectors.yml").normalize();
        if (Files.exists(inModule)) {
            return inModule;
        }
        Path atRoot = worktreeDir.resolve("selectors.yml").normalize();
        if (Files.exists(atRoot)) {
            return atRoot;
        }
        throw new IllegalStateException("selectors.yml not found inside worktree " + worktreeDir);
    }

    private void cleanupWorktree(Path worktreeDir) {
        if (worktreeDir == null) {
            return;
        }
        try {
            gitRunner.run(repoPath, "git", "worktree", "remove", "--force", worktreeDir.toString());
        } catch (Exception ignored) {
            // Best-effort cleanup
        }
        try (Stream<Path> walk = Files.walk(worktreeDir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }
}
