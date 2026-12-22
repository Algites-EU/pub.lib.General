# YAML-driven naming compositions (1.1 transition)

The new naming catalog is defined by four schema kinds in `intf` (shared grammar and standard conventions) and `sourcecode`
(source-specific definitions), each under
`src/product/{yamldefs,jsondefs,xmldefs}/eu/algites/lib/naming/convention/`:

- `source-structure-kind_1` enumerates named source components, including `file_name_stem` and `file_name_suffix`.
- `container-structure-type_1` names supported container types (object, class, interface, enum, exception, annotation, resource_bundle).
- `standard-conventions_1` describes reusable named capture regexes.
- `common-naming-conventions_1` describes reusable `NameFragments` and `NameCompositions`; source-specific `NameConventions` are declared by `source-structure-name-conventions_1`.

The schema-derived Java/Python interfaces and enums are in `intf/src/product/java.gen` and `python.gen` (not handwritten `AIcd` DTOs).

The common `standard-conventions.yml` is owned by `intf/src/product/config/eu/algites/lib/naming/convention/`
and is published **once**, both in the naming interface JAR and its Python wheel.
Specific YAML catalogs live in `profile/{algites,standardprefix,standardpostfix}/src/product/config/`.
Their language-neutral interpreter lives exclusively in `impl` (`impl.standard.AIcNameConventionCatalog`);
Algites-specific profile construction is provided by `profile.algites.AIcAlgitesNamingProfiles`.
`loadResource`/`load_resource` resolve the common standard conventions from the `intf` dependency,
not from duplicate files bundled into each profile. External catalogs passed to `load(path)` may
provide a sibling `standard-conventions.yml`; when absent, the shared interface resource is used.
The Python product uses `importlib.resources` and its Modustro resource namespaces, never
arbitrary repository walks. In development, include the `intf/src/product/config` resource root
on `PYTHONPATH` alongside the implementation and profile roots.

The full filename is the concatenation of `file_name_stem` and `file_name_suffix`; the suffix includes its leading separator and may be `.yamldef.schema.json`. The catalog resolves `Ref` recursively, rejects cycles and unknown references, compiles complete anchored regexes, and rejects multiple matching profiles. Literal strings are escaped, while every `variable` segment contributes a named regex capture. Source regexes use Java-style `(?<name>...)` captures; Python translates them into its native syntax.

Native catalog APIs:

- Java: `AIcNameConventionCatalog.load(Path)`, `names()`, `recognizeFilename(String, Set<String>)`, `matches(...)`, `parse(...)`, `format(...)`, `convert(...)`, `clean(Path, Set<String>)`.
- Python: `AIcNameConventionCatalog.load(Path)`, `load_resource(filename)`, `standard(technology)`, `names`, `recognize_filename(...)`, `matches(...)`, `parse(...)`, `format(...)`, `convert(...)`, `clean(...)`.

## Typed naming component values

The public naming API in the `intf` artifact uses a map of component names to
`AIiNameComponentValue` rather than a map of strings. The closed value hierarchy
is handwritten (not generated from a schema), and has exactly two variants:

- `AIcdSingleNameComponentValue`: one immutable string (`getValue()`).
- `AIcdMultipleNameComponentValue`: an immutable ordered sequence of strings
  (`getValues()`: Java `List<String>`, Python `tuple[str, ...]`). Empty and
  single-item sequences remain sequences; order and duplicates are preserved.

Java uses a sealed interface and records; Python uses the nominal interface
metaclass with two final frozen dataclasses and rejects additional subclasses.
Constructors reject null/non-string elements. Both filename recognition and
`parse` expose typed captures. The current grammar produces only the single
variant, including each individually named capture in a custom regex (such as
`major` and `minor`). Repeated-component grammar is a separate extension.

`format` accepts typed values and requires a single value for every currently
supported interpolated segment. It rejects a multiple value for such a
segment, even when it contains just one item. Unused components are not
interpreted or modified. Conversion passes the typed capture map directly
between catalogs. Consumers that require a scalar identifier or version use
the explicit scalar helpers; there is no stringification, concatenation, or
selection of the first list element.

Java example (with a loaded catalog):

```java
var values = catalog.parse(profile, "type_name", "AIigCustomer_2");
String identifier = AIiNameComponentValue.requireSingleValue(values, "identifier");
String rendered = catalog.format(profile, "type_name", values, null);
var supplied = AIiNameComponentValue.singleValues(Map.of("identifier", "Customer", "version", "2"));
```

