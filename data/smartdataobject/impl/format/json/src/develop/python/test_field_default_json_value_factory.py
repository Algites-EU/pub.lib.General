"""JSON field default regression through the normal SDO format provider."""
from eu.algites.lib.data.dataobject.aic_field_default_value_factory_context import AIcFieldDefaultValueFactoryContext
from decimal import InvalidOperation
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.aia_data_object_field_default import AIaDataObjectFieldDefault
from eu.algites.lib.data.dataobject.ain_data_object_field_default_kind import AInDataObjectFieldDefaultKind
from eu.algites.lib.data.dataobject.aii_field_default_json_value_factory import AIiFieldDefaultJsonValueFactory
from eu.algites.lib.data.dataobject.aii_field_default_value_deserialization_factory import AIiFieldDefaultValueDeserializationFactory
from eu.algites.lib.data.dataobject.aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aii_field_default_deserialization_binding_registry_factory import AIiFieldDefaultDeserializationBindingRegistryFactory
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry
from eu.algites.lib.data.smartdataobject.impl.format.json.aic_field_default_json_value_factory import AIcFieldDefaultJsonValueFactory
from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_format_binding_provider_factory import AIcJsonFormatBindingProviderFactory
from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_format_binding_provider import AIcJsonFormatBindingProvider, _Unmarshaller
from eu.algites.lib.factory.cpdiscovery.aia_category_provider_factory_definition import AIaCategoryProviderFactoryDefinition
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry


class Nested(AIiDataObject):
    @AIaDataObjectField(dataFieldName='Count')
    def getCount(self) -> int: ...


class Settings(AIiDataObject):
    @AIaDataObjectField(dataFieldName='Name')
    def getName(self) -> str: ...
    @AIaDataObjectField(dataFieldName='Enabled')
    def getEnabled(self) -> bool: ...
    @AIaDataObjectField(dataFieldName='Nested')
    def getNested(self) -> Nested: ...


class NestedProxy(AIcSmartDataObjectProxy, Nested):
    def getCount(self) -> int: return self._getReadOnlyEffectiveField('Count')


class SettingsProxy(AIcSmartDataObjectProxy, Settings):
    def getName(self) -> str: return self._getReadOnlyEffectiveField('Name')
    def getEnabled(self) -> bool: return self._getReadOnlyEffectiveField('Enabled')
    def getNested(self) -> Nested: return self._getReadOnlyEffectiveField('Nested')


@AIaSmartDataObjectImplementationBinding(readContracts=(Nested,))
class NestedSdo(AIcTypedSmartDataObject, Nested):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)
        self._sdo_read_only_proxy = NestedProxy(self)

    def getCount(self) -> int: return self.get_EffectiveField('Count')


@AIaSmartDataObjectImplementationBinding(readContracts=(Settings,))
class SettingsSdo(AIcTypedSmartDataObject, Settings):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)
        self._sdo_read_only_proxy = SettingsProxy(self)

    def getName(self) -> str: return self.get_EffectiveField('Name')
    def getEnabled(self) -> bool: return self.get_EffectiveField('Enabled')
    def getNested(self) -> Nested: return self.get_EffectiveField('Nested')


