"""Specialized SPI for lexical collection default items."""
from .aii_field_default_value_factory import AIiFieldDefaultValueFactory

class AIiFieldDefaultCollectionValueFactory(AIiFieldDefaultValueFactory, abstract=True):
    pass