Python equivalent:

```python
from eu.algites.lib.naming.convention.aii_name_component_value import AIiNameComponentValue

values = catalog.parse(profile, 'type_name', 'AIigCustomer_2')
identifier = AIiNameComponentValue.require_single_value(values, 'identifier')
rendered = catalog.format(profile, 'type_name', values)
supplied = AIiNameComponentValue.single_values({'identifier': 'Customer', 'version': '2'})
```

The optional helpers `singleValueOrNull` / `single_value_or_none` return null /
None only for an absent component and reject the multiple variant. The
required helpers also reject absence. Existing API callers must migrate to
this value model and rebuild against the new interface.

The `allowed` set restricts cleanup ownership to a generator's output roles. `--clean-only` does not need source schemas. Regular generation deliberately cleans old matching outputs before generating new ones. `gradle clean` remains responsible for removing all `*.gen` directories.

## Migration boundary

The 1.1 code generation pipeline uses `AIiNameConventionCatalog` and native `AIcNameConventionCatalog` directly. The old input/output naming profile DTOs and the legacy YAML adaptation layer have been removed; the Java and Python catalogs load shared YAML composition definitions.

XSD, JSONDEFS and YAMLDEFS now publish the same named-list structure for
`VariableConventions/VariableConvention`,
`NameFragments/NameFragment`, `NameCompositions/NameComposition`, and for
`NameConventions/NameConvention` under each profile family. Every item has an
explicit `name`, except NameComposition, which uses `NameCompositionId`. Structural rules use `StructureNaming/Rule` with `StructuralRoleId`; schema-metadata rules use `SchemaMetadataNaming/Rule` with `StructuralRoleId`. Both use explicit child `Value`
in all three schema dialects. Duplicate identity keys are
rejected by catalog readers. They index the named lists internally to preserve
fast lookups without changing the published serialization.

For example:

```yaml
NameCompositions:
  NameComposition:
    - NameCompositionId: java-type-name_1
      Segments:
        - NameFragmentsSegmentValue:
            Kind: variable
            Content:
              NameConvention:
                Name: identifier
                Convention: upper_camel_case_1
SourceStructureNameConventions:
  NameConventions:
    NameConvention:
      - name: java-source_1
        ContainerStructureType: interface
        StructureNaming:
          Rule:
            - StructuralRoleId: type_name
              Value: java-type-name_1
```

Schema metadata mappings belong to the separate typed DataObject convention
profile, not as six untyped sibling fields on `SourceStructureNameConventions`.
Changing the serialization is not a naming-policy change; IDs, regexes and
segment order remain unchanged.

For all named repeated items, XSD refers to a named `xs:complexType` and
JSONDEFS/YAMLDEFS arrays use `$ref` to the corresponding named `$defs` type;
thus the common read-only interface does not depend on synthetic `ItemItem`
item types. `NameFragmentsSegmentValue` has a required `Kind` and a required
`Content` field of named type `NameFragmentsSegmentValueContent`, containing
one explicitly tagged alternative: `Value`, `NameConvention` (with `Name` and `Convention`), or `NameRegexp` (with `Name` and `Regexp`). The outer `Content` is present in XML, JSON and YAML,
so these representations have matching serializations and generated getters.
Example variable segment:

```yaml
- NameFragmentsSegmentValue:
    Kind: variable
    Content:
      NameRegexp:
        Name: region
        Regexp: '[a-z]+'
```

All published YAML catalogs use this shape. The native Java/Python loaders
normalize the tagged payload in memory for regex matching and rendering.
Any `oneOf` validation restrictions that relate `Kind` to the selected
alternative remain *validation* rules and are not implicitly generated as
DataObject setters/getters; the `Content` choice provides the typed contract.



## 1.1 API migration

The old handwritten naming profile DTOs, input/output-kind enums and the
`naming.conversion`/`naming.validation` artifacts are removed. Name parsing,
formatting, conversion and validation now use the YAML-backed
`AIcNameConventionCatalog` in Java and Python, exposed through
`AIiNameConventionCatalog` to Java API consumers.

## XML schema identities and naming

