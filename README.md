# common-lib

Shared library for the boredsoftwaredeveloper services: exception handling, CORS auto-configuration,
JWT helpers and small utilities. Published to GitHub Packages as `dev.bored:common-lib`.

## Versioning

The version is never written in a file. It is derived from git tags by the
[axion-release](https://github.com/allegro/axion-release-plugin) Gradle plugin (tag prefix `common-lib-v`).

| Situation | Version |
| --- | --- |
| Commit that carries a tag, e.g. `common-lib-v0.0.4` | `0.0.4` |
| Any other commit: feature branch, local build, commits after the last tag | next patch plus `-SNAPSHOT`, e.g. `0.0.5-SNAPSHOT` |

Check it with `./gradlew currentVersion`.

### Releasing

Merging to `master` releases automatically (`.github/workflows/release.yml`):

1. `./gradlew release` tags the commit with the next version (patch bump by default).
2. The build is re-run and published to GitHub Packages, and a GitHub release is created with generated notes.
3. `Update consumers` opens a PR in each service bumping `commonLibVersion`. Merge it to roll the version out
   (merging deploys that service).

For a minor or major bump, run the workflow by hand (Actions > Release common-lib > Run workflow) and pick the bump.
Tick `dry_run` to see the version that would be released without tagging anything.

### Local development against a service

```bash
# in common-lib
./gradlew publishToMavenLocal          # publishes e.g. 0.0.5-SNAPSHOT to ~/.m2

# in the service
./gradlew test -PcommonLibVersion=0.0.5-SNAPSHOT
```

Services list `mavenLocal()` first, so the local snapshot wins. The pinned `commonLibVersion` in the service's
`gradle.properties` is unchanged.

## Cloud Logging format

`dev.bored.common.logging.CloudLoggingStructuredLogFormatter` writes one JSON line per event with the fields Cloud
Logging reads natively: `severity`, `message` (with the stack trace appended, which Error Reporting groups on), `time`,
`logger` and `thread`, plus `logging.googleapis.com/trace` and `/spanId` when the MDC has a `traceId` and
`GOOGLE_CLOUD_PROJECT` is set. Enable it per service with a class name, no other code:

```yaml
logging:
  structured:
    format:
      console: ${LOG_FORMAT:}      # LOG_FORMAT=dev.bored.common.logging.CloudLoggingStructuredLogFormatter on Cloud Run
```

Roll the service onto a common-lib version that contains the class **before** setting `LOG_FORMAT` to it; an unknown
class makes the service fail to start.

## Build

```bash
./gradlew clean check     # tests + JaCoCo coverage gate
```
