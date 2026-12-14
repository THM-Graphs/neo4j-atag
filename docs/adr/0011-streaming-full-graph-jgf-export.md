# 11. The full graph is exported to JGF as a stream

Date: 2026-12-14

## Status

Accepted

## Context

Exporting a whole database meant collecting every node and relationship into two Cypher lists
for `atag.export.jgf.list`. The exporter then built a JSON tree of the graph, rendered it into
one string and wrote that. Lists, tree and string were in memory at the same time, so a large
database could not be exported.

## Decision

* `atag.export.jgf.all({fileName})` iterates over all nodes and then all relationships and
  writes each one to the file before reading the next.
* `fileName` is required: a returned map would hold the graph in memory again.
* One `JgfWriter` on Jackson's streaming API defines the format for every JGF export.
  `Subgraph`, the collectors and the mapped formats are unchanged, as they need random access.
* Every export to a file writes a temporary file first and renames it when it is complete.
* The full export writes compact JSON; the other exports stay pretty-printed.

## Consequences

* The memory needed by the full export does not grow with the graph.
* The two passes are not a snapshot: writes during the export can leave an edge that refers
  to a node missing from the file. Export while nothing is writing. Remembering the exported
  node ids would avoid this and was rejected for now.
* A property type that JGF export does not support (ADR 8) still fails the whole export. The
  error names the node or relationship and the property.
* `atag.import.jgf` and `atag.import.jgfFile` still read the whole document into memory in
  one transaction.
