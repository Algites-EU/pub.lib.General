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

Value policy is evaluated before dispatching to a collection or immutable
CHOICE policy. `REPLACE_VALUE` replaces the owning slot without invoking a
collection policy. `MERGE_VALUE` selects type-specific behavior.

```mermaid
flowchart TD
 A[Merge existing raw field or matched item] --> B{ValueMergeStrategy}
 B -->|REPLACE_VALUE| C[Assign incoming value]
 B -->|MERGE_VALUE| D{Value type}
 D -->|Mutable SDO| E[Plan recursive merge in same context]
 D -->|Managed collection or immutable choice list| F[ListMergeStrategy]
 F --> G{Matched items}
 G --> H[Matched item ValueMergeStrategy]
 H --> B
 D -->|Same CHOICE alternative| I[Plan component merge and rebuild if needed]
 D -->|Scalar or different alternative| C
```

### Graph merge transaction

Matched mutable SDOs are merged in place, including SDOs reached through
managed collections. One operation owns the identity map, final raw-field
projection, collection candidates and prepared changes. A repeated target/source
pair is visited once, even through a cyclic back-reference or typed variant
adapter. A target reached with two different incoming nodes is rejected before
commit rather than silently selecting one of two incompatible writes. A source
node may be merged into distinct existing target nodes; merge does not collapse
the target's existing topology. Reference replacement and insertion retain the
incoming reference by design.

Collection candidates are validated against the complete proposed graph, not
against intermediate keys. All required/unique indexes, set equality and bounds
are checked before publishing a structural candidate. Item listeners also see
the final projected membership during validation. No user-visible mutation is
performed until all prepared changes pass preflight; all commits precede
after-change notifications. All affected key maps are invalidated before the
first after-change callback, including those with unchanged membership. User callbacks still read the old live state in
before-change and the final live state in after-change. This is a preflight
transaction, not rollback of arbitrary exceptions during commit. It assumes
exclusive mutation of the participating graph during the operation.

