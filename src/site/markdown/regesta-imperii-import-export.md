# Import/Export for Regesta Imperii

How to export **a single regest** of the *Regesta Imperii* database as a JGF file and
import it into another database. The graph has the shape described in
[worked example III](worked-example-regesta.html); this page covers the statements to run
against the real database.

## Export

Start from the regest, collect its subgraph and write it to the import directory:

```cypher
MATCH (n:Regesta) WHERE n.identifier = 'RI III,2,3 n. 1487'
CALL apoc.path.subgraphAll(n, {relationshipFilter: 'HAS_ANNOTATION>|<PART_OF'}) YIELD nodes, relationships
CALL (nodes) { // follow all first-order referrals
  UNWIND nodes AS n
  MATCH (n)-[ref:REFERS_TO]->(r)
  RETURN collect(ref) AS refRels, collect(r) AS refs
}
CALL atag.export.jgf.list(apoc.coll.toSet(nodes + refs), apoc.coll.toSet(relationships + refRels), {fileName: 'regesta-1487.json'}) YIELD value
RETURN value
```

`value` is a message with the number of bytes written to `regesta-1487.json`. The file is
written to the import directory of the database (`docker/import/` in the Docker setup), see
[installation](installation.html).

### Why not `atag.export.jgf.fromNode`

[`atag.export.jgf.fromNode`](atag.export.jgf.fromNode.html) follows `REFERS_TO` without a
restriction. In the register, the `next` annotation of every regest refers to the following
regest, so the traversal walks the whole chain: starting at `RI III,2,3 n. 1487` it
returns 76,907 nodes including 1,626 regests. Text links (annotations of type `a`) lead to
other regests in the same way.

The statement above therefore follows at most one `REFERS_TO` relationship on any path.
Following referrals recursively would pull in almost the entire graph. A single step picks up
only the anchor points of the references (the referred nodes themselves) and nothing beyond
them.

It works in two steps. The `relationshipFilter` collects the regest itself:

| Relationship | Direction | Reaches |
|--------------|-----------|---------|
| `PART_OF` | incoming (`<`) | the texts (`Content`) of the regest |
| `HAS_ANNOTATION` | outgoing (`>`) | the annotations of the regest and of its texts |

The subquery then adds the targets of the outgoing `REFERS_TO` relationships of these nodes,
without traversing any further. The export of `n. 1487` holds 38 nodes and 43 relationships
(27 `HAS_ANNOTATION`, 7 `PART_OF`, 9 `REFERS_TO`), among them the place of issue
(`Entity:Place`) and three nodes labelled `Regesta`.

Apart from `n. 1487`, the regests in the file are end points of a referral: their texts and
annotations are not exported.

### Check the file

```python
import json
graph = json.load(open('regesta-1487.json'))['graph']
regests = [n for n in graph['nodes'].values() if n['label'] == 'Collection,Regesta']
assert len(regests) == 3
```

The label `Annotation,RegestaAnnotation` also contains the word *Regesta*, but is not a regest.

## Import

```cypher
CALL atag.import.jgfFile('regesta-1487.json')
YIELD nodeCount, relationshipCount
```

The file is read from the import directory. The procedure accepts the merge configuration
of [`atag.import.jgf`](atag.import.jgf.html) as a second argument:

```cypher
CALL atag.import.jgfFile('regesta-1487.json', {propertyKey: 'uuid', labels: ['Regesta','Content','Annotation','Entity'], overwrite: false})
YIELD nodeCount, relationshipCount
```

Importing into the database the file was exported from duplicates all 38 nodes unless the
merge configuration matches them. Import into an empty or a separate database.

## All regests

For the whole register (212,000 regests, 3.7 million annotations) a single JGF file is
rarely practical, see [Full graph](#full-graph). Export one file per regest instead. The list is then built per row, never across regests.

### Export

```cypher
MATCH (r:Regesta)
CALL (r) {
  CALL apoc.path.subgraphAll(r, {relationshipFilter: 'HAS_ANNOTATION>|<PART_OF'}) YIELD nodes, relationships
  CALL (nodes) { // follow all first-order referrals
    UNWIND nodes AS n
    MATCH (n)-[ref:REFERS_TO]->(t)
    RETURN collect(ref) AS refRels, collect(t) AS refs
  }
  CALL atag.export.jgf.list(apoc.coll.toSet(nodes + refs), apoc.coll.toSet(relationships + refRels), {fileName: 'regest_' + r.uuid + '.json'}) YIELD value
  RETURN value
}
RETURN count(*) AS files
```

As for a single regest, each file follows at most one `REFERS_TO` relationship on any path,
so it also holds the anchor points of the references of its regest.

Try it on a few regests first by limiting the outer query: `MATCH (r:Regesta) WITH r LIMIT 10 CALL (r) {...}`.

### Import

Cypher cannot list a directory, so export the file names from the source database:

```cypher
MATCH (r:Regesta) RETURN 'regest_' + r.uuid + '.json' AS file
```

Save them one per line as `files.txt` and import them in a loop, for example with
`cypher-shell`:

```bash
cat files.txt | while read f; do
  echo "CALL atag.import.jgfFile('$f', {propertyKey:'uuid', labels:['Regesta','Content','Annotation','Entity'], overwrite:false}) YIELD nodeCount, relationshipCount;"
done | cypher-shell -d neo4j
```

`uuid` is the merge key, so nodes that occur in several files are created once. Create an
index on `uuid` for these labels in the target database beforehand, otherwise the import is
very slow. A referred regest or entity occurs in many files, so `Entity` belongs to the merge
labels as well.

### What the files do not contain

* departments and volumes (the `PART_OF` hierarchy above the regest)
* the annotations of the entities (`Place`, `Person`); the entities themselves are included
  only where a regest refers to them

These need separate exports, following the `COLLECT` statement in `RegestaExampleTest` and
[worked example III](worked-example-regesta.html).

## Full graph

To export every node and relationship, whatever the structure of the graph, collect both and
pass them to `atag.export.jgf.list`:

```cypher
MATCH (n)
WITH collect(n) AS nodes
CALL () {
  MATCH ()-[r]->()
  RETURN collect(r) AS relationships
}
CALL atag.export.jgf.list(nodes, relationships, {fileName: 'full-graph.json'}) YIELD value
RETURN value
```

The two lists and the JSON document are built in memory before the file is written. This is
suitable for small and medium databases; for a large one such as the full register the
transaction needs a very large heap and can fail with an out-of-memory error. To move a
whole database of that size, use `neo4j-admin database dump` instead.

Import the file into an empty database:

```cypher
CALL atag.import.jgfFile('full-graph.json')
YIELD nodeCount, relationshipCount
```

The import reads the whole file in one transaction, so it needs a comparable amount of
memory. The result is not an exact copy in all cases:

* several relationships of the same type between the same two nodes become one
* indexes and constraints are not part of the file
* every node needs at least one label
* a string property in the form of a date (`2026-01-31`) is stored as a date
