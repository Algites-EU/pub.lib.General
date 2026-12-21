# Algites Python class standard and Techbase

**Artifact:** `pub.lib.General/common/techbase`  
**Package:** `eu.algites.lib.common.techbase`  
**Reference snapshot:** 2026-12-16 07:28:10; integration notes through P8c.5a (2026-12-17).

## 1. Purpose and design rationale

Techbase provides technology-specific foundations for nominal Python contracts. It makes class declarations predictable across handwritten and generated code without attempting to turn Python into Java. Python normally permits duck typing, optional annotations and incomplete abstract subclasses. Algites requires explicit interface relationships, explicit abstractness and compatible method declarations. This catches many integration errors at module import, before application code executes.

The artifact has no internal product dependencies in the reference descriptor. Its Python implementation uses the standard library; pytest is a development dependency. A temporary Java bootstrap accommodation is not a Java implementation of this Python type system.

Three distinct layers must not be confused:

| Layer | Responsibility |
|---|---|
| Python | Class creation, MRO, descriptors, ABC machinery, enum construction, dynamic execution |
| Techbase | Nominal declaration contracts, abstractness, signature compatibility, generic substitution and explicit validation checkpoints |
| Static analysis (e.g. mypy) | Source-level type analysis, including expressions and call sites |

Techbase does not check every argument or return value at runtime. An implementation annotated `-> str` can still return an integer at runtime; that is a programming error outside this declaration validator's scope.

## 2. Normative class declaration standard

Use the Algites naming profile for Algites-owned types: `AIi` for handwritten interfaces, `AIc` for classes, `AIs` for utility classes. Generated names such as `AIig`, `AIigd`, `AIcgd` and `AIng` are examples of the Algites generation profile, not universal prefixes to hardcode in generators or discovery algorithms.

* A root interface declares `metaclass=AIcAbstractInterfaceMeta, abstract=True`.
* A derived interface or abstract implementation declares `abstract=True`; the metaclass is inherited.
* A concrete implementation normally omits `abstract` (default false). It must implement all required abstract methods.
* Use `@abstractmethod` for required methods; a method merely raising `NotImplementedError` is not automatically abstract.
* Explicit abstractness is a class-level declaration, not an inherited default for ordinary subclasses.
* Annotate all public contract parameters and return types, including `-> None` for commands. Preserve parameter names and kinds when overriding.
* Use explicit nominal inheritance, not matching names, structural protocols or virtual ABC registration as a substitute for implementing an Algites contract.
* A single leading underscore denotes internal API by convention, not enforced visibility. Double underscores perform name mangling, not security isolation.
* Constructors may have implementation-specific signatures; `__init__` and `__new__` are excluded from signature comparison, although ABC completeness still applies.

### 2.1 Interface, abstract implementation and concrete implementation

```python
from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiFormatter(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def format(self, aValue: str) -> str: ...

    def render(self, aValue: str) -> str:
        return self.format(aValue)

class AIcAbstractFormatter(AIiFormatter, abstract=True):
    pass

class AIcUpperFormatter(AIcAbstractFormatter):
    def format(self, aValue: str) -> str:
        return aValue.upper()

assert AIcUpperFormatter().render('algites') == 'ALGITES'
assert isinstance(AIcUpperFormatter(), AIiFormatter)
```

An abstract class may supply all methods and still be explicitly non-instantiable. A concrete class missing an abstract method is rejected during class creation, rather than only when instantiated.

```mermaid
classDiagram
    AIiFormatter <|-- AIcAbstractFormatter
    AIcAbstractFormatter <|-- AIcUpperFormatter
    class AIiFormatter {
        <<interface>>
        +format(str) str
        +render(str) str
    }
    class AIcAbstractFormatter {
        <<abstract>>
    }
    class AIcUpperFormatter {
        +format(str) str
    }
```

## 3. Architecture and source map

All six modules reside in `src/product/python/eu/algites/lib/common/techbase/`.

