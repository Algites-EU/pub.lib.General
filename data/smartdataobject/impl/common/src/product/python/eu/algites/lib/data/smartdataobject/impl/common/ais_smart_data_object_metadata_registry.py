"""Independent lazy metadata registry based on actual Python type identity."""
from __future__ import annotations
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.aia_data_object_field_default import AIaDataObjectFieldDefault
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_field_json_schema import AIaDataObjectFieldJsonSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_field_yaml_schema import AIaDataObjectFieldYamlSchema
from eu.algites.lib.data.dataobject.aic_field_default_value_factory_context import AIcFieldDefaultValueFactoryContext
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_field_default_metadata import AIiSmartDataObjectFieldDefaultMetadata
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_field_metadata import AIiSmartDataObjectFieldMetadata
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_metadata import AIiSmartDataObjectMetadata
from dataclasses import dataclass, field, replace
from threading import RLock
from weakref import WeakKeyDictionary, ref
from typing import Any, get_type_hints
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from .aii_smart_data_object_format_binding_provider_factory import AIiSmartDataObjectFormatBindingProviderFactory
from .aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.dataobject.aii_field_default_value_factory import AIiFieldDefaultValueFactory
from eu.algites.lib.data.dataobject.ain_data_object_field_default_kind import AInDataObjectFieldDefaultKind

def _require_live(reference):
    value = reference()
    if value is None:
        raise ReferenceError('SDO metadata target has been collected')
    return value


def _return_annotation(getter):
    # Resolve on demand: a generic alias can strongly retain its type arguments.
    try:
        return get_type_hints(getter).get('return')
    except (NameError, TypeError):
        return getattr(getter, '__annotations__', {}).get('return')


@dataclass(frozen=True)
class _ResolvedDefault(AIiSmartDataObjectFieldDefaultMetadata):
    kind: AInDataObjectFieldDefaultKind
    value: Any
    def getKind(self) -> AInDataObjectFieldDefaultKind: return self.kind
    def getValue(self) -> Any: return self.value


@dataclass(frozen=True)
class _Field(AIiSmartDataObjectFieldMetadata):
    semantic: str
    data: str
    _getter_ref: Any
    _definition_getter_ref: Any
    _return_getter_ref: Any
    default: Any = None
    string_constraints: Any = None
    numeric_constraints: Any = None
    list_constraints: Any = None
    object_constraints: Any = None
    key_definitions: tuple[Any, ...] = ()
    embedding: frozenset[str] = frozenset()
    @property
    def getter(self):
        return _require_live(self._getter_ref)
    @property
    def definition(self):
        return AIsAnnotationRegistry.getDeclaredAnnotation(_require_live(self._definition_getter_ref), AIaDataObjectField)
    @property
    def return_type(self):
        return _return_annotation(_require_live(self._return_getter_ref))
    def isEmbedded(self, aFormat): return aFormat in self.embedding
    def getStringConstraints(self): return self.string_constraints
    def getNumericConstraints(self): return self.numeric_constraints
    def getListConstraints(self): return self.list_constraints
    def getObjectConstraints(self): return self.object_constraints
    def getKeyDefinitions(self) -> tuple[Any, ...]: return self.key_definitions
    def getSemanticFieldName(self) -> str: return self.semantic
    def getDataFieldName(self) -> str: return self.data
    def getEffectiveGetter(self) -> Any: return self.getter
    def getEffectiveReturnType(self) -> Any: return self.return_type
    def getDefinition(self) -> Any: return self.definition
    def getDefault(self) -> AIiSmartDataObjectFieldDefaultMetadata | None: return self.default
    def getSpecificValueMetadata(self, aValue: object) -> object:
        from .ais_sdo_value_metadata import resolve
        return resolve(aValue)

