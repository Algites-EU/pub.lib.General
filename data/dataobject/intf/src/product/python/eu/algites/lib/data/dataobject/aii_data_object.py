"""Marker for a data object, independent of storage, serialization and mutability."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiDataObject(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Marker for a data object, independent of storage, serialization and mutability."""
    pass
