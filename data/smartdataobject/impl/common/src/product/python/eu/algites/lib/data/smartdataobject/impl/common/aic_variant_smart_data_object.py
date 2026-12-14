"""Variant SDO with open storage or a live typed delegate."""
from __future__ import annotations
from collections.abc import Mapping, Sequence, Set
from dataclasses import dataclass
from .aic_smart_data_object import AIcSmartDataObject
from .aic_typed_smart_data_object import AIcTypedSmartDataObject
from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from .ais_sdo_value_metadata import resolve
from .ais_smart_data_object_schema_bindings import identities
from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.common.object.cloning.ais_deep_clone_utils import AIsDeepCloneUtils

@dataclass(frozen=True)
class AIcVariantFieldMetadata:
    name: str
    def getSemanticFieldName(self): return self.name
    def getDataFieldName(self): return self.name
    def getEffectiveGetter(self): return None
    def getEffectiveReturnType(self): return object
    def getDefinition(self): return AIaDataObjectField()
    def isEmbedded(self, aFormat): return False
    def getDefault(self): return None
    def getStringConstraints(self): return None
    def getNumericConstraints(self): return None
    def getListConstraints(self): return None
    def getObjectConstraints(self): return None
    def getKeyDefinitions(self): return ()
    def getSpecificValueMetadata(self, aValue): return resolve(aValue)

class _DynamicMetadata:
    def __init__(self, aObject): self._object = aObject
    def getImplementationClass(self): return type(self._object)
    def getFields(self): return tuple(self.getField(k) for k in self._object.getRawValues())
    def getField(self, aName):
        if not isinstance(aName, str) or not aName: raise ValueError('Invalid variant field name')
        return AIcVariantFieldMetadata(aName)
    def getFormatBindings(self): return ()
    def getFormatBinding(self, aFormat, aProvider): return None

class _ReadOnlyProxy(AIcSmartDataObjectProxy, AIiVariantDataObject):
    def getProxiedObject(self):
        raise AttributeError('The variant read-only proxy does not expose its mutable backing object')
    def getSchemaIdentity(self): return self._proxied_object.getSchemaIdentity()
    def isTyped(self): return self._proxied_object.isTyped()
    def getFieldNames(self): return self._proxied_object.getFieldNames()
    def isRawFieldPresent(self, aName): return self._isReadOnlyFieldPresent(aName)
    def getRawValue(self, aName): return self._getReadOnlyRawField(aName)
    def getEffectiveValue(self, aName): return self._getReadOnlyEffectiveField(aName)
    def getTypedReadOnlyObject(self): return self._proxied_object.getTypedReadOnlyObject()

class AIcVariantSmartDataObject(AIcSmartDataObject, AIiVariantSmartDataObject):
    def __init__(self, aIdentity=None, aDelegate=None):
        super().__init__()
        self._identity = aIdentity
        self._delegate = None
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
    def getTypedObject(self): return self._delegate
    def getTypedReadOnlyObject(self):
        return self._delegate.getReadOnlyProxy() if self.isTyped() else None
    def getFieldNames(self): return tuple(f.getSemanticFieldName() for f in self._metadata().getFields())
    def getEffectiveValue(self, aName): return self.get_EffectiveField(aName)
    def setField(self, aName, aValue): self.set_RawField(aName, aValue)
    def unsetField(self, aName): self.unset_Field(aName)
    def _metadata(self): return self._delegate._metadata() if self.isTyped() else _DynamicMetadata(self)
    def _indexDefinitions(self, aName): return self._delegate._indexDefinitions(aName) if self.isTyped() else ()
    def addChangeListener(self, listener):
        if self.isTyped(): self._delegate.addChangeListener(listener)
        else: super().addChangeListener(listener)
    def removeChangeListener(self, listener):
        if self.isTyped(): self._delegate.removeChangeListener(listener)
        else: super().removeChangeListener(listener)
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

    def createEmptyClone(self): return type(self)()
    def copyAdditionalCloneStateTo(self, aClone, aContext):
        aClone._identity = self._identity
    def clone(self):
        if not self.isTyped(): return super().clone()
        clone = self.createEmptyClone()
        clone._attach(self._delegate.clone(), self._identity)
        self.copyAdditionalCloneStateTo(clone, None)
        return clone
    def deepCloneWithContext(self, aContext):
        if not self.isTyped(): return super().deepCloneWithContext(aContext)
        existing = AIsDeepCloneUtils.findClone(self, aContext)
        if existing is not None: return existing
        clone = self.createEmptyClone()
        AIsDeepCloneUtils.registerClone(self, clone, aContext)
        clone._attach(self._delegate.deepCloneWithContext(aContext), self._identity)
        self.copyAdditionalCloneStateTo(clone, aContext)
        return clone
