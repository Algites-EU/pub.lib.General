"""Format-neutral SDO factory, selecting implementations only from binding registry."""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from .wire_format import current_format
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.set.aii_multi_mapped_set import AIiMultiMappedSet
from collections.abc import Mapping
from decimal import Decimal
from enum import Enum
from importlib import import_module
import re
from typing import Any, get_args, get_origin, get_type_hints, Union
from types import UnionType
from .ais_smart_data_object_choice import (choice_variants, choice_names, select_variant, variant_fields,
                                           variant_return_type, declared_type_namespace, transparent_field, select_transparent_variant)

from .aic_smart_data_object import AIcSmartDataObject
from .aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry

def resolve_effective_return_type(field: Any, registry: AIcSmartDataObjectBindingRegistry,
                                  aOwnerType: type | None = None) -> Any:
    """Resolve generated forward annotations against registered SDO contracts.

    Codegen keeps nested contracts behind TYPE_CHECKING to avoid circular
    imports. The owning purpose-scoped registry supplies the concrete types
    when unmarshalling; never guess a type from an unqualified field name.
    """
    raw = field.getEffectiveReturnType()
    if not isinstance(raw, str):
        return raw
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
    from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar
    from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
    from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
    from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
    known: dict[str, type] = {
        'AIiVariantSmartDataObject': AIiVariantSmartDataObject,
        'AIiVariantScalar': AIiVariantScalar,
        'AIiVariantDataObject': AIiVariantDataObject,
        'AIiVariantValue': AIiVariantValue,
        'AIiBoundedList': AIiBoundedList,
        'AIiBoundedSet': AIiBoundedSet,
        'AIiMultiMappedSet': AIiMultiMappedSet,
        'AIiMultiMappedList': AIiMultiMappedList,
    }
    ambiguous: set[str] = set()
    # The Defs emitter declares enum imports explicitly on read contracts.
    # Setter-oriented generated implementations omit these imports to avoid
    # cycles, and may override the original typed getter without an annotation.
    # Resolve only named, declared scalar types; never infer an enum from data.
    referenced = frozenset(re.findall(r'\b[A-Za-z_]\w*\b', raw))
    for binding in registry.getBindings():
        for candidate in binding.getImplementationClass().__mro__:
            if candidate is object:
                continue
            previous = known.get(candidate.__name__)
            if previous is not None and previous is not candidate:
                ambiguous.add(candidate.__name__)
            else:
                known[candidate.__name__] = candidate
            declarations = candidate.__dict__.get('__xml_scalar_type_imports__', {})
            if not isinstance(declarations, dict):
                raise TypeError('Invalid generated XML scalar type declarations')
            for qualified in declarations.values():
                module_name, separator, class_name = qualified.partition(':')
                if class_name not in referenced:
                    continue
                if not separator or not module_name or not class_name:
                    raise ValueError('Invalid generated scalar import: ' + repr(qualified))
                enum_type = getattr(import_module(module_name), class_name)
                if not isinstance(enum_type, type) or not issubclass(enum_type, Enum):
                    raise TypeError('Generated scalar type is not an enum: ' + qualified)
                previous = known.get(class_name)
                if previous is not None and previous is not enum_type:
                    ambiguous.add(class_name)
                else:
                    known[class_name] = enum_type
    if aOwnerType is not None:
        locDeclared = declared_type_namespace(aOwnerType, referenced)
        known.update(locDeclared)
        ambiguous.difference_update(locDeclared)
    if referenced.intersection(ambiguous):
        raise ValueError('Ambiguous generated forward annotation: ' + raw)
    getter = field.getEffectiveGetter()
    if aOwnerType is not None and 'return' not in getattr(getter, '__annotations__', {}):
        # Some generated writable implementations intentionally omit annotations.
        # Resolve the original declared getter, including its generic parameters.
        getter = next((locBase.__dict__[getter.__name__] for locBase in aOwnerType.__mro__
                       if getter.__name__ in locBase.__dict__ and 'return' in
                       getattr(locBase.__dict__[getter.__name__], '__annotations__', {})), getter)
    try:
        resolved = get_type_hints(getter, localns=known).get('return')
    except (NameError, TypeError, AttributeError) as exc:
        raise ValueError('Cannot resolve generated field return type ' + raw +
                         '; register its referenced SDO implementation') from exc
    if resolved is None:
        # Inherited metadata retains the typed read-only getter when an SDO
        # override intentionally has no return annotation of its own.
        resolved = known.get(raw)
    if resolved is None:
        raise ValueError('Missing generated field return type: ' + raw)
    return resolved


