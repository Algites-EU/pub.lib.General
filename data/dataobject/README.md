# DataObject (pub.lib.General)

`data/dataobject/intf` defines common Java/Python structured data-object contracts.
`AIaDataObjectField` exposes the shared field name, presence, nullability,
order and empty-state permissions. An optional, **separate** getter annotation,
`AIaDataObjectFieldDefault`, configures default semantics via a CPDiscovery
factory. The earlier `AIaFieldDefault` annotation and nested
`AIaDataObjectField.defaultValue` are no longer part of the current API.
Presentation text belongs to `AIaFieldLabel`, not the field definition.
Raw presence is unchanged by default evaluation, and an explicit null is not
replaced with a default.

XML metadata is separate, in `eu.algites.lib.data.dataobject.xmldefs` and the
Python `xmldefs` package. `AIaDataObjectXmlSchema` represents XML types or global
elements; `AIaDataObjectFieldXmlSchema` marks XML QNames and ELEMENT/ATTRIBUTE fields.
The **schema-neutral** `AIaDataObjectField.order` (default `-1`) holds a
zero-based declaration position shared by XML, JSON and YAML. Defs Codegen
sets it automatically on emitted Java/Python getters from the canonical
source-property order. The XML renderer uses explicit nonnegative order values
first, then getters without an order in their declaration order within the
read DataObject interface hierarchy. Java obtains the latter from class-file
method order (reflection enumeration order is unspecified). The optional
legacy XML-specific `order` is not the canonical field-order property.
Strict XSD validation remains separate from schema-aware text rendering.
The shared DataObject APIs do not carry XML namespace or attribute flags.

XML substitution-group relationships are declared through generated `_xe`
interfaces inheriting both their XML type `_x` interface and their substitution
head `_xe` interface. No OpenChoice annotations, runtime role registry or special
runtime assignment check are used. XML schema legality is decided by Defs Codegen,
not by this core data-object marker library.

## Optional schema identity and location metadata

`AIaDataObject.schemaPathPrefix` (Python `AIcdDataObject.schema_path_prefix`)
is an optional string for the canonical schema path prefix. It is not a package
component. An empty string (the default) means unspecified. For example, public
and private schema contracts can retain distinct prefixes while sharing the same
package naming convention. The annotation itself does not resolve identities.

`AIaDataObjectXmlSchema.schemaLocation` (Python `schema_location`) optionally
records the XML schema location independently of its namespace URI and QName.
An empty string means unspecified; it does not imply the namespace is the
location. These metadata members do not initiate schema retrieval or change
serialization, naming, or resolution behavior by themselves.

```java
@AIaDataObject(schemaPathPrefix = "defs-priv.dev.algites.eu")
@AIaDataObjectXmlSchema(namespace = "urn:example", namespaceLocalName = "Sample",
        schemaLocation = "https://defs-priv.dev.algites.eu/api/xmldefs/example.xsd")
interface Sample {}
```

```python
@AIcdDataObject(schema_path_prefix="defs-priv.dev.algites.eu")
@AIaDataObjectXmlSchema(namespace="urn:example", namespace_local_name="Sample",
                       schema_location="https://defs-priv.dev.algites.eu/api/xmldefs/example.xsd")
class Sample:
    pass
```

## Type-specific constraints and field defaults

The getter annotations `AIaDataObjectFieldStringConstraints`,
`AIaDataObjectFieldNumericConstraints`, `AIaDataObjectFieldListConstraints`,
and `AIaDataObjectFieldObjectConstraints` contain constraints for their
respective value types. The common `order`, `isEmptyAllowed`, and `presence`
properties belong to `AIaDataObjectField`. A default is declared with the
**separate getter annotation** `AIaDataObjectFieldDefault`; XML/JSON/YAML
wire metadata do not change the meaning of that default.

The presence of the annotation indicates that a default is declared; there is
no `defined` member. `defaultValueFactory` identifies the CPDiscovery factory
through `factoryInterface`, optional `factoryCategory`, and optional
`factoryProviderId`. `defaultArguments` supplies lexical factory arguments.
During initial metadata loading the SDO metadata layer supplies the getter's
`expectedType` and the arguments to the selected factory. CPDiscovery caches
its discovered providers, avoiding repeated `ServiceLoader` scans. Resolved
default values are cached in metadata; mutable supported values are exposed
only through shared read-only views. `Optional.empty()` denotes an
explicit `null` default, not an absent annotation.

