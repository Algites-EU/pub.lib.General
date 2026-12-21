"""Field default constructed by deserializing a representation in a selected format."""
from .aii_field_default_value_factory import AIiFieldDefaultValueFactory


class AIiFieldDefaultValueDeserializationFactory(AIiFieldDefaultValueFactory, abstract=True):
    pass