class AIsSmartDataObjectFactory:
    """Create and populate a registered SDO from decoded canonical data fields."""

    @staticmethod
    def fromData(aReadContract: type, aProperties: Mapping[str, Any],
                 aRegistry: AIcSmartDataObjectBindingRegistry) -> AIcSmartDataObject:
        """Select a concrete implementation and materialize one SDO graph."""
        if not isinstance(aProperties, Mapping):
            raise ValueError('SDO root must be a mapping')
        from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
        from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
        if aReadContract in (AIiVariantDataObject, AIiVariantSmartDataObject):
            from .ais_variant_smart_data_objects import AIsVariantSmartDataObjects
            return AIsVariantSmartDataObjects.fromData(None, aProperties, aRegistry)
        binding = aRegistry.resolveBinding(aReadContract)
        return _materialize(binding, aProperties, aRegistry, {})

    @staticmethod
    def fromBindingData(aBinding, aProperties, aRegistry):
        return _materialize(aBinding, aProperties, aRegistry, {})

    @staticmethod
    def fromImplementationData(aImplementationClass: type, aProperties: Mapping[str, Any],
                               aRegistry: AIcSmartDataObjectBindingRegistry) -> AIcSmartDataObject:
        """Populate an exactly selected registered SDO implementation."""
        binding = aRegistry.getBinding(aImplementationClass)
        if binding is None:
            raise ValueError('Implementation not registered: ' + repr(aImplementationClass))
        return _materialize(binding, aProperties, aRegistry, {})


def _materialize(binding, data: Mapping[str, Any], registry, visited):
    from .ais_variant_smart_data_objects import AIsVariantSmartDataObjects
    original = data
    identity, data = AIsVariantSmartDataObjects._unwrap(None, data)
    cls = binding.getImplementationClass()
    if identity is not None and not any(candidate.getImplementationClass() is cls
                                       for candidate in registry.getBindingsForSchema(identity)):
        raise ValueError('Variant schema identity incompatible with target binding')
    for node in (original, data):
        if id(node) in visited:
            existing = visited[id(node)]
            if not isinstance(existing, cls):
                raise ValueError('Incompatible graph target contracts')
            visited[id(original)] = visited[id(data)] = existing
            return existing
    try: instance = cls()
    except TypeError as exc:
        raise ValueError('A zero-argument SDO constructor is required') from exc
    visited[id(original)] = visited[id(data)] = instance
    return _populate(binding, data, registry, visited, instance)


