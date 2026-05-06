package io.github.niki1337.securebuild.maven.config;

import java.util.List;

public class ExtensionConfig {

    // Service
    public String serviceName;

    // Dependency-Track
    public String dtApiUrl;

    // SonarQube
    public String sonarHostUrl;
    public String sonarProjectKey;
    public String sonarProjectName;
    public String sonarToken;
    public String baselineBranch;
    public String baselineRemote = "origin";

    // Exclusions (defaults match Gradle plugin)
    public String sonarExclusions = "**/wsdl/**,**/generated/**";
    public String sonarTestExclusions = "**/it/external/**";
    public String sonarCpdExclusions = "**/wsdl/**,**/generated/**";
    public String sonarCoverageExclusions =
            "**/wsdl/**,**/generated/**,**/*Config.java,**/*Configuration.java,**/Application.java";

    // Local sonar control
    public boolean allowLocalSonar = false;

    // Multi-module
    public boolean forceSimpleMode = false;
    public List<String> includedModules = List.of();
    public List<String> excludedModules = List.of();

    // Dependency-Check external analyzers (disabled by default for isolated CI)
    public boolean enableRetireJs = false;
    public boolean enableKnownExploited = false;
    public boolean enableHostedSuppressions = false;

    // Computed at resolve time
    public String currentBranch;
    public boolean isCi;
    public boolean isMergeRequest;
    public String mrKey;
    public String mrBranch;
    public String mrTarget;
    public String referenceBranch;
}
