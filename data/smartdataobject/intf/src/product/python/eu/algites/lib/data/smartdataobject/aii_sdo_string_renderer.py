"""Explicit raw/effective and identity-aware SDO diagnostic rendering contract."""
from __future__ import annotations
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from abc import ABC, abstractmethod
from typing import TYPE_CHECKING
if TYPE_CHECKING:
    from .aii_smart_data_object import AIiSmartDataObject
    from .ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode
    from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode

class AIiSdoStringRenderer(ABC, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def getTextFormatProfile(self):
        """Return the profile selected by the factory category."""

    """A renderer must not mutate the object or materialize raw defaults."""
    @abstractmethod
    def render(self, aObject: 'AIiSmartDataObject', aValueMode: 'AInSdoFieldValueLoadingMode',
               aReferenceMode: 'AInTextOutputObjectReferenceMode') -> str:
        """Render using both explicit policies or reject unsupported modes."""