@dataclass
class _Metadata(AIiSmartDataObjectMetadata):
    _implementation_ref: Any
    fields: dict[str, _Field]
    format_bindings: dict[type, Any] = field(default_factory=dict)
    lock: Any = field(default_factory=RLock)
    _initialized: bool = False
    def getImplementationClass(self) -> type: return _require_live(self._implementation_ref)
    def getFields(self) -> tuple[_Field, ...]: return tuple(self.fields.values())
    def getField(self, aSemanticFieldName: str) -> _Field | None:
        return self.fields.get(aSemanticFieldName)
    def getFormatBindings(self) -> tuple[object, ...]:
        with self.lock: return tuple(x for x in self.format_bindings.values() if x is not None)
    def getFormatBinding(self, aFormatId: str, aProviderId: str) -> object | None:
        hits = [x for x in self.getFormatBindings()
                if x.getFormatId() == aFormatId and x.getProviderId() == aProviderId]
        if len(hits) > 1:
            raise ValueError('Ambiguous format binding provider: ' + aFormatId + '/' + aProviderId)
        return hits[0] if hits else None
    def ensureInitialized(self) -> None:
        """Populate format metadata once from CPDiscovery-selected providers.

        Common fields are scanned first, so providers can inspect the complete
        common descriptor. An exception leaves initialization retryable.
        """
        if self._initialized:
            return
        with self.lock:
            if self._initialized:
                return
            registry = AIsCategoryProviderDiscovery._registry
            # Format bindings are optional. An unconfigured CPDiscovery environment
            # has no registered format factories and therefore no contributions.
            registrations = (registry.get_available_factory_metadata(
                AIiSmartDataObjectFormatBindingProviderFactory) if registry is not None else ())
            for registration in registrations:
                provider = registry.get_instance(
                    AIiSmartDataObjectFormatBindingProviderFactory,
                    registration.category, None, registration.provider_id)
                if provider.getFormatId() != registration.category or provider.getProviderId() != registration.provider_id:
                    raise ValueError('Format binding provider identity differs from CPDiscovery registration')
                if type(provider) not in self.format_bindings:
                    result = provider.resolveMetadata(self)
                    if result is not None and (result.getFormatId() != provider.getFormatId() or
                                               result.getProviderId() != provider.getProviderId()):
                        raise ValueError('Provider metadata identity mismatch')
                    self.format_bindings[type(provider)] = result
            self._initialized = True

