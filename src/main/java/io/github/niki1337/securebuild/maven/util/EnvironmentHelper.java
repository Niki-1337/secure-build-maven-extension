package io.github.niki1337.securebuild.maven.util;

public final class EnvironmentHelper {

    private EnvironmentHelper() {}

    public static boolean isCI() {
        return System.getenv("GITLAB_CI") != null || System.getenv("CI") != null;
    }

    public static String normalizePath(String path) {
        if (path == null) return null;
        return path.replace('\\', '/');
    }
}
