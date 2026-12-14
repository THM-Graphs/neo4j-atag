# `atag.chains.fullChain`

## Description
The most complete procedure, creates both token and character chain.
Delegates internally to [atag.chains.tokenChain](atag.chains.tokenChain.html) and [atag.chains.characterChain](atag.chains.characterChain.html).
Interconnects the two chains appropriately.

## Parameters

| name         | type    | description                                                            | default value |
|--------------|---------|------------------------------------------------------------------------|---------------|
| start        | Node    | start node holding the text in a property                              |               |
| propertyKey  | string  | property key                                                           |               |
| applyIndexes | boolean | if true, `startIndex/endIndex` properties are added to character nodes | `true`        |
|              |         |                                                                        |               |
| return value | void    |                                                                        |               |

Token nodes always get `startIndex` and `endIndex`.

In a chain `endIndex` is inclusive: it is the position of the last character of the node.
The annotations of the text imports use an exclusive `endIndex` instead.

## Example

```cypher
CREATE (s:Text{text:'What a nice text'})
WITH s
CALL atag.chains.fullChain(s, 'text')
RETURN s
```

```
:auto
MATCH (s:Text)
WHERE s.text IS NOT NULL
WITH s
CALL {
WITH s
CALL atag.chains.fullChain(s, 'text')
}
IN TRANSACTIONS OF 100 ROWS;
```