| Module | Public class | Main responsibility |
|---|---|---|
| `aic_abstract_interface_meta.py` | `AIcAbstractInterfaceMeta` | Class lifecycle, contract discovery, attribute contracts, validation state |
| `aic_abstract_enum_meta.py` | `AIcAbstractEnumMeta` | Native enum lifecycle combined with interface validation |
| `ais_method_signature_utils.py` | `AIsMethodSignatureUtils` | Descriptor kind, parameter shape and annotation checks |
| `ais_generic_type_utils.py` | `AIsGenericTypeUtils` | Resolve annotations, substitute variables, compose generic inheritance |
| `ais_type_compatibility_utils.py` | `AIsTypeCompatibilityUtils` | Tri-state subtype and TypeVar binding comparisons |
| `ais_contract_validation_metadata.py` | `AIsContractValidationMetadata` | Trusted installed-distribution validation profiles |

```mermaid
flowchart TD
    E[AIcAbstractEnumMeta] --> M[AIcAbstractInterfaceMeta]
    M --> S[AIsMethodSignatureUtils]
    M --> G[AIsGenericTypeUtils]
    M --> T[AIsTypeCompatibilityUtils]
    M --> V[AIsContractValidationMetadata]
    S --> G
    S --> T
    T --> G
    V --> D[importlib.metadata and distribution RECORD]
```

Arrows indicate dependencies, not inheritance. The metaclasses orchestrate validation; the utility classes separate generic resolution from comparison and method shape.

## 4. Metaclasses and their relationships

```mermaid
classDiagram
    type <|-- ABCMeta
    type <|-- EnumType
    ABCMeta <|-- AIcAbstractInterfaceMeta
    EnumType <|-- AIcAbstractEnumMeta
    AIcAbstractInterfaceMeta <|-- AIcAbstractEnumMeta
    class AIcAbstractInterfaceMeta {
        +__new__()
        +__call__()
        +validate_interface_contracts()
        +validate_pending_interface_contracts()
    }
    class AIcAbstractEnumMeta {
        +__new__()
        +__call__()
        +__getattribute__()
        +__getitem__()
        +__iter__()
        +__reversed__()
    }
```

A metaclass creates classes; a class creates instances. The metaclass relationship is not an ordinary base-class relationship between application objects. `AIcAbstractInterfaceMeta` extends `ABCMeta` and cooperates with native abstract-method collection. `AIcAbstractEnumMeta(EnumType, AIcAbstractInterfaceMeta)` combines enum construction and the Algites lifecycle using cooperative `super()` calls.

### 4.1 Class creation sequence

```mermaid
sequenceDiagram
    participant P as Python class statement
    participant M as AIcAbstractInterfaceMeta
    participant A as ABCMeta
    participant G as Generic utilities
    participant S as Signature utilities
    participant T as Type compatibility
    P->>M: name, bases, namespace, abstract
    M->>M: prepare attribute placeholders
    M->>A: create class and collect abstract methods
    A-->>M: class object
    M->>M: reject incomplete concrete class
    alt Attribute checks or possible installed profile
        M->>M: register pending class
    else Normal class
        M->>G: compose generic bindings
        M->>T: validate bounds and constraints
        M->>S: compare inherited contracts
        S->>G: resolve and substitute annotations
        S->>T: compare types
    end
    M-->>P: class or TypeError
```

The validator scans inherited classes governed by the Algites metaclass. It compares each relevant declaration with the effective member selected by the target class's MRO. Public default methods are contracts too. Private/internal methods are skipped unless abstract. Unchanged inherited members do not need an override comparison. Properties are inspected accessor by accessor.

## 5. Method signature rules

| Aspect | Rule |
|---|---|
| Instance/static/class method | Descriptor kind must match |
| Parameter count | Exact match, including variadic parameters |
| Parameter kind | Exact match: positional-only, positional-or-keyword, keyword-only, variadic |
| Parameter name | Match except receiver and positional-only parameters |
| Defaults | Optional base parameter must not become required; default values themselves are not compared |
| Parameter annotation | Invariant comparison in both directions |
| Return annotation | Covariant comparison, with special recursive generic-return policy |
| Missing annotation | Rejected if the base declares one; an unannotated base does not impose a type check for that position |
| Constructor | Excluded from signature comparison |

