# atag.import.jgfFile

This procedure imports a graph from a JSON Graph Format (JGF) file.

Requires `dbms.security.procedures.unrestricted` to cover `atag.import.*`, see
[installation](installation.html).

## Syntax

```cypher
CALL atag.import.jgfFile(filename :: STRING, config = {} :: MAP) YIELD nodeCount, relationshipCount
```

### Parameters

- `filename`: Name of the JGF file to import. The file must be located in Neo4j's import directory.
- `config`: merge configuration, see [below](#merging-with-existing-nodes)

### Results

- `nodeCount`: Number of nodes imported
- `relationshipCount`: Number of relationships imported

## Example

Assuming you have a file named `graph.json` in Neo4j's import directory:

```cypher
CALL atag.import.jgfFile('graph.json')
YIELD nodeCount, relationshipCount
```

## Merging with existing nodes

`config` is optional. Without it every node of the file is created.

| key            | type         | description                                                    | default |
|----------------|--------------|----------------------------------------------------------------|---------|
| `propertyKey`  | string       | property an existing node is matched by; its value must be a string |     |
| `labels`       | list of strings | a node is only matched if it has one of these labels; the first one it has is searched | `[]` |
| `overwrite`    | boolean      | also write the labels and properties of the file to a matched node | `false` |

`propertyKey` and `labels` belong together. A relationship is not created if one of the same
type already exists between the two nodes; its properties from the file are written to the
existing one, whatever `overwrite` says.

```cypher
CALL atag.import.jgfFile('graph.json', {propertyKey: 'uuid', labels: ['Person']})
YIELD nodeCount, relationshipCount
```

## File Format

The file should contain a valid JGF-formatted JSON document. Example format:

```json
{
  "graph": {
    "nodes": {
      "n1": {
        "label": "Person",
        "metadata": {
          "name": "Alice",
          "dob": "1990-01-01"
        }
      },
      "n2": {
        "label": "Person",
        "metadata": {
          "name": "Bob"
        }
      }
    },
    "edges": [{
      "source": "n1",
      "target": "n2",
      "relation": "KNOWS",
      "metadata": {
        "since": "2020-01-01"
      }
    }]
  }
}
```

