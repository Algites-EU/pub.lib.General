# JSON SmartDataObject format implementation

The JSON artifact supplies JSON marshalling/unmarshalling, format-binding
metadata and JSON-specific SmartDataObject string rendering in Java and Python.
It can be excluded from an application that does not require JSON support.

`AIsJsonTextFormatProfiles` supplies the immutable `JSON_STANDARD`,
`JSON_DOTNET_PRESERVE` and `JSON_DIAGNOSTIC` descriptors. Their renderers and
`AIiSdoStringRendererFactory` implementations reside **in this artifact**,
not in `impl/common`. Factory discovery selects the profile using its stable
category ID (`json-standard-1`, `json-dotnet-preserve-1`, or `json-diagnostic-1`).
`JSON_STANDARD` permits only `NO_REFERENCES`; the .NET preserve and diagnostic
profiles can encode object identities, including cyclic graphs. The choice of
RAW or EFFECTIVE values is independent of reference encoding.

Java factories are registered under
`src/product/config.java/META-INF/services/eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory`.
The format binding provider is discovered through CPDiscovery and supplies
both the ordinary JSON unmarshaller and the JSON default-value factory's
unmarshaller. Python factory
entry-point declarations are read from
`src/develop/config.python/pyproject-entry-points.toml` by the native bootstrap;
installed wheel metadata, not that source TOML, provides runtime discovery.

The artifact also registers `AIcFieldDefaultJsonValueFactory`, category
`json`, provider `algites-standard`. Its application-supplied binding
registry is selected through `AIiFieldDefaultDeserializationBindingRegistryFactory`.
See the [common SDO reference](../../common/SDO-BINDING-REFERENCE.md).
