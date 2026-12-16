# A worked example IV: a manuscript edition exported to TEI and JSON

The first three worked examples import markup or a register and export it again. This one
starts from a graph that was built outside of the plugin: an edition of letters, transmitted in
several manuscripts, with the text of every letter annotated by character range. It stores one
export profile in the database and uses it to write **one TEI file and one JSON file per
manuscript**. Unlike the other worked examples, this page is not executed by a test; the
profile keys it uses are covered by the unit tests of the export.

## The graph

```text
(:Collection:Manuscript)<-[:PART_OF]-(:Collection:Letter)<-[:PART_OF]-(:Text)
                                                                          |-[:HAS_ANNOTATION]->(:Annotation)-[:REFERS_TO]->(:Entity)
                                                                          |-[:NEXT_CHARACTER]->(:Character)-[:NEXT_CHARACTER]->...
```

* A manuscript is a collection of letters, a letter holds one `Text` node.
* The text is stored twice: as the property `text`, and as a chain of `Character` nodes whose
  `text` is one character each. The chain is what the plugin's `atag.chains.*` procedures build.
* An annotation has a `type` (`expansion`, `line`, `person`, `deleted`, ...), the range
  `startIndex`/`endIndex` and, depending on the type, properties such as `subType`, `url` or
  `corrected`. Persons, places and groups are `Entity` nodes that annotations point at.
* The indices count characters from 0, and **`endIndex` is the position of the last annotated
  character**, not the position behind it.

## The profile

The profile is written once with `atag.profile.write` and then referred to by name:

```cypher
CALL atag.profile.write({
  name: 'hildegard',
  model: {collection: ['Collection'], content: ['Text'], annotation: ['Annotation'], entity: ['Entity']},
  dictionary: {
    elements: {expan: 'expansion', lb: 'line', persName: 'person', placeName: 'place',
               hi: 'emphasised', del: 'deleted', add: 'additionLaterHand', corr: 'correction', sic: 'sic'},
    attributes: {rend: 'subType', facs: 'url', n: 'label'},
    defaultElement: 'seg'
  },
  export: {
    followIncoming: ['PART_OF'],
    followOutgoing: ['HAS_ANNOTATION', 'REFERS_TO'],
    includeCharacterChain: false,
    milestones: ['lb'],
    inclusiveEndIndex: true,
    textFromCharacterChain: true,
    standoffNotes: true,
    omitBlankProperties: true,
    choices: {sic: {alternative: 'corr', property: 'corrected'}},
    annotationTypes: ['expansion', 'line', 'person', 'place', 'emphasised', 'head', 'sic', 'correction',
                      'deleted', 'additionLaterHand', 'transposition', 'unclear', 'gap', 'repeated', 'nonLinear'],
    textProperties: ['text'],
    ignoreProperties: ['text', 'firstLineOfPage', 'lastLineOfPage', 'firstLineOfColumn', 'lastLineOfColumn',
                       'description', 'originalText', 'status', 'subLabel'],
    entityElements: {Person: 'person', Akteur: 'person', Place: 'place', Gruppe: 'org', Role: 'item', Concept: 'item'},
    entityIdentifiers: {wikidataId: 'wikidata'},
    serialization: 'inline',
    idProperty: 'uuid',
    entityKey: 'uuid',
    referenceAttribute: 'ref'
  }
}) YIELD value
RETURN value;
```

The profile is stored as a node in the graph. When the database is reloaded from a dump it is
gone, and the statement has to be run again.

### What the keys decide

| key | effect in this export |
|-----|-----------------------|
| `model` | the labels that make a node a collection, a content node, an annotation or an entity |
| `dictionary.elements` | the TEI element of an annotation `type`; a type without an entry becomes `<seg type="...">` |
| `dictionary.attributes` | `subType` is written as `@rend`, `url` as `@facs`, and the `label` of a collection as `@n` |
| `followIncoming`, `followOutgoing` | the traversal runs from a manuscript down its `PART_OF` parts, to the annotations and on to the entities they refer to |
| `includeCharacterChain: false` | the chain is not collected into the subgraph; `textFromCharacterChain` reads it directly |
| `milestones: ['lb']` | a line break is an empty `<lb/>` at the start of its range and does not wrap the text |
| `inclusiveEndIndex` | the stored `endIndex` includes the last annotated character, see below |
| `textFromCharacterChain` | the text of a letter is read from its chain, see below |
| `choices` | a `sic` is written as `<choice><sic>...</sic><corr>...</corr></choice>`, the correction taken from `corrected` |
| `standoffNotes` | an annotation that cannot be written inline goes to the `<standOff>` with its type as `<note type>` |
| `omitBlankProperties` | empty properties are left out instead of written as empty attributes |
| `annotationTypes` | only these annotation types are exported |
| `ignoreProperties` | properties that are not written, neither as attributes nor as JSON keys |
| `entityElements`, `entityIdentifiers` | entities are declared as `<person>`, `<place>`, `<org>` or `<item>` with their name and a `<idno type="wikidata">` |

