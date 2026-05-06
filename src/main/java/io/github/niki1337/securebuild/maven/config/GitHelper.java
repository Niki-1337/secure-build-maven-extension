package io.github.niki1337.securebuild.maven.config;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class GitHelper {

    private static final List<String> CANDIDATE_BRANCHES =
            List.of("staging", "dev", "develop", "main", "master");

    private GitHelper() {}

    public static String currentBranch(File projectDir) {
        // CI: branch pipeline
        String b = System.getenv("CI_COMMIT_BRANCH");
        if (b != null && !b.isBlank()) return b.trim();

        // CI: merge request pipeline
        b = System.getenv("CI_MERGE_REQUEST_SOURCE_BRANCH_NAME");
        if (b != null && !b.isBlank()) return b.trim();

        // CI: fallback
        b = System.getenv("CI_COMMIT_REF_NAME");
        if (b != null && !b.isBlank()) return b.trim();

        // Local: git rev-parse
        if (System.getenv("CI") == null) {
            String out = execGit(projectDir, "git", "rev-parse", "--abbrev-ref", "HEAD");
            if (out != null && !out.isBlank()) return out.trim();
        }

        return "unknown";
    }

    public static String resolveReferenceBranch(File projectDir, String remote, boolean isCi) {
        if (isCi) return null;

        for (String candidate : CANDIDATE_BRANCHES) {
            if (branchExists(projectDir, remote, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    public static boolean branchExists(File projectDir, String remote, String branch) {
        if (branch == null || branch.isBlank()) return false;

        // 1. Local branch
        String out = execGit(projectDir, "git", "show-ref", "--verify", "--quiet",
                "refs/heads/" + branch);
        if (out != null) return true;

        // 2. Remote tracking branch
        if (remote != null && !remote.isBlank()) {
            out = execGit(projectDir, "git", "show-ref", "--verify", "--quiet",
                    "refs/remotes/" + remote + "/" + branch);
            if (out != null) return true;

            // 3. ls-remote
            out = execGit(projectDir, "git", "ls-remote", "--heads", remote, branch);
            if (out != null && !out.isBlank()) return true;
        }

        return false;
    }

    public static boolean isProtectedBranch(String branch) {
        if (branch == null) return false;
        return "staging".equals(branch) || branch.startsWith("release/");
    }

    private static String execGit(File workDir, String... args) {
        if (System.getenv("CI") != null) return null;
        try {
            ProcessBuilder pb = new ProcessBuilder(args);
            pb.directory(workDir);
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            String output;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(proc.getInputStream()))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(line);
                }
                output = sb.toString().trim();
            }
            boolean finished = proc.waitFor(5, TimeUnit.SECONDS);
            if (!finished) {
                proc.destroyForcibly();
                return null;
            }
            return proc.exitValue() == 0 ? output : null;
        } catch (Exception e) {
            return null;
        }
    }
}
