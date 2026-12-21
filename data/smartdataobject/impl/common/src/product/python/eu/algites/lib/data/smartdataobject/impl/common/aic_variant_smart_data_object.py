"""Variant SDO with open storage or a live typed delegate."""
from __future__ import annotations
from eu.algites.lib.data.smartdataobject.aii_sdo_change_event import AIiSdoChangeEvent
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_field_metadata import AIiSmartDataObjectFieldMetadata
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_metadata import AIiSmartDataObjectMetadata
from collections.abc import Mapping, Sequence, Set
from dataclasses import dataclass
from typing import Any, Self
from eu.algites.lib.common.object.change.aii_change_listener import AIiChangeListener
from .aii_smart_data_object_field_default_metadata import AIiSmartDataObjectFieldDefaultMetadata
from .aic_smart_data_object import AIcSmartDataObject
from .aic_typed_smart_data_object import AIcTypedSmartDataObject
from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from .ais_sdo_value_metadata import resolve
from .ais_smart_data_object_schema_bindings import identities
from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.smartdataobject.aii_typed_smart_data_object import AIiTypedSmartDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.common.object.cloning.ais_deep_clone_utils import AIsDeepCloneUtils

@dataclass(frozen=True)
class AIcVariantFieldMetadata(AIiSmartDataObjectFieldMetadata):
    name: str
    def getSemanticFieldName(self) -> str: return self.name
    def getDataFieldName(self) -> str: return self.name
    def getEffectiveGetter(self) -> Any: return None
    def getEffectiveReturnType(self) -> Any: return object
    def getDefinition(self) -> Any: return AIaDataObjectField()
    def isEmbedded(self, aFormat): return False
    def getDefault(self) -> AIiSmartDataObjectFieldDefaultMetadata | None: return None
    def getStringConstraints(self): return None
    def getNumericConstraints(self): return None
    def getListConstraints(self): return None
    def getObjectConstraints(self): return None
    def getKeyDefinitions(self): return ()
    def getSpecificValueMetadata(self, aValue: object) -> object: return resolve(aValue)

class _DynamicMetadata(AIiSmartDataObjectMetadata):
    def __init__(self, aObject): self._object = aObject
    def getImplementationClass(self) -> type: return type(self._object)
    def getFields(self) -> tuple[AIiSmartDataObjectFieldMetadata, ...]: return tuple(self.getField(k) for k in self._object.getRawValues())
    def getField(self, aSemanticFieldName: str) -> AIiSmartDataObjectFieldMetadata | None:
        if not isinstance(aSemanticFieldName, str) or not aSemanticFieldName: raise ValueError('Invalid variant field name')
        return AIcVariantFieldMetadata(aSemanticFieldName)
    def getFormatBindings(self) -> tuple[object, ...]: return ()
    def getFormatBinding(self, aFormatId: str, aProviderId: str) -> object | None: return None

class _ReadOnlyProxy(AIcSmartDataObjectProxy["AIcVariantSmartDataObject"], AIiVariantDataObject):
    def getSchemaIdentity(self): return self._proxied_object.getSchemaIdentity()
    def isTyped(self): return self._proxied_object.isTyped()
    def getFieldNames(self): return self._proxied_object.getFieldNames()
    def isRawFieldPresent(self, aSemanticFieldName: str): return self._isReadOnlyFieldPresent(aSemanticFieldName)
    def getRawValue(self, aSemanticFieldName: str): return self._getReadOnlyRawField(aSemanticFieldName)
    def getEffectiveValue(self, aSemanticFieldName: str): return self._getReadOnlyEffectiveField(aSemanticFieldName)
    def getTypedObject(self) -> AIiDataObject | None:
        locTyped = self._getProxiedObject()._delegate
        return locTyped.getReadOnlyProxy() if locTyped is not None else None

