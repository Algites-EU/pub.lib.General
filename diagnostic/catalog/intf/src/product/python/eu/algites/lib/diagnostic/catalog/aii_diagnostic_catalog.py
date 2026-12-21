from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from abc import ABC, abstractmethod
from typing import Mapping, Optional, Tuple
from .aiig_diagnostic_information_definition_1 import AIigDiagnosticInformationDefinition_1
from .aicd_diagnostic_information import AIcdDiagnosticInformation

class AIiDiagnosticCatalog(ABC, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def getDefinition(self, aDefinitionId: str) -> Optional[AIigDiagnosticInformationDefinition_1]:
        """Find a read-only definition by exact ID, or None if not found."""
        raise NotImplementedError

    @abstractmethod
    def getDefinitions(self) -> Tuple[AIigDiagnosticInformationDefinition_1, ...]:
        """Return all read-only definitions in catalog declaration order."""
        raise NotImplementedError

    @abstractmethod
    def create(self, aDefinitionId: str, aParameters: Mapping[str, object]) -> AIcdDiagnosticInformation:
        raise NotImplementedError
