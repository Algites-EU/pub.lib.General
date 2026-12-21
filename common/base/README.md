# Common base contracts

Fundamental enum, assignment, change and validation contracts with only technology-specific
product infrastructure dependencies. Java packages and Python module names are unchanged.
Common util exports this artifact as a product API dependency. Cloning contracts
and implementations are owned by object/cloning.

### Variant scalars

`AIiVariantScalar` is the shared immutable scalar choice. Java's nested
records distinguish strings, booleans, 32-bit and 64-bit integers,
arbitrary-precision integers, exact decimals and null. Its static factory
selects the smallest exact integral representation. Python uses frozen slotted
dataclasses with native integers and Decimal. Objects and collections are
rejected by the scalar factory.

### Textual serialization

`AIiTextuallySerializable` exposes external text independently of display text.
`AIsTextualSerializationUtils` supports explicit scalar types and custom textual
values, rejecting null, unsupported types and non-finite numbers. Java enum
items delegate to their typed `code()`. Python enum items explicitly inherit the nominal contract and use the
Techbase enum metaclass. Unrelated objects with similarly named methods are not accepted.
Decimal values use plain notation; floating-point spelling follows the native
language and is not a cross-language canonical numeric encoding. Parsing text
back into typed values and detecting duplicate serialized map keys are caller
responsibilities.

### URI naming components

`AIsUriUtils.extractIdentityPathComponents` (Java) and
`extract_identity_path_components` in `ais_uri_utils` (Python) return an immutable,
ordered sequence of lexical naming components. Hierarchical `scheme://` identifiers
contribute their raw authority (including any port) and slash-separated path.
URNs (case-insensitive `urn:` prefix) use colon and dot separators. Other
identifiers remain a single component. Empty components are omitted; if none
remain, the original identifier is returned. Null and empty inputs are rejected.

For hierarchical identifiers and URNs, query and fragment suffixes are excluded.
Percent escapes, case, filename extensions and version-like suffixes are preserved.
This deliberately permissive naming utility is not a URI validator, normalizer,
or lossless identity representation: different schemes, queries, fragments or
separator layouts may yield the same components. Callers requiring unique identity
must retain the original identifier unless an explicit equivalence convention applies.
No schema-specific or project-specific naming policy is implemented here.
