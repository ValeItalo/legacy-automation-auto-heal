package com.autoheal.robo.git;

public interface GitHubPrClient {

    String createPullRequest(String headBranch, String baseBranch, String title, String body);
}
