from abc import ABC, abstractmethod
from typing import Mapping
from .aicd_diagnostic_information import AIcdDiagnosticInformation

class AIiDiagnosticCatalog(ABC):
    @abstractmethod
    def create(self, aDefinitionId: str, aParameters: Mapping[str, object]) -> AIcdDiagnosticInformation:
        raise NotImplementedError
