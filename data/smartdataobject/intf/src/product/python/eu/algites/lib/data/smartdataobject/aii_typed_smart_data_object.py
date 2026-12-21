"""Contract for statically typed SmartDataObjects."""
from .aii_smart_data_object import AIiSmartDataObject


class AIiTypedSmartDataObject(AIiSmartDataObject, abstract=True):
    """Mutable SDO whose field definitions are statically declared by its type."""
