# Naming convention common interfaces and shared definitions

`pub.lib.General_naming.convention.intf` exposes the Java/Python catalog interface, shared name fragment/composition schema `common-naming-conventions_1`, the `standard-conventions_1` schema, and the shared default `standard-conventions.yml` resource.

Both schemas publish directly beneath `eu/algites/lib/naming/convention/`, with no `sourcecode` segment. They can be used for other naming domains (tables, services, documents) without coupling to source-code/DO/SDO concepts.

Source-code-specific JSONDEFS/YAMLDEFS/XMLDEFS and their typed generated API belong to the sibling artifact `pub.lib.General_naming.convention.sourcecode`. Source-code profiles continue to live in their named `profile/*` artifacts.

The base JSONDEFS/YAMLDEFS schema `common-naming-conventions_1` is
intentionally open to specialized profiles: its root **omits**
`additionalProperties`. JSON Schema still allows extra properties, but
Defs Codegen does not invent an untyped `Map<String,Object>` or
`dict[str, Any]` getter. Explicit `additionalProperties: true` cannot
provide a typed public API without a concrete value schema.

The `$defs` collection structures (`IdentifierConventions`,
`VersionConventions`, `NameFragments`, `NameCompositions`) mirror XSD:
objects contain named `IdentifierConvention`, `VersionConvention`,
`NameFragment`, or `NameComposition` lists with a mandatory `name` per item.
Dynamically keyed maps are not a published input format. Java and Python
catalog readers build an internal `name` index, reject duplicate names,
and preserve the declaration order of items and segments.

Each list's `items` references an **explicit, named** `$defs` type; the
matching XMLDEFS `xs:element` references the corresponding named
`xs:complexType`. No synthetic `ItemItem` is required for a named list entry.
The formerly inline `NameFragmentsSegmentValue` alternative is now the named
`NameFragmentsSegmentValueContent` choice under a required outer `Content`
element/property; `NameRegexp` also has its own named type. An example YAML
segment is `NameFragmentsSegmentValue: {Kind: identifier, Content:
{Convention: upper_camel_case_1}}` (shown compactly for readability).

## Temporary naming bootstrap ABI (`*.gen.boot`)

The interim bootstrap uses a repository-local `java.gen.boot` / `python.gen.boot`
compiler snapshot to break the initial dependency cycle: the first source-mode
build of `naming.convention.intf` cannot yet run Java SDO Codegen, because that
generator itself depends on naming types. Originally, Java used minimal
compiler-only `AIigd*` and abstract `AIcgd*` ABI placeholders. Those placeholders
are **not runtime implementations** and must not be published as final output.

After a successful full bootstrap, the snapshots must instead contain genuine
Defs and SDO generated sources for Java and Python, with a single unified
contract per type, without technology-specific interface projections.
The current repository snapshot has already been promoted from real generated
sources, so rechecking it must not depend on a removed historical manifest.

The initial naming compiler phase uses `java.gen.boot` instead of `java.gen`
so Java classes are not compiled twice. The SDO CLI is then built from source;
its normal Java/Python generation runs on the read-only interfaces, and only
after the complete successful build does
`devops/bootstrap/promote-naming-gen-boot.py --refresh` replace **both**
`gen.boot` snapshots from the genuine `*.gen` outputs. The second Gradle
invocation selects `java.gen` rather than the interim `java.gen.boot` seed;
refresh happens after verification but before Maven Local promotion. The guard `--check` validates the complete Java/Python ABI source
snapshots directly, checking required read-only and writable roles and
rejecting historical technology-specific projections. No hash manifest,
checked-in generated-file list, or other persistent build metadata is used.
`--refresh` regenerates the snapshots from complete `*.gen` output using
staged directory replacement and never writes such a manifest. Missing or
incomplete snapshots remain a fatal error; they are never silently rebuilt
from stale historical files.

This special handling applies to `naming.convention.intf` only and to the
interim bootstrap, not to unrelated libraries or a future standard Gradle
builder. No generated `*.gen` files are edited manually.
