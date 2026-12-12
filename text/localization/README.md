# Text localization

The localization layer separates a reusable business contract and language selection
from schema-backed data objects and their rendering context.

| Artifact | Responsibility |
| --- | --- |
| `text/localization/base` | Read contracts and deterministic language selection; no product dependencies |
| `text/localization/model` | JSONDEFS, YAMLDEFS and XMLDEFS type declarations, handwritten business parents and generated DataObject/SmartDataObject contracts |
| `object/rendering` | Resolve localized text in the explicit or ambient output locale using only the base contract |
| `object/fieldlabel` | Resolve annotation alternatives using the same language selector, while retaining role, purpose, format and dynamic resolver semantics |

The dependency direction is from model to base and SDO, and from rendering to base.
The base must never depend on the model, SDO, rendering, field labeling or common/util.
In particular, rendering and field labeling cannot transitively depend on the model.

## Contract and schema ownership

The public unversioned business parents `AIiLocalizedText` and
`AIiLocalizedTextVariant` are handwritten in the model package, alongside the
versioned generated read contracts, to avoid split packages in Java modules.
Their only purpose is to bridge to the interfaces `AIiLocalizedTextBase` and
`AIiLocalizedTextVariantBase` in the separate base package. The base contracts
declare the getters. The collection return type in Java is an `Iterable` with
a covariant element bound; it deliberately does not require the collection artifact.
The generated `AIiBoundedList` return type refines that type. Python uses ABCMeta
without the ABC base class, avoiding conflicts with the generated generic SDO hierarchy.

All schema types opt in to
`x-algites-defscodegen-inherit-nongenerated-business-parent-interface`.
The corresponding technology-specific Algites naming conventions are selected
by the Defs profile resources and forwarded by the bootstrap. See the DefsCodegen
business-parent documentation for the missing-convention and collision checks.
The handwritten business parent must be in the model artifact and package, while
the predecessor is in the base artifact and a distinct package.

The named reusable `LocalizedText` and `LocalizedTextVariant` types can be
referenced from consuming schemas. Example JSON/YAML representation:

```yaml
Variants:
  - Language: en
    Text: Settings
  - Language: cs
    Text: Nastavení
  - Text: Settings
```

`Language` is optional and language-neutral when omitted or blank.
`Text` is required. `Variants` is an optional ordered collection, and an empty
collection resolves to no text. A consumer requiring at least one translation
can impose an additional constraint at its own schema boundary.

## Selection

Use `AIsLocalizationUtils.resolveText` when the caller provides a language tag
or `AIsRenderingOutputUtils.resolveLocalizedText` when the caller wants the
rendering context to supply the default locale. Language tags are case-insensitive,
and hyphen and underscore spellings are equivalent. Selection tries the full
tag, progressively removes trailing subtags, and finally tries the neutral
entry. The special tag `und` is neutral. It does not choose an unrelated
language by default. Absent and blank texts are ignored; duplicate matching
model variants are resolved in input order (first nonblank text wins).

Field labels continue to prioritize the requested semantic role and rendering
purpose, exact format before unrestricted format, and then the default purpose.
Within each format tier they use the same normalized language fallback. Dynamic
resolvers and annotation literal/property-name fallbacks are unchanged.
Duplicate annotation keys retain the existing last-entry-wins behavior.

The model is usable through both mutable SDOs and their read-only projections.
Generated source trees and bootstrap snapshots belong to the schema-owning
model artifact; no generated types are moved into base or rendering.

### Resource keys and wire representation

The versioned `LocalizedText` schema is a root contract shared by JSONDEFS,
YAMLDEFS and XMLDEFS consumers. `ResourceKey` is optional and is an opaque
identifier; the base resolver does not access any resource bundle. It selects
an exact, less specific or neutral variant first, then returns the resource
key if no variant is available. The immutable `AIcLocalizedText` business
value implements the same SDO-independent contract as the generated model.

```yaml
ResourceKey: messages.welcome
Variants:
  - Text: Welcome
  - Language: cs
    Text: Vítejte
```

A key-only value is also supported. The schema model remains in the model
artifact; the locale algorithm and its interfaces remain in the base artifact.
