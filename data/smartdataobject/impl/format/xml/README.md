# XML SmartDataObject binding and string rendering

This artifact contains the independent XML format binding provider and the diagnostic `AIcXmlSdoStringRenderer` and schema-aware
`AIcXmlXsdSdoStringRenderer` in Java and Python. Both text renderers, their
CPDiscovery factories and `AIsXmlTextFormatProfiles` reside in this artifact. Java SPI definitions are in
`src/product/config.java/META-INF/services` and Python entry points are in
`src/develop/config.python/pyproject-entry-points.toml`. The latter is a build-time
input, not a packaged product file: the bootstrap writes its declarations
into the generated wheel metadata, which become discoverable after installation.

**XML_XSD root selection:** the root must have an `AIaDataObjectXmlSchema` declaration
with `definitionKind=ELEMENT`. The `TYPE` kind alone describes an XML type,
not a root element. Namespace and local names are read from the existing
annotation. Missing explicit field-level XML binding defaults to an element.
Where XML field binding exists, `AInXmlValueKind.ATTRIBUTE` vs `ELEMENT` and
QName annotations determine the corresponding serialized representation.

**Element ordering:** `AIaDataObjectField.order` is schema-neutral and generated
automatically by Defs Codegen for XML, JSON and YAML. XML_XSD emits explicit
nonnegative `order` values first (ascending), then fields without `order` in
the order of the **getters** declared in the read DataObject interface,
including inherited contracts. Java reads the compiled interface method
order because `Class.getDeclaredMethods()` is not guaranteed to reflect
source declaration order; Python uses declaration order. No new order annotation
or metadata property was introduced. `xs:sequence` validity still depends on
the schema's complete content model, not solely on flat field ordering.

**Polymorphism:** the renderer uses existing interface inheritance. A derived
`ELEMENT` declaration can select an appropriate substitution-group element;
where the containing field keeps its element name and the runtime value has
a derived `TYPE` declaration, the renderer can write the corresponding
`xsi:type`. No new role registry, type-discriminator annotation or metadata
was introduced for these cases.

**Partial documents:** XML_XSD supports only `NO_REFERENCES`. Cyclic object
graphs are rejected; a repeated acyclic object can be rendered more than once.
An SDO lacking required values may still be printed intentionally; `xsi:nil`
can represent explicitly null values even when the target schema does not
permit them. This renderer produces well-formed XML, **not** automatic XSD
validation or a universal guarantee of XSD-valid output. Arbitrary mixed
content, choices and restrictions still need schema-specific integration tests.
It supports both raw and effective field views, with per-render evaluation
caching and no mutation of raw field presence.

Regression coverage includes Java TestNG and Python pytest cases for element
order, namespaces, inheritance, `xsi:type`, incomplete values and error paths.
See [`../../common/SDO-BINDING-REFERENCE.md`](../../common/SDO-BINDING-REFERENCE.md).

## XML date and time lexical forms

The `XML_XSD` renderer represents dates and times using ISO-8601 lexical
forms. In particular, a Python `datetime` is serialized with the `T`
separator (for example, `2026-11-20T07:14:05`), as in the Java `java.time`
representations, rather than with Python's default separator of a space.
This does not run a full XSD validator; partially populated objects can
intentionally produce a document that is well-formed but schema-incomplete.
