"""Open and typed variants, atomic binding publication and late plugins."""
from concurrent.futures import ThreadPoolExecutor
from threading import Barrier
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.common.aic_standard_variant_smart_data_object_factory import AIcStandardVariantSmartDataObjectFactory
from eu.algites.lib.data.smartdataobject.impl.common.ais_variant_smart_data_objects import AIsVariantSmartDataObjects
from eu.algites.lib.data.smartdataobject.impl.common.ais_sdo_value_metadata import NULL_TYPE, Kind
from eu.algites.lib.data.smartdataobject.impl.common.ain_unmarshalling_dynamic_schema_handling_kind import AInUnmarshallingDynamicSchemaHandlingKind as Handling
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_data_tree import AIsSmartDataObjectDataTree


@AIaDataObjectJsonSchema('test.customer', 1)
class Customer(AIiDataObject):
    @AIaDataObjectField(dataFieldName='name', allows_null=False)
    def getName(self) -> str: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Customer,))
class CustomerSDO(AIcTypedSmartDataObject, Customer):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)
        self._sdo_read_only_proxy = AIcSmartDataObjectProxy(self)
    def getName(self) -> str: return self.get_EffectiveField('Name')


@AIaSmartDataObjectImplementationBinding(readContracts=(Customer,))
class OtherCustomerSDO(CustomerSDO):
    pass


def test_atomic_binding_publication():
    registry = AIcSmartDataObjectBindingRegistry.builder().build()
    original = registry.snapshot()
    barrier = Barrier(2)
    def register(cls, owner):
        barrier.wait()
        registry.registerAll((cls,), owner)
    with ThreadPoolExecutor(2) as pool:
        first = pool.submit(register, CustomerSDO, 'plugin1')
        second = pool.submit(register, OtherCustomerSDO, 'plugin2')
        first.result()
        second.result()
    identity = AIcdDataObjectSchemaIdentity('test.customer', 1, 'alternate-url')
    assert len(registry.getBindingsForSchema(identity)) == 2
    assert original.getBindingsForSchema(identity) == ()
    try: registry.resolveSchemaBinding(identity)
    except ValueError: pass
    else: raise AssertionError('Ambiguous schema accepted')
    registry.registerAll((CustomerSDO,), 'plugin3')
    registry.unregister('plugin1')
    registry.unregister('plugin2')
    assert registry.resolveSchemaBinding(identity).getImplementationClass() is CustomerSDO
    try: registry.registerAll((OtherCustomerSDO, str))
    except (TypeError, ValueError): pass
    else: raise AssertionError('Invalid batch accepted')
    assert len(registry.getBindings()) == 1
    registry.unregister('plugin3')
    assert registry.resolveSchemaBinding(identity) is None


