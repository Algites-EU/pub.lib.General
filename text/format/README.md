# Text format profile API

The `text/format` artifact provides **format-independent descriptors and
policies**. It does not implement JSON, YAML, XML, or SmartDataObject
serialization. `AIiTextFormatProfile.getId()` supplies the stable renderer
category; `getFormatTypeCode()` identifies the family of formats.
`AIiStandardTextFormatProfile` additionally describes diagnostic intent,
reference encoding, and supported reference modes.

The standard format descriptors are provided by the corresponding optional
implementation artifacts, rather than by this API artifact:

| Profile constant | Artifact | Stable ID | Reference representation |
| --- | --- | --- | --- |
| `AIsJsonTextFormatProfiles.JSON_STANDARD` | `impl/format/json` | `json-standard-1` | No references |
| `AIsJsonTextFormatProfiles.JSON_DOTNET_PRESERVE` | `impl/format/json` | `json-dotnet-preserve-1` | `$id`, `$ref`, `$values` |
| `AIsJsonTextFormatProfiles.JSON_DIAGNOSTIC` | `impl/format/json` | `json-diagnostic-1` | Diagnostic identity markers |
| `AIsYamlTextFormatProfiles.YAML_STANDARD` | `impl/format/yaml` | `yaml-standard-1` | No references |
| `AIsYamlTextFormatProfiles.YAML_NATIVE_REFERENCES` | `impl/format/yaml` | `yaml-native-references-1` | Native YAML anchors and aliases |
| `AIsYamlTextFormatProfiles.YAML_DIAGNOSTIC` | `impl/format/yaml` | `yaml-diagnostic-1` | Native YAML anchors and aliases |
| `AIsXmlTextFormatProfiles.XML_DIAGNOSTIC` | `impl/format/xml` | `xml-diagnostic-1` | Dedicated diagnostic XML namespace |
| `AIsXmlTextFormatProfiles.XML_XSD` | `impl/format/xml` | `xml-xsd-1` | Schema-aware XML, no graph references |

The common runtime additionally defines `BUILTIN_DEFAULT_PROFILE` with ID
`algites-sdo-default-output_1` in `AIsSdoStringRenderingDefaults`. This is **not** a JSON, YAML or XML profile. It renders a cycle-safe
diagnostic representation such as `ClassName{field=value}`, with numbered
identity markers (`#N`, `<ref#N>`), and remains usable without optional
format-specific libraries.

`AInTextOutputObjectReferenceMode` defines `NO_REFERENCES`, `ALL_OBJECTS`,
`CYCLIC_REFERENCES_ONLY`, `REPEATED_OBJECTS` and `OPTIMIZED_TEXT_OUTPUT_SIZE`.
The renderer's profile determines which modes are supported and how references
are represented. `JSON_STANDARD` and `YAML_STANDARD` support only
`NO_REFERENCES`; the XSD-oriented XML renderer also supports only
`NO_REFERENCES`. Unsupported combinations are errors.

## Renderer selection

`AIiSdoStringRendererFactory` is a CPDiscovery factory. Its **category** is the
requested profile ID; its context does **not** contain another, potentially
conflicting, profile value. The selected renderer publishes its immutable
`AIiTextFormatProfile` through `getTextFormatProfile()`. The discovery layer
checks the returned descriptor against the requested category and format code.

`AIsSdoStringRenderingDefaults.setDefaultProfile(profile)` selects the process
`toString()` default. Changing this setting does not install an implementation:
when a format artifact is absent, its profile will not resolve. Explicit
`toString_RawValues(profile, mode)` and `toString_EffectiveValues(profile, mode)`
select the field-value view independently of reference handling. Evaluating
effective defaults must not alter the raw SDO state.

See [SDO binding reference](../../data/smartdataobject/impl/common/SDO-BINDING-REFERENCE.md)
and [CPDiscovery](../../factory/cpdiscovery/README.md).
