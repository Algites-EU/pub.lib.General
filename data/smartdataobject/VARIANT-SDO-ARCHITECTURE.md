# Typed and variant SmartDataObjects — target architecture

> Implementation status: typed SDO foundation, initial variant runtime and CPDiscovery
> factory, dynamic binding snapshots and explicit late materialization are implemented.
> See [runtime README](README.md#variant-smartdataobjects-and-dynamic-binding) for
> the actual API and current boundaries. Full cross-format and codegen integration
> remains planned.

This chapter specifies the target architecture for Java and Python. The target
invariants apply to subsequent integration; they are not all established by this
implementation increment.

## 1. Contracts and implementation hierarchy

`AIiSmartDataObject` remains the common mutable contract. Introduce `AIiTypedSmartDataObject` for statically typed SDOs and `AIiVariantSmartDataObject` for variant SDOs. The latter extends the read-only `AIiVariantDataObject` contract. The common abstract `AIcSmartDataObject` owns shared value storage, presence, change notification and graph operations. `AIcTypedSmartDataObject` is its abstract typed subclass; `AIcVariantSmartDataObject` is a concrete sibling, not a subclass of the typed implementation. Existing technology-specific typed classes must be migrated accordingly. A variant is a choice of representation, not a closed enumeration of business types: either a delegating adapter over an existing typed object or an open structure with its own storage. No extra copy of the wrapped object's fields is required. The read-only projection must not expose mutable backing objects.

```mermaid
classDiagram
 AIiDataObject <|-- AIiSmartDataObject
 AIiDataObject <|-- AIiVariantDataObject
 AIiSmartDataObject <|-- AIiTypedSmartDataObject
 AIiSmartDataObject <|-- AIiVariantSmartDataObject
 AIiVariantDataObject <|-- AIiVariantSmartDataObject
 AIiSmartDataObject <|.. AIcSmartDataObject
 AIcSmartDataObject <|-- AIcTypedSmartDataObject
 AIcSmartDataObject <|-- AIcVariantSmartDataObject
 AIiTypedSmartDataObject <|.. AIcTypedSmartDataObject
 AIiVariantSmartDataObject <|.. AIcVariantSmartDataObject
 AIcTypedSmartDataObject <|-- GeneratedSDO
 AIcTypedSmartDataObject <|-- CustomTypedBase
 CustomTypedBase <|-- CustomGeneratedSDO
 AIcVariantSmartDataObject <|-- CustomVariantSDO
 AIcVariantSmartDataObject --> AIiTypedSmartDataObject : optional delegate
```

Generated mutable contracts extend the typed contract (directly or through technology markers); generated implementation classes use the typed base by default. A configured custom intermediate class must derive from that base, directly or indirectly. The generator must reject incompatible bases where it can resolve them; compilation/import and tests enforce the contract when generation cannot inspect the class. Naming profiles remain authoritative for generated names. Ordinary typed instances must not acquire an instance metadata reference: lookup remains by actual runtime class in both languages.

## 2. Field declarations and effective value metadata

The existing `AIiSmartDataObjectFieldMetadata` combines semantic names, reflective getters, return types, annotations and constraints. Separate the general field/type contract from reflection-specific details. Typed metadata is still resolved from the actual class by `AIsSmartDataObjectMetadataRegistry.forType(...)`; preserve existing immutable class snapshots and format contributions. Reflection is one metadata source, not a requirement for every field. The common SDO algorithms must obtain effective metadata through a polymorphic operation rather than assuming a class lookup everywhere.

Introduce a specialization provisionally called `AIiVariantFieldMetadata`. Prefer a common field-level operation `getSpecificValueMetadata(Object aValue)` (Python equivalent) returning a common value metadata abstraction. Ordinary fields resolve their declared type and any supported concrete binding; variant fields resolve the actual value. This internal Object parameter is not a license to emit Object/Any business getters. Field declaration metadata retains names, presence policy, constraints and defaults independently of actual value metadata.

```mermaid
flowchart TD
 F[Field metadata] --> V{Specific value metadata}
 V -->|Explicit null| N[NullTypeMetadata singleton]
 V -->|Typed SDO or its proxy| T[Existing class metadata]
 V -->|Open variant object| D[DynamicValueMetadata view]
 V -->|Scalar or enum| S[Scalar or enum metadata]
 V -->|Collection| C[Collection metadata]
 D --> R[Resolve current fields recursively]
 C --> I[Resolve each item recursively]
 R --> V
 I --> V
```

Unwrap typed adapters/proxies internally without exposing writable state through read-only APIs. Reuse existing class metadata by reference. `DynamicValueMetadata` is a live, value-bound view over an open object's current structure; enumerate actual field names and resolve their values on demand. Every open field uses variant field semantics, with its own name where required. No fabricated getter, annotation, required flag, cardinality, key, uniqueness constraint or default may be inferred from observed values. Empty collections do not imply an item type. Heterogeneous collections resolve items independently. Unsupported runtime values must fail explicitly rather than silently stringify or discard data.

Do not globally cache observed open structures or value-bound views. A per-field map of observed typed classes is optional optimization only; the existing class registry already supplies metadata. If introduced, it must be thread-safe, context-aware and must not retain plugin classloaders beyond their supported lifetime. A setter need not mutate shared metadata. Assignment, merge, collection mutation and unmarshalling must follow the same value-resolution rules, not bypass them through alternate storage paths.

## 3. Presence and null

Preserve the existing distinction between raw absence and explicit null. A null value resolves to a shared immutable `NullTypeMetadata`, not a missing metadata reference. Absence is a presence state, not a value type; check presence before resolving value metadata. Declared field metadata remains available in either case. A null value is accepted only where the relevant declaration/policy permits it. Preserve raw absence, explicit null, explicit empty and effective defaults through assignment, merge, cloning and supported wire round-trips. Do not treat null as absence unless the explicit existing default or merge policy says so.

```mermaid
stateDiagram-v2
 [*] --> Absent
 Absent --> Null : set explicit null
 Absent --> Present : set value
 Null --> Present : set value
 Present --> Null : set explicit null
 Null --> Absent : unset
 Present --> Absent : unset
```

## 4. Schema identity and representation

Schema identity, schema definition availability and registered implementation availability are independent. Reuse `AIcdDataObjectSchemaIdentity` or its appropriate contract; resolve logical ID and version (and a type discriminator if needed), not a format-specific URL alone. Preserve the full identity for transport and diagnostics. Do not guess a class name from a schema ID.

| Representation | Identity | Definition | Registered typed class |
| --- | --- | --- | --- |
| Typed adapter | Known when declared | Optional at runtime | Available |
| Open variant with schema | Known | Available | Not available or not selected |
| Open variant with identity only | Known | Unavailable | Not available |
| Open variant without schema | Absent | Unavailable | Not available |

An open variant retains optional identity as infrastructure state, not an ordinary user field. A typed adapter derives identity from its delegate. Schema identity must survive cloning and supported serialization; it may be carried in an enclosing protocol field rather than duplicated inside the payload. A schema-aware runtime interpreter is a possible later extension, not a prerequisite: retaining a schema definition or identity does not imply that constraints or defaults have been evaluated. Without a declaration there are no declared defaults or schema constraints. Known typed values use the existing default and validation policies.

## 5. Runtime binding and factory

Keep binding resolution scoped to the application context. The explicitly scoped binding registry keeps a stable identity and atomically publishes immutable replacement snapshots under a write lock. The logical schema index is published in the same transaction. Do not replace it with an unrestricted global class catalogue. Multiple applicable implementations require explicit selection or an ambiguity diagnostic. A registration publishes complete metadata/bindings atomically; failed registration leaves the previous snapshot intact. Handle recursive type graphs without exposing partially initialized metadata or deadlocking. Do not cache a missing binding permanently. A later registration must be visible to subsequent resolutions. Existing objects do not silently change representation.

The write lock serializes competing registrations, while the published snapshot
is immutable and can be retained by a reader for an entire operation.

```mermaid
flowchart TD
 A[Plugin A registration] --> L[Write lock]
 B[Plugin B registration] --> L
 L --> M[Merge latest registry state]
 M --> V[Construct immutable snapshot]
 V --> P[Atomic publication]
 P --> R[Stable scoped binding registry]
 R --> U1[Unmarshaller 1]
 R --> U2[Unmarshaller 2]
```

Introduce `AIiVariantSmartDataObjectFactory` as a CPDiscovery factory contract, with a standard implementation `AIcStandardVariantSmartDataObjectFactory`, provider `algites-default`. Use the existing category/provider resolution conventions and explicit resolution context; exact category and creation-context signatures are implementation design details. The factory creates an open variant (optionally with identity), wraps a typed SDO, and supports custom subclasses through replacement providers. Creation is runtime configuration, not a generator setting. Generated accessors depend on contracts, not concrete variant constructors. Any generated initialization/default path requiring creation must use the runtime factory. Cloning retains the concrete class and existing extension hooks rather than silently substituting the current default provider.

```mermaid
flowchart LR
 G[SDO Codegen] --> T[Typed base or custom typed subclass]
 G --> C[Variant field contracts]
 U[Unmarshaller or runtime creation] --> P[CPDiscovery]
 P --> F[Variant SDO factory]
 F --> O[Open variant]
 F --> W[Typed adapter]
 U --> B[Context binding registry]
 B --> W
```

## 6. Marshalling and unmarshalling

Marshalling resolves metadata from existing values. Unmarshalling must resolve a target before a typed object exists: use a separate target resolver with incoming shape, optional schema identity, field declaration and binding context. Identity may come from the field, the containing message (AAC SchemaId/SchemaVersion beside Payload), an explicit nested identity or an external protocol resolver. Provide an extensible identity resolution mechanism; CPDiscovery is a candidate. The common runtime must not hardcode AAC conventions. Define conflict and ambiguity handling explicitly; do not silently fall back to an open object after a known typed binding fails validation.

```mermaid
flowchart TD
 A[Read incoming value] --> P{Presence and shape}
 P -->|Null| N[Preserve explicit null]
 P -->|Scalar| S[Decode scalar]
 P -->|Collection| C[Decode items recursively]
 P -->|Object| I[Resolve optional schema identity]
 I --> B{Registered applicable typed binding?}
 B -->|Yes| T[Create typed SDO and populate]
 B -->|No| O[Create open variant and retain identity]
 B -->|Ambiguous| E[Report binding error]
 T --> W[Wrap typed SDO for variant contract]
 O --> R[Resolve nested fields recursively]
 C --> A
 R --> A
```

A single tree can mix typed and open objects at arbitrary depth, including collection items. If an inner object has a resolvable identity, materialize its typed representation even when its parent is open. If a format cannot carry the necessary identity or represent null, heterogeneous collections or other required shapes losslessly, document the encoding or reject the unsupported operation; do not invent an XML mapping silently. Preserve existing canonical JSON/YAML/XML behavior for typed objects. Schema validation remains distinct from format decoding.

## 7. Late plugin activation and materialization

```mermaid
sequenceDiagram
 participant C as Communication module
 participant B as Context binding registry
 participant F as Variant factory
 participant P as Plugin
 C->>B: Resolve customer / 1
 B-->>C: No binding
 C->>F: Create open variant with identity
 F-->>C: First message, open representation
 C->>P: Activate plugin
 P->>B: Register typed binding atomically
 C->>B: Resolve customer / 1 again
 B-->>C: Customer SDO binding
 C->>F: Wrap newly decoded typed SDO
 F-->>C: Subsequent message, typed representation
 C->>B: Resolve first message for materialization
 B-->>C: Customer SDO binding
 C->>P: Deliver explicitly materialized first message
```

Provide explicit materialization of an existing open variant after a binding becomes available. Create a new typed object using the normal factory, populate and validate it with the selected policy, then return the typed adapter or typed result as appropriate. Do not mutate the source on failure or automatically upgrade all live objects. Preserve raw presence and identity; apply defaults only according to the requested existing policy. A metadata query on an already open object must describe its actual representation, not pretend it has become typed merely because a binding was registered. A target resolver may now choose that binding for conversion. If plugin unloading is supported, invalidate context bindings and any optional caches; live objects may legitimately retain their implementation classes until released.

## 8. Shared operations and concurrency

Shared class metadata and null metadata are immutable after publication. Binding registration is thread-safe. Do not introduce a shared cache of observed variant metadata. Dynamic value views inherit the thread-safety limits of their backing object and must never enter a shared class cache. Individual DO/SDO instances need not be thread-safe. Use existing Java class-identity caching and Python synchronized metadata lookup; choose locking or snapshot publication for the dynamic binding layer. No partially constructed metadata may be returned. Concurrent reads of an object being mutated require external synchronization or an explicit immutable snapshot.

Reuse common storage, assignment, merging, cloning, read-only projection, change notification and rendering. Typed adapters delegate these operations consistently, including listeners and graph identity; avoid duplicate notifications and preserve aliases/cycles through the existing operation-scoped clone context. Define cross-representation assignment/merge compatibility using schema identity and actual value shape, not adapter class equality alone. Incompatible values must follow explicit replacement or rejection policy. Preserve the existing raw/effective distinction and lazy collection behavior. Field labels for open fields may fall back to names but are not invented declarations.

## 9. Implementation sequence and acceptance criteria

1. Introduce typed interface/base in both languages, migrate technology-specific bases, codegen defaults and custom-base validation; regenerate normal and bootstrap sources in the owning artifacts. Verify no behavior change for existing typed objects.
2. Separate field declaration and value metadata, encapsulate effective metadata access, and introduce null and dynamic views. Audit all class-based metadata assumptions, format bindings, collection key caches and proxy paths.
3. Add variant contracts, concrete implementation and CPDiscovery factory; support typed delegation and open storage, including scalar/collection values and optional schema identity.
4. Extend scoped binding resolution with atomic registration and explicit materialization; test concurrent registration, ambiguity, recursive graphs and late plugin activation.
5. Integrate JSON/YAML/XML marshalling/unmarshalling, defaults, validation, cloning, merging, listeners, read-only views and nested identity resolution. Specify lossless wire representation and format limitations before claiming parity.
6. Integrate DefsCodegen/SDO Codegen schema declarations and typed getters; choose the shared variant type reference/vocabulary consistently across JSONDEFS, YAMLDEFS and XMLDEFS. Do not emit Object/Any getters. Migrate AAC Payload and other genuinely variant fields only after infrastructure verification.

Acceptance tests must cover Java TestNG and Python pytest in normal artifact builds: typed regression, custom base rejection, custom factory selection, absent/null/empty/default distinctions, mixed nested objects and heterogeneous collections, unknown schema identity retention, first-message fallback and later typed decoding, explicit materialization success/failure, concurrent binding publication, read-only isolation, alias/cycle cloning, merge and change notifications, and format round-trips. Full bootstrap and generated-source ownership checks are required before declaring the migration complete. This architecture remains the target for subsequent variant implementation. The typed foundation, variant runtime and binding registry are implemented. The variant wire mapping and initial codegen integration are described below; full bootstrap verification and remaining mixed-graph acceptance tests are still required.

## 10. Variant scalars and schema-neutral wire mapping

Deliberately open object declarations use `VARIANT_OBJECT`. An explicitly
unrestricted scalar type union uses `VARIANT_SCALAR`. Neither represents
failed schema analysis: `UNKNOWN` is a generation error. Collection items
and map values can refer to the same shared scalar or object contracts.

```mermaid
classDiagram
    class AIiVariantScalar {
        <<sealed Java interface>>
    }
    AIiVariantScalar <|-- StringValue
    AIiVariantScalar <|-- BooleanValue
    AIiVariantScalar <|-- IntValue
    AIiVariantScalar <|-- LongValue
    AIiVariantScalar <|-- BigIntegerValue
    AIiVariantScalar <|-- DecimalValue
    AIiVariantScalar <|-- NullValue
```

The Java immutable records are nested in the shared interface in
`common/base`. The factory selects the smallest exact integral type.
Python uses immutable slotted dataclasses and native arbitrary-precision
integers. Decimal values are exact; strings are never interpreted as numbers,
dates or booleans by guessing. An explicit null is still governed by field
nullability; scalar null metadata is the existing null metadata. No dynamic
scalar metadata is registered.

JSON and YAML represent scalar alternatives transparently as native scalar
values. Numeric lexical forms distinguish integer and decimal representations.
A variant object without a schema identity normally uses the ordinary object
shape. When an otherwise unbound variant needs to carry its identity, the
reserved single-member envelope is:

```json
{"$algitesVariant":{"schemaId":"example.customer","schemaVersion":1,
  "schemaUrl":"","fields":{"Name":"Ada"}}}
```

The reserved key is also escaped using a fields-only envelope when it occurs
in a variant's own data. A conflicting explicitly supplied logical identity is
rejected. A declared sibling binding instead carries the payload in its
ordinary shape and resolves the identity from the containing decoded record,
irrespective of field order; the same identity is checked when serializing.

```mermaid
flowchart TD
    A[Decoded record] --> B[Read sibling schema identity]
    B --> C[Resolve binding using selected registry visibility]
    C -->|Known| D[Typed SDO wrapped as variant]
    C -->|Unknown| E[Open variant retaining identity]
    D --> F[Store typed variant field]
    E --> F
```

XML uses XML Schema instance typing rather than guessing types from element
text. The wire vocabulary is defined in the XML format artifact's packaged
`eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd`.
A root variant is named `av:variant`; a nested variant retains the declared
outer field QName. Scalar types are `xs:string`, `xs:integer`, `xs:decimal`
and `xs:boolean` via `xsi:type`. Explicit null uses `xsi:nil="true"`.
The same attribute selects the named `av:VariantObject` and `av:VariantArray`
types for dynamic containers. A field declared as an open variant object
already has an object complex type in its business schema and needs no type
override. QName values are resolved in the element's namespace scope.

For a registered typed SDO with a named XML Schema **TYPE** declaration,
the codec retains its concrete type while projecting variant data. At
`xs:anyType` locations (including the variant root, dynamic values, array
items and VARIANT_VALUE fields), the XML provider writes its actual type QName
as `xsi:type` and uses the ordinary typed XML binding — including its
attributes, qualified elements, collection mappings and CHOICE representation.
The reader resolves that expanded QName against the XML metadata of the existing
SDO binding registry; the registry is not populated from input XML. An unknown
or ambiguous concrete QName is an error. A global element QName is not a type
QName. No separate registry, Java/Python class name, or private discriminator
is transmitted.

For example, a registered named type `CustomerRecord` can appear in an array:

```xml
<av:item xmlns:av="https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd"
         xmlns:c="https://defs.dev.algites.eu/api/xmldefs/eu/algites/test/customer_1.xsd"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:type="c:CustomerRecord" id="C1">
  <c:name>Ada</c:name>
</av:item>
```

The generic `av:VariantObject` representation remains the fallback for
untyped objects and typed objects lacking a named XML type. Fields declared
as open variant objects with anonymous XSD complex types retain the generic
mapping, without an unrelated `xsi:type` override. The variant root's XSD
declares `xs:anyType` so named business types are valid there; the SDO reader
still requires an object root. The optional logical identity of a typed
object in natural XML is inferred from its selected binding, not transmitted
as a separate envelope. An explicitly supplied conflicting logical identity
is rejected. This does not implement arbitrary XSD type derivation or
polymorphism of statically declared typed fields.

Each generic object member has an `av:field` wrapper with a name attribute and exactly
one `av:value` child. Array members are `av:item` elements. The wrapper is
necessary because XML Schema scalar types cannot carry a custom name attribute.
For example:

```xml
<av:variant xmlns:av="https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd"
            xmlns:xs="http://www.w3.org/2001/XMLSchema"
            xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
            xsi:type="av:VariantObject">
  <av:field name="Value">
    <av:value xsi:type="av:VariantArray">
      <av:item xsi:type="xs:string">42</av:item>
      <av:item xsi:type="xs:integer">42</av:item>
      <av:item xsi:nil="true"/>
    </av:value>
  </av:field>
</av:variant>
```

The previous custom discriminator is not supported. The existing logical
schema-identity envelope remains unchanged inside generic object values; an
XML Schema wire type is not a business schema identity.

This encoding is a defined Algites profile, not an interpretation of arbitrary
third-party XML. Text formats do not preserve arbitrary cyclic graph
references. Full native generator/build integration and mixed graph
assignment/merge coverage remain acceptance gates.