The standard `AIiFieldDefaultScalarValueFactory` accepts a single lexical
string for `String`, booleans, integer and decimal numbers, `BigInteger`,
`BigDecimal`, and enums implementing `AIiEnumItem.code()`. Its default
CPDiscovery category is `"default"`; an explicit category is not required.

The standard `AIiFieldDefaultCollectionValueFactory` accepts one lexical
argument per item of a typed `AIiBoundedList<T>` (Java also accepts
`? extends T`). It uses the scalar conversion rules for each item and
preserves item order. Zero arguments describe an empty list. The standard
provider is discovered under category `"default"`; metadata validates
collection constraints and publishes a read-only list.

`AInDataObjectFieldDefaultKind` defines four policies:

- `DECLARATION_ONLY`: documents a default without substituting a value.
- `IF_FIELD_VALUE_NOT_PRESENT`: substitutes a default only if the raw field is absent.
- `IF_FIELD_VALUE_EMPTY`: substitutes only for the internal `EMPTY` sentinel,
  **not** for an ordinary call to `setXxx("")`.
- `CONSTRAINT_DEFAULT`: checks assignments against a required fixed value
  (XSD `fixed`) rather than substituting a missing value.

An XML attribute `default` maps to `IF_FIELD_VALUE_NOT_PRESENT`; an XML element
`default` maps to `IF_FIELD_VALUE_EMPTY`. Raw serialization never substitutes
an effective default for the stored raw value.

```java
@AIaDataObjectField(dataFieldName = "Name", isEmptyAllowed = true)
@AIaDataObjectFieldDefault(
    kind = AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_EMPTY,
    defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
        factoryInterface = AIiFieldDefaultScalarValueFactory.class
    ),
    defaultArguments = {"Anonymous"}
)
String getName();
```

Python exposes the equivalent independent `@AIaDataObjectFieldDefault`
decorator with `default_value_factory` and `default_arguments` parameters.

## Canonical field identity and metadata inheritance

The semantic identity of a DataObject/SmartDataObject field is the normalized
`UpperCamelCase` identifier obtained from its **annotated getter** using its
explicit input naming convention. For a standard getter `getCustomerId`, the
identity is `CustomerId`, irrespective of the value of `fieldName`.

`fieldName` is the external data property name for JSON/YAML and related
schema-facing representations; it is never parsed as a naming convention or
used to derive generated Java/Python methods. With an omitted `fieldName`, a
new field defaults to its semantic ID. An overridden getter inherits the
parent's effective `fieldName` when the annotation value is left blank.
Explicitly changing that value on an override is forbidden.

Within the complete effective contract, each semantic ID identifies one field
and each external data name identifies at most one semantic ID. Two different
getters must not declare the same `fieldName`; use an ordinary delegating
getter if an alternative convenience accessor is needed.

In Python, `AIaDataObjectField` is a **method decorator** analogous to
`AIaFieldLabel`: place it on the getter, not in a parallel
`__data_object_fields__` tuple with a repeated `getter_name`. The older
`AIcdDataObjectField` tuple model remains a compatibility input for published
legacy contracts. For those legacy descriptors which have no getter at all,
the original key is retained rather than claiming that it came from a getter.
New generated contracts emit method decorators.

SmartDataObject runtime raw methods (`set_RawField`, `get_RawField`, presence
and unset) use the canonical semantic ID. Serializers and `from_mapping` use
external field names with an explicit mapping back to semantic IDs; XML uses
its separate QName metadata. Raw typed graph keys remain semantic IDs.

## Independent schema metadata (XMLDEFS / JSONDEFS / YAMLDEFS)

Read-only Java and Python contracts use the common `AIiDataObject` API.
XML, JSON and YAML identities are declared independently by
`AIaDataObjectXmlSchema`, `AIaDataObjectJsonSchema` and
`AIaDataObjectYamlSchema` (and corresponding Python metadata).
No technology-specific DataObject or SmartDataObject superinterfaces exist.
XML field wire names use `AIaDataObjectFieldXmlSchema`.

## Possible future extension: input-only field-name aliases (deferred)

**Status: idea only / deferred (`ad acta`); not part of the current DataObject,
SmartDataObject, Defs Codegen, SDO Codegen or schema contracts.** Do not implement
or depend on the following behavior without a separate design decision.