```mermaid
flowchart TD
    A[Inherited contract and effective implementation] --> B{Same descriptor kind and parameter count?}
    B -- No --> X[TypeError]
    B -- Yes --> C{Compatible parameter shape and optionality?}
    C -- No --> X
    C -- Yes --> D[Resolve and substitute annotations]
    D --> E{Required annotations present?}
    E -- No --> X
    E -- Yes --> F[Invariant parameter checks and covariant return check]
    F --> G{Comparison result}
    G -- False --> X
    G -- None --> H[Record pending diagnostic]
    G -- True --> I[Compatible declaration]
```

Examples using `AIiFormatter` from section 2 (each invalid declaration is intentionally independent):

```python
# Rejected: missing annotation for return
class AIcMissing(AIiFormatter):
    def format(self, aValue: str):
        return aValue
```

```python
# Rejected: keyword parameter name changed
class AIcRenamed(AIiFormatter):
    def format(self, aText: str) -> str:
        return aText
```

```python
# Rejected: incompatible parameter annotation
class AIcWrongType(AIiFormatter):
    def format(self, aValue: int) -> str:
        return str(aValue)
```

Even widening a parameter from `str` to `object` is rejected by this deliberately invariant policy, although general function subtyping would allow contravariance. Receiver annotations are not compared. `@abstractmethod` should be innermost when combined with `@property`, `@classmethod` or `@staticmethod`.

## 6. Generic contracts and substitution

`AIsGenericTypeUtils.bindings()` traverses explicit generic inheritance paths, retaining bindings in each declaring owner's scope. `substitute()` recursively replaces TypeVars and `Self` in supported annotations. `resolve_annotation()` uses the declaration module, owner and optional caller-supplied local namespace; it does not search arbitrary modules.

```python
from typing import Generic, TypeVar

T = TypeVar('T')
U = TypeVar('U')

class AIiProvider(Generic[T], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def provide(self) -> T: ...

class AIiListProvider(AIiProvider[list[U]], abstract=True):
    pass

class AIcTextProvider(AIiListProvider[str]):
    def provide(self) -> list[str]:
        return ['text']

assert AIcTextProvider().provide() == ['text']
```

```mermaid
flowchart TD
    A[AIcTextProvider] --> B[AIiListProvider with U = str]
    B --> C[AIiProvider with T = list of U]
    C --> D[Substitute T = list of str]
    D --> E[Effective provide return: list of str]
    E --> F[Compare implementation annotation]
```

Generic diamonds must agree on effective bindings. Bounds and constraints are checked against the specialization; an unresolved binding remains pending. Symbolic generic classes can retain their own TypeVars. Runtime type erasure means `AIcGeneric[str]()` alone is not equivalent to declaring a specialized subclass for validation purposes.

## 7. Type compatibility and covariance

`AIsTypeCompatibilityUtils.is_subtype(actual, expected, aCovariantReturn=False)` returns `True`, `False` or `None` (unresolved/unsupported). `None` is not evidence of compatibility. Ordinary nominal comparisons use explicit ancestry and known built-in collection projections, not arbitrary structural matching or virtual ABC registration.

| Form | Ordinary comparison |
|---|---|
| `list`, `set`, `dict`, mutable collection ABCs | Invariant generic arguments |
| `Sequence`, `Iterable`, `Iterator`, `Collection`, abstract `Set`, `frozenset` | Covariant elements |
| `Mapping[K,V]` | Invariant key, covariant value |
| Nominal generic classes | Declared TypeVar variance, invariant by default |
| Tuples | Supported nonempty fixed/variadic forms, covariant elements |
| Union / Optional | Each actual alternative must fit an expected alternative |
| `Annotated` | Compare underlying type, not metadata |
| `Self` | Substitute target class |
| Callable | Contravariant inputs, covariant output; unsupported parameter forms remain unresolved |
| `Any` | Identical Any leaves compatible; mixed concrete/Any unresolved |

### 7.1 Algites return-position policy (P8c.1)

