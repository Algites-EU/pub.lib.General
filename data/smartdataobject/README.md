# SmartDataObject runtime and format implementations

The SmartDataObject implementation is being separated into independent artifacts:

- [`intf`](intf) — common public SmartDataObject contracts, with no format-specific SDO implementation.
- [`impl/common`](impl/common) — the **new** SDO base class, independent metadata and binding registries, implementation/field annotations, factory and format-binding service SPI.
- [`impl/format/json`](impl/format/json), [`xml`](impl/format/xml), [`yaml`](impl/format/yaml) — independent serialization modules and registered format providers.
- [`impl`](impl) — the **legacy** runtime retained separately during codegen migration. See its [README](impl/README.md). This module is not a dependency of the new common runtime.

New format implementations are discovered through Java `ServiceLoader` files in their artifacts' `META-INF/services` directories. Python implementations use package entry points.

The original SDO code generators and existing generated sources still reference the legacy runtime. Do not remove the legacy module or overwrite `src/product/*.gen` by hand. Switch those dependencies only when generator output is migrated and verified.

When applying the archive to an existing Git checkout, run `devops/migrations/git-mv-sdo-modules.sh` **before extracting the new tree**. The old root SDO README was relocated to the deprecated `impl/README.md`; the new root README documents the modularized layout. Format module Maven dependencies use the new `.impl.common` coordinates, while existing generated source dependencies on `.impl` are kept until the corresponding generators have been migrated. See `impl/common/SDO-BINDING-REFERENCE.md`.

## SDO merging

The object value strategy distinguishes replacement of a value in its owning
slot from merging the content of the existing value. Neither operation
rebinds a caller's local variable or changes the identity of an object.

The following diagram describes the intended unified policy dispatch. In the
current runtime, list reference replacement is still selected independently
by the list strategy; the diagram documents the target architecture, not a
change to the current dispatch in this naming refactor.

```mermaid
flowchart TD
 A[Merge SDO field] --> B{ValueMergeStrategy}
 B -->|REPLACE_VALUE| C[Assign incoming value]
 B -->|MERGE_VALUE| D{Value type}
 D -->|SDO| E[Merge fields using their policies]
 D -->|List| F[ListMergeStrategy]
 F --> G{Matched items}
 G --> H[Matched item ValueMergeStrategy]
```

See [common merge strategies](../../common/util/README.md#merge-strategies)
for the list operations and examples.
