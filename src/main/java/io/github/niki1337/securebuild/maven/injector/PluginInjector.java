package io.github.niki1337.securebuild.maven.injector;

import org.apache.maven.model.Build;
import org.apache.maven.model.Plugin;
import org.apache.maven.model.PluginExecution;
import org.apache.maven.project.MavenProject;
import org.codehaus.plexus.util.xml.Xpp3Dom;

public final class PluginInjector {

    private PluginInjector() {}

    public static Build ensureBuild(MavenProject project) {
        Build build = project.getBuild();
        if (build == null) {
            build = new Build();
            project.getModel().setBuild(build);
        }
        return build;
    }

    public static Plugin getOrCreatePlugin(MavenProject project,
                                            String groupId, String artifactId, String version) {
        Build build = ensureBuild(project);

        for (Plugin p : build.getPlugins()) {
            if (groupId.equals(p.getGroupId()) && artifactId.equals(p.getArtifactId())) {
                return p;
            }
        }

        Plugin plugin = new Plugin();
        plugin.setGroupId(groupId);
        plugin.setArtifactId(artifactId);
        plugin.setVersion(version);
        build.addPlugin(plugin);
        return plugin;
    }

    public static Xpp3Dom element(String name, String value) {
        Xpp3Dom el = new Xpp3Dom(name);
        el.setValue(value);
        return el;
    }

    public static Xpp3Dom element(String name, Xpp3Dom... children) {
        Xpp3Dom el = new Xpp3Dom(name);
        for (Xpp3Dom child : children) {
            el.addChild(child);
        }
        return el;
    }

    public static PluginExecution addExecution(Plugin plugin, String id,
                                                String phase, String goal,
                                                Xpp3Dom configuration) {
        PluginExecution exec = new PluginExecution();
        exec.setId(id);
        exec.setPhase(phase);
        exec.addGoal(goal);
        if (configuration != null) {
            exec.setConfiguration(configuration);
        }
        plugin.addExecution(exec);
        return exec;
    }

    public static void setProperty(MavenProject project, String key, String value) {
        if (value != null) {
            project.getProperties().setProperty(key, value);
        }
    }

    public static void setPropIfAbsent(MavenProject project, String key, String value) {
        if (value == null) return;
        if (project.getProperties().containsKey(key)) return;
        project.getProperties().setProperty(key, value);
    }
}
