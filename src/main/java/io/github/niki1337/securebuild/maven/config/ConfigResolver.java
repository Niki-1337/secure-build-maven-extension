package io.github.niki1337.securebuild.maven.config;

import org.apache.maven.execution.MavenSession;
import org.apache.maven.project.MavenProject;
import io.github.niki1337.securebuild.maven.util.EnvironmentHelper;

import java.util.List;

public final class ConfigResolver {

    private ConfigResolver() {}

    public static ExtensionConfig resolve(MavenSession session) {
        MavenProject root = session.getTopLevelProject();
        ExtensionConfig cfg = new ExtensionConfig();

        // Service name
        cfg.serviceName = envOrProp(session, "SERVICE_NAME", "secure.serviceName");
        if (cfg.serviceName == null) cfg.serviceName = root.getName();

        // Dependency-Track
        cfg.dtApiUrl = envOrProp(session, "DT_API_URL", "dt.api.url");

        // SonarQube
        cfg.sonarHostUrl = envOrProp(session, "SONAR_HOST_URL", "sonar.host.url");
        cfg.sonarProjectKey = envOrProp(session, "SONAR_PROJECT_KEY", "sonar.projectKey");
        if (cfg.sonarProjectKey == null) cfg.sonarProjectKey = root.getArtifactId();
        cfg.sonarProjectName = envOrProp(session, "SONAR_PROJECT_NAME", "sonar.projectName");
        if (cfg.sonarProjectName == null) cfg.sonarProjectName = root.getName();
        cfg.sonarToken = envOrProp(session, "SONAR_TOKEN", "sonar.token");

        // Baseline branch
        cfg.baselineBranch = envOrProp(session, "SONAR_REFERENCE_BRANCH", "sonar.referenceBranch");
        if (cfg.baselineBranch == null) {
            cfg.baselineBranch = envOrProp(session, "SONAR_BASELINE_BRANCH", "sonar.baselineBranch");
        }
        cfg.baselineRemote = envOrProp(session, "SONAR_BASELINE_REMOTE", "sonar.baselineRemote");
        if (cfg.baselineRemote == null) cfg.baselineRemote = "origin";

        // Exclusion overrides
        String exc = prop(session, "secure.sonarExclusions");
        if (exc != null) cfg.sonarExclusions = exc;
        exc = prop(session, "secure.sonarTestExclusions");
        if (exc != null) cfg.sonarTestExclusions = exc;
        exc = prop(session, "secure.sonarCpdExclusions");
        if (exc != null) cfg.sonarCpdExclusions = exc;
        exc = prop(session, "secure.sonarCoverageExclusions");
        if (exc != null) cfg.sonarCoverageExclusions = exc;

        // Local sonar control
        cfg.allowLocalSonar = "true".equalsIgnoreCase(
                envOrProp(session, null, "secure.allowLocalSonar"));

        // Force simple mode
        cfg.forceSimpleMode = "true".equalsIgnoreCase(
                envOrProp(session, null, "secure.forceSimpleMode"));

        // Module filters
        String incl = prop(session, "secure.includedModules");
        if (incl != null) cfg.includedModules = List.of(incl.split(","));
        String excl = prop(session, "secure.excludedModules");
        if (excl != null) cfg.excludedModules = List.of(excl.split(","));

        // Dependency-Check analyzer toggles
        cfg.enableRetireJs = "true".equalsIgnoreCase(
                envOrProp(session, null, "secure.enableRetireJs"));
        cfg.enableKnownExploited = "true".equalsIgnoreCase(
                envOrProp(session, null, "secure.enableKnownExploited"));
        cfg.enableHostedSuppressions = "true".equalsIgnoreCase(
                envOrProp(session, null, "secure.enableHostedSuppressions"));

        // CI detection
        cfg.isCi = EnvironmentHelper.isCI();

        // Git branch
        cfg.currentBranch = GitHelper.currentBranch(root.getBasedir());

        // MR detection (GitLab)
        cfg.isMergeRequest = "merge_request_event".equals(System.getenv("CI_PIPELINE_SOURCE"));
        cfg.mrKey = System.getenv("CI_MERGE_REQUEST_IID");
        cfg.mrBranch = System.getenv("CI_MERGE_REQUEST_SOURCE_BRANCH_NAME");
        cfg.mrTarget = System.getenv("CI_MERGE_REQUEST_TARGET_BRANCH_NAME");

        // Reference branch auto-detection
        if (cfg.baselineBranch == null) {
            cfg.referenceBranch = GitHelper.resolveReferenceBranch(
                    root.getBasedir(), cfg.baselineRemote, cfg.isCi);
        } else {
            cfg.referenceBranch = cfg.baselineBranch;
        }

        return cfg;
    }

    public static String envOrProp(MavenSession session, String envName, String propName) {
        if (envName != null) {
            String v = System.getenv(envName);
            if (v != null && !v.isBlank()) return v.trim();
        }
        if (propName != null) {
            return prop(session, propName);
        }
        return null;
    }

    public static String prop(MavenSession session, String propName) {
        // 1. User properties (-D on command line)
        String v = session.getUserProperties().getProperty(propName);
        if (v != null && !v.isBlank()) return v.trim();
        // 2. Project properties (from pom.xml <properties>)
        v = session.getTopLevelProject().getProperties().getProperty(propName);
        if (v != null && !v.isBlank()) return v.trim();
        // 3. System properties
        v = System.getProperty(propName);
        if (v != null && !v.isBlank()) return v.trim();
        return null;
    }
}
