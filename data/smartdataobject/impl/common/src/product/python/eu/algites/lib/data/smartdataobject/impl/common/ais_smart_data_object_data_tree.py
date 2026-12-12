"""Format-independent typed SmartDataObject to ordered data-tree conversion."""
from __future__ import annotations
from collections.abc import Mapping
from enum import Enum
from decimal import Decimal
from typing import Any
from .aic_smart_data_object import AIcSmartDataObject
from .ais_smart_data_object_choice import choice_contract, variant_fields, select_variant
from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList

class AIsSmartDataObjectDataTree:
    """Convert SDO values into plain maps/sequences/scalars."""

    @staticmethod
    def toData(aObject: AIcSmartDataObject, aRegistry: object) -> dict[str, Any]:
        """Serialize one root to data-field-name tree with cycle detection."""
        def convert(node: Any, active: set[int]) -> Any:
            if isinstance(node, Enum):
                if not callable(getattr(node, 'code', None)):
                    raise ValueError('Externally serialized enum must implement code(): ' + repr(type(node)))
                return node.code()
            if node is None or isinstance(node, (str, int, float, bool, Decimal)):
                return node
            if id(node) in active: raise ValueError('Cyclic SDO graph requires reference-aware profile')
            active.add(id(node))
            try:
                if isinstance(node, AIcSmartDataObject):
                    binding = aRegistry.getBinding(type(node))
                    if binding is None: raise ValueError('Unregistered SDO implementation')
                    raw = node.getRawValues()
                    result = {}
                    for field in binding.getMetadata().getFields():
                        semantic = field.getSemanticFieldName()
                        if semantic not in raw:
                            continue
                        locRaw = raw[semantic]
                        value = convert(locRaw, active)
                        if field.getDefinition().embedded and choice_contract(locRaw) is not None:
                            if not isinstance(value, dict) or not value:
                                raise ValueError('Embedded CHOICE must serialize as a nonempty object: ' + semantic)
                            members = value
                        else:
                            members = {field.getDataFieldName(): value}
                        if result.keys() & members.keys():
                            raise ValueError('Colliding embedded data fields')
                        result.update(members)
                    return result
                locContract = choice_contract(node)
                if locContract is not None:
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
                    return {key: convert(item, active) for key, item in node.items()}
                if isinstance(node, (list, tuple, AIiBoundedList, AIiBoundedSet)):
                    return [convert(item, active) for item in node]
                raise TypeError('Unsupported data tree value: ' + repr(type(node)))
            finally:
                active.remove(id(node))
        return convert(aObject, set())
