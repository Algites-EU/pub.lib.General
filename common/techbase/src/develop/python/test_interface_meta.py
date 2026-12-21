from abc import abstractmethod
from enum import Enum
from unittest import TestCase
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta


class Contract(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def code(self) -> str: ...

    def render(self) -> str:
        return self.code()


class TestInterfaceMeta(TestCase):
    def test_nominal_contract(self):
        class Implementation(Contract):
            def code(self) -> str:
                return 'ok'
        assert Implementation().render() == 'ok'
        assert isinstance(Implementation(), Contract)


    def test_missing_method(self):
        with self.assertRaisesRegex(TypeError, 'unimplemented'):
            class Invalid(Contract):
                pass


    def test_abstract_class(self):
        class Intermediate(Contract, abstract=True):
            pass
        with self.assertRaises(TypeError):
            Intermediate()


    def test_enum_string(self):
        self._check_enum(str, 'ok')


    def test_enum_integer(self):
        self._check_enum(int, 1)


    def _check_enum(self, aScalar, aValue):
        class Item(Contract, aScalar, Enum, metaclass=AIcAbstractEnumMeta):
            A = aValue
            def code(self) -> str:
                return str(self.value)
        assert isinstance(Item.A, Contract)
        assert Item(aValue) is Item.A
        assert Item.A.render() == str(aValue)

    def test_invalid_enum(self):
        with self.assertRaisesRegex(TypeError, 'unimplemented'):
            class Invalid(Contract, Enum, metaclass=AIcAbstractEnumMeta):
                A = True


    def test_wrong_return(self):
        with self.assertRaisesRegex(TypeError, 'return'):
            class Invalid(Contract):
                def code(self) -> int:
                    return 1


    def test_wrong_parameter(self):
        with self.assertRaisesRegex(TypeError, 'parameter count'):
            class Invalid(Contract):
                def code(self, aValue: str) -> str:
                    return aValue


    def test_wrong_kind(self):
        with self.assertRaisesRegex(TypeError, 'method kind'):
            class Invalid(Contract):
                @staticmethod
                def code() -> str:
                    return 'ok'


    def test_forward_annotation(self):
        class Base(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def create(self) -> 'str': ...
        with self.assertRaisesRegex(TypeError, 'return'):
            class Implementation(Base):
                def create(self) -> 'int':
                    return 1


    def test_covariant_return(self):
        class Base(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def create(self) -> object: ...
        class Implementation(Base):
            def create(self) -> str:
                return 'ok'
        assert Implementation().create() == 'ok'


    def test_parameter_type_and_name(self):
        class Base(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @abstractmethod
            def process(self, aValue: str) -> None: ...
        with self.assertRaisesRegex(TypeError, 'annotation'):
            class Invalid(Base):
                def process(self, aValue: int) -> None: pass
        with self.assertRaisesRegex(TypeError, 'parameter'):
            class InvalidName(Base):
                def process(self, aOther: str) -> None: pass


    def test_default_override_and_property(self):
        with self.assertRaisesRegex(TypeError, 'return'):
            class Invalid(Contract, abstract=True):
                def render(self) -> int: return 1
        class Base(metaclass=AIcAbstractInterfaceMeta, abstract=True):
            @property
            @abstractmethod
            def value(self) -> str: ...
        with self.assertRaisesRegex(TypeError, 'property'):
            class InvalidProperty(Base):
                value = 'wrong'


    def test_abstract_enum_base(self):
        class Base(Contract, Enum, metaclass=AIcAbstractEnumMeta, abstract=True):
            pass
        class Item(Base):
            A = 'a'
            def code(self) -> str: return self.value
        assert Item.A.render() == 'a'
        with self.assertRaisesRegex(TypeError, 'abstract enum'):
            class Invalid(Base, abstract=True):
                A = 'a'


def test_concrete_constructor_may_have_own_signature():
    from abc import abstractmethod
    from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

    class Contract(metaclass=AIcAbstractInterfaceMeta, abstract=True):
        @abstractmethod
        def __init__(self, aValue: int): ...

    class Implementation(Contract):
        def __init__(self, aName: str, aCount: int):
            self.name = aName
            self.count = aCount

    assert Implementation('item', 2).count == 2
