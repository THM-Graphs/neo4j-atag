# 10. `atag.text.load` reads local files under the rules of `LOAD CSV`

## Status

Accepted

## Context

`atag.text.load` is documented to accept `file://` URIs, but handed the bare path to an HTTP
client, so every such call failed. Reading the path directly would let any user who may run a
query read any file the Neo4j process can read.

## Decision

`file:` URIs are checked with Neo4j's `URLAccessChecker`, the component behind `LOAD CSV`.
It is available inside the procedure sandbox. HTTP and HTTPS URIs are fetched as before.

## Consequences

* `dbms.security.allow_csv_import_from_file_urls=false` disables reading local files.
* With `server.directories.import` set, the path is relative to the import directory and
  cannot leave it.
* The function still needs no `unrestricted` setting.
