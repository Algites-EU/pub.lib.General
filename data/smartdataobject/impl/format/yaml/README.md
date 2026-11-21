# YAML SmartDataObject format implementation

This independently deployable artifact provides YAML binding metadata,
marshalling/unmarshalling, and the YAML string renderers in Java and Python.
`AIsYamlTextFormatProfiles` defines `YAML_STANDARD`,
`YAML_NATIVE_REFERENCES` and `YAML_DIAGNOSTIC`, with stable categories
`yaml-standard-1`, `yaml-native-references-1`, and `yaml-diagnostic-1`.

The native-reference renderers preserve graph identity using YAML `&anchor`
and `*alias`. `YAML_STANDARD` permits only `NO_REFERENCES`. The selected
renderer determines its own immutable profile; no conflicting profile is
passed through the CPDiscovery factory context. RAW/EFFECTIVE value selection
does not change object raw presence.

Java service registrations for both renderer factories and the separate
format-binding provider live under `src/product/config.java/META-INF/services`.
The binding provider's legacy ServiceLoader contract is still used for normal
marshalling/unmarshalling and must not be removed. Python renderer entry points
are declared at `src/develop/config.python/pyproject-entry-points.toml`, consumed
at build time, and published through the installed wheel's metadata.

See [common SDO binding reference](../../common/SDO-BINDING-REFERENCE.md).
