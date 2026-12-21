"""Semantic P5 regressions; also runnable by the standard unittest runner."""
from abc import ABC, abstractmethod
from collections.abc import Mapping, Sequence
from enum import Enum
from typing import Annotated, Any, Callable, Generic, Self, TypeVar
from unittest import TestCase
import gc
import weakref

from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.techbase.ais_type_compatibility_utils import AIsTypeCompatibilityUtils


class Animal:
    pass


class Dog(Animal):
    pass


class Cat(Animal):
    pass


T = TypeVar('T')
U = TypeVar('U')
Co = TypeVar('Co', covariant=True)
Contra = TypeVar('Contra', contravariant=True)
Bound = TypeVar('Bound', bound=Animal)
Choice = TypeVar('Choice', str, int)


class AIiProvider(Generic[T], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def provide(self) -> T: ...

    @abstractmethod
    def process(self, aValue: T) -> None: ...


class AIiListProvider(AIiProvider[list[U]], abstract=True):
    pass


class AIiCovariant(Generic[Co], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def get(self) -> Co: ...


class AIiContravariant(Generic[Contra], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def accept(self, aValue: Contra) -> None: ...


class AIiBound(Generic[Bound], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    pass


class AIiChoice(Generic[Choice], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    pass


class TestGenericInterfaceContracts(TestCase):
    def test_multi_level_substitution(self):
        class AIcProvider(AIiListProvider[str]):
            def provide(self) -> list[str]:
                return ['ok']

            def process(self, aValue: list[str]) -> None:
                pass

        assert AIcProvider().provide() == ['ok']
        assert AIcProvider._algites_contract_state == 'VALIDATED'

    def test_wrong_specialized_return(self):
        with self.assertRaisesRegex(TypeError, 'return'):
            class AIcInvalid(AIiListProvider[str]):
                def provide(self) -> list[int]: return []
                def process(self, aValue: list[str]) -> None: pass

    def test_wrong_specialized_parameter(self):
        with self.assertRaisesRegex(TypeError, 'annotation for aValue'):
            class AIcInvalid(AIiProvider[str]):
                def provide(self) -> str: return ''
                def process(self, aValue: int) -> None: pass

    def test_generic_symbolic_override_and_non_generic_child(self):
        class AIcGeneric(AIiProvider[T]):
            def provide(self) -> T: raise NotImplementedError
            def process(self, aValue: T) -> None: pass

        class AIcChild(AIcGeneric[str]):
            pass

        assert AIcGeneric._algites_contract_state == 'VALIDATED'
        assert AIcChild._algites_contract_state == 'VALIDATED'
        AIcChild().process('ok')

    def test_matching_diamond(self):
        class AIiLeft(AIiProvider[str], abstract=True): pass
        class AIiRight(AIiProvider[str], abstract=True): pass

        class AIcBoth(AIiLeft, AIiRight):
            def provide(self) -> str: return 'ok'
            def process(self, aValue: str) -> None: pass

        assert AIcBoth().provide() == 'ok'

    def test_conflicting_diamond(self):
        class AIiLeft(AIiProvider[str], abstract=True): pass
        class AIiRight(AIiProvider[int], abstract=True): pass
        with self.assertRaisesRegex(TypeError, 'conflicting generic bindings'):
            class AIiBoth(AIiLeft, AIiRight, abstract=True): pass

    def test_bounds_and_constraints(self):
        class AIiValid(AIiBound[Dog], abstract=True): pass
        class AIiValidChoice(AIiChoice[int], abstract=True): pass
        assert AIiValid._algites_contract_state == 'VALIDATED'
        assert AIiValidChoice._algites_contract_state == 'VALIDATED'
        with self.assertRaisesRegex(TypeError, 'bound or constraints'):
            class AIiInvalid(AIiBound[str], abstract=True): pass
        with self.assertRaisesRegex(TypeError, 'bound or constraints'):
            class AIiInvalidChoice(AIiChoice[Dog], abstract=True): pass

    def test_nested_variance(self):
        locSubtype = AIsTypeCompatibilityUtils.is_subtype
        assert locSubtype(list[Dog], list[Animal]) is False
        assert locSubtype(list[Dog], Sequence[Animal]) is True
        assert locSubtype(Sequence[Dog], Sequence[Animal]) is True
        assert locSubtype(dict[str, Dog], Mapping[str, Animal]) is True
        assert locSubtype(dict[Dog, str], Mapping[Animal, str]) is False
        assert locSubtype(list[Sequence[Dog]], list[Sequence[Animal]]) is False
        assert locSubtype(Sequence[Sequence[Dog]], Sequence[Sequence[Animal]]) is True
        assert locSubtype(set[Dog], set[Animal]) is False
        assert locSubtype(frozenset[Dog], frozenset[Animal]) is True
        assert locSubtype(AIiCovariant[Dog], AIiCovariant[Animal]) is True
        assert locSubtype(AIiContravariant[Animal], AIiContravariant[Dog]) is True
        assert locSubtype(AIiContravariant[Dog], AIiContravariant[Animal]) is False

    def test_generic_nominal_projection(self):
        locSubtype = AIsTypeCompatibilityUtils.is_subtype
        assert locSubtype(AIiListProvider[str], AIiProvider[list[str]]) is True
        assert locSubtype(AIiListProvider[str], AIiProvider[list[int]]) is False

        class AIcDogs(AIiCovariant[Dog]):
            def get(self) -> Dog: return Dog()

        assert locSubtype(AIcDogs, AIiCovariant[Animal]) is True

    def test_covariant_returns_with_generics(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def animals(self) -> Sequence[Animal]: ...

        class AIcDogs(AIiBase):
            def animals(self) -> list[Dog]: return [Dog()]

        assert isinstance(AIcDogs().animals()[0], Dog)
        with self.assertRaisesRegex(TypeError, 'return'):
            class AIcInvalid(AIiBase):
                def animals(self) -> list[str]: return []

    def test_union_optional_tuple_and_annotated(self):
        locSubtype = AIsTypeCompatibilityUtils.is_subtype
        assert locSubtype(Dog | Cat, Animal | None) is True
        assert locSubtype(Dog | None, Animal) is False
        assert locSubtype(tuple[Dog, Cat], tuple[Animal, ...]) is True
        assert locSubtype(tuple[Dog, ...], tuple[Animal, Animal]) is False
        assert locSubtype(tuple[Dog, Cat], Sequence[Animal]) is True
        assert locSubtype(Annotated[Dog, 'note'], Animal) is True
        assert locSubtype(Sequence[Dog | None], Sequence[Animal | None]) is True

    def test_self(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def clone(self) -> Self: ...

        class AIcGood(AIiBase):
            def clone(self) -> Self: return self

        with self.assertRaisesRegex(TypeError, 'return'):
            class AIcBad(AIiBase):
                def clone(self) -> AIiBase: return self

        assert AIcGood().clone().__class__ is AIcGood

    def test_owner_scope_and_nested_forward_references(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            Value = Dog

            @abstractmethod
            def items(self) -> 'list[Value]': ...

        class AIcGood(AIiBase):
            Value = Animal
            def items(self) -> 'list[Dog]': return []

        assert AIcGood().items() == []
        with self.assertRaisesRegex(TypeError, 'return'):
            class AIcBad(AIiBase):
                Value = Animal
                def items(self) -> 'list[Value]': return []

    def test_deferred_until_name_exists(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> 'P5LateType': ...

        class AIcImplementation(AIiBase):
            def get(self) -> Dog: return Dog()

        assert AIcImplementation._algites_contract_state == 'PENDING'
        self.assertTrue(AIcImplementation.validate_interface_contracts(aRequireComplete=False))
        assert isinstance(AIcImplementation().get(), Dog)

        globals()['P5LateType'] = Animal
        try:
            assert isinstance(AIcImplementation().get(), Dog)
            assert AIcImplementation._algites_contract_state == 'VALIDATED'
        finally:
            del globals()['P5LateType']

    def test_deferred_mismatch_is_terminal(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> 'P5BadType': ...

        class AIcImplementation(AIiBase):
            def get(self) -> str: return 'bad'

        globals()['P5BadType'] = Animal
        try:
            with self.assertRaisesRegex(TypeError, 'return'):
                AIcImplementation()
            assert AIcImplementation._algites_contract_state == 'FAILED'
            with self.assertRaisesRegex(TypeError, 'return'):
                AIcImplementation.validate_interface_contracts()
        finally:
            del globals()['P5BadType']

    def test_deferred_generic_binding(self):
        class AIcImplementation(AIiProvider['LocalType']):
            def provide(self) -> Dog: return Dog()
            def process(self, aValue: Dog) -> None: pass

        assert AIcImplementation._algites_contract_state == 'PENDING'
        assert AIcImplementation.validate_interface_contracts(aLocalNamespace={'LocalType': Dog}) == []
        assert isinstance(AIcImplementation().provide(), Dog)

    def test_callable_and_any_compatibility(self):
        from collections.abc import Callable as AbcCallable
        from typing import Mapping as TypingMapping, ParamSpec
        locSubtype = AIsTypeCompatibilityUtils.is_subtype
        assert locSubtype(list[Any], list[Any]) is True
        assert locSubtype(list[Any], list[str]) is None
        assert locSubtype(Mapping[Any, bool], TypingMapping[Any, bool]) is True
        assert locSubtype(Mapping[Any, str], Mapping[Any, bool]) is False
        assert locSubtype(Callable[[], str], AbcCallable[[], str]) is True
        assert locSubtype(Callable[[Animal], Dog], Callable[[Dog], Animal]) is True
        assert locSubtype(Callable[[Dog], Animal], Callable[[Animal], Dog]) is False
        assert locSubtype(Callable[[str], int], Callable[[], int]) is False
        assert locSubtype(Callable[..., Dog], Callable[..., Animal]) is True
        assert locSubtype(Callable[..., Dog], Callable[[], Animal]) is None
        locP = ParamSpec('locP')
        assert locSubtype(Callable[locP, str], Callable[locP, str]) is None

    def test_callable_contract(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> Callable[[], str]: ...
            @abstractmethod
            def flags(self) -> Mapping[Any, bool]: ...

        class AIcImplementation(AIiBase):
            def get(self) -> Callable[[], str]: return lambda: 'ok'
            def flags(self) -> Mapping[Any, bool]: return {'ok': True}

        assert AIcImplementation().get()() == 'ok'
        assert AIcImplementation().flags() == {'ok': True}

    def test_generic_callable_contract(self):
        class AIiBase(Generic[T], metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> Callable[[T], T]: ...

        class AIcImplementation(AIiBase[str]):
            def get(self) -> Callable[[str], str]: return str.upper

        assert AIcImplementation().get()('ok') == 'OK'

    def test_enum_named_and_indexed_access_retry(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def value_type(self) -> 'P5EnumLateType': ...

        class AInItem(AIiBase, Enum, metaclass=AIcAbstractEnumMeta):
            A = 'a'
            def value_type(self) -> Dog: return Dog()

        assert AInItem._algites_contract_state == 'PENDING'
        for locAccess in (lambda: AInItem.A, lambda: AInItem['A'],
                          lambda: AInItem('a'), lambda: list(AInItem),
                          lambda: AInItem.__members__, lambda: list(reversed(AInItem))):
            locAccess()

        globals()['P5EnumLateType'] = Animal
        try:
            assert AInItem.A is AInItem('a') is AInItem['A']
            assert list(AInItem) == [AInItem.A]
            assert AInItem._algites_contract_state == 'VALIDATED'
        finally:
            del globals()['P5EnumLateType']

    def test_module_checkpoint(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> 'P5CheckpointType': ...

        class AIcImplementation(AIiBase):
            def get(self) -> Dog: return Dog()

        with self.assertRaisesRegex(TypeError, 'P5CheckpointType|pending interface contracts'):
            AIcAbstractInterfaceMeta.validate_pending_interface_contracts(aModule=__name__)
        globals()['P5CheckpointType'] = Animal
        try:
            gc.collect()
            AIcAbstractInterfaceMeta.validate_pending_interface_contracts(aModule=__name__)
            assert AIcImplementation._algites_contract_state == 'VALIDATED'
        finally:
            del globals()['P5CheckpointType']

    def test_weak_pending_registry(self):
        def locCreate():
            class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
                @abstractmethod
                def get(self) -> 'P5NeverDeclared': ...

            class AIcImplementation(AIiBase):
                def get(self) -> Dog: return Dog()

            return weakref.ref(AIcImplementation)

        locRef = locCreate()
        gc.collect()
        assert locRef() is None

    def test_builtin_collection_subclass_projection(self):
        class AIcDogs(list[Dog]): pass
        class AIcList(list[T], Generic[T]): pass
        locSubtype = AIsTypeCompatibilityUtils.is_subtype
        assert locSubtype(AIcDogs, Sequence[Animal]) is True
        assert locSubtype(AIcList[Dog], Sequence[Animal]) is True
        assert locSubtype(AIcList[Dog], list[Animal]) is False

    def test_no_virtual_subclass_for_application_contracts(self):
        class AIiBase(ABC): pass
        class AIcUnrelated: pass
        AIiBase.register(AIcUnrelated)
        assert issubclass(AIcUnrelated, AIiBase)
        assert AIsTypeCompatibilityUtils.is_subtype(AIcUnrelated, AIiBase) is False

    def test_forward_reference_in_typevar_bound(self):
        locParam = TypeVar('locParam', bound='P5ForwardBound')

        class AIiBase(Generic[locParam], metaclass=AIcAbstractInterfaceMeta, abstract=True):
            pass

        class AIiChild(AIiBase[Dog], abstract=True):
            pass

        assert AIiChild._algites_contract_state == 'PENDING'
        globals()['P5ForwardBound'] = Animal
        try:
            assert AIiChild.validate_interface_contracts() == []
        finally:
            del globals()['P5ForwardBound']

    def test_future_annotations_as_in_generated_interfaces(self):
        locNamespace = dict(globals())
        exec("""from __future__ import annotations
class AIiFuture(Generic[T], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def provide(self) -> list[T]: ...
class AIcFuture(AIiFuture[Dog]):
    def provide(self) -> list[Dog]: return [Dog()]
""", locNamespace)
        assert isinstance(locNamespace['AIcFuture']().provide()[0], Dog)

    def test_generic_property_static_and_class_methods(self):
        class AIiBase(Generic[T], metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @property
            @abstractmethod
            def value(self) -> T: ...

            @staticmethod
            @abstractmethod
            def convert(aValue: T) -> T: ...

            @classmethod
            @abstractmethod
            def create(cls) -> T: ...

        class AIcGood(AIiBase[Dog]):
            @property
            def value(self) -> Dog: return Dog()

            @staticmethod
            def convert(aValue: Dog) -> Dog: return aValue

            @classmethod
            def create(cls) -> Dog: return Dog()

        assert isinstance(AIcGood().value, Dog)
        assert isinstance(AIcGood.convert(Dog()), Dog)
        assert isinstance(AIcGood.create(), Dog)
        with self.assertRaisesRegex(TypeError, 'return'):
            class AIcBad(AIcGood):
                @property
                def value(self) -> Animal: return Animal()

    def test_deferred_generic_diamond(self):
        class AIiLeft(AIiProvider['P5DiamondType'], abstract=True): pass
        class AIiRight(AIiProvider[Dog], abstract=True): pass

        class AIcBoth(AIiLeft, AIiRight):
            def provide(self) -> Dog: return Dog()
            def process(self, aValue: Dog) -> None: pass

        assert AIcBoth._algites_contract_state == 'PENDING'
        globals()['P5DiamondType'] = Dog
        try:
            assert isinstance(AIcBoth().provide(), Dog)
        finally:
            del globals()['P5DiamondType']

    def test_failed_class_remains_visible_to_checkpoint(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> 'P5CheckpointBadType': ...

        class AIcBad(AIiBase):
            def get(self) -> str: return 'bad'

        globals()['P5CheckpointBadType'] = Animal
        try:
            gc.collect()
            for locIndex in range(2):
                with self.assertRaisesRegex(TypeError, 'return'):
                    AIcAbstractInterfaceMeta.validate_pending_interface_contracts(aModule=__name__)
            assert AIcBad._algites_contract_state == 'FAILED'
        finally:
            del globals()['P5CheckpointBadType']

    def test_symbolic_constraint_propagation(self):
        locParam = TypeVar('locParam', str, int)
        class AIiIntermediate(AIiChoice[locParam], abstract=True): pass
        class AIiConcrete(AIiIntermediate[int], abstract=True): pass
        assert AIiConcrete._algites_contract_state == 'VALIDATED'
        assert AIsTypeCompatibilityUtils.is_subtype(locParam, str | int) is True

    def test_deferred_invalid_enum_is_terminal(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> 'P5EnumInvalidType': ...

        class AInItem(AIiBase, Enum, metaclass=AIcAbstractEnumMeta):
            A = 'a'
            def get(self) -> str: return 'bad'

        globals()['P5EnumInvalidType'] = Dog
        try:
            with self.assertRaisesRegex(TypeError, 'return'):
                locItem = AInItem['A']
            assert AInItem._algites_contract_state == 'FAILED'
            with self.assertRaisesRegex(TypeError, 'return'):
                locItem = AInItem.A
        finally:
            del globals()['P5EnumInvalidType']

    def test_recursive_validation_fails_without_exposing_instance(self):
        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> 'P5RecursiveType()': ...

        class AIcImplementation(AIiBase):
            def get(self) -> Dog: return Dog()

        def locRecursive():
            AIcImplementation.validate_interface_contracts()
            return Dog

        globals()['P5RecursiveType'] = locRecursive
        try:
            with self.assertRaisesRegex(TypeError, 'recursive interface validation'):
                AIcImplementation()
            assert AIcImplementation._algites_contract_state == 'FAILED'
        finally:
            del globals()['P5RecursiveType']

    def test_concurrent_first_use(self):
        from concurrent.futures import ThreadPoolExecutor

        class AIiBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def get(self) -> 'P5ConcurrentType': ...

        class AIcImplementation(AIiBase):
            def get(self) -> Dog: return Dog()

        globals()['P5ConcurrentType'] = Animal
        try:
            with ThreadPoolExecutor(max_workers=4) as locExecutor:
                locResults = list(locExecutor.map(lambda aIndex: AIcImplementation().get(), range(16)))
            assert all(isinstance(locItem, Dog) for locItem in locResults)
            assert AIcImplementation._algites_contract_state == 'VALIDATED'
        finally:
            del globals()['P5ConcurrentType']


def test_unresolved_annotation_without_lazy_import():
    from eu.algites.lib.common.techbase.ais_generic_type_utils import AIsGenericTypeUtils
    assert AIsGenericTypeUtils.resolve_annotation('list[Missing]', None, aGlobals={}) == 'list[Missing]'
    assert AIsGenericTypeUtils.resolve_annotation('list[int]', None, aGlobals={}) == list[int]


def test_covariant_generic_return_contracts_p8c1():
    from pytest import raises

    class Box(Generic[T]):
        pass

    class Labrador(Dog):
        pass

    class Contract(metaclass=AIcAbstractInterfaceMeta, abstract=True):
        @abstractmethod
        def get(self) -> Box[list[Animal]]: ...

    class Specialized(Contract, abstract=True):
        @abstractmethod
        def get(self) -> Box[list[Dog]]: ...

    class Implementation(Specialized):
        def get(self) -> Box[list[Labrador]]:
            return Box()

    assert isinstance(Implementation().get(), Box)
    with raises(TypeError, match='return'):
        class Wider(Specialized):
            def get(self) -> Box[list[Animal]]: return Box()
    with raises(TypeError, match='return'):
        class Unrelated(Specialized):
            def get(self) -> Box[list[Cat]]: return Box()

    class Consumer(metaclass=AIcAbstractInterfaceMeta, abstract=True):
        @abstractmethod
        def accept(self, aValue: Box[list[Animal]]) -> None: ...

    with raises(TypeError, match='aValue'):
        class NarrowConsumer(Consumer):
            def accept(self, aValue: Box[list[Dog]]) -> None: pass

    locSubtype = AIsTypeCompatibilityUtils.is_subtype
    assert locSubtype(Box[Dog], Box[Animal]) is False
    assert locSubtype(Box[Dog], Box[Animal], aCovariantReturn=True) is True
    assert locSubtype(AIiContravariant[Dog], AIiContravariant[Animal], aCovariantReturn=True) is True
    assert locSubtype(Callable[[Dog], Dog], Callable[[Animal], Animal], aCovariantReturn=True) is False



def test_covariant_return_projects_generic_ancestry():
    from pytest import raises

    class Base(Generic[T, U]): pass
    class Reordered(Base[U, T], Generic[T, U]): pass
    class Fixed(Reordered[str, T], Generic[T]): pass

    subtype = AIsTypeCompatibilityUtils.is_subtype
    expected = Base[Animal, str]
    for actual in (Base[Dog, str], Reordered[str, Dog], Fixed[Dog]):
        assert subtype(actual, expected, aCovariantReturn=True) is True
        assert subtype(actual, expected) is False
    assert subtype(Fixed[Animal], expected) is True
    assert subtype(Fixed[str], expected, aCovariantReturn=True) is False
    assert subtype(Base[Dog, str], Fixed[Animal], aCovariantReturn=True) is False
    assert subtype(Reordered[Dog, str], expected, aCovariantReturn=True) is False

    class Contract(metaclass=AIcAbstractInterfaceMeta, abstract=True):
        @abstractmethod
        def get(self) -> Base[Animal, str]: ...
        @abstractmethod
        def accept(self, aValue: Base[Animal, str]) -> None: ...

    class Implementation(Contract):
        def get(self) -> Fixed[Dog]: return Fixed()
        def accept(self, aValue: Base[Animal, str]) -> None: pass

    assert isinstance(Implementation().get(), Fixed)
    with raises(TypeError, match='return'):
        class BadReturn(Implementation):
            def get(self) -> Fixed[str]: return Fixed()
    with raises(TypeError, match='aValue'):
        class BadParameter(Implementation):
            def accept(self, aValue: Fixed[Dog]) -> None: pass