def _populate(binding, data, registry, visited, instance):
    by_name = {}
    locEmbedded = {}
    for field in binding.getMetadata().getFields():
        if field.isEmbedded(current_format.get()):
            requested = resolve_effective_return_type(field, registry, binding.getImplementationClass())
            if not isinstance(requested, type) or not choice_variants(requested):
                # Preserve the existing logical-field input for other embedded
                # groups until their transparent decoding is implemented.
                by_name[field.getDataFieldName()] = field
                by_name.setdefault(field.getSemanticFieldName(), field)
                continue
            for locName in choice_names(requested):
                if locName in locEmbedded:
                    raise ValueError('Overlapping embedded CHOICE data field: ' + locName)
                locEmbedded[locName] = field
        else:
            by_name[field.getDataFieldName()] = field
            by_name.setdefault(field.getSemanticFieldName(), field)
    if set(by_name).intersection(locEmbedded):
        raise ValueError('Embedded CHOICE collides with ordinary data fields')
    locGroups = {}
    for locName, locValue in data.items():
        if locName in locEmbedded:
            locField = locEmbedded[locName]
            locGroups.setdefault(locField.getSemanticFieldName(), (locField, {}))[1][locName] = locValue
    assigned_semantics: set[str] = set()
    for name, raw_value in data.items():
        if name in locEmbedded:
            continue
        field = by_name.get(name)
        if field is None: raise ValueError('Unknown SDO data field: ' + str(name))
        semantic = field.getSemanticFieldName()
        if semantic in assigned_semantics:
            raise ValueError('Duplicate aliases for semantic SDO field: ' + semantic)
        assigned_semantics.add(semantic)
        requested = resolve_effective_return_type(field, registry, binding.getImplementationClass())
        # Generated collection getters are getter-only. Build the bounded (or
        # indexed) list through the owning SDO, never replace it with a plain
        # list or look for a non-existent collection setter.
        from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
        from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
        if get_origin(requested) in (Union, UnionType):
            alternatives = [part for part in get_args(requested) if part is not type(None)]
            if len(alternatives) == 1 and raw_value is not None:
                requested = alternatives[0]
        collection_type = get_origin(requested) or requested
        indexed_entries = None
        if isinstance(raw_value, Mapping) and collection_type is AIiMultiMappedList:
            indexed_entries = _convert_indexed_entries(raw_value, requested, binding, semantic, registry, visited)
        if ((isinstance(raw_value, (list, tuple)) or indexed_entries is not None) and
                isinstance(collection_type, type) and
                issubclass(collection_type, (AIiBoundedList, AIiBoundedSet))):
            mapped = issubclass(collection_type, (AIiMultiMappedList, AIiMultiMappedSet))
            items = instance.get_OrCreateCollectionField(semantic, mapped)
            item_types = get_args(requested)
            converted = indexed_entries if indexed_entries is not None else [
                _convert(item, item_types[0] if item_types else Any,
                         binding, semantic, registry, visited) for item in raw_value]
            if isinstance(items, AIiBoundedSet):
                if any(value in converted[:i] for i, value in enumerate(converted)):
                    raise ValueError('Duplicate set items: ' + semantic)
                items = instance._newCollectionField(semantic, mapped)
                items.addAll(converted)
                instance.set_RawField(semantic, items)
            else:
                minimum, maximum = items.getMinSize(), items.getMaxSize()
                if (minimum is not None and len(converted) < minimum or
                        maximum is not None and len(converted) > maximum):
                    raise ValueError('List cardinality constraint violated: ' + semantic)
                if converted:
                    items.modifyAtomically(lambda values: values.extend(converted))
                else:
                    # An explicitly empty array is present even when no mutation occurs.
                    instance.set_RawField(semantic, instance._newCollectionField(semantic, mapped))
        else:
            definition = field.getDefinition()
            if raw_value is not None and (definition.variant_schema_id_field or definition.variant_schema_version_field):
                from .ais_variant_smart_data_objects import AIsVariantSmartDataObjects
                from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity
                def sibling(name):
                    sibling_field = by_name.get(name)
                    if sibling_field is None: raise ValueError('Unknown variant schema sibling: ' + name)
                    return data.get(sibling_field.getDataFieldName(), data.get(sibling_field.getSemanticFieldName()))
                schema_id = sibling(definition.variant_schema_id_field)
                version = sibling(definition.variant_schema_version_field)
                if not isinstance(schema_id, str) or type(version) not in (int, str):
                    raise ValueError('Variant payload requires schema identity and version')
                converted = AIsVariantSmartDataObjects._decode(AIcdDataObjectSchemaIdentity(schema_id, int(version)), raw_value, registry, None, visited)
            else:
                converted = _convert(raw_value, requested, binding, semantic,
                                     registry, visited)
            instance.set_RawField(semantic, converted)
    for locSemantic, (locField, locData) in locGroups.items():
        locType = resolve_effective_return_type(locField, registry, binding.getImplementationClass())
        instance.set_RawField(locSemantic, _convert(locData, locType, binding, locSemantic, registry, visited))
    return instance