class AIsSmartDataObjectMetadataRegistry:
    """One lazy metadata object per type, independent of legacy SDO metadata."""
    _lock = RLock()
    _loading: set[type] = set()
    _cache: WeakKeyDictionary[type, _Metadata] = WeakKeyDictionary()

    @classmethod
    def forType(cls, aImplementationClass: type) -> _Metadata:
        """Return cached common and eagerly resolved format-specific metadata."""
        from .aic_typed_smart_data_object import AIcTypedSmartDataObject
        if not isinstance(aImplementationClass, type) or not issubclass(aImplementationClass, AIcTypedSmartDataObject):
            raise TypeError('Expected an AIcTypedSmartDataObject implementation class')
        with cls._lock:
            result = cls._cache.get(aImplementationClass)
            if result is None:
                if aImplementationClass in cls._loading:
                    raise ValueError(f'Cyclic SDO metadata initialization: {aImplementationClass.__qualname__}')
                cls._loading.add(aImplementationClass)
                try:
                    result = _Metadata(ref(aImplementationClass), cls._scan(aImplementationClass))
                    cls._cache[aImplementationClass] = result
                finally:
                    cls._loading.remove(aImplementationClass)
        # Format metadata are populated immediately for a new implementation.
        # On subsequent field accesses this is just a boolean check, not discovery.
        result.ensureInitialized()
        return result

    @staticmethod
    def _resolve_default(field, default):
        if default is None:
            return None
        from eu.algites.lib.data.dataobject.aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext
        from eu.algites.lib.data.dataobject.aicd_field_default_value import AIcdFieldDefaultValue
        from typing import get_origin
        selection = default.default_value_factory
        typ = getattr(field.getDefinition(), 'expected_type', None) or field.getEffectiveReturnType()
        raw_type = get_origin(typ) or typ
        context = AIcFieldDefaultValueFactoryContext(typ, tuple(default.default_arguments))
        resolved = AIsCategoryProviderDiscovery.get_instance(selection, AIiFieldDefaultValueFactory, 'default', context)
        if not isinstance(resolved, AIcdFieldDefaultValue):
            raise TypeError('Field default factory returned an incompatible result')
        value = resolved.value
        if value is None and not field.getDefinition().allows_null:
            raise ValueError('Null default is not allowed: ' + field.getSemanticFieldName())
        if value is not None and isinstance(raw_type, type) and not isinstance(value, raw_type):
            raise TypeError('Incorrect default type for ' + field.getSemanticFieldName())
        AIcSmartDataObject._validate_constraints(field, value, default_validation=True)
        return _ResolvedDefault(default.kind, AIcSmartDataObject._read_only_value(value))

    @staticmethod
    def _scan(implementation: type) -> dict[str, _Field]:
        found: dict[str, _Field] = {}
        for owner in reversed(implementation.__mro__):
            for name, getter in owner.__dict__.items():
                if not name.startswith('get') or len(name) < 4 or not name[3].isupper() or not callable(getter):
                    continue
                semantic = name[3:]
                # The new metadata interpreter owns its own cache and deliberately does
                # not consult the legacy __sdo_runtime_effective_fields_cache__.
                definition = AIsAnnotationRegistry.getDeclaredAnnotation(getter, AIaDataObjectField)
                earlier = found.get(semantic)
                if definition is None and earlier is None:
                    continue
                definition_ref = ref(getter) if definition is not None else earlier._definition_getter_ref
                new_data_name = getattr(definition, 'dataFieldName', '') if definition else ''
                data_name = (new_data_name or (earlier.data if earlier is not None else semantic))
                if earlier is not None and new_data_name and new_data_name != earlier.data:
                    raise ValueError('Cannot change inherited dataFieldName: ' + semantic)
                return_ref = ref(getter)
                if _return_annotation(getter) is None and earlier is not None:
                    return_ref = earlier._return_getter_ref
                def inherited_constraint(kind: str, previous: Any) -> Any:
                    """Use the nearest explicitly annotated constraint, including overrides."""
                    explicit = AIsAnnotationRegistry.getDeclaredAnnotation(getter, {
                        'string': AIaDataObjectFieldStringConstraints,
                        'numeric': AIaDataObjectFieldNumericConstraints,
                        'list': AIaDataObjectFieldListConstraints,
                        'object': AIaDataObjectFieldObjectConstraints}[kind])
                    return explicit if explicit is not None else previous
                owner_keys = owner.__dict__.get('__key_definitions__', {})
                keys = getter.__dict__.get('__key_definitions__')
                if keys is None and isinstance(owner_keys, dict):
                    keys = owner_keys.get(semantic, owner_keys.get(data_name))
                embedding = set(earlier.embedding if earlier else ())
                for fmt in ('json', 'yaml', 'xml'):
                    annotation = AIsAnnotationRegistry.getDeclaredAnnotation(getter, {'json': AIaDataObjectFieldJsonSchema, 'yaml': AIaDataObjectFieldYamlSchema, 'xml': AIaDataObjectFieldXmlSchema}[fmt])
                    if annotation is not None:
                        embedding.discard(fmt)
                        if annotation.embedded:
                            embedding.add(fmt)
                found[semantic] = _Field(
                    semantic, data_name, ref(getter), definition_ref, return_ref,
                    AIsAnnotationRegistry.getDeclaredAnnotation(getter, AIaDataObjectFieldDefault) or (earlier.default if earlier else None),
                    inherited_constraint('string', earlier.string_constraints if earlier else None),
                    inherited_constraint('numeric', earlier.numeric_constraints if earlier else None),
                    inherited_constraint('list', earlier.list_constraints if earlier else None),
                    inherited_constraint('object', earlier.object_constraints if earlier else None),
                    tuple(keys) if keys is not None else (earlier.key_definitions if earlier else ()), frozenset(embedding))
        # Empty schema types are valid and have a zero-field descriptor.
        names = [fld.data for fld in found.values()]
        if len(names) != len(set(names)):
            raise ValueError('Duplicate dataFieldName on ' + implementation.__qualname__)
        for semantic, fld in found.items():
            try:
                found[semantic] = replace(fld, default=AIsSmartDataObjectMetadataRegistry._resolve_default(fld, fld.default))
            except Exception as error:
                raise ValueError(f'Invalid metadata for {implementation.__qualname__}.{semantic}') from error
        # Keep MRO-based metadata resolution separate from declaration ordering.
        ordered: dict[str, _Field] = {}
        seen: set[type] = set()

        def visit(owner: type) -> None:
            if owner in seen:
                return
            seen.add(owner)
            for base in owner.__bases__:
                visit(base)
            local: list[tuple[int, str]] = []
            explicit: set[int] = set()
            for name, getter in owner.__dict__.items():
                semantic = name[3:]
                definition = AIsAnnotationRegistry.getDeclaredAnnotation(getter, AIaDataObjectField)
                if not name.startswith('get') or semantic not in found or definition is None:
                    continue
                order = definition.order
                if type(order) is not int or order < -1:
                    raise ValueError(f'Invalid field order on {owner.__qualname__}.{semantic}')
                # Redeclared inherited fields retain their original slot.
                if semantic in ordered:
                    continue
                if order >= 0:
                    if order in explicit:
                        raise ValueError(f'Duplicate field order {order} on {owner.__qualname__}')
                    explicit.add(order)
                local.append((order, semantic))
            for _, semantic in sorted(local, key=lambda item: (item[0] < 0, item[0])):
                ordered.setdefault(semantic, found[semantic])

        visit(implementation)
        for semantic, fld in found.items():
            ordered.setdefault(semantic, fld)
        return ordered
