# SmartDataObject metadata, binding and renderer reference

> **Architecture:** [Typed and variant SmartDataObjects](../../VARIANT-SDO-ARCHITECTURE.md) defines the agreed successor design. The runtime details below describe the current/transitional implementation, with the dynamic binding and variant API documented in the [runtime README](../../README.md#variant-smartdataobjects-and-dynamic-binding). The target uses a common SDO base, a typed branch for generated implementations, and a separate variant branch created through a runtime CPDiscovery factory.


## Implementation identity and discovery

`AIiSmartDataObjectMetadata` describes one concrete SDO implementation class,
its declared getter-derived fields and format-specific binding contributions.
The common metadata cache is keyed by actual class identity. Format binding
providers are resolved through the same CPDiscovery registry used by renderer
factories. `AIiSmartDataObjectFormatBindingProviderFactory` specializes
`AIiCategoryProviderFactory<AIiSmartDataObjectFormatBindingProvider,
AIiCategoryProviderResolutionContext>`; its category is the exact stable format
code (`JSON`, `XML`, `YAML`), not a text-renderer profile ID. The creation
context is `null`, and each built-in factory retains one reusable stateless
provider instance. `createInstance()` rejects other categories or a non-null
context; the registry rejects a missing/blank category. An omitted *provider ID*
means CPDiscovery's configured default or unique implementation.

The `AIiSmartDataObjectFormatBindingProvider` contract itself is unchanged:
`getFormatId()`, `getProviderId()`, `resolveMetadata()`, `createMarshaller()`
and `createUnmarshaller()`. Metadata construction enumerates **all registered
category/provider pairs**, not merely the default provider for one format, and
verifies that the resolved provider's IDs match the registration. Contributions
are added to the per-SDO-class metadata snapshot once; subsequent registry
registrations do not retroactively update already resolved metadata. Register
format factories before the first metadata access to each implementation type.

`AIsSmartDataObjectFormatBindingProviderRegistry` and its separate Java/Python
provider registrations are no longer part of the runtime. Java `ServiceLoader`
resolves CPDiscovery factories, not format providers directly. Python wheels
expose these factories under the common CPDiscovery entry-point group.

The `AIcSmartDataObjectBindingRegistry` is built from explicit concrete
registrations. `getDeclaredReadContracts()` describes direct implementation
contracts and `getEffectiveReadContracts()` adds inherited declarations.
Multiple implementations of the same read contract are possible; the
registry does **not** silently choose an ambiguous implementation when
unmarshalling.

`AIaSmartDataObjectImplementationBinding` specifies the read contract(s).
`AIaSmartDataObjectFieldImplementationBinding` can select a concrete value
implementation, and an overriding getter can refine an inherited binding.
`AIaDataObjectField` holds the schema-independent data field name, its semantic
getter identity, presence, defaults (via separate annotation), and `order`;
XML QName and attribute/element kind belong to separate XML metadata.

## Values, read-only projections and graph semantics

`AIcSmartDataObject` exposes raw vs effective presence/values without storing
computed defaults into the raw state. An explicit null and an unset field are
different. The existing
`_toMapping(AInSdoFieldValueLoadingMode aMode, boolean aReadOnly)` maps values
according to the selected loading mode; `aReadOnly=true` projects supported
mutable values using read-only wrappers and stable nested SDO proxies.
Read-only proxies are **live** views, not independent snapshots. Bounded and
multi-mapped lists remain distinct collection abstractions; getter access to
an absent collection must not attach it to the raw object until mutation.

Graph equality/hash compare raw state and preserve graph topology, including
cycles and shared references; a proxy is equivalent to its backing object.
Hash values are recomputed for mutable graphs. Do not retain a mutable SDO as
a hash-map key across mutations.

## Shallow and deep SDO cloning

`AIcSmartDataObject` implements `AIiDeeplyCloneable` in both Java and Python.
`clone()` creates a new object of the **exact same concrete runtime class**,
including a newly owned generated read-only proxy, and copies raw field presence
and values into independent internal storage; contained object references remain
shared. `deepClone()` recursively clones supported values while retaining raw
absence, explicit `null`, explicit empty and alias topology, without evaluating
field defaults or materializing lazy collections.

The implementation uses `eu.algites.lib.common.object.cloning.AIsDeepCloneUtils`
and an operation-scoped `AIiDeepCloneContext` from the same package.
A clone is recorded before its children are visited;
cycles across SDOs, standard collections and arrays can therefore resolve to
the already allocated clone. Two extension hooks are available on the SDO base:
`createDeepCloneContext()` chooses the context for an outermost operation, and
`deepCloneValue(value, context)` can clone additional application-defined
value types, including values reached through arbitrary nesting of supported
standard containers. The overridden method should delegate unknown types to
its superclass, register its own cloned objects before visiting their children,
and reuse the provided identity context. Implementations with additional non-field state may override
`createEmptyClone()` and `copyAdditionalCloneStateTo(clone, context)`; generated
JSON/YAML synthetic map-entry fields use the latter to preserve their contents.

The default `createEmptyClone()` requires a usable no-argument constructor of
the concrete generated SDO class. All new clones must retain a separate owned
read-only proxy. The common utility verifies the exact runtime class and
reports `Expected: <fully-qualified-source-class>, actual: <result-class-or-null>`
when a clone violates this contract. Mutable objects used as hash keys are
subject to normal hash-container stability requirements during cloning.

The `AIiCloneable`, `AIiDeeplyCloneable`, context and entry types are defined
in `common/util` under `eu.algites.lib.common.object.cloning`, not in the SDO
artifact. The utility retains source and clone instances by identity, and
cleans the operation-scoped context in `finally` after the outermost call.
The Java context is an `IdentityHashMap`; the Python equivalent indexes
strongly retained source/clone entries by `id(source)`.

Non-field state is not copied automatically in Java; derived implementations
should override `copyAdditionalCloneStateTo` as needed. Python's standard
implementation may copy ordinary extra instance attributes. Java list-backed
clone-time sets avoid storing hashes of unfinished SDO nodes, but are not
required to preserve the source Set's concrete implementation. Python native
sets require hashable members. Arbitrary mutable hash keys in maps cannot be
made safe merely by keeping an identity memo. These limits apply even when
cyclic SDO and container references themselves are cloned correctly.

## CPDiscovery renderer SPI

`AIiSdoStringRendererFactory` specializes
`AIiCategoryProviderFactory<AIiSdoStringRenderer, AIiSdoStringRendererFactoryContext>`.
`AIsSdoStringRendererDiscovery.createRenderer(profile[, providerId])` resolves
a factory by category **exactly equal to `profile.getId()`**. Its factory context contains no separate profile selector; the selected
renderer exposes the profile it implements via `getTextFormatProfile()` and
receives the SDO, `AInSdoFieldValueLoadingMode` and
`AInTextOutputObjectReferenceMode`. An explicit provider ID, configured
default, or unique candidate resolves ambiguity; no silent fallback to a
format-binding marshaller occurs. The profile ID must contain non-whitespace characters
in both languages; the process default additionally requires a nonblank
format type code.

The text renderer is **different** from the format binding used for normal
marshalling/unmarshalling. It can preserve cyclic aliases and choose RAW or
EFFECTIVE field views independently of the wire protocol. `toString()` uses
`AIsSdoStringRenderingDefaults` (initially `algites-sdo-default-output_1`) with
`RAW_VALUES` and `REPEATED_OBJECTS`. The built-in renderer writes
`ClassName{field=value}` text, recursively expands standard containers, and
uses numbered identity markers such as `#1` / `<ref#1>` to terminate cycles
through SDOs, maps, sets, lists and arrays (Python sequences also include
tuples). A cycle entirely within a container is supported even when the
back-reference does not lead to an SDO. Non-container user objects remain
scalar leaves; their own `toString()` / `__str__()` implementation is not
recursively inspected or protected against arbitrary custom recursion.
Callers may explicitly choose `toString_RawValues(profile, mode)` or
`toString_EffectiveValues(profile, mode)`.
The default profile is process/classloader scoped and does not affect normal
wire serialization. The renderer caches evaluated virtual fields for each
render operation, not across modifications of the SDO.

| Renderer provider | Artifact | Profiles |
| --- | --- | --- |
| Built-in diagnostic renderer | `impl/common` | `BUILTIN_DEFAULT_PROFILE` (`algites-sdo-default-output_1`) |
| JSON | `impl/format/json` | `JSON_STANDARD`, `JSON_DOTNET_PRESERVE`, `JSON_DIAGNOSTIC` |
| YAML | `impl/format/yaml` | `YAML_STANDARD`, `YAML_NATIVE_REFERENCES`, `YAML_DIAGNOSTIC` |
| Diagnostic and XSD XML | `impl/format/xml` | `XML_DIAGNOSTIC`, `XML_XSD` |

`NO_REFERENCES` rejects cycles; shared acyclic nodes can be serialized as
repeated subtrees. YAML native profiles use YAML anchors/aliases. JSON .NET
preserve mode uses `$id`, `$ref` and `$values`; diagnostic profiles isolate
their metadata from ordinary data field names. See
[`text/format/README.md`](../../../../text/format/README.md) for the complete
built-in reference mode/profile matrix.

## Java/Python installation

Java SPI files are versioned under `src/product/config.java/META-INF/services`.
The common artifact registers only its built-in default renderer factory.
Each format artifact registers its own renderer factory/factories and its
format-binding **factory**, which produces the provider used by normal
marshalling/unmarshalling. The classpath/module layer must contain the relevant
artifact and its CPDiscovery SPI resource at discovery time.

Python wheel entry points are declared in each artifact's
`src/develop/config.python/pyproject-entry-points.toml`, under
`eu.algites.lib.factory.cpdiscovery.factories`, and are copied into the
**generated** `pyproject.toml` by the native bootstrap. Do not hand-edit that
generated file. The resulting wheel must be installed (or factories registered
explicitly in a development process) to make discovery work.

## XML binding and XSD expectations

`XML_XSD` uses `AIaDataObjectXmlSchema` and
`AIaDataObjectFieldXmlSchema` plus schema-neutral
`AIaDataObjectField.order`. A root must have an XML `ELEMENT` declaration;
an XML `TYPE` declaration alone does not name a valid root element. Nested
polymorphism uses inherited read interfaces: derived ELEMENT declarations
select a substitution member; derived TYPE declarations may use `xsi:type`
while preserving the enclosing element name. Explicit nonnegative `order`
values precede unnumbered getters, which retain declaration order in the
DataObject interface/class hierarchy. The Java implementation uses compiled
class-file method order rather than unspecified reflection iteration order.

The XML renderer intentionally allows incomplete object snapshots, so its
output may be well-formed but not valid against a full XSD. It may write
`xsi:nil` for an explicitly null field without evaluating `nillable`; an
unspecified XML field binding defaults to an element. XML date/time
scalars use ISO-8601-compatible lexical representations (including the `T`
separator for `dateTime`). Full schema validation,
all complex `xs:choice`/`xs:sequence` constraints and arbitrary XSD
polymorphism are not proven by the current regression suite.

## Testing and known boundaries

Java regression classes are **TestNG** tests under `src/develop/java` and
must be included by each artifact's Gradle `test` lifecycle. No Java test
entry point may use `main()`; only production CLI programs do so. Python tests
use pytest. The cross-repository `devops/bootstrap-tests/test_*java_testng_policy.py`
checks for `main()` regressions, missing `@Test`, and missing descriptor
TestNG dependencies. That static guard does not replace execution through
the full Modustro Gradle build.

Targeted tests cover format rendering, field order and XML polymorphism. The full Java/Modustro build and all schema-to-runtime tests
remain to be executed against the real governance build conventions. The
baseline Java Defs model has reported pre-existing generated-type conflicts
(`equals`/`hashCode` and `AIiValidatable`) that must be assessed separately.
Do not modify `src/product/java.gen` or `python.gen` manually to hide those
failures. The reference specifies current behavior; planning documents and transient
work logs are separate from the API contract.


### Resolved field defaults

The metadata registry resolves the default factory using CPDiscovery during
initial metadata loading, after effective field type and annotation override
resolution. This applies even to declaration-only defaults. The factory
receives the expected type (including generic type arguments where known).
Conversion and supported field constraints are checked before metadata is
cached. Invalid defaults fail metadata loading with the implementation and
field identity in the diagnostic.

A field without a default has no `AIiSmartDataObjectFieldDefaultMetadata`.
A present descriptor provides `getKind()` and `getValue()`, where the value
can itself be null/None. The descriptor holds the resolved value rather than
the original annotation. Supported structured values are exposed through
the supplied read-only SDO/list/map projections, shared across instances.
A factory must transfer ownership of mutable values and must not expose or
modify their backing objects afterwards. Reading a default does not
materialize a raw value; applications requiring a mutable copy must create
one explicitly. The application policy remains independent of the factory
conversion.

For scalar Boolean defaults and enum items with Boolean semantic codes, the
standard scalar factory uses the same ordered lexical conversion in Java and
Python. Leading and trailing whitespace is removed. Exact, case-insensitive
`on` and `off` correspond to true and false respectively; exact `1` and
`0` have the same meaning. Otherwise the uppercase first character determines
the result: `T Y I J A S O D` means true, `F N` means false. An empty
argument or any other initial character is invalid. The exact `off` check
takes precedence over the initial `O` rule. String-valued enum codes are
still matched exactly; Boolean conversion does not apply to them.


#### JSON-deserialized defaults

The format-neutral `AIiFieldDefaultValueDeserializationFactory` extends
`AIiFieldDefaultValueFactory`. The JSON specialization is
`AIiFieldDefaultJsonValueFactory`. Both declarations select the same default
JSON implementation in the independent `impl/format/json` artifact with
category `json` (provider `algites-standard`). No YAML or XML default factory
is registered. A declaration supplies exactly one JSON document in
`defaultArguments` / `default_arguments`, e.g.:

```java
@AIaDataObjectFieldDefault(
    kind = AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
    defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
        factoryInterface = AIiFieldDefaultJsonValueFactory.class,
        factoryCategory = "json"),
    defaultArguments = {"{\"Name\":\"Standard\",\"Enabled\":true}"})
```

The field type must be an SDO read contract. The standard JSON default
factory resolves `AIiSmartDataObjectFormatBindingProviderFactory` in the
ordinary `JSON` format category through CPDiscovery, honoring the configured
or unique format provider; it calls that provider's normal unmarshaller.
The JSON default therefore has the same parsing and SDO materialization
semantics as ordinary JSON input. There is no duplicate parser. The normal
SDO JSON unmarshaller takes a root JSON object (not a scalar, array or
JSON null). Scalar and collection defaults remain separate factory concerns.

The normal unmarshaller requires an explicit, purpose-scoped
`AIiSmartDataObjectBindingRegistry` (Python:
`AIcSmartDataObjectBindingRegistry`). To retain the one-JSON-argument
declaration, applications supply this registry via CPDiscovery's
`AIiFieldDefaultDeserializationBindingRegistryFactory`, category `default`.
That SPI receives the same expected-type/default-arguments context and may
reuse an existing registry or construct a registry for the expected read
contract. For example, the application's factory can return
`AIcSmartDataObjectBindingRegistry.builder().register(SettingsSdo.class)
.register(NestedSettingsSdo.class).build()` in Java, with equivalent class
objects in Python. Register the application factory by the standard Java
service resource or Python factory entry point. There is intentionally no
global SDO catalogue or generated-class-name guessing. Missing or
ambiguous binding registry providers, unresolved SDO bindings, and
recursive metadata initialization fail explicitly. The binding registry
must not eagerly register the owner whose metadata is currently loading;
it should contain the SDO implementation types needed for the default
graph.

After deserialization, the metadata registry performs normal default type
and field constraint validation and publishes the shared read-only SDO
proxy; no per-instance re-deserialization occurs. This does not add full
JSON Schema validation or require a complete document beyond what the
ordinary SDO binding/runtime validates. The same API applies in Java and
Python.