def test_json_default_through_cpdiscovery():
    @category_provider_factory(provider_id='test-bindings', categories=('default',))
    class TestBindings(AIiFieldDefaultDeserializationBindingRegistryFactory):
        def get_implementation_interface_type(self) -> type[AIcSmartDataObjectBindingRegistry]: return AIcSmartDataObjectBindingRegistry
        def get_context_interface_type(self) -> type[AIiFieldDefaultValueFactoryContext]: return AIiFieldDefaultValueFactoryContext
        def create_instance(self, category: str, context: AIiFieldDefaultValueFactoryContext) -> AIcSmartDataObjectBindingRegistry:
            assert context.getExpectedType() is Settings
            if context.getDefaultArguments() == ('{}',):
                AIsSmartDataObjectMetadataRegistry.forType(CyclicHolder)
            return AIcSmartDataObjectBindingRegistry.builder().register(SettingsSdo).register(NestedSdo).build()

    class ObservedCodec(AIcJsonFormatBindingProvider):
        calls = 0
        def createUnmarshaller(self) -> _Unmarshaller:
            self.calls += 1
            return super().createUnmarshaller()

    @category_provider_factory(provider_id='algites-json', categories=('JSON',))
    class ObservedJsonProvider(AIcJsonFormatBindingProviderFactory):
        def __init__(self, aMapping=None):
            self._provider = ObservedCodec()

    locProvider = ObservedJsonProvider()
    locDiscovery = AIcCategoryProviderRegistry()
    locFactory = AIcFieldDefaultJsonValueFactory()
    locDiscovery.register_factories('test', (locProvider, locFactory, TestBindings()))
    locPriorRegistry = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(locDiscovery)
    try:
        locJson = '{"Name":"Standard","Enabled":true,"Nested":{"Count":3}}'

        class Holder(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField()
            @AIaDataObjectFieldDefault(
                kind=AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
                default_value_factory=AIaCategoryProviderFactoryDefinition(AIiFieldDefaultJsonValueFactory, 'json'),
                default_arguments=(locJson,))
            def getSettings(self) -> Settings: return self.get_EffectiveField('Settings')

        class GeneralHolder(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField()
            @AIaDataObjectFieldDefault(
                default_value_factory=AIaCategoryProviderFactoryDefinition(AIiFieldDefaultValueDeserializationFactory, 'json'),
                default_arguments=(locJson,))
            def getSettings(self) -> Settings: return self.get_EffectiveField('Settings')

        class InvalidHolder(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField()
            @AIaDataObjectFieldDefault(
                default_value_factory=AIaCategoryProviderFactoryDefinition(AIiFieldDefaultJsonValueFactory, 'json'),
                default_arguments=('{"Unknown":1}',))
            def getSettings(self) -> Settings: return self.get_EffectiveField('Settings')

        class CyclicHolder(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField()
            @AIaDataObjectFieldDefault(
                default_value_factory=AIaCategoryProviderFactoryDefinition(AIiFieldDefaultJsonValueFactory, 'json'),
                default_arguments=('{}',))
            def getSettings(self) -> Settings: return self.get_EffectiveField('Settings')

        for _ in range(2):
            try:
                AIsSmartDataObjectMetadataRegistry.forType(CyclicHolder)
            except ValueError as locError:
                locCause = locError
                while locCause is not None and 'Cyclic SDO metadata initialization' not in str(locCause):
                    locCause = locCause.__cause__
                assert locCause is not None
            else:
                raise AssertionError('Cyclic metadata initialization accepted')

        locValue = AIsSmartDataObjectMetadataRegistry.forType(Holder).getField('Settings').getDefault().getValue()
        assert isinstance(locValue, SettingsProxy)
        assert locValue.getName() == 'Standard' and locValue.getEnabled() is True
        assert isinstance(locValue.getNested(), NestedProxy) and locValue.getNested().getCount() == 3
        assert Holder().getSettings() is locValue and Holder().getSettings() is locValue
        assert not Holder().isRawFieldPresent('Settings')
        assert locProvider._provider.calls == 1
        locCalls = locProvider._provider.calls
        locGeneral = AIsSmartDataObjectMetadataRegistry.forType(GeneralHolder).getField('Settings').getDefault().getValue()
        assert locGeneral.getName() == 'Standard' and GeneralHolder().getSettings() is None
        assert locProvider._provider.calls == locCalls + 1

        try:
            AIsSmartDataObjectMetadataRegistry.forType(InvalidHolder)
        except ValueError as locError:
            assert 'InvalidHolder.Settings' in str(locError)
        else:
            raise AssertionError('Invalid default accepted at metadata loading')

        for locText in ('{', '[]', 'null', '{"Name":"a","Name":"b"}', '{"Nested":{"Count":"bad"}}'):
            try:
                locFactory.create_instance('json', AIcFieldDefaultValueFactoryContext(Settings, (locText,)))
            except (ValueError, InvalidOperation):
                pass
            else:
                raise AssertionError(f'Invalid JSON accepted: {locText}')
        locDiscovery.unregister_factories('test')
        locDiscovery.register_factories('no-bindings', (locProvider, locFactory))
        try:
            locFactory.create_instance('json', AIcFieldDefaultValueFactoryContext(Settings, (locJson,)))
        except Exception as locError:
            from eu.algites.lib.factory.cpdiscovery.aix_category_provider_unavailable_exception import AIxCategoryProviderUnavailableException
            assert isinstance(locError, AIxCategoryProviderUnavailableException)
        else:
            raise AssertionError('Missing explicit SDO bindings accepted')
    finally:
        AIsCategoryProviderDiscovery.set_registry(locPriorRegistry)
