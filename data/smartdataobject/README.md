# SmartDataObject runtime and format implementations

> **Architecture and remaining migration:** [Typed and variant SmartDataObjects](VARIANT-SDO-ARCHITECTURE.md) defines the agreed successor design. The runtime details below describe the current/transitional implementation, not a requirement to retain class-only metadata or immutable binding registration in the target. The target uses a common SDO base, a typed branch for generated implementations, and a separate variant branch created through a runtime CPDiscovery factory.


The SmartDataObject implementation is being separated into independent artifacts:

- [`intf`](intf) — common public SmartDataObject contracts, with no format-specific SDO implementation.
- [`impl/common`](impl/common) — the **new** SDO base class, independent metadata and binding registries, implementation/field annotations, factory and format-binding service SPI.
- [`impl/format/json`](impl/format/json), [`xml`](impl/format/xml), [`yaml`](impl/format/yaml) — independent serialization modules and registered format providers.
- [`impl`](impl) — the **legacy** runtime retained separately during codegen migration. See its [README](impl/README.md). This module is not a dependency of the new common runtime.

New format implementations are discovered through Java `ServiceLoader` files in their artifacts' `META-INF/services` directories. Python implementations use package entry points.

The original SDO code generators and existing generated sources still reference the legacy runtime. Do not remove the legacy module or overwrite `src/product/*.gen` by hand. Switch those dependencies only when generator output is migrated and verified.

When applying the archive to an existing Git checkout, run `devops/migrations/git-mv-sdo-modules.sh` **before extracting the new tree**. The old root SDO README was relocated to the deprecated `impl/README.md`; the new root README documents the modularized layout. Format module Maven dependencies use the new `.impl.common` coordinates, while existing generated source dependencies on `.impl` are kept until the corresponding generators have been migrated. See `impl/common/SDO-BINDING-REFERENCE.md`.

## SDO merging

The object value strategy distinguishes replacement of a value in its owning
slot from merging the content of the existing value. Neither operation
rebinds a caller's local variable or changes the identity of an object.

The following diagram describes the intended unified policy dispatch. In the
current runtime, list reference replacement is still selected independently
by the list strategy; the diagram documents the target architecture, not a
change to the current dispatch in this naming refactor.

```mermaid
flowchart TD
 A[Merge SDO field] --> B{ValueMergeStrategy}
 B -->|REPLACE_VALUE| C[Assign incoming value]
 B -->|MERGE_VALUE| D{Value type}
 D -->|SDO| E[Merge fields using their policies]
 D -->|List| F[ListMergeStrategy]
 F --> G{Matched items}
 G --> H[Matched item ValueMergeStrategy]
```

