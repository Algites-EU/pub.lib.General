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