def test_late_materialization_and_variant_metadata():
    discovery = AIcCategoryProviderRegistry()
    discovery.register_factories('tests', (AIcStandardVariantSmartDataObjectFactory(),))
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(discovery)
    try:
        registry = AIcSmartDataObjectBindingRegistry.builder().build()
        identity = AIcdDataObjectSchemaIdentity('test.customer', 1)
        pinned = Handling.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION.selectRegistry(registry)
        fresh = Handling.SCHEMA_BINDING_ALWAYS_FRESH.selectRegistry(registry)
        variant = AIsVariantSmartDataObjects.fromData(identity, {'name': 'Ada'}, pinned)
        assert not variant.isTyped()
        registry.register(CustomerSDO)
        assert pinned.resolveSchemaBinding(identity) is None
        assert fresh.resolveSchemaBinding(identity) is not None
        typed = AIsVariantSmartDataObjects.materialize(variant, registry)
        assert typed.isTyped() and typed.getTypedObject().getName() == 'Ada'
        assert not variant.isTyped()
        assert variant.getTypedObject() is None
        assert variant.getReadOnlyProxy().getTypedObject() is None
        proxy = typed.getReadOnlyProxy()
        assert proxy is typed.getReadOnlyProxy()
        locDelegate = typed.getTypedObject()
        assert isinstance(locDelegate, CustomerSDO)
        assert proxy.getTypedObject() is locDelegate.getReadOnlyProxy()
        assert proxy.getTypedObject() is not typed.getTypedObject()
        typed.setField('Name', 'Grace')
        assert typed.getTypedObject().getName() == 'Grace'
        clone = typed.deepClone()
        clone.setField('Name', 'Lin')
        assert typed.getTypedObject().getName() == 'Grace'
        assert clone.getTypedObject().getName() == 'Lin'
        assert typed._metadata().getField('Name').getSpecificValueMetadata(None) is NULL_TYPE
        variant.setField('null', None)
        assert variant.isRawFieldPresent('null') and not variant.isRawFieldPresent('absent')
        live = variant._metadata()
        variant.setField('Nested', AIsVariantSmartDataObjects.fromData(None, {'x': [None, 'a', 1]}, registry))
        assert live.getField('Nested').getSpecificValueMetadata(variant.getRawValue('Nested')).getKind() is Kind.DYNAMIC_OBJECT
        assert list(variant.getReadOnlyProxy().getRawValue('Nested').getRawValue('x')) == [None, 'a', 1]
        assert AIsSmartDataObjectDataTree.toData(variant, registry)['Nested'] == {'x': [None, 'a', 1]}
        assert variant.deepClone().getSchemaIdentity() == identity
        assert AIsVariantSmartDataObjects.fromData(identity, {'name': 'new'}, fresh).isTyped()
        import pytest
        with pytest.raises(ValueError):
            AIsVariantSmartDataObjects.fromData(identity, {'unknown': 'invalid'}, fresh)
        registry.register(OtherCustomerSDO)
        with pytest.raises(ValueError):
            AIsVariantSmartDataObjects.fromData(identity, {'name': 'new'}, fresh)
        assert not variant.isTyped()
        # A separate registry remains independent of the ambiguous registry.
        registry = AIcSmartDataObjectBindingRegistry.builder().build()
        registry.register(CustomerSDO)
        try: AIsVariantSmartDataObjects.materialize(variant, registry)
        except ValueError: pass
        else: raise AssertionError('Invalid materialization must fail')
        assert variant.isRawFieldPresent('null')
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_sibling_variant_identity_is_order_independent_and_transparent():
    from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
    from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_factory import AIsSmartDataObjectFactory

    class Envelope(AIiDataObject):
        @AIaDataObjectField(dataFieldName='SchemaId')
        def getSchemaId(self) -> str: ...
        @AIaDataObjectField(dataFieldName='SchemaVersion')
        def getSchemaVersion(self) -> int: ...
        @AIaDataObjectField(dataFieldName='Payload', variant_schema_id_field='SchemaId',
                            variant_schema_version_field='SchemaVersion')
        def getPayload(self) -> AIiVariantDataObject: ...

    @AIaSmartDataObjectImplementationBinding(readContracts=(Envelope,))
    class EnvelopeSDO(AIcTypedSmartDataObject, Envelope):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)
            self._sdo_read_only_proxy = AIcSmartDataObjectProxy(self)
        def getSchemaId(self) -> str: return self.get_EffectiveField('SchemaId')
        def getSchemaVersion(self) -> int: return self.get_EffectiveField('SchemaVersion')
        def getPayload(self) -> AIiVariantDataObject: return self.get_EffectiveField('Payload')

    discovery = AIcCategoryProviderRegistry()
    discovery.register_factories('tests', (AIcStandardVariantSmartDataObjectFactory(),))
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(discovery)
    try:
        registry = AIcSmartDataObjectBindingRegistry.builder().build()
        registry.register(EnvelopeSDO)
        registry.register(CustomerSDO)
        data = {'Payload': {'name': 'Ada'}, 'SchemaId': 'test.customer', 'SchemaVersion': 1}
        envelope = AIsSmartDataObjectFactory.fromData(Envelope, data, registry)
        assert envelope.getPayload().isTyped()
        assert AIsSmartDataObjectDataTree.toData(envelope, registry) == data
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_graph_materialization():
    from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
    import pytest

    @AIaDataObjectJsonSchema('test.graph', 1)
    class Graph(AIiDataObject):
        @AIaDataObjectField(dataFieldName='left')
        def getLeft(self) -> AIiVariantDataObject: ...
        @AIaDataObjectField(dataFieldName='right')
        def getRight(self) -> AIiVariantDataObject: ...

    @AIaSmartDataObjectImplementationBinding(readContracts=(Graph,))
    class GraphSDO(AIcTypedSmartDataObject, Graph):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)
            self._sdo_read_only_proxy = AIcSmartDataObjectProxy(self)
        def getLeft(self) -> AIiVariantDataObject: return self.get_EffectiveField('Left')
        def getRight(self) -> AIiVariantDataObject: return self.get_EffectiveField('Right')

    discovery = AIcCategoryProviderRegistry()
    discovery.register_factories('tests', (AIcStandardVariantSmartDataObjectFactory(),))
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(discovery)
    try:
        registry = AIcSmartDataObjectBindingRegistry.builder().build()
        identity = AIcdDataObjectSchemaIdentity('test.graph', 1)
        root = AIsVariantSmartDataObjects.create(identity)
        child = AIsVariantSmartDataObjects.create(identity)
        root.setField('left', child)
        root.setField('right', child)
        child.setField('left', root)
        child.setField('right', child)
        registry.register(GraphSDO)
        result = AIsVariantSmartDataObjects.materialize(root, registry)
        typed = result.getTypedObject()
        nested = typed.getLeft()
        assert nested is typed.getRight()
        assert nested.getTypedObject().getLeft() is result
        assert nested.getTypedObject().getRight() is nested
        assert not root.isTyped() and root.getRawValue('left') is child
        locData = AIsSmartDataObjectDataTree.toData(root, registry, _graph=True)
        locDecoded = AIsVariantSmartDataObjects.fromData(identity, locData, registry)
        assert locDecoded.getTypedObject().getLeft().getTypedObject().getLeft() is locDecoded
        assert locDecoded.getTypedObject().getLeft() is locDecoded.getTypedObject().getRight()
        with pytest.raises(ValueError, match='Cyclic'):
            AIsSmartDataObjectDataTree.toData(result, registry)
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_typed_variant_envelope():
    import pytest
    from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_factory import AIsSmartDataObjectFactory
    registry = AIcSmartDataObjectBindingRegistry.builder().build()
    registry.register(CustomerSDO)
    fields = {'name': 'Ada'}
    for identity in ({}, {'schemaId': 'test.customer', 'schemaVersion': 1}):
        data = {'$algitesVariant': {'fields': fields, **identity}}
        result = AIsSmartDataObjectFactory.fromData(Customer, data, registry)
        assert isinstance(result, CustomerSDO)
        assert result.getName() == 'Ada'
    with pytest.raises(ValueError):
        AIsSmartDataObjectFactory.fromData(Customer, {'$algitesVariant': {
            'fields': fields, 'schemaId': 'test.other', 'schemaVersion': 1}}, registry)
    assert fields == {'name': 'Ada'}
