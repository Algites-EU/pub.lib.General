"""Independent lazy metadata registry based on actual Python type identity."""
from __future__ import annotations
from dataclasses import dataclass, field, replace
from threading import RLock
from typing import Any, get_type_hints
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from .aii_smart_data_object_format_binding_provider_factory import AIiSmartDataObjectFormatBindingProviderFactory
from .aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.dataobject.aii_field_default_value_factory import AIiFieldDefaultValueFactory
from eu.algites.lib.data.dataobject.ain_data_object_field_default_kind import AInDataObjectFieldDefaultKind

@dataclass(frozen=True)
class _ResolvedDefault:
    kind: AInDataObjectFieldDefaultKind
    value: Any
    def getKind(self): return self.kind
    def getValue(self): return self.value


@dataclass(frozen=True)
class _Field:
    semantic: str
    data: str
    getter: Any
    definition: Any
    return_type: Any
    default: Any = None
    string_constraints: Any = None
    numeric_constraints: Any = None
    list_constraints: Any = None
    object_constraints: Any = None
    key_definitions: tuple[Any, ...] = ()
    embedding: frozenset[str] = frozenset()
    def isEmbedded(self, aFormat): return aFormat in self.embedding
    def getStringConstraints(self): return self.string_constraints
    def getNumericConstraints(self): return self.numeric_constraints
    def getListConstraints(self): return self.list_constraints
    def getObjectConstraints(self): return self.object_constraints
    def getKeyDefinitions(self) -> tuple[Any, ...]: return self.key_definitions
    def getSemanticFieldName(self) -> str: return self.semantic
    def getDataFieldName(self) -> str: return self.data
    def getEffectiveGetter(self): return self.getter
    def getEffectiveReturnType(self): return self.return_type
    def getDefinition(self): return self.definition
    def getDefault(self): return self.default
    def getSpecificValueMetadata(self, aValue):
        from .ais_sdo_value_metadata import resolve
        return resolve(aValue)

@dataclass
class _Metadata:
    implementation: type
    fields: dict[str, _Field]
    format_bindings: dict[type, Any] = field(default_factory=dict)
    lock: Any = field(default_factory=RLock)
    _initialized: bool = False
    def getImplementationClass(self) -> type: return self.implementation
    def getFields(self) -> tuple[_Field, ...]: return tuple(self.fields.values())
    def getField(self, aSemanticFieldName: str) -> _Field | None:
        return self.fields.get(aSemanticFieldName)
    def getFormatBindings(self) -> tuple[Any, ...]:
        with self.lock: return tuple(x for x in self.format_bindings.values() if x is not None)
    def getFormatBinding(self, aFormatId: str, aProviderId: str) -> Any | None:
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

    @classmethod
    def forType(cls, aImplementationClass: type) -> _Metadata:
        """Return cached common and eagerly resolved format-specific metadata."""
        from .aic_typed_smart_data_object import AIcTypedSmartDataObject
        if not isinstance(aImplementationClass, type) or not issubclass(aImplementationClass, AIcTypedSmartDataObject):
            raise TypeError('Expected an AIcTypedSmartDataObject implementation class')
        with cls._lock:
            result = aImplementationClass.__dict__.get('__sdo_new_runtime_metadata_cache__')
            if result is None:
                if aImplementationClass in cls._loading:
                    raise ValueError(f'Cyclic SDO metadata initialization: {aImplementationClass.__qualname__}')
                cls._loading.add(aImplementationClass)
                try:
                    result = _Metadata(aImplementationClass, cls._scan(aImplementationClass))
                    # Class-owned cache does not pin dynamic classes in a global mapping.
                    setattr(aImplementationClass, '__sdo_new_runtime_metadata_cache__', result)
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
        context = AIiFieldDefaultValueFactoryContext(typ, tuple(default.default_arguments))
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
                definition = getattr(getter, '__sdo_new_field_definition__', None)
                earlier = found.get(semantic)
                if definition is None and earlier is None:
                    continue
                effective_definition = definition or earlier.definition
                new_data_name = getattr(definition, 'dataFieldName', '') if definition else ''
                data_name = (new_data_name or (earlier.data if earlier is not None else semantic))
                if earlier is not None and new_data_name and new_data_name != earlier.data:
                    raise ValueError('Cannot change inherited dataFieldName: ' + semantic)
                try:
                    return_type = get_type_hints(getter).get('return')
                except (NameError, TypeError):
                    return_type = getattr(getter, '__annotations__', {}).get('return')
                if return_type is None and earlier is not None:
                    return_type = earlier.return_type
                def inherited_constraint(kind: str, previous: Any) -> Any:
                    """Use the nearest explicitly annotated constraint, including overrides."""
                    explicit = getter.__dict__.get('__data_object_field_' + kind + '_constraints__')
                    return explicit if explicit is not None else previous
                owner_keys = owner.__dict__.get('__key_definitions__', {})
                keys = getter.__dict__.get('__key_definitions__')
                if keys is None and isinstance(owner_keys, dict):
                    keys = owner_keys.get(semantic, owner_keys.get(data_name))
                embedding = set(earlier.embedding if earlier else ())
                for fmt in ('json', 'yaml', 'xml'):
                    annotation = getter.__dict__.get('__' + fmt + '_field_schema__')
                    if annotation is not None:
                        embedding.discard(fmt)
                        if annotation.embedded:
                            embedding.add(fmt)
                found[semantic] = _Field(
                    semantic, data_name, getter, effective_definition, return_type,
                    getattr(getter, '__sdo_field_default_definition__', None) or (earlier.default if earlier else None),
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
        return found
