# Examples

These examples use `.mvn/extensions.xml` to load the Maven extension. Maven core extensions must be resolved from the local or remote Maven repository before the example build starts.

Install the extension locally first:

```bash
./mvnw clean install
```

## Single-Module Example

```bash
cd examples/single-module
../../mvnw -Dmaven.multiModuleProjectDirectory="$PWD" clean package
```

Optional full verification, including Dependency-Check:

```bash
../../mvnw -Dmaven.multiModuleProjectDirectory="$PWD" verify
```

Run SonarQube only when you have a server and token:

```bash
SONAR_HOST_URL=https://sonarqube.example.com \
SONAR_PROJECT_KEY=secure-build-maven-single-module-example \
SONAR_TOKEN=token-value \
../../mvnw -Dmaven.multiModuleProjectDirectory="$PWD" sonar:sonar -Dsecure.allowLocalSonar=true
```

## Multi-Module Example

```bash
cd examples/multi-module
../../mvnw -Dmaven.multiModuleProjectDirectory="$PWD" clean package
```

Optional full verification, including aggregate Dependency-Check:

```bash
../../mvnw -Dmaven.multiModuleProjectDirectory="$PWD" verify
```

The examples intentionally use only standard Java code so the first build stays small and easy to inspect.

The `maven.multiModuleProjectDirectory` flag is needed only when using the repository root Maven Wrapper from a nested example directory. It makes Maven load the example's own `.mvn/extensions.xml`. If you run an installed `mvn` from inside the example directory, `mvn clean package` is enough.
