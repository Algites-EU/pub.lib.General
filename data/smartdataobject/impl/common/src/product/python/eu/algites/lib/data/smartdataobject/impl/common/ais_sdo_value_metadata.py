"""Resolve actual value metadata without retaining observed structures."""
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from dataclasses import dataclass
from enum import Enum
from decimal import Decimal
from collections.abc import Mapping, Sequence, Set

class Kind(Enum):
    NULL = 'null'
    TYPED_OBJECT = 'typed_object'
    DYNAMIC_OBJECT = 'dynamic_object'
    SCALAR = 'scalar'
    COLLECTION = 'collection'
    MAP = 'map'

@dataclass(frozen=True)
class ValueMetadata:
    kind: Kind
    value_class: type
    object_metadata: object = None
    def getKind(self): return self.kind
    def getValueClass(self): return self.value_class
    def getObjectMetadata(self): return self.object_metadata
    def getItemMetadata(self, aItem): return resolve(aItem)

NULL_TYPE = ValueMetadata(Kind.NULL, type(None))

def resolve(aValue):
    from .aic_smart_data_object import AIcSmartDataObject
    from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
    from .aic_variant_smart_data_object import AIcVariantSmartDataObject
    if aValue is None: return NULL_TYPE
    if isinstance(aValue, AIcSmartDataObjectProxy): aValue = aValue._proxied_object
    if isinstance(aValue, AIcSmartDataObject):
        owner = getattr(aValue, '_delegate', None)
        if owner is not None: aValue = owner
        return ValueMetadata(Kind.DYNAMIC_OBJECT if isinstance(aValue, AIcVariantSmartDataObject)
                             else Kind.TYPED_OBJECT, type(aValue), aValue._metadata())
    from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar
    from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
    if isinstance(aValue, AIiVariantValue): return resolve(aValue.value)
    if isinstance(aValue, AIiVariantScalar): return resolve(aValue.toWireValue())
    if isinstance(aValue, (str, int, float, bool, Decimal, Enum, AIcUri)):
        return ValueMetadata(Kind.SCALAR, type(aValue))
    if isinstance(aValue, Mapping): return ValueMetadata(Kind.MAP, type(aValue))
    if isinstance(aValue, (Sequence, Set)): return ValueMetadata(Kind.COLLECTION, type(aValue))
    raise TypeError('Unsupported variant value: ' + repr(type(aValue)))