See [common merge strategies](../../common/util/README.md#merge-strategies)
for the list operations and examples.

### Collection policies

All declared `AIngListMergeStrategy_1` values use the same membership
algorithm for bounded lists, bounded sets, multi-mapped lists and multi-mapped
sets. Selection is based on the original membership and keys; validation is
based on the complete staged result. For sets, index-based matching uses the
container's stable iteration order, not a hash-table position.

| Policy | Result |
| --- | --- |
| REPLACE_REFERENCE | Assign the incoming container reference. |
| ASSIGN_ITEMS | Replace contents; retain the managed container. |
| APPEND_ALL_ITEMS / PREPEND_ALL_ITEMS | Insert in source order; lists retain duplicates, ordered sets retain the first equal item of the resulting order. |
| APPEND_DISTINCT_ITEMS / PREPEND_DISTINCT_ITEMS | Insert only previously unequal items. |
| PRESERVE_EXISTING_ITEMS | Do not merge or alter membership. |
| REMOVE_MATCHING_ITEMS / RETAIN_MATCHING_ITEMS | Select existing items by graph equality, without recursively merging them. |
| MERGE_MATCHING_ITEMS_ONLY | Consume each equal target position at most once and apply the matched value policy. |
| MERGE_BY_INDEX | Merge corresponding positions, keep unmatched target tail, append incoming excess. |
| MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING | Merge by selected key, keep unmatched target items, append unmatched incoming items. |
| MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING | Merge by selected key, remove unmatched target items, append unmatched incoming items. |
| MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND | Merge matching keys only; keep unmatched target items. |
| REMOVE_MATCHING_ITEMS_BY_KEY / RETAIN_MATCHING_ITEMS_BY_KEY | Select existing items by key, without recursively merging them. |

Key strategies require a multi-mapped collection and a single selected required
unique key (or explicit `mergeKeyId` when more than one exists). Missing or
duplicate incoming keys, ambiguous matches, final index collisions, set
collisions and rejected bounds raise a merge conflict before mutation. The
matched-item value policy selects recursive in-place merge or direct incoming
reference replacement; it also applies to nested CHOICE values. Equality
matching is based on the original graph and is independent of later planned
writes. A source collection is not altered by membership operations. If the
source already shares writable objects with the target, their in-place mutation
is inherently visible through both references.

### Immutable CHOICE and variant values

Same named alternative (Java record or Python frozen dataclass) is traversed
using its declared component metadata. The component value policy is evaluated
at `Field.Component`, and the collection matched item policy at `Field`
(with nested item paths `Field[].Component`). Mutable children are planned in
the same context. If all component references are retained, the immutable
alternative is retained. Otherwise exactly one replacement alternative is
constructed for the corresponding shared target/source pair; other references
to that pair reuse the replacement. Different alternatives are replaced as a
whole, not coerced or partially combined. Immutable variant lists use the
non-keyed list policies and rebuild their wrapper only if the item references
change; object alternatives recursively merge their writable SDOs.

Mutable descendant planning is deferred until the choice result is known so
a shared immutable wrapper can be reconstructed before visiting an SDO which
links back to it. Ordinary equality, prospective set equality and structural
hashing recognize named alternatives and traverse their components with graph
identity tracking. The first merge encounter of a repeated target/source pair
determines its policy path; a later path does not restart the merge.

For ordinary non-managed collection components, replacement of the immutable
choice slot is used when membership changes; managed lists/sets are required
for the full identity, live-index and mutation notification guarantees.
Ordinary hash-based sets containing graph nodes require replacement or a
managed set, because mutable graph hashes cannot be safely indexed by a normal
hash set.
Change notification propagation itself is still provided by the existing
SDO-field and managed-collection subscription infrastructure. This increment
does not add a separate listener topology for arbitrary immutable wrappers.

The parity regression tests are `AItcSdoAssignmentMergeTest`,
`AItcSdoGraphMergePoliciesTest`, `test_sdo_assignment_merge.py` and
`test_sdo_graph_merge_policies.py`. They include every collection policy on
all four managed collection implementations (including deliberate rejections),
value replacement, shared cyclic alternatives, veto, unique-key swaps,
set collisions and final index visibility.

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
nested identity resolution, lossless XML variants and remaining wire-level
representation details. Runtime mixed-graph merge and reference-aware
materialization are described in this document.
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
 standard `xsi:type` and `xsi:nil` with XML Schema scalar types and the named
 variant container types defined by the XML format artifact's
 `variant-value_1.xsd`. See [VariantSDO architecture](VARIANT-SDO-ARCHITECTURE.md)
 for the XML wire structure.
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

### Graph materialization and late registration

The variant factory allocates objects before populating their fields. Explicit
materialization and direct variant mapping decoding defer typed-wrapper
validation until the graph has been populated. Shared object references and
cycles can be represented in the in-memory graph projection; this is not a
reference-aware JSON/YAML/XML wire protocol. Ordinary tree serialization rejects
cycles. Materialization captures a registry snapshot and does not mutate its
source. Direct decoding uses the registry supplied by the caller, including
any snapshot selected by the unmarshaller. A missing binding permits an open
variant; an ambiguous binding or invalid known typed payload is an error.

The mixed typed/variant regression fixture covers repeated list entries, a set
entry and a shared CHOICE with a back-reference to the typed root. Reference
assignment, clone assignment and read-only projections have dedicated tests.
Collection containers remain field-owned; shared container identity across
fields is not guaranteed. GraphMerge Core and GraphMerge Policies add coverage
for immutable alternatives and indexed collection merges, as described above.
Full integration verification remains necessary.
No new schema identity wire policy is introduced by this increment.

### Python nominal runtime contracts

The common metadata, binding and format codec interfaces use Techbase nominal
contracts. Implementations explicitly inherit their interfaces; matching method
names alone do not establish compatibility. Derived abstract factory and SDO
classes declare `abstract=True`. Concrete subclasses are validated by Techbase.
SDO read-only indexed views retain the Java-like mutable collection interfaces
for API parity, but reject mutation operations with `TypeError`, including
mutations through key maps and membership sublists.
