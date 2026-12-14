# `atag.export.jgf` / `atag.export.jgf.list` / `atag.export.jgf.all`

Exports a graph in [JGF (JSON Graph Format)](https://jsongraphformat.info/) from a list of nodes and relationships, or of the whole graph.

Requires `dbms.security.procedures.unrestricted` to cover `atag.export.*`, see
[installation](installation.html).

## Signature

```cypher
atag.export.jgf(nodes, relationships) :: MAP

CALL atag.export.jgf.list(nodes, relationships, config) YIELD value
```

- **nodes**: List of nodes (`List<Node>`)
- **relationships**: List of relationships (`List<Relationship>`)
- **config**: [export profile](profiles.html), `{}` for none (`Map`)
- **Returns**: the JGF document as a map; with `fileName` in the config, the procedure
  writes the file and returns a message instead

`atag.export.jgf` is a function and only returns the map. `atag.export.jgf.list` is the
procedure that can also write a file.

## Example

Export a subgraph with APOC and convert it to JGF format:

```cypher
MATCH (start:Person {name: 'Alice'})
CALL apoc.path.subgraphAll(start, {maxLevel:2}) YIELD nodes, relationships
RETURN atag.export.jgf(nodes, relationships) AS jgf
```

The result is a map in the structure of a JGF document describing the subgraph.

## Writing a file

```cypher
MATCH (start:Person {name: 'Alice'})
CALL apoc.path.subgraphAll(start, {maxLevel:2}) YIELD nodes, relationships
CALL atag.export.jgf.list(nodes, relationships, {fileName: 'myExport.json'}) YIELD value
RETURN value
```

The file is written to the import directory of the database; the file name must not contain
path separators.

## Exporting the whole graph

```cypher
CALL atag.export.jgf.all({fileName: 'full-graph.json'}) YIELD value
RETURN value
```

`atag.export.jgf.all` writes every node and relationship to a file in the import directory.
It holds one of them at a time, so its memory use does not grow with the size of the database.
`fileName` is required, and the JSON is compact rather than pretty-printed.

- Export while nothing is writing to the database. Nodes and relationships are read one after
  the other, so a concurrent write can leave an edge whose node is not in the file.
- The export runs in one transaction. If `db.transaction.timeout` is set, it must allow for
  the duration.
- A property of an unsupported type (see [Features](#features)) fails the export; the error
  names the node or relationship. No partial file is left behind.
- [`atag.import.jgfFile`](atag.import.jgfFile.html) is not streaming: it needs memory for the
  whole file.

## Features

- Nodes and relationships are exported with their properties and labels.
- Supports the property types String, Integer, Long, Double, Boolean, LocalDate, `Point`
  and arrays of String, Long, Integer, Double and Boolean. A `Point` is written as
  `{"type": "Point", "srid": 4326, "coordinates": [x, y]}`; any other type makes the export fail.

## Typical Usage

- Export graph data for visualization or further processing in external tools.
- Integration with APOC procedures for flexible subgraph extraction.

## Example Output

```json
{
  "graph": {
    "label": "2024-06-07T12:34:56.789+00:00",
    "directed": true,
    "nodes": {
      "0": {
        "label": "Person",
        "metadata": {
          "name": "Alice",
          "dob": "2012-06-01",
          "height": 175
        }
      },
      "1": {
        "label": "Person",
        "metadata": {
          "name": "Bob"
        }
      }
    },
    "edges": [
      {
        "source": "0",
        "target": "1",
        "relation": "KNOWS"
      }
    ]
  }
}
```
