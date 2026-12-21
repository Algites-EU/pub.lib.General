"""Incremental, metadata-driven mutation of typed SDOs."""
from collections.abc import Mapping
from types import UnionType
from typing import Union, get_args, get_origin
import re

from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.set.aii_multi_mapped_set import AIiMultiMappedSet
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from .aic_smart_data_object import AIcSmartDataObject
from .aic_sdo_property_path_parser import AIcSdoPropertyPathParser
from .aii_sdo_property_path_assignment import AIiSdoPropertyPathAssignment
from .aic_sdo_resolved_key_definition import AIcSdoResolvedKeyDefinition
from .ais_smart_data_object_factory import _convert, resolve_effective_return_type


class AIcSdoPropertyPathValueAssigner:
    def __init__(self, aRegistry):
        self._registry = aRegistry.snapshot()

    def assign(self, aPath: str, aAssignment: AIiSdoPropertyPathAssignment) -> None:
        try:
            if not isinstance(aAssignment.getValue(), str):
                raise TypeError('Expected string value')
            self._write(aAssignment.getTarget(), AIcSdoPropertyPathParser.parse(aPath),
                        aAssignment.getValue())
        except Exception as error:
            raise ValueError(f'Cannot assign SDO path {aPath}: {error}') from error

    def assignAll(self, aAssignments: Mapping[str, AIiSdoPropertyPathAssignment]) -> None:
        for path, assignment in aAssignments.items():
            self.assign(path, assignment)

    def _binding(self, target):
        if not isinstance(target, AIcSmartDataObject):
            raise ValueError('Path does not refer to a mutable SDO')
        binding = self._registry.getBinding(type(target))
        if binding is None:
            raise ValueError('Unregistered SDO: ' + type(target).__name__)
        return binding

    @staticmethod
    def _field(owner, name):
        field = owner.getMetadata().getField(name)
        if field is None:
            raise ValueError('Unknown semantic field: ' + name)
        return field

    @staticmethod
    def _unwrap(typ):
        if get_origin(typ) in (Union, UnionType):
            parts = [part for part in get_args(typ) if part is not type(None)]
            if len(parts) == 1:
                return parts[0]
        return typ

    def _type(self, owner, field):
        return self._unwrap(resolve_effective_return_type(
            field, self._registry, owner.getImplementationClass()))

    def _nested(self, typ, owner, name):
        if not isinstance(typ, type) or not issubclass(typ, AIiDataObject):
            raise ValueError('Not a nested SDO field: ' + name)
        return self._registry.resolveBinding(typ, owner, name)

    def _scalar(self, value, typ, owner, name):
        return _convert(value, typ, owner, name, self._registry, {})

    def _write(self, target, path, value):
        step, *tail = path
        owner = self._binding(target)
        name = step.field
        field = self._field(owner, name)
        typ = self._type(owner, field)
        raw = get_origin(typ) or typ
        is_list = isinstance(raw, type) and issubclass(raw, AIiBoundedList)
        is_set = isinstance(raw, type) and issubclass(raw, AIiBoundedSet)
        if step.selector is None:
            if not tail:
                if is_list or is_set:
                    raise ValueError('Collection needs a selector')
                target.set_RawField(name, self._scalar(value, typ, owner, name))
            elif target.isRawFieldPresent(name):
                self._write(target.getRawValue(name), tail, value)
            else:
                child = self._nested(typ, owner, name).getImplementationClass()()
                self._write(child, tail, value)
                target.set_RawField(name, child)
            return
        if not (is_list or is_set) or not get_args(typ):
            raise ValueError('Selector requires a typed bounded collection: ' + name)
        item_type = self._unwrap(get_args(typ)[0])
        indexed = issubclass(raw, (AIiMultiMappedList, AIiMultiMappedSet))
        items = target.get_OrCreateCollectionField(name, indexed)
        if items is None:
            raise ValueError('Collection is explicitly empty/null: ' + name)
        if indexed:
            if not tail:
                raise ValueError('Indexed item requires a child field')
            keys = field.getKeyDefinitions()
            if len(keys) != 1 or len(keys[0][1]) != 1:
                raise ValueError('Selector requires exactly one single-field schema key: ' + name)
            key_id, fields, required = keys[0]
            key_path = AIcSdoPropertyPathParser.parse(fields[0])
            item_binding = self._nested(item_type, owner, name)
            key_owner = item_binding
            for part in key_path[:-1]:
                key_owner = self._nested(self._type(key_owner, self._field(key_owner, part.field)),
                                         key_owner, part.field)
            key_name = key_path[-1].field
            key_type = self._type(key_owner, self._field(key_owner, key_name))
            typed_key = self._scalar(step.selector, key_type, key_owner, key_name)
            if tuple(tail) == key_path and self._scalar(value, key_type, key_owner, key_name) != typed_key:
                raise ValueError('Assignment changes the selected key: ' + name)
            matches = items.map_by_key_id(key_id).get(typed_key, ())
            if matches:
                if len(matches) != 1:
                    raise ValueError('Ambiguous collection key: ' + name)
                self._write(matches[0], tail, value)
            else:
                child = item_binding.getImplementationClass()()
                self._write(child, key_path, step.selector)
                self._write(child, tail, value)
                if AIcSdoResolvedKeyDefinition(key_id, fields, required).extract_key(child) != typed_key:
                    raise ValueError("Assignment changes the new item's selected key: " + name)
                if is_set:
                    size = len(items)
                    items.add(child)
                    if len(items) == size:
                        raise ValueError('Collection rejected new item: ' + name)
                else:
                    items.append(child)
            return
        if not is_list:
            raise ValueError('Unindexed sets do not have positions: ' + name)
        if not re.fullmatch(r'[0-9]+', step.selector):
            raise ValueError('Expected nonnegative list index')
        index = int(step.selector)
        if index > len(items):
            raise ValueError('List index would leave a gap: ' + str(index))
        if not tail:
            converted = self._scalar(value, item_type, owner, name)
            if index == len(items):
                items.append(converted)
            else:
                items[index] = converted
        elif index < len(items):
            self._write(items[index], tail, value)
        else:
            child = self._nested(item_type, owner, name).getImplementationClass()()
            self._write(child, tail, value)
            items.append(child)
