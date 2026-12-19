package com.autoheal.robo.heal;

public record PatchResult(
        String commitHash,
        String branchName,
        String prUrl
) {
}