A future unmarshalling API might accept legacy wire property names for a single
canonical data field. For example, a field whose canonical external name is
`customerIdentifier` could also accept `customer_id` or `customerId` on input,
while marshalling would always emit only `customerIdentifier`. A potential
Java annotation member name is `unmarshallingAlternateFieldNames` (a `String[]`);
the corresponding Python metadata and schema vocabulary would need to be
defined together. These names are **wire-format aliases**, not additional
getters, independent SDO fields, or sources for naming-convention inference.

If this proposal is revisited, decide and test at least the following:

- Alias uniqueness and collision detection across the complete inherited
  contract: an alias must not shadow another field's canonical name or alias.
  Supplying two names for the same field in one input should be rejected as
  ambiguous rather than silently choosing a value.
- Canonical output only, and precise handling of inherited annotations and
  metadata precedence. Legacy-name acceptance should be explicitly scoped to
  unmarshalling, not to internal field identity or generated method names.
- Schema support (for example, an Algites-specific JSON/YAML schema extension)
  and propagation into generated contract metadata; JSON Schema validators do
  not automatically treat such annotations as aliases.
- XML needs its own design because an element/attribute is identified by its
  kind and expanded QName (namespace URI + local name), not just a bare
  string. Schema validation against XSD may reject a legacy QName before
  unmarshalling, and must be addressed separately.
- Java/Python parity, malformed-input behavior, backward compatibility and
  whether aliases should be available per format rather than globally.

This section records a possible future feature only. It does not change the
current meaning of `fieldName`, XML QNames, or any existing serializer.

## Schema identity and instance-document metadata

A source schema has three independent metadata values: the published **schema URL**,
its stable logical **schema ID**, and its **schema version**. The corresponding
Java `AIaDataObject` annotation / Python `AIcdDataObject` descriptor preserve
`schemaUrl` / `schema_url`, `schemaId` / `schema_id`, and
`schemaVersion` / `schema_version` separately. Do not derive the logical ID
from the URL.

Three optional target *property names* control inclusion in JSON/YAML instance
documents: `dataSourceSchemaUrlField`, `dataSourceSchemaIdentifierField`, and
`dataSourceSchemaVersionField` (snake_case in Python). An empty target suppresses
emission of the respective metadata, even if its value is known. For Algites,
only `$schema` is enabled by default; logical ID and version are retained in
contract annotations but not duplicated in the document. The JSON Schema
keyword `$schema` continues to designate the JSON Schema dialect inside the
**schema definition** and must not be substituted there.

The Defs Codegen source naming profile supplies the exact source metadata key
names (by default `$id`, `x-algites-schema-id`, and
`x-algites-schema-version`) and destination property names. Generated types
propagate this mapping into the second-stage SDO annotations. During JSON/YAML
serialization, an explicitly declared property with the same target metadata
name is emitted **once**; a conflicting stored value fails rather than silently
overriding the contract metadata. Missing or disabled metadata is not guessed.

## Independent schema annotations

XML, JSON and YAML identities are represented by independent annotations:
`AIaDataObjectXmlSchema` and `AIaDataObjectFieldXmlSchema` for `xmldefs`,
`AIaDataObjectJsonSchema` for `jsondefs`, and `AIaDataObjectYamlSchema` for
`yamldefs`. Each schema identity is independent, even when different formats
share one type implementing `AIiDataObject`.

`AIaDataObject` and `AIaDataObjectField` continue to describe the common
type and field semantics. Defs/SDO Codegen emit only compatible schema
annotations; obsolete technology-specific marker interfaces are not part of
the schema-neutral API. Default-value semantics and resolver contracts are
independent of these format annotations.

## Schema annotation packages

Java and Python use independent format-specific packages. The source
interfaces and aliases are maintained for compatibility; the schema-neutral
`AIaDataObject` and `AIaDataObjectField` remain in
`eu.algites.lib.data.dataobject` on shared `AIig*` contracts.

| Annotation | Java package | Python module |
| --- | --- | --- |
| `AIaDataObjectJsonSchema` | `eu.algites.lib.data.dataobject.jsonschema` | `eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema` |
| `AIaDataObjectXmlSchema` | `eu.algites.lib.data.dataobject.xmlschema` | `eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema` |
| `AIaDataObjectFieldXmlSchema` | `eu.algites.lib.data.dataobject.xmlschema` | `eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema` |

Older format annotation entry points in `jsondefs`, `yamldefs`, and
`xmldefs` retain their published signatures where provided as compatibility
aliases. Generated contracts use the current packages and retain the
necessary compatibility declarations.

