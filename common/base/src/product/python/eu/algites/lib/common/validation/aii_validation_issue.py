from __future__ import annotations
from abc import ABC, abstractmethod

from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiValidationIssue(ABC, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Locale None selects technical text; unknown non-None locales fall back to English."""
    @abstractmethod
    def getCode(self) -> str: ...
    @abstractmethod
    def getPath(self) -> str: ...
    @abstractmethod
    def getMessage(self, aLocale: str | None) -> str: ...
    @abstractmethod
    def getRelatedTopicText(self, aTopicId: str, aLocale: str | None) -> str | None: ...
