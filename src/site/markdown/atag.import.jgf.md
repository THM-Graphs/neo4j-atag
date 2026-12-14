# atag.import.jgf

This procedure imports a graph from a JSON Graph Format (JGF) string.

Requires `dbms.security.procedures.unrestricted` to cover `atag.import.*`, see
[installation](installation.html).

## Syntax

```cypher
CALL atag.import.jgf(json :: STRING, config = {} :: MAP) YIELD nodeCount, relationshipCount
```

### Parameters

- `json`: The JGF-formatted JSON string containing the graph data
- `config`: merge configuration, see [below](#merging-with-existing-nodes)

### Results

- `nodeCount`: Number of nodes imported
- `relationshipCount`: Number of relationships imported

## Example

```cypher
CALL atag.import.jgf('
{
  "graph": {
    "nodes": {
      "n1": {
        "label": "Person",
        "metadata": {
          "name": "Alice",
          "age": 30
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
      "relation": "KNOWS"
    }]
  }
}
') YIELD nodeCount, relationshipCount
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
CALL atag.import.jgf($json, {propertyKey: 'uuid', labels: ['Person'], overwrite: false})
YIELD nodeCount, relationshipCount
```

## Property types

Values are restored by their JSON form: strings that parse as an ISO date become dates,
integers, decimals and booleans keep their type, and an object
`{"type": "Point", "srid": ..., "coordinates": [...]}` becomes a `Point`. An array of
integers becomes a `long[]`, of numbers a `double[]`, of booleans a `boolean[]`; any other
array, including an empty one, becomes a `String[]`.
