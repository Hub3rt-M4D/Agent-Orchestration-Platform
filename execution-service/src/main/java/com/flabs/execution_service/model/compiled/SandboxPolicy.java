package com.flabs.execution_service.model.compiled;

import java.util.List;

public record SandboxPolicy(
        long maxMemoryBytes,
        int maxCpuMillis,
        int maxWallClockMillis,
        int maxProcesses,
        int maxThreads,
        boolean networkEnabled,
        List<String> allowedHosts,
        List<Integer> allowedPorts,
        boolean readOnlyRoot,
        List<String> readablePaths,
        List<String> writablePaths,
        long maxWriteBytes,
        boolean allowTempDirectory,
        long maxStdoutBytes,
        long maxStderrBytes,
        long maxResultBytes,
        boolean captureStdout,
        boolean captureStderr,
        boolean allowShell,
        boolean allowNativeBinaries,
        boolean allowDynamicDependencies,
        String isolationLevel) {

    public SandboxPolicy {
        allowedHosts = allowedHosts == null ? List.of() : List.copyOf(allowedHosts);
        allowedPorts = allowedPorts == null ? List.of() : List.copyOf(allowedPorts);
        readablePaths = readablePaths == null ? List.of() : List.copyOf(readablePaths);
        writablePaths = writablePaths == null ? List.of() : List.copyOf(writablePaths);
        isolationLevel = isolationLevel == null || isolationLevel.isBlank()
                ? "container"
                : isolationLevel;
    }

    public static SandboxPolicy lockedDown() {
        return new SandboxPolicy(
                256L * 1024 * 1024,
                2_000,
                5_000,
                1,
                4,
                false,
                List.of(),
                List.of(),
                true,
                List.of(),
                List.of("/tmp/node"),
                10L * 1024 * 1024,
                true,
                64L * 1024,
                64L * 1024,
                1024L * 1024,
                true,
                true,
                false,
                false,
                false,
                "container");
    }
}
