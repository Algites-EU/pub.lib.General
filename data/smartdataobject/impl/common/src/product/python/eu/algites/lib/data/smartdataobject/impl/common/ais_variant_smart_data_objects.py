"""Factory-discovered creation and explicit late materialization."""
from collections.abc import Mapping
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object_factory import AIiVariantSmartDataObjectFactory
from eu.algites.lib.data.smartdataobject.aicd_variant_smart_data_object_factory_context import AIcdVariantSmartDataObjectFactoryContext

class _GraphVisit(dict):
    pass


class AIsVariantSmartDataObjects:
    @staticmethod
    def create(aIdentity=None, aDelegate=None, aProviderId=None):
        registry = AIsCategoryProviderDiscovery._registry
        if registry is None: raise RuntimeError('No CPDiscovery registry configured')
        return registry.get_instance(AIiVariantSmartDataObjectFactory, AIiVariantSmartDataObjectFactory.CATEGORY,
                                     AIcdVariantSmartDataObjectFactoryContext(aIdentity, aDelegate), aProviderId)

    @staticmethod
    def fromData(aIdentity, aData, aRegistry, aProviderId=None):
        locVisited = _GraphVisit()
        locResult = AIsVariantSmartDataObjects._decode(aIdentity, aData, aRegistry, aProviderId, locVisited)
        AIsVariantSmartDataObjects._validateGraph(locVisited)
        return locResult

    @staticmethod
    def _decode(aIdentity, aData, aRegistry, aProviderId, visited):
        from .ais_smart_data_object_factory import _populate
        from eu.algites.lib.data.smartdataobject.aii_typed_smart_data_object import AIiTypedSmartDataObject
        from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity
        if not isinstance(aData, Mapping): raise TypeError('Variant root must be a mapping')
        original = aData
        if id(original) in visited:
            from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
            existing = visited[id(original)]
            if not isinstance(existing, AIiVariantSmartDataObject):
                raise ValueError("Incompatible graph target contracts")
            return existing
        aIdentity, aData = AIsVariantSmartDataObjects._unwrap(aIdentity, aData)
        binding = aRegistry.resolveSchemaBinding(aIdentity) if aIdentity is not None else None
        if binding is not None:
            obj = binding.getImplementationClass()()
            if not isinstance(obj, AIiTypedSmartDataObject): raise ValueError('Schema binding is not typed')
            result = AIsVariantSmartDataObjects.create(aIdentity, obj, aProviderId)
            visited[id(original)] = result
            if original is not aData: visited[id(aData)] = obj
            _populate(binding, aData, aRegistry, visited, obj)
            if not isinstance(visited, _GraphVisit) and not obj.is_DeeplyByEffectiveValuesValid():
                raise ValueError('Invalid materialized SDO')
            return result
        result = AIsVariantSmartDataObjects.create(aIdentity, None, aProviderId)
        visited[id(original)] = visited[id(aData)] = result
        def resolve(node):
            if isinstance(node, (Mapping, list)):
                if id(node) in visited: return visited[id(node)]
                if isinstance(node, Mapping):
                    return AIsVariantSmartDataObjects._decode(None, node, aRegistry, aProviderId, visited)
                items = []
                visited[id(node)] = items
                items.extend(resolve(item) for item in node)
                return items
            return node
        for key, value in aData.items(): result.setField(key, resolve(value))
        return result

    @staticmethod
    def _unwrap(aIdentity, aData):
        from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity
        if set(aData) == {'$algitesVariant'}:
            envelope = aData['$algitesVariant']
            if not isinstance(envelope, Mapping) or not isinstance(envelope.get('fields'), Mapping) or set(envelope) - {'fields', 'schemaId', 'schemaVersion', 'schemaUrl'}:
                raise ValueError('Invalid variant identity envelope')
            if 'schemaId' in envelope or 'schemaVersion' in envelope:
                if not isinstance(envelope.get('schemaId'), str) or type(envelope.get('schemaVersion')) is not int:
                    raise ValueError('Invalid variant schema identity')
                identity = AIcdDataObjectSchemaIdentity(envelope['schemaId'], envelope['schemaVersion'], envelope.get('schemaUrl', ''))
                if aIdentity is not None and aIdentity.versioned_schema_id != identity.versioned_schema_id:
                    raise ValueError('Conflicting variant schema identities')
                if aIdentity is None: aIdentity = identity
            aData = envelope['fields']
        return aIdentity, aData

    @staticmethod
    def materialize(aSource, aRegistry):
        from .ais_smart_data_object_data_tree import AIsSmartDataObjectDataTree
        if aSource.isTyped(): return aSource
        registry = aRegistry.snapshot()
        identity = aSource.getSchemaIdentity()
        if identity is None or registry.resolveSchemaBinding(identity) is None:
            raise ValueError('No registered typed binding for variant identity')
        visited = _GraphVisit()
        result = AIsVariantSmartDataObjects._decode(identity,
            AIsSmartDataObjectDataTree.toData(aSource, registry, _graph=True), registry, None, visited)
        AIsVariantSmartDataObjects._validateGraph(visited)
        return result

    @staticmethod
    def _validateGraph(aVisited):
        from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
        for value in aVisited.values():
            if isinstance(value, AIiVariantSmartDataObject) and value.isTyped() and not value.getTypedObject().is_DeeplyByEffectiveValuesValid():
                raise ValueError('Invalid materialized SDO')