def _convert_indexed_entries(value, requested, owner, field, registry, visited):
    """Decode JSON/YAML property names through the declared synthetic accessor roles."""
    (contract,) = get_args(requested)
    binding = registry.resolveBinding(contract, owner, field)
    implementation = binding.getImplementationClass()
    key_name = getattr(implementation, '__sdo_synthetic_key_accessor__', None)
    val_name = getattr(implementation, '__sdo_synthetic_value_accessor__', None)
    if not key_name:
        raise ValueError('Map representation requires a synthetic key: ' + field)
    key_type = variant_return_type(contract, getattr(contract, key_name))
    value_getter = getattr(contract, val_name) if val_name else None
    result = []
    for key, raw in value.items():
        decoded_key = _convert(key, key_type, binding, field, registry, visited)
        if value_getter is not None:
            decoded = _convert_synthetic_value(raw, contract, value_getter, binding, field, registry, visited)
            result.append(implementation(parent_property_key=decoded_key, parent_property_value=decoded))
        else:
            if not isinstance(raw, Mapping):
                raise ValueError('Expected indexed object value: ' + field)
            instance = implementation(parent_property_key=decoded_key)
            result.append(_populate(binding, raw, registry, visited, instance))
    return result


def _convert_synthetic_value(value, contract, getter, owner, field, registry, visited):
    """Build the typed collection with its original cardinality and indexes."""
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
    from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
    from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
    from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
    from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
    from .aic_sdo_resolved_key_definition import AIcSdoResolvedKeyDefinition
    requested = variant_return_type(contract, getter)
    from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar
    if requested is AIiVariantScalar:
        return AIiVariantScalar.fromValue(value)
    origin = get_origin(requested)
    if origin not in (AIiBoundedList, AIiMultiMappedList, AIiBoundedSet, AIiMultiMappedSet):
        return _convert(value, requested, owner, field, registry, visited)
    if origin is AIiMultiMappedList and isinstance(value, Mapping):
        items = _convert_indexed_entries(value, requested, owner, field, registry, visited)
    elif isinstance(value, (list, tuple)):
        items = [_convert(item, get_args(requested)[0], owner, field, registry, visited) for item in value]
    else:
        raise ValueError('Expected collection-valued map entry: ' + field)
    bounds = AIsAnnotationRegistry.getDeclaredAnnotation(getter, AIaDataObjectFieldListConstraints)
    minimum = bounds.min_items if bounds and bounds.min_items >= 0 else None
    maximum = bounds.max_items if bounds and bounds.max_items >= 0 else None
    if (minimum is not None and len(items) < minimum or maximum is not None and len(items) > maximum):
        raise ValueError('Indexed-map value cardinality constraint violated: ' + field)
    if origin in (AIiBoundedSet, AIiMultiMappedSet) and any(item in items[:i] for i, item in enumerate(items)):
        raise ValueError('Duplicate indexed-map set value: ' + field)
    if origin in (AIiMultiMappedList, AIiMultiMappedSet):
        keys = [AIcSdoResolvedKeyDefinition(name, paths, required)
                for name, paths, required in getattr(contract, '__key_definitions__', {}).get('value', ())]
        collection = AIcMultiMappedSet if origin is AIiMultiMappedSet else AIcMultiMappedList
        return collection(keys, items, min_size=minimum, max_size=maximum, dynamic_key_defs=not keys)
    collection = AIcBoundedSet if origin is AIiBoundedSet else AIcBoundedList
    result = collection(minimum, maximum)
    result.addAll(items)
    return result


