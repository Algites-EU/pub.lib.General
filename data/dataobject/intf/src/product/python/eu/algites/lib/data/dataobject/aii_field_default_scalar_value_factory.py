"""Specialized SPI for scalar lexical default values."""
from .aii_field_default_value_factory import AIiFieldDefaultValueFactory

class AIiFieldDefaultScalarValueFactory(AIiFieldDefaultValueFactory, abstract=True):
    pass
