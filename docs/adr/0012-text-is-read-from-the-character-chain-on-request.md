# 12. The text of an export can be read from the character chain

Date: 2026-12-15

## Status

Accepted

## Context

A content node holds its text twice: as the `text` property and as a chain of `Character`
nodes. The `startIndex` and `endIndex` of an annotation count the characters of the chain,
and `STANDOFF_START` and `STANDOFF_END` point at the characters they delimit. The export read
the property. Where an editor changed the property after the chain was built - the Hildegard
edition has 18 such texts - every annotation behind the change was written at the wrong place.

## Decision

The export profile key `textFromCharacterChain` (default `false`) makes the export read the text
of a content node from its chain: the `text` of each `Character`, from the node along
`NEXT_CHARACTER`. A node without a chain keeps its text property. The text the formats render
and the text property they write both come from the chain, so JSON, XML and TEI agree.

## Consequences

* Indices and text cannot drift apart for a node that has a chain.
* Whatever is only in the property - the Hildegard edition keeps struck-through words there -
  is missing from the export. Which of the two is the edition's text is a decision for the
  editors, not for the export; the key makes the choice explicit.
* Reading a chain costs one relationship traversal per character, so the key is off by default.
