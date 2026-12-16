# neo4j-atag

[![build](https://github.com/THM-Graphs/neo4j-atag/actions/workflows/build.yml/badge.svg)](https://github.com/THM-Graphs/neo4j-atag/actions/workflows/build.yml)
[![codeql](https://github.com/THM-Graphs/neo4j-atag/actions/workflows/codeql.yml/badge.svg)](https://github.com/THM-Graphs/neo4j-atag/actions/workflows/codeql.yml)
[![release](https://img.shields.io/github/v/release/THM-Graphs/neo4j-atag)](https://github.com/THM-Graphs/neo4j-atag/releases)
[![license](https://img.shields.io/github/license/THM-Graphs/neo4j-atag)](LICENSE)
[![docs](https://img.shields.io/badge/docs-thm--graphs.github.io-blue)](https://thm-graphs.github.io/neo4j-atag/)

A [Neo4j](https://neo4j.com) plugin for **text as a graph**. It implements the
[Applied Text As Graph (ATAG)](https://git.thm.de/aksz15/atag) concept for text mining and digital
humanities: stored procedures and functions that turn plain text, HTML, XML and TEI into graph
structures, in which every character, token and annotation is a node that can be queried, annotated
and exported again.

## What it does

Every node that stands for a piece of text carries character positions (`startIndex`, `endIndex`).
They map annotations back to exact spans of the text and let several annotation layers - markup, tokens,
your own annotations - share one text.

* **Chains** - split a text into a linked list of character nodes and/or token nodes, connect the two,
  and edit them in place (`atag.chains.*`).
* **Import** - parse HTML, XML and TEI into annotated graph layers. TEI import is driven by a profile:
  validation, stand-off annotations, entity declarations and references, the verbatim header
  (`atag.text.import.*`).
* **Export** - write a subgraph as JGF (JSON Graph Format), stand-off JSON or XML, or TEI/XML, inline
  where the XML hierarchy allows it and stand-off where it does not (`atag.export.*`). The whole graph
  can be streamed to a JGF file.
* **Profiles** - what the structures of a project mean is declared in an import or export profile and
  stored once under a name, instead of being built into the procedures (`atag.profile.*`).
* **Model** - the RAMEN meta-model (`Collection`, `Content`, `Entity`, `Annotation`) with project
  specific labels and relationship types, optionally stored in the graph (`atag.model.*`).
* **Utilities** - load text from URLs and files, XSLT and XPath 3.1 on strings, deterministic UUIDs.

The XML parser disables DTDs and external entities.

## Requirements

* Neo4j **5.26.12** or later
* Java 17 or later to build from source

## Installation

1. Download the jar of the latest [release](https://github.com/THM-Graphs/neo4j-atag/releases).
2. Copy it into the `plugins` directory of your Neo4j installation, and restart Neo4j. With Docker,
   mount the jar into `/plugins`.
3. The export procedures and the JGF importer resolve Neo4j's import directory and must be exempted
   from procedure sandboxing in `neo4j.conf`:

   ```
   dbms.security.procedures.unrestricted=atag.export.*,atag.import.*
   ```

   In Docker the same setting is the environment variable
   `NEO4J_dbms_security_procedures_unrestricted=atag.export.*,atag.import.*`.

Without the setting, every call into those two groups fails with *"... is unavailable because it is
sandboxed and has dependencies outside of the sandbox"*. The other procedures need no configuration.
See [Installation](https://thm-graphs.github.io/neo4j-atag/installation.html) for details.

## Quick start

Build a character chain and a token chain over a text, linked to each other:

```cypher
CREATE (s:Text {text: 'What a nice text'})
WITH s
CALL atag.chains.fullChain(s, 'text')
RETURN s
```

Importing TEI, exporting it again and writing the whole graph to a file all go through profiles. Start
with the [worked example](https://thm-graphs.github.io/neo4j-atag/worked-example.html): it declares a
project model, imports a TEI letter, queries the result and exports it as TEI and JGF.

## Documentation

The documentation is published at **<https://thm-graphs.github.io/neo4j-atag/>**. It is built from
[`src/site/markdown`](src/site/markdown) with every release.

| | |
|---|---|
| [Import and export profiles](https://thm-graphs.github.io/neo4j-atag/profiles.html) | all profile keys |
| [Worked example: TEI in and out](https://thm-graphs.github.io/neo4j-atag/worked-example.html) | a letter through the whole pipeline |
| [Worked example II](https://thm-graphs.github.io/neo4j-atag/worked-example-letter.html) | a corpus letter, roundtrip checked element by element |
| [Worked example III](https://thm-graphs.github.io/neo4j-atag/worked-example-regesta.html) | a register sample as JGF |
| [Worked example IV](https://thm-graphs.github.io/neo4j-atag/worked-example-manuscripts.html) | a manuscript edition exported to TEI and JSON |
| Procedure reference | one page per procedure, see the menu of the site |

The design decisions are recorded as architecture decision records in [`docs/adr`](docs/adr).

## Building from source

```bash
mvn clean verify                 # compile, test, package
mvn clean package -DskipTests    # faster, without tests
mvn test -Dtest=TeiExportTest    # a single test class
```

The plugin jar is `target/neo4j-atag-<version>.jar`; Jsoup and Saxon-HE are shaded into it. A local
build is versioned `v0.0.0-SNAPSHOT`, since the version of a release comes from its git tag. Pass
`-Drevision=vX.Y.Z` to build another one. Tests start an embedded Neo4j with the Neo4j test harness,
so they need no running database.

## Contributing

Contributions are welcome: bug reports, documentation and code.

* Open an [issue](https://github.com/THM-Graphs/neo4j-atag/issues) before larger changes, to agree on
  the direction.
* Work on a branch and open a pull request against `main`. Its title follows
  [Conventional Commits](https://www.conventionalcommits.org/), for example
  `fix(export): ...` or `feat(import): ...`; the title is checked.
* Add or change a test for every change in behaviour, and run `mvn clean verify`.
* Keep the documentation in step with the code: the site pages in `src/site/markdown`, the worked
  examples (several are executed by tests) and, for a design decision, an ADR in `docs/adr`.
* The markup import code lives in `atag/text/pipeline` and the export code in `atag/export`; the
  [ADRs](docs/adr) explain how the phases are divided.

Releases are made by pushing a tag `vX.Y.Z` on `main`, see
[Building and deployment](https://thm-graphs.github.io/neo4j-atag/building.html).

## Security

Please do not report a vulnerability in a public issue. Use the *Report a vulnerability* button on the
[Security tab](https://github.com/THM-Graphs/neo4j-atag/security) of the repository, or contact the
maintainers directly. Dependencies are kept current by Dependabot, and the code is scanned by CodeQL.

## License

Licensed under the [Apache License, Version 2.0](LICENSE).

## Acknowledgements

Developed at the [Technische Hochschule Mittelhessen (THM)](https://www.thm.de/) for the ATAG concept
and its use in digital editions.
