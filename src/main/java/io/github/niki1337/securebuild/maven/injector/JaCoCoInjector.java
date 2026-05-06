package io.github.niki1337.securebuild.maven.injector;

import org.apache.maven.model.Plugin;
import org.apache.maven.project.MavenProject;
import org.slf4j.Logger;
import org.codehaus.plexus.util.xml.Xpp3Dom;
import io.github.niki1337.securebuild.maven.config.ExtensionConfig;
import io.github.niki1337.securebuild.maven.util.EnvironmentHelper;

public final class JaCoCoInjector {

    private static final String GROUP_ID = "org.jacoco";
    private static final String ARTIFACT_ID = "jacoco-maven-plugin";
    private static final String VERSION = "0.8.13";

    private JaCoCoInjector() {}

    public static void inject(MavenProject project, ExtensionConfig config, Logger logger) {
        String packaging = project.getPackaging();
        if (!"jar".equals(packaging) && !"war".equals(packaging)) return;

        if (hasJaCoCoPlugin(project)) {
            logger.debug("secure-maven: JaCoCo already configured in " + project.getArtifactId());
            return;
        }

        logger.info("secure-maven: injecting JaCoCo into " + project.getArtifactId());

        Plugin jacoco = PluginInjector.getOrCreatePlugin(project, GROUP_ID, ARTIFACT_ID, VERSION);

        // prepare-agent: instruments classes before tests
        PluginInjector.addExecution(jacoco, "secure-prepare-agent",
                "initialize", "prepare-agent", null);

        // report: generates XML after tests
        Xpp3Dom reportConfig = PluginInjector.element("configuration",
                PluginInjector.element("formats",
                        PluginInjector.element("format", "XML")
                )
        );
        PluginInjector.addExecution(jacoco, "secure-report",
                "verify", "report", reportConfig);
    }

    public static String getReportPath(MavenProject project) {
        return EnvironmentHelper.normalizePath(
                project.getBuild().getDirectory() + "/site/jacoco/jacoco.xml");
    }

    private static boolean hasJaCoCoPlugin(MavenProject project) {
        if (project.getBuild() == null) return false;
        return project.getBuild().getPlugins().stream()
                .anyMatch(p -> GROUP_ID.equals(p.getGroupId())
                        && ARTIFACT_ID.equals(p.getArtifactId()));
    }
}
