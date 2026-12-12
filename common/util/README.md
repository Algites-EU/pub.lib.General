# Algites Common (Java 21 and Python 3.13)

The APIs documented below are now distributed across `common/base`, `object/cloning`, `object/rendering`, `object/fieldlabel`, `object/merging`, `object/change`, `common/interval`, and `collection/intf` / `collection/impl`. This artifact re-exports these dependencies for compatibility.

This artifact is published for both `java` and `python`. Each of the original Java
public types has a counterpart under `src/product/python` with the matching
Algites type name and Python snake-case module name. Python counterparts expose
the Java-named public operations where meaningful; standard Python collection
operations are supported on the bounded list as well.

## Identity-preserving cloning

`eu.algites.lib.common.object.cloning` provides the technology-neutral cloning contract
in Java and its Python counterpart:

- `AIiCloneable<T>` extends Java `Cloneable` with a publicly callable, typed
  `clone()`. Unlike Java's marker-only `Cloneable`, this interface guarantees
  that the operation is part of the public API.
- `AIiDeeplyCloneable<T>` adds `deepCloneWithContext(AIiDeepCloneContext)` and
  the default `deepClone()`. Callers normally invoke `deepClone()`; individual
  implementations allocate their clone and register it **before** recursively
  cloning contained values.
- `AIsDeepCloneUtils.executeDeepCloningWithContext(...)` creates the context
  only for the outermost call, optionally using a supplied factory. Nested calls
  reuse the active context; `finally` removes it even if an exception occurs.
  `getCurrentContext()` exposes the active context to participating code.
- `AIiDeepCloneContext.getClonedObjects()` holds a live Java
  `IdentityHashMap<Object, AIiDeepCloneEntry>` (Python: `id(original)` keyed
  entries retaining strong original/clone references). Lookup never invokes
  user-defined equality or hash functions.
- `checkedClone(original, clone)` rejects a missing or differently typed result,
  reporting the fully qualified **expected** and **actual** runtime classes.

Graph-aware handling covers nested SDOs and standard Java arrays, `List`,
`Set` and `Map` containers (Python lists, tuples, sets and dictionaries).
Repeated references to one object map to the same clone, including cycles
crossing container kinds. Derived SDO implementations may override their
protected `deepCloneValue(value, context)` hook to handle custom values nested
inside these containers. Handlers must register a newly allocated clone
**before** cloning its children and must reuse the supplied context.

`AIiDeeplyCloneable` objects participate recursively. An `AIiCloneable` object
without deep-cloning support is cloned shallowly, once per source identity.
Unsupported objects remain shared. Java's marker-only `Cloneable` has no
publicly callable `clone()` and is not invoked through reflection.

`AIcBoundedList` clones retain bounds and mutation policy with separate list
storage. `AIcMultiMappedList` clones also rebuild their internal indexes
instead of sharing index caches or tracked views.

### Extension and compatibility boundaries

All seven cloning API types (interfaces, implementations, utility and entry)
reside in `eu.algites.lib.common.object.cloning` in Java and in the matching
Python package; consumers must use the new import paths. Python memo keys
use `id(source)`, but each entry retains a strong source reference to prevent
identity reuse. Only the outermost deep-clone call installs and clears the
operation context; nested calls reuse it and exceptional exits trigger cleanup.
The clone utility checks exact runtime-class preservation, reporting the fully
qualified expected and actual classes, including `null` when returned.

Mutable hash keys can invalidate ordinary hash-based containers while the
cloned graph is under construction. The Java list-backed clone-time Set avoids
caching hashes of unfinished objects, but does not guarantee preservation of
the source Set's concrete class. Python sets require hashable elements.
Additional non-field SDO state must be copied explicitly by Java subclasses;
Python currently copies ordinary additional instance attributes. See the
[SDO binding reference](../../data/smartdataobject/impl/common/SDO-BINDING-REFERENCE.md)
for the SDO allocation, proxy and state-copy hooks.

## Validation and bounded collection

- `eu.algites.lib.common.validation.AIiValidatable`: current-state validity and
  locale-dependent diagnostic. An incomplete object may exist until validation.
