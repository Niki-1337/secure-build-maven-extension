package io.github.niki1337.securebuild.maven.injector;

import org.apache.maven.execution.MavenSession;
import org.apache.maven.model.Plugin;
import org.apache.maven.project.MavenProject;
import org.slf4j.Logger;
import org.codehaus.plexus.util.xml.Xpp3Dom;
import io.github.niki1337.securebuild.maven.config.ExtensionConfig;

public final class CycloneDxInjector {

    private static final String GROUP_ID = "org.cyclonedx";
    private static final String ARTIFACT_ID = "cyclonedx-maven-plugin";
    private static final String VERSION = "2.9.1";

    private CycloneDxInjector() {}

    public static void inject(MavenProject project, ExtensionConfig config, Logger logger) {
        logger.info("secure-maven: injecting CycloneDX into " + project.getArtifactId());

        Plugin plugin = PluginInjector.getOrCreatePlugin(project, GROUP_ID, ARTIFACT_ID, VERSION);
        plugin.setConfiguration(buildConfiguration(project, config));

        PluginInjector.addExecution(plugin, "secure-cyclonedx-bom",
                "package", "makeBom", null);
    }

    public static void injectMultiModule(MavenSession session, ExtensionConfig config, Logger logger) {
        MavenProject rootProject = session.getTopLevelProject();

        // Find the Spring Boot module (the deployable artifact)
        MavenProject bootModule = null;
        for (MavenProject module : session.getProjects()) {
            if (module == rootProject) continue;
            if (hasSpringBootPlugin(module)) {
                bootModule = module;
                break;
            }
        }

        if (bootModule != null) {
            logger.info("secure-maven: injecting CycloneDX on boot module: " + bootModule.getArtifactId());

            Plugin plugin = PluginInjector.getOrCreatePlugin(bootModule, GROUP_ID, ARTIFACT_ID, VERSION);
            plugin.setConfiguration(buildConfiguration(bootModule, config));

            PluginInjector.addExecution(plugin, "secure-cyclonedx-bom",
                    "package", "makeBom", null);
        } else {
            logger.info("secure-maven: no Spring Boot module found, using aggregate BOM on root");

            Plugin plugin = PluginInjector.getOrCreatePlugin(rootProject, GROUP_ID, ARTIFACT_ID, VERSION);
            plugin.setConfiguration(buildConfiguration(rootProject, config));

            PluginInjector.addExecution(plugin, "secure-cyclonedx-aggregate",
                    "package", "makeAggregateBom", null);
        }
    }

    private static Xpp3Dom buildConfiguration(MavenProject project, ExtensionConfig config) {
        Xpp3Dom cfg = new Xpp3Dom("configuration");

        cfg.addChild(PluginInjector.element("projectType", "application"));
        cfg.addChild(PluginInjector.element("schemaVersion", "1.5"));

        // Include only runtime + compile scope
        cfg.addChild(PluginInjector.element("includeRuntimeScope", "true"));
        cfg.addChild(PluginInjector.element("includeCompileScope", "true"));
        cfg.addChild(PluginInjector.element("includeProvidedScope", "false"));
        cfg.addChild(PluginInjector.element("includeTestScope", "false"));
        cfg.addChild(PluginInjector.element("includeSystemScope", "false"));

        // Disable metadata resolution (prevents external calls in isolated CI)
        cfg.addChild(PluginInjector.element("includeBomSerialNumber", "false"));
        cfg.addChild(PluginInjector.element("includeLicenseText", "false"));

        // Output
        cfg.addChild(PluginInjector.element("outputFormat", "json"));
        cfg.addChild(PluginInjector.element("outputDirectory",
                project.getBuild().getDirectory() + "/reports/cyclonedx"));

        return cfg;
    }

    private static boolean hasSpringBootPlugin(MavenProject project) {
        if (project.getBuild() == null) return false;
        return project.getBuild().getPlugins().stream()
                .anyMatch(p -> "org.springframework.boot".equals(p.getGroupId())
                        && "spring-boot-maven-plugin".equals(p.getArtifactId()));
    }
}