For supported generic method return annotations, generic arguments are recursively compared covariantly even when the ordinary generic type is invariant. This does not change parameter invariance or ordinary TypeVar binding validation.

```python
class Animal: pass
class Dog(Animal): pass

class AIiAnimals(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def getItems(self) -> list[Animal]: ...

class AIcDogs(AIiAnimals):
    def getItems(self) -> list[Dog]:
        return [Dog()]

assert isinstance(AIcDogs().getItems()[0], Dog)
```

This is accepted by Techbase, but a conventional static checker may reject the override. It does **not** make a mutable list safely covariant: a caller expecting `list[Animal]` could insert a non-Dog. Prefer genuinely read-only collection projections for read contracts. The policy does not make unrelated container origins compatible; nominal projection must still succeed. Callable input comparisons retain their own contravariant rule.

### 7.2 Collection interface design

Use abstract collection contracts when callers do not require a particular storage implementation.

| Concrete storage | Mutable contract | Read-only access contract |
|---|---|---|
| `list[T]` | `MutableSequence[T]` | `Sequence[T]` |
| `set[T]` | `MutableSet[T]` | `Set[T]` |
| `dict[K, V]` | `MutableMapping[K, V]` | `Mapping[K, V]` |

The abstract contracts in this table are from `collections.abc`. A read-only access contract does not by itself guarantee immutability. Concrete storage annotations remain appropriate when concrete behavior is required.

```mermaid
classDiagram
    Sequence <|-- MutableSequence
    MutableSequence <|.. list : registered ABC
    MutableSequence <|-- AIiMutableCovariantSequence
    AIiMutableCovariantSequence <|-- AIiBoundedList
    AIiBoundedList <|-- AIiMultiMappedList
```

A Python `list` is concrete dynamic-array storage, not the equivalent of Java's `List` interface. Algites bounded and indexed lists need not inherit that storage implementation. In DataObject contracts use the appropriate Algites collection interface, including `AIiBoundedList` and `AIiMultiMappedList` for ordinary and indexed lists respectively. Do not introduce concrete storage inheritance merely to satisfy a return-type check.

A return override from `AIiBoundedList[Animal]` to `AIiMultiMappedList[Dog]` is valid under the Algites return-position policy when `Dog` extends `Animal`. An override from `list[Animal]` to `AIiMultiMappedList[Dog]` is not valid. Generic ancestry projection must map the actual type arguments to the expected base, including reordered or fixed parameters; comparing argument positions without projection is insufficient. Input parameters retain their existing invariance rules. Mutable collection covariance is an Algites policy, not a guarantee of standard static type safety.

The Python-only `techbase.collection` package provides `AIiMutableCovariantSequence[T_co]` and `AIiMutableCovariantSet[T_co]`. They retain the standard `MutableSequence` and `MutableSet` as their actual nominal bases, with a localized mypy exception for the incompatible parent variance. No standard mixin is copied or replaced. Algites bounded and indexed collections use these bases; even a backed sublist retains the nominal sequence contract. Concrete storage implementations keep invariant type parameters. `AIiKeyDefinition` consumes its value type contravariantly and produces its key covariantly.

A narrow collection reference still rejects wrongly typed writes in static checking. Widening a reference intentionally permits broader writes through that widened view; the caller must preserve the actual element contract. This is not a new runtime type-validation mechanism, nor does it alter the invariant declarations of Python's built-in `list`, `set` or ABCs. The runtime compatibility utility continues to respect normal declared variance for non-return comparisons, including explicitly invariant external collection ABCs.

## 8. Forward references and validation lifecycle

The reference snapshot contains P8c.2 behavior: ordinary construction and enum access use non-strict validation. Unresolved annotations do not prevent normal use solely because a name is not yet available. Definitively incompatible annotations still fail when evaluated. There is no automatic module discovery, dynamic import of referenced contract types or generated import-map metadata requirement.

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> VALIDATING: creation or later validation
    VALIDATING --> VALIDATED: no outstanding checks
    VALIDATING --> PENDING: unresolved checks
    VALIDATING --> FAILED: definitive mismatch
    PENDING --> VALIDATING: normal use or explicit checkpoint
    FAILED --> FAILED: terminal failure