- `eu.algites.lib.common.list.AInBoundsMutationPolicy`: `ALLOW_ANY` or
  `PREVENT_WORSENING` (default).
- `eu.algites.lib.common.list.AIcBoundedList<T>`: constrained mutable list.

The list accepts nullable inclusive `Integer` minimum/maximum bounds or an
`AIiInterval<Integer>` with closed/open/unbounded endpoints. Open integer
endpoints are rounded to the nearest admitted integer cardinality. A list may
begin below its required minimum. `isValid()` tests both limits regardless of
mutation policy. The maximum may be `null` (unbounded).

`PREVENT_WORSENING` prevents increases in either size-bound violation. For
example, adding to an undersized list or removing from an oversized list is
allowed; crossing from a valid size outside the bounds is not. In `ALLOW_ANY`,
any cardinality change can take place and subsequent validation reports whether
the state is valid. In either policy, no bounds are applied to the data values.

`modifyAtomically(Consumer<List<T>>)` works on a detached temporary list and
checks its **final size**. A thrown exception, including one from the callback,
leaves the original contents unchanged. Collection operations such as `addAll`,
`removeAll`, `retainAll`, `removeIf` and `subList().clear()` are likewise
all-or-nothing with regard to cardinality checks. This is a transactional
mutation method, **not** a synchronization primitive for concurrent access.

Java's two-argument constructors `(Integer,Integer)` and
`(AIiInterval<Integer>,AInBoundsMutationPolicy)` are necessarily ambiguous for
`(null,null)`. Use the parameterless constructor for the unbounded case, or
explicitly cast at least one null to `Integer`.

Python uses `None` for an unspecified limit and accepts `(min,max[,policy])`
or `(interval[,policy])`. The Python list implements `MutableSequence` and offers
`add`, `addAll`, `removeAll`, `retainAll`, `removeIf`, and `modifyAtomically`;
standard `.remove(value)` and `.pop(index)` retain their Python meanings.

## SmartDataObject compatibility

`AIiSmartDataObject` now also implements `AIiValidatable`. Its generic validity
reflects existing **deep effective-value** validation; raw/effective and
local/deep variants are preserved. Deep validation additionally incorporates
`AIiValidatable` containers such as `AIcBoundedList`. Local SDO validation is
unchanged, and internal validation diagnostics retain paths and codes.

## Parity notes

The existing Java UID utility has some surprising API behavior, including
`createCustomUid` delegating to the builtin origin. This is mirrored for
compatibility in Python rather than silently corrected. Python exposes
`AIrUidPartsRecord.origin()` and `.namespace()` like the Java record, while
Python's `findByUid()` uses `None` rather than Java `Optional.empty()`.
Java annotations have Python decorator/metadata equivalents; naturally, Python
reflection does not model Java records and interfaces identically.

## Generic validation issues and locale semantics

`AIiValidatable<T extends AIiValidationIssue>` exposes typed structured issues
via `getValidationIssues()`; `isValid()` and `getInvalidStateMessage(Locale)`
remain available. `AIiValidationIssue` exposes a stable diagnostic `getCode()`,
`getPath()`, `getMessage(Locale)` and extensible related-text topics via
`getRelatedTopicText(String, Locale)`. Unknown topic identifiers return `null`.

**Locale is deliberately not implicit:** passing Java `null` / Python `None`
requests low-level technical diagnostics, independent of the host locale.
An explicit supported locale uses the requested translation; unsupported
non-null locales fall back to **English**, not to the JVM/Python system locale.
An unset or unresolvable related-text topic is still `null` and is not a
localization fallback. Python represents locales as strings such as `cs-CZ`.

`AIcBoundedList` returns `AIcdBoundedListValidationIssue` values carrying the
actual and boundary sizes and the stable `MIN_ITEMS` / `MAX_ITEMS` codes.
The low-level `getMessage(null)` contains this structured cardinality data.

## Multi-mapped list

`AIiMultiMappedList<V>` / `AIcMultiMappedList<V>` is an ordered mutable list
with several cached, live key maps. Its map values are immutable snapshot groups,
while tracked sublists receive removals from any path and do not implicitly
include later parent insertions. See **[MULTI-MAPPED-LIST.md](MULTI-MAPPED-LIST.md)**
for comprehensive contracts, operations, arguments, return values, exception
behavior, Java/Python examples, weak-reference tracking, and planned generator
integration.


