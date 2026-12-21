# Independent SmartDataObject runtime: common implementation

> **Architecture:** [Typed and variant SmartDataObjects](../../VARIANT-SDO-ARCHITECTURE.md) defines the agreed successor design. The runtime details below describe the current/transitional implementation, with the dynamic binding and variant API documented in the [runtime README](../../README.md#variant-smartdataobjects-and-dynamic-binding). The target uses a common SDO base, a typed branch for generated implementations, and a separate variant branch created through a runtime CPDiscovery factory.


This artifact contains the Java and Python implementations of the common `AIcSmartDataObject` and the abstract
`AIcTypedSmartDataObject`, which resolves class-owned metadata and compiled keys,
`AIcSmartDataObjectProxy`, raw/effective value handling, common metadata,
read-only projections, collection handling, graph equality and the format-independent
text renderer. It does **not** depend on the JSON, YAML or XML implementation artifacts.

- `AIsSmartDataObjectMetadataRegistry.forType(...)` caches common field metadata
  per implementation type; optional format binding providers augment the
  metadata as they are discovered.
- `AIcSmartDataObjectBindingRegistry.builder().register(...).build()` registers
  concrete object implementations explicitly, including multiple implementations
  of the same read contract.
- `AIaSmartDataObjectImplementationBinding` and
  `AIaSmartDataObjectFieldImplementationBinding` control implementation selection.
- `_toMapping(AInSdoFieldValueLoadingMode, boolean)` separates raw/effective
  value selection from writable/read-only projection. Reading defaults does not
  materialize absent fields.
- Read-only proxies are live views. Graph equality and hashing are cycle-safe,
  account for raw presence and preserve shared-reference topology.

## Always-available text rendering

`AIsSdoStringRenderingDefaults.BUILTIN_DEFAULT_PROFILE` has the stable ID
`algites-sdo-default-output_1` and format code `ALGITES_SDO`. It is the initial
process default for `toString()` and is served by the common artifact's
`AIcDefaultSdoStringRendererFactory`. The renderer produces an IDE-style,
format-independent diagnostic representation, for example:

```text
PayloadSdo#1{Payload=Set{List[Map{"back"=<ref#1>}]}}
```

SDO fields use their semantic names. Lists, sets, maps, and Java arrays are
traversed explicitly, so cycles passing through non-SDO containers are safe.
`<ref#N>` points to the node first declared with `#N`. This is a diagnostic
syntax, not a reversible interchange format. The renderer requires no JSON,
YAML, or XML implementation libraries. Raw and effective field maps are
snapshotted once per operation, so defaults are never materialized by rendering.

`toString()` selects **raw values** and `REPEATED_OBJECTS` by default.
The explicit `toString_RawValues(profile, mode)` and
`toString_EffectiveValues(profile, mode)` methods select another installed
renderer via its profile ID and never change the normal wire marshalling path.
`AIsSdoStringRenderingDefaults.setDefaultProfile(profile)` changes the
process-wide default only; choosing a profile without an installed implementation
produces a discovery error rather than silently selecting another format.

Format-specific text renderers and immutable standard descriptors belong to
`impl/format/json`, `impl/format/yaml` and `impl/format/xml`. Their artifacts
are optional, independently deployable dependencies. The common artifact
registers only the default renderer via
`src/product/config.java/META-INF/services`. Python entry-point declarations
are inputs to the bootstrap at `src/develop/config.python/pyproject-entry-points.toml`
and are not packaged as product files.

See [SDO binding and rendering reference](SDO-BINDING-REFERENCE.md),
[format profiles](../../../../text/format/README.md), and the
[XML format module](../format/xml/README.md).

## Incremental property-path configuration

`AIcSdoPropertyPathValueAssigner` is independent of serialization and
command-line parsing. It accepts a semantic property path and an
`AIiSdoPropertyPathAssignment` (target mutable SDO plus string value). Use
`AIcSdoPropertyPathAssignment` for ordinary assignments. A map of paths to
assignments is processed in iteration order (Java: `assign(map)` or
`assignAll(map)`, Python: `assignAll(mapping)`). For repeated identical
paths, or if their targets differ, use individual assignments in the desired
order. Existing objects are changed in place; a later assignment replaces an
earlier scalar assignment.

The supplied, purpose-scoped SDO binding registry must contain the concrete
target classes and all implementations that may be needed for nested fields.
The usual nested field binding overrides and scalar decoder are reused. The
path uses metadata's **semantic field names**, not serialization aliases or
method names:

```text
TechnologyConfigurations[java].BootstrapInputDirectories[0].Path
TechnologyConfigurations[java].BootstrapInputDirectories[0].MaxDepth
CommonDirectory.Path
Includes[0]
```

* An absent nested SDO is constructed via the registry, initialized, and
  attached only after its requested descendant write succeeds. Existing
  writable nested objects are reused. Explicit null is not silently replaced.
* A non-indexed bounded list accepts zero-based nonnegative decimal positions.
  A position equal to its current length appends; greater positions fail.
  A scalar list item can be replaced at an existing position. Unindexed sets
  have no positional selector.
* For a multi-mapped list or set, the bracket contains a **key value**, even
  if numeric. The collection must declare exactly one unique single-field
  schema key (a nested semantic key path is also supported). The selector is
  decoded using that field's actual type, e.g. an enum's external code.
  An existing matching item is reused; a new item has its key initialized
  before insertion. An assignment cannot rename the very key selecting it.
  Composite/multiple/dynamic indexes, synthetic constructor-only map keys,
  unindexed set selection, and whole indexed-item replacement are not supported
  by this initial path grammar.
* Values remain literal strings for string fields. Scalar conversion uses
  the common SDO factory rules for booleans, numeric types and enum codes
  (no enum constant-name fallback). Bounds, field constraints and change
  listeners remain active. There is no implicit JSON parsing or special
  textual null token. Raw values are changed; absent defaults are not eagerly
  materialized.
* Each assignment is incremental; a failed later argument does not undo
  earlier successful arguments. Required fields and minimum cardinality may
  remain incomplete during argument processing. The caller should perform
  deep effective validation of the completed SDO before using it. The APIs
  are intended for single-threaded configuration sessions.

### CLI binding

`AIcSdoCommandLineBinder` adds a separately reusable prefix-routing layer.
Each caller supplies a map of permitted prefixes to registered concrete SDO
classes and the registry. On first successful use it retains the created
instance for that prefix; each binder owns its own instances. A caller can
also bind a previously loaded mutable SDO before processing that prefix.

```java
var binder = new AIcSdoCommandLineBinder(
        Map.of("V1", ConfigurationSdo.class), registry);
binder.accept("--V1:TechnologyConfigurations[java].BootstrapInputDirectories[0].Path=src/product/java.gen.boot");
binder.accept("--V1:TechnologyConfigurations[java].BootstrapInputDirectories[0].MaxDepth=2");
var config = (ConfigurationSdo) binder.get("V1");
```

```python
binder = AIcSdoCommandLineBinder({"V1": ConfigurationSdo}, registry)
binder.accept("--V1:TechnologyConfigurations[java].BootstrapInputDirectories[0].Path=src/product/python.gen.boot")
binder.accept("--V1:TechnologyConfigurations[java].BootstrapInputDirectories[0].MaxDepth=2")
config = binder.get("V1")
```

The example class is application-provided, not part of this artifact.
Use `bind(prefix, object)` to supply a loaded configuration, `acceptAll`
to process a sequence of arguments, and `getObjects()` for a read-only
snapshot of bound prefix/object associations (the objects remain mutable).
The caller handles unrelated CLI arguments and final validation. Values may
contain additional equals signs. Selectors can contain dots; brackets and
equals signs inside selectors are not supported by this grammar. Indices
and keys are interpreted according to the collection metadata, not guessed
from their textual form.
