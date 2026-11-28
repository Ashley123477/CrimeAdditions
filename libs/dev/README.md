# Legacy development JAR directory

This directory is no longer read by the Gradle build. Existing local JARs can remain for reference, but replacing them does not change the build or CI classpath.

Public dependencies now resolve from the pinned Maven coordinates in `build.gradle`, with SHA-256 verification in `gradle/verification-metadata.xml`. The local CEconomy integration artifact is deliberately versioned in `libs/vendor` and has its own checksum check.

See [portable build and CI instructions](../../docs/BUILDING.md) for versions, runtime flags, checksum updates and explicit local modpack overrides.
