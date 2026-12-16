# 13. The version comes from the tag through `${revision}`

Date: 2026-12-16

## Status

Accepted. Refines ADR 0009, which left the version of `pom.xml` stale between releases.

## Context

ADR 0009 makes the tag the single source of truth for a release, and the workflow rewrote
`pom.xml` with `versions:set` inside the run. The number in `pom.xml` on `main` then stayed at
whatever it was when somebody last changed it - `v0.5.4` while `v0.6.0` was released - and a
local build produced a jar named after a version that was never released.

## Decision

* `pom.xml` declares `<version>${revision}</version>` with the default
  `<revision>v0.0.0-SNAPSHOT</revision>`.
* `release.yml` passes the tag: `mvn ... -Drevision=$GITHUB_REF_NAME` replaces `versions:set`.
* `flatten-maven-plugin` (`resolveCiFriendliesOnly`) writes `.flattened-pom.xml` with the
  resolved version and uses it as the pom that is installed and deployed. Without it the
  published pom would contain a literal `${revision}` that consumers cannot resolve.
* The version keeps its `v` prefix, so artifacts keep their names (`neo4j-atag-v0.6.0.jar`)
  and consumers of the existing packages are not affected. Dropping it would be a separate,
  visible change.

## Consequences

* There is no version number to keep in sync: the tag is the only place it is written, and
  `main` shows an obvious placeholder.
* A local build is `neo4j-atag-v0.0.0-SNAPSHOT.jar`; `-Drevision=vX.Y.Z` builds a given version.
* Every build writes `.flattened-pom.xml` (git-ignored, removed by `mvn clean`).
* Tools that read the version from the pom without evaluating properties see
  `${revision}`; Maven itself, the IDEs and Dependabot resolve it.
