from abc import ABC, abstractmethod
from typing import Mapping
from .aicd_observation import AIcdObservation

class AIiObservationCatalog(ABC):
    @abstractmethod
    def create(self, aItemId: str, aParameters: Mapping[str, object]) -> AIcdObservation:
        raise NotImplementedError
