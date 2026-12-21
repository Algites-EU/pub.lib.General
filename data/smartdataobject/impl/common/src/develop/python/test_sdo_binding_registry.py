"""Regressions for separate, inherited Python SDO implementation bindings."""
from __future__ import annotations

from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_field_implementation_binding import AIaSmartDataObjectFieldImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField


class Address(AIiDataObject):
    """Read-only address contract."""
    @AIaDataObjectField(dataFieldName='postal_code')
    def getPostalCode(self) -> str: ...


class Contact(AIiDataObject):
    """Second, unrelated read-only contract."""


@AIaSmartDataObjectImplementationBinding(readContracts=(Address,))
class AddressSDO(AIcTypedSmartDataObject, Address):
    """Generated-style concrete SDO implementation."""
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    def getPostalCode(self) -> str:
        return '100'


@AIaSmartDataObjectImplementationBinding(readContracts=(Contact,))
class CustomAddressSDO(AddressSDO, Contact):
    """Custom subclass contributing a second contract."""
    def getPostalCode(self) -> str:
        return '200'


class Person(AIiDataObject):
    """A contract with an SDO-valued field."""
    @AIaDataObjectField(dataFieldName='address')
    def getAddress(self) -> Address: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Person,))
class PersonSDO(AIcTypedSmartDataObject, Person):
    """Annotated concrete nested-implementation selection."""
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    @AIaSmartDataObjectFieldImplementationBinding(implementationClass=CustomAddressSDO)
    def getAddress(self) -> Address:
        return CustomAddressSDO()


def test_metadata_and_inherited_contracts() -> None:
    """Verify a subclass keeps the effective contract and getter metadata."""
    metadata = AIsSmartDataObjectMetadataRegistry.forType(CustomAddressSDO)
    assert len(metadata.getFields()) == 1
    assert metadata.getField('PostalCode').getDataFieldName() == 'postal_code'
    assert metadata.getField('PostalCode').getEffectiveGetter() is CustomAddressSDO.getPostalCode
    registry = (AIcSmartDataObjectBindingRegistry.builder()
                .register(AddressSDO).register(CustomAddressSDO).register(PersonSDO).build())
    assert len(registry.getBindingsForReadContract(Address)) == 2
    assert registry.getBinding(CustomAddressSDO).getDeclaredReadContracts() == frozenset({Contact})
    assert Address in registry.getBinding(CustomAddressSDO).getEffectiveReadContracts()
    assert registry.getBinding(PersonSDO).getFieldBinding('Address').getImplementationClassOverride() is CustomAddressSDO


def test_independent_registry_scope() -> None:
    """Ensure a separate registry does not inherit unrelated registrations."""
    registry = AIcSmartDataObjectBindingRegistry.builder().register(AddressSDO).build()
    assert len(registry.getBindingsForReadContract(Address)) == 1
    assert not registry.getBindingsForReadContract(Contact)


def test_empty_dataobject_implementation_is_valid():
    """Both metadata and bindings support schema types with no declared fields."""
    from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
    from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
    from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
    from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry
    from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
    from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject

    class AIigEmpty(AIiDataObject):
        """Schema-valid empty contract."""

    @AIaSmartDataObjectImplementationBinding(readContracts=(AIigEmpty,))
    class AIcEmpty(AIcTypedSmartDataObject, AIigEmpty):
        """No properties to store."""
        def __init__(self, aMapping=None):
            super().__init__(aMapping)


    assert AIsSmartDataObjectMetadataRegistry.forType(AIcEmpty).getFields() == ()
    registry = AIcSmartDataObjectBindingRegistry.builder().register(AIcEmpty).build()
    assert len(registry.getBindingsForReadContract(AIigEmpty)) == 1


def test_cpdiscovery_metadata_resolution_uses_one_cached_provider_per_factory():
    """One CPDiscovery factory instance serves multiple SDO types and stable metadata."""
    from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
    from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
    from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
    from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
    from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider_factory import AIiSmartDataObjectFormatBindingProviderFactory
    from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider import AIiSmartDataObjectFormatBindingProvider

    counts = {'create': 0, 'resolve': 0}
    class FormatMetadata:
        def getFormatId(self) -> str: return 'TEST'
        def getProviderId(self) -> str: return 'unit-test'
    class Provider(AIiSmartDataObjectFormatBindingProvider):
        def getFormatId(self) -> str: return 'TEST'
        def getProviderId(self) -> str: return 'unit-test'
        def resolveMetadata(self, aMetadata: object) -> object | None:
            counts['resolve'] += 1
            assert len(aMetadata.getFields()) == 1
            return FormatMetadata()
        def createMarshaller(self) -> object: return None
        def createUnmarshaller(self) -> object: return None

    @category_provider_factory(provider_id='unit-test', categories=('TEST',))
    class Factory(AIiSmartDataObjectFormatBindingProviderFactory):
        def __init__(self): self.provider = Provider()
        def get_implementation_interface_type(self) -> type[AIiSmartDataObjectFormatBindingProvider]: return AIiSmartDataObjectFormatBindingProvider
        def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]: return AIiCategoryProviderResolutionContext
        def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiSmartDataObjectFormatBindingProvider:
            counts['create'] += 1
            assert category == 'TEST' and context is None
            return self.provider

    registry = AIcCategoryProviderRegistry()
    Factory.validate_interface_contracts(aLocalNamespace=locals())
    factory = Factory()
    registry.register_factories('tests', (factory,))
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(registry)
    try:
        class First(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField(dataFieldName='first')
            def getFirst(self) -> str: return self.get_RawField('First')
        class Second(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField(dataFieldName='second')
            def getSecond(self) -> str: return self.get_RawField('Second')
        first = AIsSmartDataObjectMetadataRegistry.forType(First)
        assert first.getFormatBinding('TEST', 'unit-test') is not None
        for _ in range(20):
            assert AIsSmartDataObjectMetadataRegistry.forType(First) is first
        second = AIsSmartDataObjectMetadataRegistry.forType(Second)
        assert second.getFormatBinding('TEST', 'unit-test') is not None
        assert counts == {'create': 2, 'resolve': 2}
        assert registry.get_instance(AIiSmartDataObjectFormatBindingProviderFactory, 'TEST', None) is factory.provider
        assert registry.get_available_categories(AIiSmartDataObjectFormatBindingProviderFactory) == {'TEST'}
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_unconfigured_cpdiscovery_has_no_format_contributions():
    """Common SDO can exist without an installed optional format provider."""
    from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(None)
    try:
        class Neutral(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField()
            def getValue(self) -> str: return self.get_RawField('Value')
        metadata = AIsSmartDataObjectMetadataRegistry.forType(Neutral)
        assert metadata.getFormatBindings() == ()
        assert AIsSmartDataObjectMetadataRegistry.forType(Neutral) is metadata
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_concurrent_metadata_requests_use_one_cpdiscovery_snapshot():
    """Concurrent metadata creation uses the same selected factory provider."""
    from concurrent.futures import ThreadPoolExecutor
    from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
    from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
    registry = AIcCategoryProviderRegistry()
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(registry)
    try:
        classes = [type('ConcurrentSDO' + str(i), (AIcTypedSmartDataObject,), {"__init__": AIcSmartDataObject.__init__}) for i in range(20)]
        with ThreadPoolExecutor(max_workers=8) as executor:
            results = list(executor.map(AIsSmartDataObjectMetadataRegistry.forType, classes))
        assert len(results) == 20
        assert all(not result.getFormatBindings() for result in results)
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)