The active Defs Codegen emits a single common, read-only DataObject contract
for each canonical logical type. XML namespace URIs, global element QNames,
substitution relationships, JSON `$id`, and YAML schema identity are stored
as independent format metadata; they are **not** a reason to create a second
nominal interface or any separate writable class family.

XMLDEFS, JSONDEFS and YAMLDEFS input filenames may have different source
naming conventions. Output names, however, are selected from the common
interface and SDO naming conventions. The naming catalog rejects ambiguous
filenames and collisions; these checks also apply to external read-only type
references and to case-folded paths across output roots.

The historical XML namespace and element naming conventions belong only to
the archived schema generator and must not be used by the new Defs/SDO
pipeline. An XML-only document may add XML annotations to its shared type;
it must not introduce a second nominal DataObject interface.

## Getter and setter method naming

The `source-structure-kind_1` structural roles also define `getter_method_name`
and `setter_method_name` alongside `method_name`. These are independent
`StructureNaming` entries; both JSONDEFS and YAMLDEFS map schemas and the
XMLDEFS enum expose the same two keys.

Every default Java naming profile uses `java-getter-method-name_1` and
`java-setter-method-name_1`. Every default Python naming profile uses
`python-getter-method-name_1` and `python-setter-method-name_1`.
Their compositions yield `getCustomerAddress` and `setCustomerAddress` for
`customer-address`, with `get`/`set` literal segments defined exclusively in
catalog YAML and an independently converted upper-camel identifier segment.