class AIcVariantSmartDataObject(AIcSmartDataObject, AIiVariantSmartDataObject):
    def __init__(self, aIdentity=None, aDelegate=None):
        super().__init__()
        self._identity = aIdentity
        self._delegate: AIcTypedSmartDataObject | None = None
        self._sdo_read_only_proxy = _ReadOnlyProxy(self)
        if aDelegate is not None: self._attach(aDelegate, aIdentity)

    def _attach(self, aDelegate, aIdentity=None):
        if not isinstance(aDelegate, AIcTypedSmartDataObject):
            raise TypeError('Variant delegate must use the common typed SDO runtime')
        values = identities(type(aDelegate))
        if aIdentity is not None:
            if not any((i.schema_id, i.schema_version) == (aIdentity.schema_id, aIdentity.schema_version) for i in values):
                raise ValueError('Explicit identity does not match typed delegate')
        elif len({(i.schema_id, i.schema_version) for i in values}) > 1:
            raise ValueError('Conflicting logical schema identities on typed delegate')
        self._delegate = aDelegate
        self._identity = aIdentity if aIdentity is not None else (values[0] if values else None)
        self._sdo_values = aDelegate._sdo_values

    def getSchemaIdentity(self): return self._identity
    def isTyped(self): return self._delegate is not None
    def getTypedObject(self) -> AIiTypedSmartDataObject | None: return self._delegate
    def getFieldNames(self): return tuple(f.getSemanticFieldName() for f in self._metadata().getFields())
    def getEffectiveValue(self, aSemanticFieldName: str): return self.get_EffectiveField(aSemanticFieldName)
    def setField(self, aName, aValue): self.set_RawField(aName, aValue)
    def unsetField(self, aName): self.unset_Field(aName)
    def _metadata(self): return self._delegate._metadata() if self.isTyped() else _DynamicMetadata(self)
    def _indexDefinitions(self, aFieldName: str): return self._delegate._indexDefinitions(aFieldName) if self.isTyped() else ()
    def addChangeListener(self, aListener: AIiChangeListener[AIiSdoChangeEvent]) -> None:
        if self.isTyped(): self._delegate.addChangeListener(aListener)
        else: super().addChangeListener(aListener)
    def removeChangeListener(self, aListener: AIiChangeListener[AIiSdoChangeEvent]) -> None:
        if self.isTyped(): self._delegate.removeChangeListener(aListener)
        else: super().removeChangeListener(aListener)
    def _prepareRawAssignment(self, name, value):
        if self.isTyped(): return self._delegate._prepareRawAssignment(name, value)
        return super()._prepareRawAssignment(name, value)
    def _applyFieldChange(self, name, present, value):
        if self.isTyped(): return self._delegate._applyFieldChange(name, present, value)
        return super()._applyFieldChange(name, present, value)
    def _validateRawAssignment(self, name, value):
        if self.isTyped(): return self._delegate._validateRawAssignment(name, value)
        def check(v, seen):
            if id(v) in seen: return
            seen.add(id(v))
            resolve(v)
            if isinstance(v, Mapping):
                if any(not isinstance(k, str) for k in v): raise TypeError('Non-string variant map key')
                for item in v.values(): check(item, seen)
            elif isinstance(v, (Sequence, Set)) and not isinstance(v, str):
                for item in v: check(item, seen)
        check(value, set())
        super()._validateRawAssignment(name, value)

    def createEmptyClone(self) -> Self: return type(self)()
    def copyAdditionalCloneStateTo(self, aClone, aContext):
        aClone._identity = self._identity
    def clone(self) -> Self:
        if not self.isTyped(): return super().clone()
        clone = self.createEmptyClone()
        clone._attach(self._delegate.clone(), self._identity)
        self.copyAdditionalCloneStateTo(clone, None)
        return clone
    def deepCloneWithContext(self, aContext: 'AIiDeepCloneContext') -> Self:
        if not self.isTyped(): return super().deepCloneWithContext(aContext)
        existing = AIsDeepCloneUtils.findClone(self, aContext)
        if existing is not None: return existing
        clone = self.createEmptyClone()
        AIsDeepCloneUtils.registerClone(self, clone, aContext)
        clone._attach(self._delegate.deepCloneWithContext(aContext), self._identity)
        self.copyAdditionalCloneStateTo(clone, aContext)
        return clone