def _convert(value: Any, requested: Any, owner, field: str, registry, visited):
    from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar
    from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
    if requested is AIiVariantValue:
        if isinstance(value, AIiVariantValue): return value
        from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
        if isinstance(value, AIiVariantDataObject): return AIiVariantValue.ObjectValue(value)
        if isinstance(value, Mapping):
            from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
            return AIiVariantValue.ObjectValue(_convert(value, AIiVariantDataObject, owner, field, registry, visited))
        if isinstance(value, (list, tuple)):
            return AIiVariantValue.ListValue(tuple(_convert(item, requested, owner, field, registry, visited) for item in value))
        return AIiVariantValue.ScalarValue(AIiVariantScalar.fromValue(value))
    if value is None: return None
    if requested is AIiVariantScalar: return AIiVariantScalar.fromValue(value)
    origin = get_origin(requested)
    args = get_args(requested)
    if origin in (Union, UnionType):
        locTypes = [aType for aType in args if aType is not type(None)]
        if len(locTypes) != 1:
            raise ValueError('Untyped union is not a closed CHOICE: ' + field)
        return _convert(value, locTypes[0], owner, field, registry, visited)
    if isinstance(requested, type) and choice_variants(requested) and not isinstance(value, Mapping):
        locVariant = select_transparent_variant(requested, value)
        locDefinition, locGetter = transparent_field(locVariant)
        return locVariant(_convert_choice_component(value, variant_return_type(locVariant, locGetter), owner, field, registry, visited, locDefinition))
    if isinstance(requested, type) and choice_variants(requested) and isinstance(value, Mapping):
        locVariant = select_variant(requested, value)
        locValues = []
        for locDefinition, locGetter in variant_fields(locVariant):
            locName = locDefinition.dataFieldName
            locType = variant_return_type(locVariant, locGetter)
            locRaw = value.get(locName)
            from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
            if locRaw is None and locName in value and not locDefinition.allows_null:
                raise ValueError('Required CHOICE component is null: ' + locName)
            locValues.append(_convert_choice_component(locRaw, locType, owner, field, registry, visited, locDefinition))
        return locVariant(*locValues)
    if origin in (list, tuple) and isinstance(value, list):
        if id(value) in visited: return visited[id(value)]
        result = []
        visited[id(value)] = result
        result.extend(_convert(item, args[0] if args else Any, owner, field, registry, visited)
                      for item in value)
        return result
    if origin in (dict, Mapping) and isinstance(value, Mapping):
        if id(value) in visited: return visited[id(value)]
        result = {}
        visited[id(value)] = result
        for key, item in value.items():
            result[key] = _convert(item, args[1] if len(args) > 1 else Any,
                                   owner, field, registry, visited)
        return result
    if isinstance(requested, type):
        if requested is AIcUri and isinstance(value, str):
            return AIcUri(value)
        from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
        from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
        from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
        if requested in (AIiVariantDataObject, AIiVariantSmartDataObject) and isinstance(value, Mapping):
            from .ais_variant_smart_data_objects import AIsVariantSmartDataObjects
            return AIsVariantSmartDataObjects._decode(None, value, registry, None, visited)
        if issubclass(requested, AIiDataObject) and isinstance(value, Mapping):
            return _materialize(registry.resolveBinding(requested, owner, field), value, registry, visited)
        if issubclass(requested, Enum) and isinstance(value, str):
            if any(not callable(getattr(member, 'code', None)) for member in requested):
                raise ValueError('Externally serialized enum must implement code(): ' + repr(requested))
            for member in requested:
                if member.code() == value or isinstance(member.code(), AIcUri) and str(member.code()) == value: return member
            raise ValueError('Unknown enumeration code: ' + value)
        if requested is bool:
            if type(value) is bool: return value
            if isinstance(value, str):
                if value in ('true', '1'): return True
                if value in ('false', '0'): return False
            raise ValueError('Invalid boolean for ' + field)
        if requested is int:
            if isinstance(value, bool): raise ValueError('Boolean cannot become integer: ' + field)
            if isinstance(value, (str, int, float, Decimal)):
                decimal = Decimal(str(value))
                if not decimal.is_finite() or decimal != decimal.to_integral_value():
                    raise ValueError('Fractional or non-finite value cannot become int: ' + field)
                return int(decimal)
            raise ValueError('Invalid integer for ' + field)
        if requested is float:
            if isinstance(value, bool): raise ValueError('Boolean cannot become float: ' + field)
            if isinstance(value, (str, int, float, Decimal)):
                converted = float(value)
                if not __import__('math').isfinite(converted):
                    raise ValueError('Non-finite float for ' + field)
                return converted
            raise ValueError('Invalid float for ' + field)
        if requested is Decimal:
            if isinstance(value, bool): raise ValueError('Boolean cannot become Decimal: ' + field)
            if isinstance(value, (str, int, float, Decimal)):
                converted = Decimal(str(value))
                if not converted.is_finite():
                    raise ValueError('Non-finite Decimal for ' + field)
                return converted
            raise ValueError('Invalid Decimal for ' + field)
        if isinstance(value, requested): return value
        raise ValueError('Value of type ' + type(value).__name__ + ' cannot become ' +
                         requested.__name__ + ' for field ' + field)
    return value


