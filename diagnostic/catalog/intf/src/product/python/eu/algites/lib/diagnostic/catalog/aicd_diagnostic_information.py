from dataclasses import dataclass
from types import MappingProxyType
from typing import Mapping

@dataclass(frozen=True)
class AIcdDiagnosticInformation:
    catalogId: str
    definitionId: str
    parameters: Mapping[str, object]
    message: str
    hint: str | None
    documentationUrl: str | None

    def __post_init__(self):
        object.__setattr__(self, 'parameters', MappingProxyType(dict(self.parameters)))
