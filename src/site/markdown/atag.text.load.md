# `atag.text.load`

## Description

A function that loads the contents of a given URI into a string. 
`http://` and `https://` URIs are fetched with an HTTP GET request.

`file://` URIs are read under the rules Neo4j applies to `LOAD CSV`: they are refused if
`dbms.security.allow_csv_import_from_file_urls` is `false`, and if an import directory is
configured (`server.directories.import`, the default in a standard installation) the path is
relative to it: `file:///edition/letter.xml` is `edition/letter.xml` in the import directory.
Files are read as UTF-8.
In case something goes wrong, an error is thrown. 
This can e.g. happen if the URI is not reachable or the file does not exist.

## Parameters

| name         | type   | description           | default value |
|--------------|--------|-----------------------|---------------|
| uri          | String | URI to be loaded      |               |
|              |        |                       |               |
| return value | String | contents of that file |               |

## Example

```cypher
RETURN atag.text.load('http://www.regesta-imperii.de/id/1316-05-14_1_0_8_0_0_1_a')
```

```cypher
RETURN atag.text.load('file:///edition/letter.xml')
```