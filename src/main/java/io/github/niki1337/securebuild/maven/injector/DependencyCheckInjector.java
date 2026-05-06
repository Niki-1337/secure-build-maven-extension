package io.github.niki1337.securebuild.maven.injector;

import org.apache.maven.model.Plugin;
import org.apache.maven.project.MavenProject;
import org.slf4j.Logger;
import org.codehaus.plexus.util.xml.Xpp3Dom;
import io.github.niki1337.securebuild.maven.config.ExtensionConfig;
import io.github.niki1337.securebuild.maven.util.EnvironmentHelper;

public final class DependencyCheckInjector {

    private static final String GROUP_ID = "org.owasp";
    private static final String ARTIFACT_ID = "dependency-check-maven";
    private static final String VERSION = "12.1.9";

    private DependencyCheckInjector() {}

    public static void inject(MavenProject project, ExtensionConfig config, Logger logger) {
        logger.info("secure-maven: injecting Dependency-Check into " + project.getArtifactId());

        Plugin plugin = PluginInjector.getOrCreatePlugin(project, GROUP_ID, ARTIFACT_ID, VERSION);
        plugin.setConfiguration(buildConfiguration(project, config));

        PluginInjector.addExecution(plugin, "secure-dependency-check",
                "verify", "check", null);
    }

    public static void injectAggregate(MavenProject rootProject, ExtensionConfig config, Logger logger) {
        logger.info("secure-maven: injecting Dependency-Check aggregate on root");

        Plugin plugin = PluginInjector.getOrCreatePlugin(rootProject, GROUP_ID, ARTIFACT_ID, VERSION);
        plugin.setConfiguration(buildConfiguration(rootProject, config));

        PluginInjector.addExecution(plugin, "secure-dependency-check-aggregate",
                "verify", "aggregate", null);
    }

    private static Xpp3Dom buildConfiguration(MavenProject project, ExtensionConfig config) {
        Xpp3Dom cfg = new Xpp3Dom("configuration");

        // Output formats
        cfg.addChild(PluginInjector.element("formats",
                PluginInjector.element("format", "HTML"),
                PluginInjector.element("format", "JSON"),
                PluginInjector.element("format", "SARIF"),
                PluginInjector.element("format", "XML")
        ));

        // Output directory
        cfg.addChild(PluginInjector.element("outputDirectory",
                EnvironmentHelper.normalizePath(
                        project.getBuild().getDirectory() + "/reports/dependency-check")));

        // Never fail the build
        cfg.addChild(PluginInjector.element("failBuildOnCVSS", "11"));
        cfg.addChild(PluginInjector.element("failOnError", "false"));

        // NVD mirror
        if (config.dtApiUrl != null) {
            cfg.addChild(PluginInjector.element("nvdDatafeedUrl",
                    config.dtApiUrl + "/mirror/nvd/nvdcve-2.0-{0}.json.gz"));
        }
        cfg.addChild(PluginInjector.element("nvdValidForHours", "24"));

        // Disable external analyzers for isolated CI
        cfg.addChild(PluginInjector.element("retireJsAnalyzerEnabled",
                String.valueOf(config.enableRetireJs)));
        cfg.addChild(PluginInjector.element("nodeAuditAnalyzerEnabled", "false"));
        cfg.addChild(PluginInjector.element("nodePackageAnalyzerEnabled", "false"));
        cfg.addChild(PluginInjector.element("ossIndexAnalyzerEnabled", "false"));
        cfg.addChild(PluginInjector.element("knownExploitedEnabled",
                String.valueOf(config.enableKnownExploited)));
        cfg.addChild(PluginInjector.element("hostedSuppressionsEnabled",
                String.valueOf(config.enableHostedSuppressions)));

        // Network timeouts
        cfg.addChild(PluginInjector.element("connectionTimeout", "3000"));
        cfg.addChild(PluginInjector.element("readTimeout", "3000"));

        return cfg;
    }
}
