"""Format-independent typed SmartDataObject to ordered data-tree conversion."""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from .wire_format import current_format
from collections.abc import Mapping
from enum import Enum
from decimal import Decimal
from typing import Any
from .aic_smart_data_object import AIcSmartDataObject
from .ais_smart_data_object_choice import choice_contract, variant_fields, select_variant, is_transparent, transparent_field, select_transparent_variant
from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList

class AIsSmartDataObjectDataTree:
    """Convert SDO values into plain maps/sequences/scalars."""

    @staticmethod
    def variantEnvelope(aObject, aFields):
        from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
        if not isinstance(aObject, AIiVariantDataObject):
            return aFields
        identity = aObject.getSchemaIdentity()
        if identity is None and '$algitesVariant' not in aFields:
            return aFields
        envelope = {'fields': aFields}
        if identity is not None:
            envelope.update(schemaId=identity.schema_id, schemaVersion=identity.schema_version, schemaUrl=identity.schema_url)
        return {'$algitesVariant': envelope}

    @staticmethod
    def toVariantData(aObject, aRegistry):
        return AIsSmartDataObjectDataTree.variantEnvelope(aObject, AIsSmartDataObjectDataTree.toData(aObject, aRegistry))

    @staticmethod
    def toVariantValueData(aValue, aRegistry):
        from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
        if isinstance(aValue, AIiVariantValue.ScalarValue): return aValue.value.toWireValue()
        if isinstance(aValue, AIiVariantValue.ObjectValue): return AIsSmartDataObjectDataTree.toVariantData(aValue.value, aRegistry)
        if isinstance(aValue, AIiVariantValue.ListValue): return [AIsSmartDataObjectDataTree.toVariantValueData(item, aRegistry) for item in aValue.value]
        raise TypeError('Expected variant value')

    @staticmethod
    def toVariantWireData(aValue, aRegistry, aPreserve, aDeclaredObject=False):
        """Project variant data with optional codec-specific typed object leaves."""
        locData = AIsSmartDataObjectDataTree.toData(
            aValue, aRegistry, _preserve=aPreserve, _root=aDeclaredObject)
        return AIsSmartDataObjectDataTree.variantEnvelope(aValue, locData) if aDeclaredObject else locData

    @staticmethod
    def toData(aObject: AIcSmartDataObject, aRegistry: object, *, _graph=False, _preserve=None, _root=True) -> dict[str, Any]:
        """Serialize one root to data-field-name tree with cycle detection."""
        locMemo = {}
        def collection_or_composite(value, requested, owner, field, active):
            from typing import get_args, get_origin
            from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
            from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
            from .ais_smart_data_object_choice import variant_return_type
            if (isinstance(value, AIiMultiMappedList) and get_origin(requested) is AIiMultiMappedList
                    and current_format.get() != 'xml'):
                (contract,) = get_args(requested)
                binding = aRegistry.resolveBinding(contract, owner, field)
                implementation = binding.getImplementationClass()
                key_name = getattr(implementation, '__sdo_synthetic_key_accessor__', None)
                val_name = getattr(implementation, '__sdo_synthetic_value_accessor__', None)
                if key_name:
                    if id(value) in active: raise ValueError('Cyclic indexed map')
                    active.add(id(value))
                    try:
                        result = {}
                        for element in value:
                            if isinstance(element, AIcSmartDataObjectProxy):
                                element = element._getProxiedObject()
                            key = convert(getattr(element, key_name)(), active)
                            key = str(key).lower() if isinstance(key, bool) else str(key)
                            if key in result: raise ValueError('Duplicate indexed map key: ' + key)
                            if val_name:
                                val_type = variant_return_type(contract, getattr(contract, val_name))
                                result[key] = collection_or_composite(getattr(element, val_name)(), val_type, binding, field, active)
                            else:
                                result[key] = convert(element, active)
                        return result
                    finally:
                        active.remove(id(value))
            return convert(value, active)

        def convert(node: Any, active: set[int], root=False) -> Any:
            from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar
            from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
            if isinstance(node, AIiVariantValue): return convert(node.value, active)
            if isinstance(node, AIiVariantScalar):
                return node.toWireValue()
            if isinstance(node, Enum):
                if not callable(getattr(node, 'code', None)):
                    raise ValueError('Externally serialized enum must implement code(): ' + repr(type(node)))
                return str(node.code()) if isinstance(node.code(), AIcUri) else node.code()
            if isinstance(node, AIcUri):
                return str(node)
            if node is None or isinstance(node, (str, int, float, bool, Decimal)):
                return node
            if not root and _preserve is not None and isinstance(node, AIcSmartDataObject) and _preserve(node):
                return node
            if _graph and id(node) in locMemo: return locMemo[id(node)]
            if id(node) in active: raise ValueError('Cyclic SDO graph requires reference-aware profile')
            active.add(id(node))
            try:
                if isinstance(node, AIcSmartDataObject):
                    from .aic_variant_smart_data_object import AIcVariantSmartDataObject
                    owner = node.getTypedObject() if isinstance(node, AIcVariantSmartDataObject) and node.isTyped() else node
                    binding = aRegistry.getBinding(type(owner))
                    if binding is None and not isinstance(owner, AIcVariantSmartDataObject):
                        raise ValueError('Unregistered SDO implementation')
                    raw = node.getRawValues()
                    result = {}
                    if _graph:
                        locMemo[id(node)] = AIsSmartDataObjectDataTree.variantEnvelope(node, result)
                        if isinstance(node, AIcVariantSmartDataObject) and locMemo[id(node)] is result:
                            locMemo[id(node)] = {'$algitesVariant': {'fields': result}}
                    for field in owner._metadata().getFields():
                        semantic = field.getSemanticFieldName()
                        if semantic not in raw:
                            continue
                        locRaw = raw[semantic]
                        definition = field.getDefinition()
                        if not _graph and isinstance(locRaw, AIcVariantSmartDataObject) and definition.variant_schema_id_field:
                            def sibling(name):
                                for candidate in owner._metadata().getFields():
                                    if name in (candidate.getDataFieldName(), candidate.getSemanticFieldName()):
                                        return raw.get(candidate.getSemanticFieldName())
                                raise ValueError('Unknown variant schema sibling: ' + name)
                            schema_id = sibling(definition.variant_schema_id_field)
                            version = sibling(definition.variant_schema_version_field)
                            identity = locRaw.getSchemaIdentity()
                            if not isinstance(schema_id, str) or type(version) is not int or identity is not None and (identity.schema_id, identity.schema_version) != (schema_id, version):
                                raise ValueError('Conflicting or missing variant payload identity')
                            value = convert(locRaw, active, True)
                            if '$algitesVariant' in value: value = {'$algitesVariant': {'fields': value}}
                        else:
                            from .ais_smart_data_object_factory import resolve_effective_return_type
                            from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
                            if isinstance(locRaw, AIiMultiMappedList):
                                requested = resolve_effective_return_type(field, aRegistry, type(owner))
                                value = collection_or_composite(locRaw, requested, binding, semantic, active)
                            else:
                                value = convert(locRaw, active)
                        if field.isEmbedded(current_format.get()) and choice_contract(locRaw) is not None:
                            if not isinstance(value, dict) or not value:
                                raise ValueError('Embedded CHOICE must serialize as a nonempty object: ' + semantic)
                            members = value
                        else:
                            members = {field.getDataFieldName(): value}
                        if result.keys() & members.keys():
                            raise ValueError('Colliding embedded data fields')
                        result.update(members)
                    if _graph: return locMemo[id(node)]
                    return result if root else AIsSmartDataObjectDataTree.variantEnvelope(node, result)
                locContract = choice_contract(node)
                if locContract is not None:
                    if is_transparent(type(node)):
                        _, getter = transparent_field(type(node))
                        value = convert(getter(node), active)
                        if select_transparent_variant(locContract, value) is not type(node):
                            raise ValueError('Ambiguous transparent CHOICE alternative')
                        return value
                    result = {}
                    for definition, getter in variant_fields(type(node)):
                        locValue = getter(node)
                        if locValue is None:
                            if definition.presence is AInFieldPresenceKind.REQUIRED:
                                if not definition.allows_null:
                                    raise ValueError('Required CHOICE component is null: ' + definition.dataFieldName)
                                result[definition.dataFieldName] = None
                        else:
                            result[definition.dataFieldName] = convert(locValue, active)
                    if select_variant(locContract, result) is not type(node):
                        raise ValueError('Serialized CHOICE does not identify its actual variant')
                    return result
                if isinstance(node, Mapping):
                    if any(not isinstance(key, str) for key in node):
                        raise ValueError('Data object map keys must be strings')
                    result = {}
                    if _graph: locMemo[id(node)] = result
                    result.update((key, convert(item, active)) for key, item in node.items())
                    return result
                if isinstance(node, (list, tuple, AIiBoundedList, AIiBoundedSet)):
                    result = []
                    if _graph: locMemo[id(node)] = result
                    result.extend(convert(item, active) for item in node)
                    return result
                raise TypeError('Unsupported data tree value: ' + repr(type(node)))
            finally:
                active.remove(id(node))
        return convert(aObject, set(), _root)