## Merge strategies

The public enums `AIngValueMergeStrategy_1` and `AIngListMergeStrategy_1`
are generated from the equivalent JSONDEFS, YAMLDEFS and XMLDEFS schemas in
`eu.algites.lib.common.object.merging`. The enum wire codes are lower snake case.
The object strategy is independent from collection membership and is also used
for matched keyed-list items.

| Object strategy | Semantics |
| --- | --- |
| `REPLACE_VALUE` | Assign the incoming value to the owning slot; for reference types, assign the incoming reference. |
| `MERGE_VALUE` | Merge explicit incoming fields into the existing object; nested fields evaluate their own policy. |

Keyed SDO merging requires a required unique index, uses the original retained
target order followed by new items, and validates the complete candidate before
committing it. An absent incoming field is not a request to remove items.

### List merge strategy semantics

All item operations preserve the existing managed list reference; only REPLACE_REFERENCE assigns a new reference. Matched structured items obey the configured object strategy. Unique-key strategies require a selected required unique index.

- **`REPLACE_REFERENCE`**: Replace the entire list reference with the source reference; the old list is not modified. Current [A,B,C]; source [B,D,D]; result [B,D,D] (source reference).
- **`ASSIGN_ITEMS`**: Replace all current items with the source items in their original order, preserving the current list reference. Current [A,B,C]; source [B,D,D]; result [B,D,D].
- **`APPEND_ALL_ITEMS`**: Append every source item in source order, including duplicates, retaining all current items. Current [A,B,C]; source [B,D,D]; result [A,B,C,B,D,D].
- **`APPEND_DISTINCT_ITEMS`**: Append only items not equal to any item already in the result; retain existing duplicates and source order. Current [A,B,C]; source [B,D,D]; result [A,B,C,D].
- **`PREPEND_ALL_ITEMS`**: Insert all source items before the current items in source order, including duplicates. Current [A,B,C]; source [B,D,D]; result [B,D,D,A,B,C].
- **`PREPEND_DISTINCT_ITEMS`**: Insert only source items not equal to an existing or previously accepted item, in source order before the current items. Current [A,B,C]; source [B,D,D]; result [D,A,B,C].
- **`MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING`**: Match using the selected required unique key; merge matched items using the object policy, retain unmatched current items and append unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [a:old,b:merged,c:new].
- **`MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING`**: Match using the selected required unique key; merge matched items, remove unmatched current items and append unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [b:merged,c:new].
- **`MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND`**: Merge only items matching the selected required unique key; retain unmatched current items and ignore unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [a:old,b:merged].
- **`MERGE_MATCHING_ITEMS_ONLY`**: Match by item equality, consuming each current position at most once; apply the matched object policy, retaining unmatched current items and ignoring unmatched source items. Current [A,B,C]; source [B,D,D]; result [A,B,C] (B merged).
- **`PRESERVE_EXISTING_ITEMS`**: Ignore all source items and do not change the current list. Current [A,B,C]; source [B,D,D]; result [A,B,C].
- **`REMOVE_MATCHING_ITEMS`**: Remove every current item equal to any source item; retain the order of the remaining items. Current [A,B,C]; source [B,D,D]; result [A,C].
- **`REMOVE_MATCHING_ITEMS_BY_KEY`**: Remove current items whose selected required unique key occurs in the source. Current [a:old,b:old]; source [b:new,c:new]; result [a:old].
- **`RETAIN_MATCHING_ITEMS`**: Retain only current items equal to a source item, without merging or adding any items. Current [A,B,C]; source [B,D,D]; result [B].
- **`RETAIN_MATCHING_ITEMS_BY_KEY`**: Retain only current items whose selected required unique key occurs in the source, without merging or adding. Current [a:old,b:old]; source [b:new,c:new]; result [b:old].
- **`MERGE_BY_INDEX`**: Merge items at corresponding zero-based positions using the matched object policy; retain the current tail and append any extra source items. Current [A,B,C]; source [D,E]; result [D,E,C] for scalar items.