def _convert_choice_component(aValue, aType, aOwner, aField, aRegistry, aVisited, aDefinition):
    """Construct an independent bounded list for an immutable variant."""
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
    from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
    from eu.algites.lib.common.list.aic_read_only_bounded_list import AIcReadOnlyBoundedList
    locOrigin = get_origin(aType) or aType
    if locOrigin in (Union, UnionType):
        locTypes = [aPart for aPart in get_args(aType) if aPart is not type(None)]
        if len(locTypes) == 1:
            return _convert_choice_component(aValue, locTypes[0], aOwner, aField, aRegistry, aVisited, aDefinition)
    if aValue is not None and locOrigin is AIiBoundedSet:
        from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
        from eu.algites.lib.common.set.aic_read_only_bounded_set import AIcReadOnlyBoundedSet
        if not isinstance(aValue, list) or len(get_args(aType)) != 1:
            raise ValueError("Expected typed CHOICE set array: " + aField)
        result = AIcBoundedSet()
        for item in aValue:
            if not result.add(_convert(item, get_args(aType)[0], aOwner, aField, aRegistry, aVisited)):
                raise ValueError("Duplicate CHOICE set item: " + aField)
        return AIcReadOnlyBoundedSet(result)
    if aValue is not None and isinstance(locOrigin, type) and issubclass(locOrigin, AIiBoundedList):
        if issubclass(locOrigin, AIiMultiMappedList) or not isinstance(aValue, list):
            raise ValueError('Unsupported CHOICE collection: ' + aField)
        locArgs = get_args(aType)
        if len(locArgs) != 1:
            raise ValueError('CHOICE collection requires a declared element type: ' + aField)
        minimum = None if aDefinition.min_item_count < 0 else aDefinition.min_item_count
        maximum = None if aDefinition.max_item_count < 0 else aDefinition.max_item_count
        if (minimum is not None and len(aValue) < minimum or
                maximum is not None and len(aValue) > maximum):
            raise ValueError('CHOICE collection cardinality constraint violated: ' + aField)
        locList = AIcBoundedList(minimum, maximum)
        locList.extend(_convert(locItem, locArgs[0], aOwner, aField, aRegistry, aVisited) for locItem in aValue)
        return AIcReadOnlyBoundedList(locList)
    return _convert(aValue, aType, aOwner, aField, aRegistry, aVisited)