See [common merge strategies](../../common/util/README.md#merge-strategies)
for the list operations and examples.

## Typed SmartDataObjects

The common mutable contract is `AIiSmartDataObject`. Schema-typed mutable
contracts implement `AIiTypedSmartDataObject`; their implementations derive from
abstract `AIcTypedSmartDataObject`, a subclass of `AIcSmartDataObject`. The common
base owns state, presence, validation algorithms, change notifications, graph
operations and read-only projection support. The typed base resolves metadata
from the actual implementation class on demand and shares compiled collection
keys across instances. Instances do not retain metadata references.

In Java, use the typed base with the existing SELF/ROP type parameters and
constructors. Python concrete implementations provide an initializer calling
`super().__init__(aMapping)`. Generated implementations already do so. Existing
custom intermediate bases must derive from the typed class.


## Variant SmartDataObjects and dynamic binding

The variant branch implements `AIiVariantDataObject` (read-only) and
`AIiVariantSmartDataObject` (mutable). `AIcVariantSmartDataObject` is a concrete
sibling of `AIcTypedSmartDataObject`. Use the variant factory selected by
CPDiscovery (category `algites-variant-smart-data-object_1`, standard provider
`algites-default`); the application retains its own SDO binding registry.

An open variant permits new field names, explicit null and heterogeneous
collections. It has no schema-declared defaults or required fields. Its
metadata is a live view of the current value; no observed structure is entered
into the class metadata registry. A typed-backed variant retains and delegates
to the existing typed object rather than copying its raw values. Its metadata
is the original typed class metadata. The read-only contract provides read
access and a read-only typed projection, not setters.

The architecture chapter contains the complete
[implementation hierarchy](VARIANT-SDO-ARCHITECTURE.md#1-contracts-and-implementation-hierarchy)
and the [late plugin activation sequence](VARIANT-SDO-ARCHITECTURE.md#7-late-plugin-activation-and-materialization).

### Binding publication

Build an initial registry as before. Its identity now stays stable for the
lifetime of the application context, with writes serialized and a complete
immutable replacement snapshot published atomically. Each lookup reads one
snapshot. `register(Class)` and `registerAll(classes)` add permanent bindings;
`registerAll(classes, ownerId)` adds a plugin's contributions. `unregister(ownerId)`
removes only types not retained by another contributor or permanent registration.
Failed batch validation leaves all indexes unchanged. The registry is not a
CPDiscovery provider, and there is no global binding catalogue.

`getBindingsForSchema(identity)` returns all matching candidates by logical
schema ID and positive version. `resolveSchemaBinding(identity)` returns the
sole candidate, null/None if missing, and raises an error if ambiguous.
The representation URL is not a lookup key. At present the automatic index is
derived from JSONDEFS/YAMLDEFS logical schema declarations; an XML QName alone
does not supply a logical schema ID/version.

### Unmarshalling policy

Java overloads and Python's optional fourth argument accept
`AInUnmarshallingDynamicSchemaHandlingKind`:

| Kind | Guarantee |
| --- | --- |
| `SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION` (default) | Capture the binding snapshot before parsing; the complete operation uses that snapshot. |
| `SCHEMA_BINDING_ALWAYS_FRESH` | Every lookup uses the most recently published registry state. Different lookups in one operation may therefore observe different versions. |

The built-in JSON, YAML and typed XML unmarshallers support both. Third-party
Java implementations of the original functional SPI remain compatible; use
`withDynamicSchemaHandling` to give the three-argument entry point the same
default snapshot semantics. Registry changes affect subsequent lookups, not
existing SDO instances.

```java
var registry = AIcSmartDataObjectBindingRegistry.builder().build();
var identity = new AIcdDataObjectSchemaIdentity("example.customer", 1, "");
var decoder = new AIcJsonFormatBindingProvider().createUnmarshaller();

// The application configures CPDiscovery before invoking the variant factory.
var first = decoder.unmarshalVariant("{\"name\":\"Ada\"}", identity, registry);
registry.registerAll(List.of(CustomerSDO.class), "customer-plugin");
var next = decoder.unmarshalVariant("{\"name\":\"Ada\"}", identity, registry);
var materialized = AIsVariantSmartDataObjects.materialize(first, registry);
```

`first` remains open. If the binding exists and is unambiguous, `next` and
`materialized` wrap newly populated typed SDOs. Materialization validates
effective values and leaves the source unchanged on failure. The equivalent
factory, registry and unmarshaller methods are available in Python. The
format-neutral `AIsVariantSmartDataObjects.fromData(identity, mapping, registry)`
also supports callers that already decoded their message.

The identity is infrastructure state, not a user field; the protocol carries it
separately from the JSON/YAML payload. No implicit field-name heuristic (e.g.
AAC's SchemaId/Payload) is used. The remaining wire integration stage must define
nested identity resolution, lossless XML variants and full mixed-graph semantics
(including representation-aware merge and reference-aware materialization).
Generated variant schema declarations and AAC Payload migration are still pending.

### Recursive variant values

`AIiVariantValue` is a shared contract in `data/dataobject/intf`. Its scalar,
object and list alternatives form a recursive choice. Lists are immutable
containers; object alternatives can refer to mutable variant SDOs. A scalar
null is represented by `ScalarValue(NullValue)` rather than an absent field.

```mermaid
classDiagram
    AIiVariantValue <|-- ScalarValue
    AIiVariantValue <|-- ObjectValue
    AIiVariantValue <|-- ListValue
    ScalarValue --> AIiVariantScalar
    ObjectValue --> AIiVariantDataObject
    ListValue --> AIiVariantValue : items
```

JSON and YAML use transparent values without a choice discriminator. XML uses
 the existing variant namespace and explicit scalar/object/array kind markers.
The runtime conversion, metadata resolution, cloning, read-only projection and
 deep validation traverse the choice. Code generator support is a separate step.

## Format-specific embedded fields and CHOICE alternatives

The schema-neutral `AIaDataObjectField` declares the canonical `dataFieldName`,
presence, ordering, bounds and other value constraints. It does not determine
wire wrapper placement. The following runtime annotations independently control
the XML, JSON and YAML wire representations:

- `AIaDataObjectFieldXmlSchema(embedded = true)`
- `AIaDataObjectFieldJsonSchema(embedded = true)`
- `AIaDataObjectFieldYamlSchema(embedded = true)`

All three default to false and accept a getter (METHOD) or an immutable CHOICE
alternative (TYPE). Python exposes equivalent callable metadata decorators;
existing XML class-level `__xml_schema_fields__` mappings remain supported.
An explicit format annotation on an inherited getter overrides its inherited
format metadata; the canonical data field name does not change.

For an embedded sibling CHOICE getter, the selected alternative's named
properties occupy the containing object in that format. Omit the annotation
from another format to preserve its ordinary named property. An XML collection
of CHOICE alternatives can omit the collection wrapper without omitting the
JSON or YAML array property. For example:

```java
@AIaDataObjectField(dataFieldName = "Content")
@AIaDataObjectFieldXmlSchema(embedded = true)
AIiBoundedList<Content> getContent();
```

A single-component CHOICE alternative can be annotated at type level to
represent a scalar directly rather than as a named property. The JSON/YAML
codec rejects ambiguous scalar alternatives (e.g. two transparent string
alternatives). XML text alternatives preserve the order of text and named
elements. A transparent scalar must be non-null; a null field remains subject
to ordinary field nullability. XML adjacent text nodes can be coalesced by the
XML parser and cannot retain artificial segmentation across identical text
alternatives.

For a CHOICE with a transparent string alternative and a named `Name`
alternative, the same data can be represented as:

```xml
<Message Language="en">Hello <Name>John</Name>.</Message>
```

```json
{"Language":"en","Content":["Hello ",{"Name":"John"},"."]}
```

```yaml
Language: en
Content:
  - "Hello "
  - Name: John
  - "."
```

The field metadata is class-owned and immutable. The format selection is scoped
to the current conversion operation, restored on success or failure, and is
thread/task local. The direct common data-tree API defaults to the JSON
projection; marshallers and unmarshallers select their respective projections.
No format selection is stored in an SDO instance.

Migration: replace an old common `embedded=true` declaration with the
annotations for every format that is intended to omit that wrapper. Retain
`dataFieldName` even when a particular wire representation omits it. Regenerate
read and mutable contracts, including bootstrap copies, before compiling
downstream artifacts. The annotations do not introduce a schema identity or
change VariantSDO binding semantics. Automatic lowering of an arbitrary XSD
`mixed="true"` schema into its typed CHOICE list is a separate frontend feature.
