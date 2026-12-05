# Outstanding integration verification

This document contains **only work not yet verified end-to-end**. Completed
behavior and constraints are documented in the maintained reference manuals,
not in historical checkpoint reports.

## Native repository bootstrap and Java tests

- Run the complete `pub.lib.General` source-mode Modustro/Gradle bootstrap
  against regenerated Java and Python Defs/SDO outputs; generated `*.gen`
  and `*.extgen` sources must never be patched by hand.
- Verify compilation and **actual execution** of the Java TestNG suite through
  standard Gradle `test` tasks. Isolated compilation or invoking annotated
  methods manually does not establish this.
- Verify dependent `pub.tool.General` and Security repositories against the
  published/locally prepared artifact set, and confirm that `source` mode
  resolves internal prerequisites from local sources rather than remote
  snapshots.
- Verify Java JAR and Python wheel/sdist staging for all six
  `src/{product,develop}/{config,config.java,config.python}` roots;
  `develop` configuration must not enter published distributions.

## Runtime corner cases to exercise

- Test clone cycles and aliasing involving ordinary and SDO containers,
  including mutable hash keys. The generic cloning contract cannot guarantee
  stable hash-based lookup when a cloned key's hash changes during graph
  assembly. Python sets require hashable members; Java clone-time sets do
  not promise exact concrete-Set type preservation.
- Verify Java-vs-Python handling of additional state in custom derived SDOs:
  Java requires the state-copy extension hook; Python currently copies ordinary
  additional instance attributes. Custom writable/proxy bases need real
  Codegen-generated compile/import tests, not merely CLI argument parsing.
- Exercise writable lazy collection views after explicit `null`, `EMPTY`,
  `unset`, field replacement and derived-field substitution; distinguish
  intended virtual behavior from actual raw-field presence.
- Exercise read-only projections across nested custom maps/sets and
  application-owned mutable values, including mutation through subviews.
  Only supported projection types are promised by the SDO contract.
- Validate generated XML against representative real XSDs, including ordered
  sequences, inheritance, substitution and polymorphism; schema-aware
  serialization is not a universal runtime XSD validator.

## External integration

- Run consumer/Security builds and their regression suites against regenerated
  native contracts, validating CPDiscovery factory discovery in installed Java
  and Python distributions (not merely in source-tree import mode).
