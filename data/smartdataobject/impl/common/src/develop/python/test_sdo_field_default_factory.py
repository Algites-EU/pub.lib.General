"""Regression checks for standalone factory-backed defaults."""
from eu.algites.lib.data.dataobject.aic_field_default_value_factory_context import AIcFieldDefaultValueFactoryContext
from decimal import Decimal
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.factory.cpdiscovery.aia_category_provider_factory_definition import AIaCategoryProviderFactoryDefinition
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.aia_data_object_field_default import AIaDataObjectFieldDefault
from eu.algites.lib.data.dataobject.aii_field_default_scalar_value_factory import AIiFieldDefaultScalarValueFactory
from eu.algites.lib.data.dataobject.ain_data_object_field_default_kind import AInDataObjectFieldDefaultKind
from eu.algites.lib.data.smartdataobject.impl.common.aic_field_default_scalar_value_factory import AIcFieldDefaultScalarValueFactory

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject

def test_field_defaults():
    registry = AIcCategoryProviderRegistry()
    registry.register_factories('test', (AIcFieldDefaultScalarValueFactory(),))
    AIsCategoryProviderDiscovery.set_registry(registry)
    select = AIaCategoryProviderFactoryDefinition(AIiFieldDefaultScalarValueFactory)
    class SDO(AIcTypedSmartDataObject):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        @AIaDataObjectField(presence=__import__('eu.algites.lib.data.dataobject.ain_field_presence_kind', fromlist=['AInFieldPresenceKind']).AInFieldPresenceKind.REQUIRED, allows_null=False)
        @AIaDataObjectFieldDefault(default_value_factory=select, kind=AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT, default_arguments=('12345',))
        def getNumber(self) -> int: return self.get_EffectiveField('Number')

        @AIaDataObjectField(is_empty_allowed=True)
        @AIaDataObjectFieldDefault(default_value_factory=select, kind=AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_EMPTY, default_arguments=('a',))
        def getName(self) -> str: return self.get_EffectiveField('Name')

        @AIaDataObjectField()
        @AIaDataObjectFieldDefault(default_value_factory=select, kind=AInDataObjectFieldDefaultKind.CONSTRAINT_DEFAULT, default_arguments=('1.0',))
        def getFixed(self) -> Decimal: return self.get_EffectiveField('Fixed')

    v=SDO()
    assert v.getNumber() == 12345
    assert v.getRawValue('Number') is None and not v.isRawFieldPresent('Number')
    assert v.getName() is None
    v.set_EmptyField('Name')
    assert v.getName() == 'a'
    v.set_RawField('Name', '')
    assert v.getName() == ''
    v.set_RawField('Fixed', Decimal('1.00'))
    for fn in (lambda: v.set_RawField('Fixed', Decimal('2')), lambda: v.set_RawField('Fixed', None)):
        try: fn(); raise AssertionError('expected fixed violation')
        except ValueError: pass
    assert v.get_EffectiveNotPresentRequiredFields() == set()
    assert v.get_RawNotPresentRequiredFields() == {'Number'}
    AIsCategoryProviderDiscovery.set_registry(None)


