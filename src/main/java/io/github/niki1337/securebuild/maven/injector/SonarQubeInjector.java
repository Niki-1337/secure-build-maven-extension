package io.github.niki1337.securebuild.maven.injector;

import org.apache.maven.execution.MavenSession;
import org.apache.maven.project.MavenProject;
import org.slf4j.Logger;
import io.github.niki1337.securebuild.maven.config.ExtensionConfig;
import io.github.niki1337.securebuild.maven.util.EnvironmentHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class SonarQubeInjector {

    private static final String SONAR_GROUP_ID = "org.sonarsource.scanner.maven";
    private static final String SONAR_ARTIFACT_ID = "sonar-maven-plugin";
    private static final String SONAR_VERSION = "5.5.0.6356";

    private SonarQubeInjector() {}

    public static void injectProperties(MavenProject project, MavenSession session,
                                         ExtensionConfig config, Logger logger) {
        logger.info("secure-maven: configuring SonarQube for " + project.getArtifactId());

        // Ensure sonar-maven-plugin is available for `mvn sonar:sonar`
        PluginInjector.getOrCreatePlugin(project, SONAR_GROUP_ID, SONAR_ARTIFACT_ID, SONAR_VERSION);

        // Core connection properties
        setPropIfAbsent(project, "sonar.host.url", config.sonarHostUrl);
        setPropIfAbsent(project, "sonar.projectKey", config.sonarProjectKey);
        setPropIfAbsent(project, "sonar.projectName", config.sonarProjectName);
        setPropIfAbsent(project, "sonar.token", config.sonarToken);

        // Encoding and Java version
        setPropIfAbsent(project, "sonar.sourceEncoding", "UTF-8");
        String javaSource = project.getProperties().getProperty("maven.compiler.source");
        if (javaSource == null) javaSource = "17";
        setPropIfAbsent(project, "sonar.java.source", javaSource);

        // For single-module projects, set source/test/binary paths
        boolean isSingle = session.getProjects().size() == 1 || config.forceSimpleMode;
        if (isSingle) {
            injectSourcePaths(project, logger);
        }

        // Exclusions
        setPropIfAbsent(project, "sonar.exclusions", config.sonarExclusions);
        setPropIfAbsent(project, "sonar.test.exclusions", config.sonarTestExclusions);
        setPropIfAbsent(project, "sonar.cpd.exclusions", config.sonarCpdExclusions);
        setPropIfAbsent(project, "sonar.coverage.exclusions", config.sonarCoverageExclusions);

        // Coverage report paths
        if (isSingle) {
            String jacocoPath = EnvironmentHelper.normalizePath(
                    project.getBuild().getDirectory() + "/site/jacoco/jacoco.xml");
            setPropIfAbsent(project, "sonar.coverage.jacoco.xmlReportPaths", jacocoPath);
        } else {
            // Multi-module: aggregate all module coverage paths
            List<String> coveragePaths = new ArrayList<>();
            for (MavenProject module : session.getProjects()) {
                if (module == project) continue;
                String packaging = module.getPackaging();
                if (!"jar".equals(packaging) && !"war".equals(packaging)) continue;
                String path = EnvironmentHelper.normalizePath(
                        module.getBuild().getDirectory() + "/site/jacoco/jacoco.xml");
                coveragePaths.add(path);
            }
            if (!coveragePaths.isEmpty()) {
                setPropIfAbsent(project, "sonar.coverage.jacoco.xmlReportPaths",
                        String.join(",", coveragePaths));
            }
        }

        // Reference branch (new code baseline)
        // Skip when reference == current branch to avoid SonarQube error:
        // "Reference branch points to the current branch"
        if (config.referenceBranch != null && !config.referenceBranch.equals(config.currentBranch)) {
            setPropIfAbsent(project, "sonar.newCode.referenceBranch", config.referenceBranch);
            logger.info("secure-maven: new code reference = " + config.referenceBranch);
        } else if (config.referenceBranch != null) {
            logger.info("secure-maven: skipping referenceBranch (equals current branch '"
                    + config.currentBranch + "')");
        }

        // Branch / MR analysis
        if (config.isCi) {
            if (config.isMergeRequest && config.mrKey != null
                    && config.mrBranch != null && config.mrTarget != null) {
                setPropIfAbsent(project, "sonar.pullrequest.key", config.mrKey);
                setPropIfAbsent(project, "sonar.pullrequest.branch", config.mrBranch);
                setPropIfAbsent(project, "sonar.pullrequest.base", config.mrTarget);
            } else {
                setPropIfAbsent(project, "sonar.branch.name", config.currentBranch);
            }
        } else {
            setPropIfAbsent(project, "sonar.branch.name", config.currentBranch);
        }

        logger.info("secure-maven: branch=" + config.currentBranch + " CI=" + config.isCi);
    }

    public static void injectModuleProperties(MavenProject module,
                                               ExtensionConfig config, Logger logger) {
        injectSourcePaths(module, logger);

        String jacocoPath = EnvironmentHelper.normalizePath(
                module.getBuild().getDirectory() + "/site/jacoco/jacoco.xml");
        setPropIfAbsent(module, "sonar.coverage.jacoco.xmlReportPaths", jacocoPath);

        setPropIfAbsent(module, "sonar.exclusions", config.sonarExclusions);
        setPropIfAbsent(module, "sonar.test.exclusions", config.sonarTestExclusions);
        setPropIfAbsent(module, "sonar.cpd.exclusions", config.sonarCpdExclusions);
        setPropIfAbsent(module, "sonar.coverage.exclusions", config.sonarCoverageExclusions);
    }

    private static void injectSourcePaths(MavenProject project, Logger logger) {
        File mainJava = new File(project.getBasedir(), "src/main/java");
        if (mainJava.exists()) {
            setPropIfAbsent(project, "sonar.sources",
                    EnvironmentHelper.normalizePath(mainJava.getAbsolutePath()));
        }

        File testJava = new File(project.getBasedir(), "src/test/java");
        if (testJava.exists()) {
            setPropIfAbsent(project, "sonar.tests",
                    EnvironmentHelper.normalizePath(testJava.getAbsolutePath()));
        }

        String outputDir = project.getBuild().getOutputDirectory();
        if (new File(outputDir).exists()) {
            setPropIfAbsent(project, "sonar.java.binaries",
                    EnvironmentHelper.normalizePath(outputDir));
        } else {
            setPropIfAbsent(project, "sonar.java.binaries", ".");
        }

        String testOutputDir = project.getBuild().getTestOutputDirectory();
        if (new File(testOutputDir).exists()) {
            setPropIfAbsent(project, "sonar.java.test.binaries",
                    EnvironmentHelper.normalizePath(testOutputDir));
        }
    }

    private static void setPropIfAbsent(MavenProject project, String key, String value) {
        if (value == null) return;
        if (project.getProperties().containsKey(key)) return;
        project.getProperties().setProperty(key, value);
    }
}