```

State is per class, guarded by an RLock. Pending classes are tracked with weak references. A successful resolved validation is cached. Recursive validation is rejected. Monkey-patching declarations after validation is unsupported.

```python
# Inspect pending checks without requiring completeness.
AIcTextProvider.validate_interface_contracts(aRequireComplete=False)

# Explicit strict checkpoint after imports.
AIcTextProvider.validate_interface_contracts()

# Aggregate checkpoint for loaded classes in a namespace.
AIcAbstractInterfaceMeta.validate_pending_interface_contracts(
    aModule='eu.algites.lib'
)
```

The strict checkpoint raises for unresolved comparisons. `aLocalNamespace` can supply names not available in the declaration module; `aResolveTypes=False` permits raw inspection and does not downgrade a previously validated class. A pending result can be retried; a definitive failure is terminal. Do not treat normal construction as proof that every forward reference has been resolved. The original README's earlier fail-closed-on-construction description is superseded by the implementation in this snapshot.

## 9. Enum contracts

```python
from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta

class AIiCode(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def code(self) -> str: ...

class AIcCodeBase(AIiCode, Enum, metaclass=AIcAbstractEnumMeta, abstract=True):
    pass

class AInStatus(AIcCodeBase):
    READY = 'ready'
    def code(self) -> str:
        return self.value

assert AInStatus.READY.code() == 'ready'
assert AInStatus('ready') is AInStatus.READY
assert isinstance(AInStatus.READY, AIiCode)
```

An abstract enum base must not declare members. Concrete enums must implement required methods. Native enum members are constructed before public access; the combined metaclass checks named access, lookup, iteration and member mapping when validation is pending or failed. These checks are not a security barrier against arbitrary reflection.

## 10. Properties, attributes and dataclasses

An annotated instance attribute may implement an inherited property. Read checks require the attribute type to fit the getter; write checks require the attribute to accept the setter type. A writable property cannot be implemented by a frozen dataclass or `Final` attribute. `ClassVar` cannot implement an instance property. A duplicate property and annotation in the same class body is rejected.

```python
from dataclasses import dataclass

class AIiName(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @property
    @abstractmethod
    def name(self) -> str: ...

@dataclass(frozen=True, slots=True)
class AIcName(AIiName):
    name: str

assert AIcName('Algites').name == 'Algites'
```

The internal `_AttributePlaceholder` is a non-data descriptor that masks the inherited property without intercepting initialized instance attributes. Uninitialized access raises `AttributeError`. Slots can replace the placeholder; dataclass field removal is handled by the metaclass. Validation is deferred until the decorated class can be inspected. This does not create values or automatically make ordinary attributes immutable.

## 11. Build validation profiles

`AIsContractValidationMetadata` supports an optional `algites-python-module.json` inside a distribution's `.dist-info`. Format version 1 stores `contractValidations` profiles containing `pythonImplementation`, exact `pythonVersion`, `validatorVersion` and `validatedClasses` (module:qualname identifiers). The module file must be listed in the distribution's files (RECORD). Only final module-bound classes can reuse validation; local classes are excluded.

```mermaid
flowchart LR
    A[Forced validation process] --> B[Import final classes]
    B --> C[Strict validation and export]
    C --> D[Distribution profile]
    D --> E[Installed runtime]
    E --> F{Exact profile and file match?}
    F -- Yes --> G[Reuse trusted result]
    F -- No --> H[Runtime validation]
```

Use `ALGITES_PYTHON_FORCE_CONTRACT_VALIDATION=1` from process startup to bypass metadata. `AIsContractValidationMetadata.export(classes)` requires forced validation and final module-bound classes, and returns a profile dictionary. The builder owns module discovery, aggregation and packaging. This is a trusted optimization, not an integrity mechanism: no dependency or content hashes are checked. The presence of this API does not establish that every bootstrap currently exports profiles.

## 12. Integration with generated DataObjects and SDOs

The following describes the intended integration reflected in the P8 patches, not an assertion that every generated module in the workspace has passed verification.

* DefsCodegen declares nominal read-only contracts and mutable contracts with the inherited metaclass and explicit abstractness. Naming comes from the configured profile.
* SDO Codegen creates concrete implementations of the mutable contract using the configured implementation base, not another generated concrete SDO as a substitute for contract inheritance (P8c.4g).
* Read-only proxies derive from the common proxy base and implement the read-only contract; they do not derive from the mutable SDO implementation.
* A mutable SDO owns a stable live ROP. The ROP projects nested values through read-only views. Collection getters use appropriate collection contracts; collection mutation is not modeled as a replacement setter.
* Variant proxy API changes in P8c.4f unify `getTypedObject()` with covariant mutable/read-only return types. The Python backing-object accessor is internal (`_getProxiedObject`). The variant ROP does not need a public accessor that always raises.

```mermaid
classDiagram
    AIiDataObject <|-- AIigExample
    AIigExample <|-- AIigdExample
    AIigdExample <|.. AIcgdExample
    AIcSmartDataObject <|-- AIcgdExample
    AIigExample <|.. ROP
    AIcSmartDataObjectProxy <|-- ROP
    AIcgdExample *-- ROP : stable projection
    ROP --> AIcgdExample : delegates reads
```

The diagram is schematic: exact generic arguments and implementation base depend on the generation configuration. Read-only API is not an absolute security boundary in Python. Never expose a mutable backing object as part of the public read-only contract.

Generated `.gen` sources are regenerated. Bootstrap `.gen.boot` sources must follow the same contract rules and belong to the artifact owning the schemas. Do not fix generator defects by editing ordinary generated outputs alone.

## 13. Java comparison

| Concept | Java | Algites Python |
|---|---|---|
| Interface | `interface` | Nominal class with metaclass and `abstract=True` |
| Required method | Abstract declaration | `@abstractmethod` |
| Abstract implementation | `abstract class` | `abstract=True` |
| Concrete completeness | Compiler | Metaclass at class creation |
| Type declarations | Mandatory in signatures | Annotations required when inherited contract declares them |
| Parameter names | Not part of ordinary override compatibility | Checked for keyword-callable positions |
| Covariant return | Language rule, wildcards for generic projections | Techbase return policy, distinct from static typing |
| Protected member | Enforced access rules | Leading underscore convention |
| Enum with interface | Native enum implements interface | Combined enum/interface metaclass |
| Generics | Compile-time checks and erasure | Runtime declaration inspection, limited by erasure and resolution |

## 14. Diagnostics and troubleshooting

| Diagnostic | Investigate |
|---|---|
| `explicitly abstract class` | Instantiating an interface or abstract implementation instead of concrete class |
| `unimplemented abstract methods` | Missing required method or incorrectly declared concrete intermediate |
| `missing annotation for return` | Add actual return annotation matching the inherited contract |
| `missing annotation for aPath` | Annotate the parameter using the inherited type |
| `incompatible parameter count` | Dynamic test helpers, wrappers or wrong override shape |
| `incompatible parameter ...` | Parameter name or kind mismatch |
| `incompatible annotation ...` | Resolve effective generic types and compare actual versus expected |
| `pending interface contracts` | Explicit strict validation encountered unresolved or unsupported comparison |
| `violates TypeVar bound or constraints` | Invalid generic specialization |
| `recursive interface validation` | Re-entrant validation during annotation resolution |
| mypy `Unexpected keyword argument abstract` | Inspect metaclass visibility and root interface declaration; not automatically a runtime Techbase failure |

### Practical integration examples (P8c.5b–c)

A specialized CPDiscovery factory must bind both generic arguments of `AIiCategoryProviderFactory[I, C]` to its actual service and context contracts. Returning `object` or `type` is not a substitute for declaring these contracts. The service must also support the registry's runtime `isinstance` check. The standard rendering and field-label resolvers therefore use nominal Algites interfaces. The registry continues to accept an absent context (`None`); the existing generic factory signature is unchanged.

Dynamically created test methods must expose their real contract signature. Capture a field name in a closure rather than an extra defaulted method parameter. Resolve the original contract's annotations in its own module using `typing.get_type_hints` before attaching them to the new getter. Do not fabricate `__signature__` or disable validation.

Fix the declaration or generator that owns the contract rather than weakening the validator to make an invalid implementation pass. Do not add `Any` merely to hide incompatibility. For unresolved names, use correct imports or an explicit namespace at a strict checkpoint; do not reintroduce automatic forward-reference imports.

## 15. Testing and verification

From `pub.lib.General/common/techbase`:

```sh
PYTHONPATH=src/product/python python -m pytest -q src/develop/python
```

| Test module | Coverage |
|---|---|
| `test_interface_meta.py` | Abstractness, nominal inheritance, signatures, enum contracts, constructor freedom |
| `test_generic_interface_contracts.py` | Generic substitution, diamonds, bounds, variance, forward references, checkpoints, concurrency |
| `test_attribute_contracts.py` | Attribute implementations, dataclasses, slots, frozen fields, validation metadata |

Prefer functional tests: create actual classes, assert successful behavior and assert `TypeError` for incompatible declarations. For generated modules, import and exercise the generated types, verify nominal inheritance and run static checks separately. Avoid brittle substring tests of generated source when behavior can be tested directly. Java tests use TestNG in the Algites project.

The reference Techbase test suite was executed for this document: **67 passed**. This does not establish successful compilation or verification of every dependent artifact.

## 16. Limitations and current integration status

* This is not a general static type checker, runtime value validator or security sandbox.
* Unsupported typing constructs (e.g. ParamSpec, TypeVarTuple, inferred PEP 695 variance) may remain unresolved; explicit strict validation is available.
* The special generic-return covariance policy is not a proof of mutation safety and may differ from mypy.
* Root interface migration is not complete across the entire workspace. P8c.4h addressed a subset; remaining ABC/Generic/Protocol-based roots require review.
* P8c.5a adds missing annotations in handwritten implementations and tests. The latest reported workspace verification still has other unresolved issues (generic factory context, test signatures, collection compatibility, mypy, external contract selection and format roundtrips). These are not documented as completed fixes.
* The proposed `Never`/`NoReturn` support patch was superseded for the variant proxy use case; do not assume bottom-type handling is implemented in the reference Techbase.

## 17. Source and revision notes

This document is based on the actual six Techbase modules, artifact descriptor, README and three test modules extracted from `pub.lib.General(20261216-072810).tgz`. That archive already includes the core P8c.1 return covariance and P8c.2 non-strict normal-use behavior. The older README contains stale forward-reference lifecycle wording; the implementation takes precedence here. Integration notes additionally refer to P8c.4g, P8c.4h, P8c.4f VariantProxy revisions and P8c.5a. The full post-patch workspace was not reconstructed or verified for this documentation task. No product code was changed.

Suggested repository location: `pub.lib.General/common/techbase/TECHBASE-PYTHON-README.md`. Consolidate or cross-reference the existing README when adopting this document to avoid maintaining conflicting specifications.

### Migration of existing nominal interfaces

Root interfaces explicitly select `AIcAbstractInterfaceMeta`; derived interfaces
explicitly declare `abstract=True`. Concrete implementations inherit the nominal
contract and provide compatible method signatures. A concrete immutable context
must be separate from its abstract service context contract. Generic implementations
bind the interface type parameters rather than relying on an unparameterized base.
The interval and UID registry contracts use nominal inheritance; registry snapshots
are exposed as `Sequence` rather than promising a mutable built-in list.

## Generic decorator annotation registry

`annotation.ais_annotation_registry.AIsAnnotationRegistry` stores declared metadata
for classes and functions without modifying them. Register an annotation in its
decorator and return the original target. Lookup uses the exact annotation type;
there is no inherited lookup. Duplicate declarations of the same type are rejected.
The registry uses weak keys and strong annotation values, with synchronized API
operations and immutable snapshots. Targets must use identity equality and hashing
and support weak references. For methods, register and query the underlying function,
not a transient bound method. Annotation values must not retain their targets directly
or indirectly. This generic API does not resolve application metadata or implement
application-specific inheritance. Repeatable annotations are not yet supported.