### Two settings that match the profile to the data

**`inclusiveEndIndex: true`.** The default of the TEI export is an exclusive `endIndex`, the
convention of the text imports of this plugin. The characters of a chain are numbered inclusively,
and so are the annotations of this graph. Without the key every element of the output would end one
character too early (`<persName>Berthol</persName>d`), and a one-character annotation would be an
empty element. The key applies to the TEI serialization; the stand-off JSON and XML formats keep the
stored values, so a consumer of the JSON has to read `endIndex` as inclusive.

**`textFromCharacterChain: true`.** The indices of an annotation count the characters of the
chain. The property `text` equals the chain as long as nobody edits it; once it is edited, every
annotation behind the change lands at the wrong place. Reading the chain makes the indices right by
construction, and the text of the JSON export comes from the chain as well. The price is that a word
that exists only in the property - for instance one that was struck through - is not exported.
Which of the two is the text of the edition is a decision for the editors, and a check that finds the
texts whose property and chain differ is worth running before an export:

```cypher
MATCH (m:Manuscript)<-[:PART_OF]-(:Collection)<-[:PART_OF]-(t:Text)
CALL apoc.path.subgraphNodes(t, {relationshipFilter: 'NEXT_CHARACTER>', labelFilter: '+Character'})
YIELD node WHERE node:Character
WITH m, t, collect(node.text) AS characters
WHERE t.text <> apoc.text.join(characters, '')
RETURN m.label AS manuscript, t.uuid AS text, size(t.text) AS propertyLength, size(characters) AS chainLength;
```

## The export

One TEI file per manuscript, written into the import directory of the database:

```cypher
MATCH (m:Manuscript)
CALL atag.export.tei.fromNode(m, {profile: 'hildegard',
    fileName: 'Handschrift_' + replace(m.label, 'Handschrift ', '') + '.xml'}) YIELD value
RETURN m.label AS manuscript, value AS result;
```

Each file has a `<div>` per letter in the order of the letter's `label`, numbers read as numbers
(`B1`, `B2`, `B10`), an `<ab>` with the text and the annotations inside it, and a `<standOff>` with the
entities as `<listPerson>`, `<listPlace>`, `<listOrg>` and `<list>`.

The JSON export uses the same profile but needs the text, which the profile ignores for TEI because
there it is the content of the `<ab>` and not an attribute. The call therefore overrides
`ignoreProperties`:

```cypher
MATCH (m:Manuscript)
CALL atag.export.standoff_json.fromNode(m, {
    profile: 'hildegard',
    ignoreProperties: ['firstLineOfPage', 'lastLineOfPage', 'firstLineOfColumn', 'lastLineOfColumn'],
    omitBlankProperties: false,
    fileName: 'Handschrift_' + replace(m.label, 'Handschrift ', '') + '.json'}) YIELD value
RETURN m.label AS manuscript, value AS result;
```

The JSON mirrors the graph: a manuscript with `parts` for the letters, each with `parts` for its texts,
and `annotations` with `startIndex`, `endIndex`, `type` and the mapped properties. Entities are not part
of it; use the TEI files, or `atag.export.jgf`, when the entities are needed.

## Checking an export

An export of this size is checked by comparing it with itself, which needs no second source:

* for every annotation, the text of the JSON between `startIndex` and `endIndex` (inclusive) is the
  `text` the annotation stores;
* for every element of the TEI that has an `xml:id`, its character range inside the `<ab>` is the range
  of the annotation with that identifier, with the end exclusive;
* the text of every `<ab>` equals the text of the matching JSON part.

Annotations whose stored `text` no longer matches the text at their range were edited after the
annotation was made; they can only be found and fixed in the graph.
