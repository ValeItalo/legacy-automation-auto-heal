package com.autoheal.robo.git;

import java.nio.file.Path;

public interface GitCommandRunner {

    String run(Path workingDir, String... command);
}
