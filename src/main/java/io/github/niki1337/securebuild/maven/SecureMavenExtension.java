package io.github.niki1337.securebuild.maven;

import javax.inject.Named;
import javax.inject.Singleton;

import org.apache.maven.AbstractMavenLifecycleParticipant;
import org.apache.maven.MavenExecutionException;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.project.MavenProject;
import io.github.niki1337.securebuild.maven.config.ConfigResolver;
import io.github.niki1337.securebuild.maven.config.ExtensionConfig;
import io.github.niki1337.securebuild.maven.injector.CycloneDxInjector;
import io.github.niki1337.securebuild.maven.injector.DependencyCheckInjector;
import io.github.niki1337.securebuild.maven.injector.JaCoCoInjector;
import io.github.niki1337.securebuild.maven.injector.SonarQubeInjector;

@Named("secure")
@Singleton
public class SecureMavenExtension extends AbstractMavenLifecycleParticipant {

    private final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(getClass());

    @Override
    public void afterProjectsRead(MavenSession session) throws MavenExecutionException {
        log.info("[secure-maven] configuring security analysis plugins...");

        // Network timeouts for isolated CI
        System.setProperty("aether.connector.connectTimeout", "3000");
        System.setProperty("aether.connector.requestTimeout", "3000");
        System.setProperty("http.retryMax", "0");
        System.setProperty("aether.connector.retryCount", "0");

        try {
            ExtensionConfig config = ConfigResolver.resolve(session);
            boolean isMultiModule = session.getProjects().size() > 1 && !config.forceSimpleMode;

            if (isMultiModule) {
                configureMultiModule(session, config);
            } else {
                configureSingleModule(session, config);
            }

            log.info("[secure-maven] configuration complete.");
        } catch (Exception e) {
            log.error("[secure-maven] failed to configure: " + e.getMessage(), e);
            throw new MavenExecutionException("secure-maven-extension failed", e);
        }
    }

    private void configureSingleModule(MavenSession session, ExtensionConfig config) {
        MavenProject project = session.getTopLevelProject();

        JaCoCoInjector.inject(project, config, log);
        SonarQubeInjector.injectProperties(project, session, config, log);
        DependencyCheckInjector.inject(project, config, log);
        CycloneDxInjector.inject(project, config, log);
    }

    private void configureMultiModule(MavenSession session, ExtensionConfig config) {
        MavenProject rootProject = session.getTopLevelProject();

        // SonarQube properties on root
        SonarQubeInjector.injectProperties(rootProject, session, config, log);

        // Per-module: JaCoCo + Sonar module properties
        for (MavenProject module : session.getProjects()) {
            if (module == rootProject) continue;
            if (!isJavaProject(module)) continue;
            if (!isIncluded(module, config)) continue;

            JaCoCoInjector.inject(module, config, log);
            SonarQubeInjector.injectModuleProperties(module, config, log);
        }

        // Dependency-Check: aggregate on root
        DependencyCheckInjector.injectAggregate(rootProject, config, log);

        // CycloneDX: on the boot module or aggregate on root
        CycloneDxInjector.injectMultiModule(session, config, log);
    }

    private boolean isJavaProject(MavenProject project) {
        String packaging = project.getPackaging();
        return "jar".equals(packaging) || "war".equals(packaging);
    }

    private boolean isIncluded(MavenProject module, ExtensionConfig config) {
        String name = module.getArtifactId();

        if (!config.includedModules.isEmpty()) {
            if (!config.includedModules.contains(name)) return false;
        }
        if (!config.excludedModules.isEmpty()) {
            if (config.excludedModules.contains(name)) return false;
        }
        return true;
    }
}
