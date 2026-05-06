# Secure Build Maven Extension

Maven core extension for Java security analysis workflows. It automatically injects common security and quality plugins into a Maven build, so application repositories can keep their own `pom.xml` files smaller and more consistent.

## What It Configures

- SonarQube scanner properties for single-module and multi-module builds.
- OWASP Dependency-Check executions for SCA reports.
- CycloneDX SBOM generation.
- JaCoCo coverage reports.
- GitLab CI branch and merge request metadata for SonarQube.
- Optional module filtering for large multi-module projects.

## Requirements

- Java 17+
- Maven 3.9+
- SonarQube server and token, when running SonarQube analysis
- Internet access or an internal Maven proxy for resolving plugin dependencies

## Build Locally

```bash
./mvnw clean package
```

Install into your local Maven cache:

```bash
./mvnw clean install
```

## Why Not Just Raw CI/CD?

You can wire SonarQube, Dependency-Check, CycloneDX, and coverage directly in CI/CD YAML. That works for one repository, but it becomes hard to keep consistent across many services. This extension moves security build logic into a versioned Maven extension instead of repeating it in every pipeline.

Compared with raw CI/CD scripts, this approach gives you:

- One versioned source of truth for security scanning behavior.
- Less duplicated YAML across service repositories.
- The same Maven goals locally and in CI/CD, so developers can run checks before pushing.
- Consistent report locations and formats for SAST, SCA, SBOM, and coverage outputs.
- Built-in single-module and multi-module handling.
- Centralized defaults for exclusions, branch naming, baseline branch detection, and protected branch guardrails.
- Easier rollout of scanner upgrades by releasing a new extension version instead of editing every pipeline.
- Better portability across GitLab CI, GitHub Actions, Jenkins, and local developer machines.

CI/CD still runs the gates. The extension keeps the build-time security logic reusable, testable, and easier to evolve.

## Examples

Runnable examples are available in [`examples`](./examples):

| Example | Purpose |
| --- | --- |
| [`examples/single-module`](./examples/single-module) | Minimal Java service using this Maven extension |
| [`examples/multi-module`](./examples/multi-module) | Parent POM setup for a multi-module Java build |

Install the extension into your local Maven repository first:

```bash
./mvnw clean install
```

Then run the examples:

```bash
cd examples/single-module
../../mvnw -Dmaven.multiModuleProjectDirectory="$PWD" clean package

cd ../multi-module
../../mvnw -Dmaven.multiModuleProjectDirectory="$PWD" clean package
```

The `maven.multiModuleProjectDirectory` flag is needed only when using the repository root Maven Wrapper from a nested example directory. It makes Maven load the example's own `.mvn/extensions.xml`. If you run an installed `mvn` from inside the example directory, `mvn clean package` is enough.

## Use In Another Maven Project

Install or publish the extension artifact, then add it to the target project's `.mvn/extensions.xml`:

```xml
<extensions>
  <extension>
    <groupId>io.github.niki1337.securebuild</groupId>
    <artifactId>secure-maven-extension</artifactId>
    <version>0.1.0</version>
  </extension>
</extensions>
```

Run standard Maven goals. The extension configures the security plugins after projects are read:

```bash
mvn verify
mvn sonar:sonar
```

## Configuration

The extension reads environment variables first, then Maven user properties (`-D...`), project properties, and system properties.

| Environment Variable | Maven Property | Purpose |
| --- | --- | --- |
| `SERVICE_NAME` | `secure.serviceName` | Service name used in reports and SBOM output |
| `DT_API_URL` | `dt.api.url` | Dependency-Track API URL used as an optional NVD mirror source |
| `SONAR_HOST_URL` | `sonar.host.url` | SonarQube server URL |
| `SONAR_PROJECT_KEY` | `sonar.projectKey` | SonarQube project key |
| `SONAR_PROJECT_NAME` | `sonar.projectName` | SonarQube project name |
| `SONAR_TOKEN` | `sonar.token` | SonarQube analysis token |
| `SONAR_REFERENCE_BRANCH` | `sonar.referenceBranch` | Explicit New Code reference branch |
| `SONAR_BASELINE_BRANCH` | `sonar.baselineBranch` | Alternative New Code reference branch |
| `SONAR_BASELINE_REMOTE` | `sonar.baselineRemote` | Remote used for baseline auto-detection, defaults to `origin` |

Additional Maven properties:

| Property | Purpose |
| --- | --- |
| `secure.allowLocalSonar` | Allows local SonarQube analysis when set to `true` |
| `secure.forceSimpleMode` | Forces single-module behavior |
| `secure.includedModules` | Comma-separated module allowlist |
| `secure.excludedModules` | Comma-separated module blocklist |
| `secure.sonarExclusions` | Overrides SonarQube source exclusions |
| `secure.sonarTestExclusions` | Overrides SonarQube test exclusions |
| `secure.sonarCpdExclusions` | Overrides SonarQube duplication exclusions |
| `secure.sonarCoverageExclusions` | Overrides SonarQube coverage exclusions |
| `secure.enableRetireJs` | Enables Dependency-Check RetireJS analyzer |
| `secure.enableKnownExploited` | Enables Dependency-Check KEV analyzer |
| `secure.enableHostedSuppressions` | Enables Dependency-Check hosted suppressions |

Example:

```bash
SONAR_HOST_URL=https://sonarqube.example.com \
SONAR_PROJECT_KEY=my-service \
SONAR_TOKEN=token-value \
mvn verify sonar:sonar -Dsecure.allowLocalSonar=true
```

## Multi-Module Behavior

For multi-module projects, the extension:

- Configures SonarQube properties on the root project.
- Adds JaCoCo and module-level SonarQube properties to Java modules.
- Runs aggregate Dependency-Check on the root project.
- Generates CycloneDX output from the Spring Boot module when one exists, otherwise falls back to aggregate SBOM generation.

Use `secure.includedModules` and `secure.excludedModules` to narrow the scope for large builds.

## Support The Project

If this extension is useful for your team or lab, the best ways to support it are:

- Star the repository so other AppSec and platform engineers can find it.
- Share your use case in an issue: project type, Maven version, CI system, scanners, and what this extension helped standardize.
- Open bug reports with a minimal reproduction, Java version, Maven version, and relevant build logs.
- Request integrations for tools such as DefectDojo, Dependency-Track, Trivy, Semgrep, or custom internal scanners.
- Contribute examples, test projects, documentation fixes, and CI/CD templates.

For private adoption, enterprise rollout, CI/CD integration, or security automation consulting, contact the maintainer through the public profile.

## License

Apache License 2.0. See [LICENSE](./LICENSE).