def test_metadata_validates_declaration_only_and_reuses_typed_value():
    from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry
    registry = AIcCategoryProviderRegistry()
    registry.register_factories('test', (AIcFieldDefaultScalarValueFactory(),))
    AIsCategoryProviderDiscovery.set_registry(registry)
    select = AIaCategoryProviderFactoryDefinition(AIiFieldDefaultScalarValueFactory)
    try:
        class Valid(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField()
            @AIaDataObjectFieldDefault(default_value_factory=select, default_arguments=('12345678901234567890',))
            def getNumber(self) -> int:
                return self.get_EffectiveField('Number')

        locField = AIsSmartDataObjectMetadataRegistry.forType(Valid).getField('Number')
        assert locField.getDefault().getKind() is AInDataObjectFieldDefaultKind.DECLARATION_ONLY
        assert locField.getDefault().getValue() == 12345678901234567890
        assert Valid().getNumber() is None
        assert locField.getDefault() is AIsSmartDataObjectMetadataRegistry.forType(Valid).getField('Number').getDefault()

        class Invalid(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField()
            @AIaDataObjectFieldDefault(default_value_factory=select, default_arguments=('not-a-number',))
            def getNumber(self) -> int:
                return self.get_EffectiveField('Number')

        try:
            AIsSmartDataObjectMetadataRegistry.forType(Invalid)
        except ValueError as error:
            assert 'Invalid.Number' in str(error)
        else:
            raise AssertionError('Invalid default must fail during metadata loading')
    finally:
        AIsCategoryProviderDiscovery.set_registry(None)


def test_structured_factory_metadata_shares_read_only_collection():
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
    from eu.algites.lib.data.dataobject.aii_field_default_value_factory import AIiFieldDefaultValueFactory
    from eu.algites.lib.data.dataobject.aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext
    from eu.algites.lib.data.dataobject.aicd_field_default_value import AIcdFieldDefaultValue
    from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
    from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry

    class CollectionFactory(AIiFieldDefaultValueFactory, abstract=True):
        pass

    @category_provider_factory(provider_id='test', categories=('default',))
    class Factory(CollectionFactory):
        count = 0
        def get_implementation_interface_type(self) -> type[AIcdFieldDefaultValue]:
            return AIcdFieldDefaultValue
        def get_context_interface_type(self) -> type[AIiFieldDefaultValueFactoryContext]:
            return AIiFieldDefaultValueFactoryContext
        def create_instance(self, category: str, context: AIiFieldDefaultValueFactoryContext) -> AIcdFieldDefaultValue:
            self.count += 1
            assert context.getExpectedType() == AIiBoundedList[str]
            locValues = AIcBoundedList()
            for locCode in context.getDefaultArguments():
                locValues.add(locCode)
            return AIcdFieldDefaultValue(locValues)

    Factory.validate_interface_contracts(aLocalNamespace=locals())
    locFactory = Factory()
    registry = AIcCategoryProviderRegistry()
    registry.register_factories('test', (locFactory,))
    AIsCategoryProviderDiscovery.set_registry(registry)
    try:
        class Holder(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField(expected_type=AIiBoundedList[str])
            @AIaDataObjectFieldDefault(
                default_value_factory=AIaCategoryProviderFactoryDefinition(CollectionFactory),
                kind=AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
                default_arguments=('yaml', 'json'))
            def getKinds(self):
                return self.get_EffectiveField('Kinds')

        locValue = AIsSmartDataObjectMetadataRegistry.forType(Holder).getField('Kinds').getDefault().getValue()
        assert tuple(locValue) == ('yaml', 'json')
        assert Holder().getKinds() is locValue
        assert Holder().getKinds() is locValue
        assert locFactory.count == 1
        try:
            locValue.add('xml')
        except (RuntimeError, TypeError, NotImplementedError):
            pass
        else:
            raise AssertionError('Default collection must reject mutation')
        assert tuple(locValue) == ('yaml', 'json')
    finally:
        AIsCategoryProviderDiscovery.set_registry(None)


def test_boolean_lexical_conversion_and_enum_codes():
    from enum import Enum
    from eu.algites.lib.data.dataobject.aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext

    class BooleanCode(Enum):
        YES = True
        NO = False

        def code(self):
            return self.value

    class StringCode(Enum):
        ON = 'on'
        OFF = 'off'

        def code(self):
            return self.value

    factory = AIcFieldDefaultScalarValueFactory()

    def default_value(typ, text):
        return factory.create_instance('default', AIcFieldDefaultValueFactoryContext(typ, (text,))).value

    for text in ('1', 'on', 'oN', ' ON ', 'true', 'TRUE', 'yes', 'i', 'Ja', 'ano', 'si', 'oui', 'da', 'officer'):
        assert default_value(bool, text) is True, text
        assert default_value(BooleanCode, text) is BooleanCode.YES, text
    for text in ('0', 'off', 'oFf', ' OFF ', 'false', 'FALSE', 'f', 'no', 'Ne'):
        assert default_value(bool, text) is False, text
        assert default_value(BooleanCode, text) is BooleanCode.NO, text
    for typ, text in [(typ, text) for typ in (bool, BooleanCode)
                      for text in ('', ' ', 'x', '2', '10', '0abc', '?')] + [(StringCode, 'OFF')]:
        try:
            default_value(typ, text)
        except ValueError:
            pass
        else:
            raise AssertionError(f'Invalid default accepted: {typ}, {text!r}')
    assert default_value(StringCode, 'off') is StringCode.OFF


def test_collection_default_typed_read_only_metadata():
    from enum import Enum
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.data.dataobject.aii_field_default_collection_value_factory import AIiFieldDefaultCollectionValueFactory
    from eu.algites.lib.data.smartdataobject.impl.common.aic_field_default_collection_value_factory import AIcFieldDefaultCollectionValueFactory
    from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry

    class Kind(Enum):
        JSON = 'jsondefs'
        YAML = 'yamldefs'
        def code(self): return self.value

    registry = AIcCategoryProviderRegistry()
    registry.register_factories('test', (AIcFieldDefaultCollectionValueFactory(),))
    AIsCategoryProviderDiscovery.set_registry(registry)
    select = AIaCategoryProviderFactoryDefinition(AIiFieldDefaultCollectionValueFactory)
    try:
        class Sample(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField(expected_type=AIiBoundedList[Kind], allows_null=False)
            @AIaDataObjectFieldDefault(default_value_factory=select,
                kind=AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
                default_arguments=('yamldefs', 'jsondefs'))
            def getKinds(self): return self.get_EffectiveField('Kinds')

        class Invalid(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField(expected_type=AIiBoundedList[Kind])
            @AIaDataObjectFieldDefault(default_value_factory=select, default_arguments=('unknown',))
            def getKinds(self): return self.get_EffectiveField('Kinds')

        class Empty(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField(expected_type=AIiBoundedList[str])
            @AIaDataObjectFieldDefault(default_value_factory=select, default_arguments=())
            def getKinds(self): return self.get_EffectiveField('Kinds')

        locValue = Sample().getKinds()
        assert list(locValue) == [Kind.YAML, Kind.JSON]
        assert locValue is Sample().getKinds()
        assert not Sample().isRawFieldPresent('Kinds')
        try:
            locValue.append(Kind.JSON)
        except (TypeError, RuntimeError, ValueError):
            pass
        else:
            raise AssertionError('Default list must be read-only')
        assert list(AIsSmartDataObjectMetadataRegistry.forType(Empty).getField('Kinds').getDefault().getValue()) == []
        try:
            AIsSmartDataObjectMetadataRegistry.forType(Invalid)
        except ValueError:
            pass
        else:
            raise AssertionError('Invalid enum code must be rejected during metadata loading')
    finally:
        AIsCategoryProviderDiscovery.set_registry(None)