For a custom naming catalog, either composition may be replaced with `read`,
`write`, a different case, or any other language-valid naming syntax. Defs
Codegen resolves generated getter declarations, metadata and XML-element/wildcard
references from the selected contract profile. SDO Codegen resolves mutable
setter declarations and implementations from its selected mutable profile and
verifies compatibility with the corresponding concrete implementation profile.
The read getter in SDO is inherited from the source contract (and is therefore
not synthesized from the setter's spelling).

Source schemas are authoritative: `src/product/{java,python}.gen` is regenerated
by the build/codegen pipeline and must never be hand-edited.

## Multiple-valued segment declarations

Reference segments accept an optional `MultiValueContent` object inside their
tagged payload. Inline variables accept it inside `Content/NameRegexp` or
`Content/NameConvention`, never on the enclosing inline segment or a constant. Its presence selects a multiple
value independently of cardinality; absence retains the single-value contract.

```yaml
- NameFragmentsSegmentReference:
    Ref: schema-path-component_1
    MultiValueContent:
      MinOccurrences: 0
      MaxOccurrences: unbounded
```

An inline variable can declare the same bounds directly in its variable payload:

```yaml
- NameFragmentsSegmentValue:
    Kind: variable
    Content:
      NameRegexp:
        Name: letter
        Regexp: '[a-z]'
        MultiValueContent:
          MinOccurrences: 0
          MaxOccurrences: unbounded
```

The `NameConvention` alternative supports the same property. Repeated references
must resolve to a composition containing at least one extractable variable;
this is a runtime semantic check, not a schema constraint.

Both bounds are required in serialized configuration. The declared defaults are
`0` and `unbounded`. A finite maximum is a non-negative integer and must not
be smaller than the minimum. The maximum may also be the literal `unbounded`.
JSON/YAML schema defaults are annotations, not automatic object initialization;
XSD element defaults apply to present empty elements, not missing elements.

A multiple-valued declaration with bounds `1..1` still represents a list.
An occurrence count of zero represents an empty list, not an absent scalar.
The runtime implementation must reject nested repetitions, repetitions that
can consume empty input, and inconsistent finite bounds. Extraction and
formatting of repetitions, and runtime initialization of defaults, are deferred
until the naming engine implements this contract. Do not use these declarations
with the pre-repetition naming engine.


### Unified variable conventions

The only inline segment kinds are `constant_string` and `variable`.
Identifiers, versions, and application-specific names are all ordinary named
variables. Reusable regexes are declared once under
`VariableConventions/VariableConvention`; `ConversionStyle` is optional and
describes supported lexical conversion, not the semantic role of the variable.
The variable name supplies the outer named capture. Do not duplicate it inside
the regex. Nested captures remain possible.

The generic public formatting APIs are `formatWithConventions` /
`format_with_conventions`: their source-convention map is keyed by variable
name. `variableConvention` / `variable_convention` queries any variable's
declared convention. Identifier-only methods remain compatibility adapters.
`MultiValueContent` selects the multi-value schema contract; interpreting
repeated captures and formatting multiple values is the subsequent runtime
feature, not part of this migration.

### Repeated compositions: examples and runtime contract

The following examples specify the N7 runtime contract. A regular expression
on a variable describes one occurrence, not the complete collection. A repeated
reference repeats the entire referenced composition, including its constants.

For example, define a path component in `NameCompositions/NameComposition`:

```yaml
- NameCompositionId: schema-path-component_1
  Segments:
    - NameFragmentsSegmentValue:
        Kind: variable
        Content:
          NameRegexp:
            Name: schemaPath
            Regexp: '[^/]+'
    - NameFragmentsSegmentValue:
        Kind: constant_string
        Content:
          Value: '/'
```

Use the following segment in another composition:

```yaml
- NameFragmentsSegmentReference:
    Ref: schema-path-component_1
    MultiValueContent:
      MinOccurrences: 0
      MaxOccurrences: unbounded
```

Parsing `eu/algites/example/` produces
`schemaPath = Multiple(["eu", "algites", "example"])`. The separators are
not part of the values. Formatting these values restores the separators.

A repeated composition may contain several distinct variables. For example:

```yaml
- name: key-value-pair_1
  Segments:
    - NameFragmentsSegmentValue:
        Kind: variable
        Content:
          NameRegexp:
            Name: key
            Regexp: '[a-z]+'
    - NameFragmentsSegmentValue:
        Kind: constant_string
        Content:
          Value: '='
    - NameFragmentsSegmentValue:
        Kind: variable
        Content:
          NameRegexp:
            Name: value
            Regexp: '[0-9]+'
    - NameFragmentsSegmentValue:
        Kind: constant_string
        Content:
          Value: ';'
```

```yaml
- NameFragmentsSegmentReference:
    Ref: key-value-pair_1
    MultiValueContent:
      MinOccurrences: 0
      MaxOccurrences: unbounded
```

Parsing `width=100;height=200;depth=50;` produces:

```text
key   = Multiple(["width", "height", "depth"])
value = Multiple(["100", "200", "50"])
```

The collections preserve order and duplicates. Values at the same index
belong to the same occurrence. Formatting traverses the collections together
and reconstructs the original sequence. Zero occurrences produce an empty
multiple value for every variable; one occurrence still produces multiple
values, not scalars. No additional value variant or nested collection is needed.

### Validation responsibilities

Structural validation (JSONDEFS, YAMLDEFS and XMLDEFS) checks the allowed
locations of `MultiValueContent`, the required bounds and their types.
It does not traverse named composition references or compare numeric bounds.

Semantic validation at catalog loading must resolve references transitively,
reject cycles, require at least one extractable variable in each repeated
composition, reject nested repetitions and repeated blocks that can consume
empty input, and reject a finite maximum below the minimum. These checks
apply equally to deserialized and programmatically constructed catalogs.
There is no upper limit of one variable per repeated composition.

Value validation during formatting must check single versus multiple value
variants, equal lengths of parallel collections, occurrence bounds, and the
lexical validity of each value. Parsing must recover every occurrence rather
than only the last capture of a quantified regular expression. A regular
expression such as `[a-z]+` does not itself establish unique boundaries
between adjacent occurrences; use explicit delimiters or otherwise
unambiguous occurrence patterns when round-trip fidelity is required.

### N7a/N7b implementation checkpoint

The Java and Python catalogs normalize the optional repetition declaration
and retain each repeated reference as a block after expanding ordinary
references. They compile an anchored pattern with a separate capture for
the entire repeated region (the internal capture name is chosen to avoid
collisions with user variable names). Bounds are required and finite bounds
are limited to the Java regex engine's supported range, 0 to 2147483647.

Explicit repetition declarations are checked at catalog loading, even when
not selected by a filename profile. Their referenced definitions must be
available in that catalog. Ordinary references retain their previous
resolution behavior. The repeated occurrence must not match the empty
string in isolation. Context-sensitive zero-width expressions additionally
require a progress check during the extraction pass.

Parsing and filename recognition extract ordered collections from the complete
repeated region. Extraction rejects ambiguous occurrence boundaries within that
region; the outer regex engine still selects the region itself. Formatting
zips parallel collections and checks their lengths and occurrence bounds.

### Naming diagnostics

Both implementations use the same English diagnostic definitions in the
`naming/convention/intf` product configuration, under
`eu/algites/lib/naming/convention/diagnostic/`. The public value and catalog
contracts can report diagnostics without depending on the naming implementation.
The existing diagnostic catalog loader is used directly, with lazy initialization;
diagnostic resolution failure must not mask the original naming failure.

* `ALG-LIB-NAM-ERR`: invalid configuration, names, references and arguments.
* `ALG-LIB-NAM-FTL`: an internal invariant fails after validation.

The diagnostic occurrence contains a stable ID, named scalar parameters,
rendered message and hint. Exceptions retain the existing argument, lookup,
unsupported-operation or I/O catch boundaries and preserve underlying causes
where applicable. For Java I/O, unsupported-operation and fatal exceptions,
the structured naming exception is the cause. Python exceptions expose
`diagnostic`. Use IDs and parameter values in regression assertions rather than
relying on message wording. Unknown context is represented explicitly, and
line/column are 1-based when available (otherwise -1).

For example, an unresolved reference reports its target, expansion chain and
catalog source. A name mismatch is an error only when parsing a name; matching
returns false and filename recognition returns no result if none matches.
Ambiguous recognition remains an error. Repeated extraction and formatting use ERR 00055–00057 for cardinality,
parallel collection lengths and ambiguous occurrence boundaries. FTL 00003–00004
remain reserved.

## Choice compositions

A named composition declares exactly one of `Segments` (an ordered sequence)
or `Choice` (at least two references to named compositions). The generated
DataObject exposes the embedded choice as `Content`; this is not a serialized
property. Existing segment declarations retain their original syntax.

```yaml
- name: version-with-v_1
  Segments:
    - NameFragmentsSegmentValue:
        Kind: constant_string
        Content:
          Value: v
    - NameFragmentsSegmentValue:
        Kind: variable
        Content:
          NameRegexp:
            Name: version
            Regexp: '[0-9]+'
- name: version-without-v_1
  Segments:
    - NameFragmentsSegmentValue:
        Kind: variable
        Content:
          NameRegexp:
            Name: version
            Regexp: '[0-9]+'
- name: version-identity_1
  Choice:
    - Ref: version-with-v_1
    - Ref: version-without-v_1
```

Both Java and Python extract the single component `version = "123"` from
`v123` and `123`. The two alternatives are compiled independently, so using
the same capture name in multiple branches is valid. Formatting that component
through `version-identity_1` is ambiguous and requires branch selection (N8.4).

### Loading and expansion

Each choice contains at least two distinct, nonempty `Ref` values referencing
named compositions (not fragments). A choice cannot also declare `Segments`,
and a fragment cannot declare a choice. Wire data never contains a `Content`
wrapper at this level. References in the alternatives, including nested
ordinary references, are resolved and every branch is compiled at catalog
loading time, even if the choice itself is not used by a profile. Cycles,
unknown references, invalid regexes and duplicate captures within any one
branch are rejected. When multiple catalogs are loaded together, resolution
takes place against the combined definitions after all documents have been
loaded; source order does not grant precedence.

A choice may distinguish different component names, for example `id:` followed
by `personId` versus `user:` followed by `userName`. A surrounding composition
may reference such a choice between a constant prefix and suffix. Multiple
choice references in a sequence expand to combinations of their branches.
A choice branch may contain repeated segments, including parallel collections
(e.g. `key=value;`). Repeating a reference to a choice itself, or to a
composition which indirectly contains a choice, is not supported. Put the
repetition in its alternatives instead.

### Parsing and recognition

Every expansion is matched against the complete input. A Choice defaults to
`unique_match`; its optional `ChoiceResolutionKind: first_match` selects the first
matching reference in declaration order. The policy is local to that Choice,
and never resolves ambiguity inside a nested unique_match Choice. No branches
are deduplicated merely because they yield identical values or regexes. The
following table describes the default policy.

| Complete matching branches | `parse` | `matches` |
| --- | --- | --- |
| 0 | Name mismatch (ERR 00046) | false |
| 1 | Extract only the selected branch's named single/multiple values | true |
| 2 or more | Ambiguity (ERR 00058) | Ambiguity (ERR 00058) |

For example, overlapping branches `[a-z]+` and `[a-z0-9]+` report ambiguity
for `abc`, but only the second matches `abc1`. The diagnostic lists the
matching choice paths, including nested decisions. Filename recognition
uses the same rules over combinations of stem and suffix alternatives.
It still reports ERR 00047 when more than one allowed filename profile
recognizes the name; an ambiguous branch inside an allowed profile
reports ERR 00058. Repeated-region extraction runs only for the
selected complete branch and retains its existing validation rules.

In Python, `pattern()` and `filename_pattern()` continue to return a
`re.Pattern` for a linear composition. For a choice they expose a full-match
view with `fullmatch(value)` and a descriptive `pattern` string; that view
is not a combined regular expression. Independent branch compilation avoids
duplicate named captures and changes to regex group numbering.

Linear segment inspection reports ERR 00061 when no unique linear branch exists.
Formatting tries each complete branch using the ordinary scalar, repeated-value,
lexical and cardinality checks. Among successful branches, the branch consuming
the greatest number of distinct supplied component names wins (including empty
collections). Extra components are allowed. A tie is ERR 00063, even if the
rendered strings coincide; no successful branch is ERR 00062. Declaration order
is not a tie breaker. Conversion between choice compositions remains a separate
operation requiring branch-specific source and target lexical conventions.
The variable convention can be queried without a selected branch only when
all alternatives agree (including no declared convention).

| Diagnostic | Meaning |
| --- | --- |
| ALG-LIB-NAM-ERR-00058 | More than one complete choice branch matches |
| ALG-LIB-NAM-ERR-00059 | Repeated reference contains a choice |
| ALG-LIB-NAM-ERR-00060 | Invalid choice declaration or invalid choice target kind |
| ALG-LIB-NAM-ERR-00061 | Operation needs branch selection |

Duplicate alternative references use ERR 00004 (duplicate definition);
unresolved references and cycles use the existing catalog diagnostics.


### Converting compositions containing Choice

Conversion retains the uniquely parsed source branch and evaluates each target branch independently, using its variable conventions. Explicit target component values (`aTargetConventionComponentValues` in Java, `a_target_convention_component_values` in Python) add or replace components and are validated in the target representation without lexical conversion. Repeated components are converted element by element. Missing information is never invented.

The successful branch using the greatest number of distinct supplied components wins; equal scores are ambiguous. Conversion reports `NO_CONVERTIBLE_CHOICE_VARIANT` or `AMBIGUOUS_CHOICE_CONVERSION` with source and target composition context and branch details. Linear target failures retain their original diagnostic. Unexpected internal errors propagate.

For example, converting `person` to a URL requires explicit `uriScheme: https`, `uriEmptyAuthoritySeparator: ''`, and `schemaPath: [example.org, schemas]` (a multiple component). The result is `https://example.org/schemas/person`. To discard URL-specific components, select the concrete plain target convention rather than the encompassing Choice.

### Schema identity conventions

`standard-schema-identity_1` recognizes HTTPS, HTTP, FILE, other hierarchical
URL schemes, URN and plain identifiers. URI schemes are captured in
`uriScheme` with their original spelling (recognition is case-insensitive).
The other-URL convention excludes HTTPS, HTTP, FILE and URN. Path extraction
retains the previous component representation.

Each protocol-specific convention tries numeric dotted versions in order:
`name/v1.2`, `v1.2/name`, `name-v1.2`, `name_1.2`, `name-1.2`,
`name/1.2`, then an unversioned name. URNs use colon rather than slash for
version path forms; plain names support only suffix forms. Numeric version
recognition is a heuristic, not a URI standard; select the explicit unversioned
convention if a numeric suffix is part of the name. No version is inferred
from file names, schema attributes or schema contents.

`parseWithConventions` (Python: `parse_with_conventions`) returns the same
components as `parse` plus ordered unique registered convention IDs of the
selected compositions (requested convention first, aliases in lexical order).
Internal unregistered composition IDs are not included. For example,
`https://example.org/model_2` returns the root convention, the HTTPS
convention, and `standard-https-versioned-underscore-schema-identity_1`.
The last ID in this example identifies the full alternative for reversible
formatting. General nested compositions may instead contain multiple
independent registered conventions that do not individually describe the
whole input. Formatting and conversion keep their existing ambiguity rules:
first_match is a recognition policy only. Select an explicit full alternative
for versioned identity formatting.
