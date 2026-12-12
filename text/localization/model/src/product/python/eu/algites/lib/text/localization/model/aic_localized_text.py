from __future__ import annotations

from dataclasses import dataclass
from .aii_localized_text import AIiLocalizedText
from .aii_localized_text_variant import AIiLocalizedTextVariant
from eu.algites.lib.text.localization.base.ais_localization_utils import AIsLocalizationUtils


@dataclass(frozen=True)
class AIcLocalizedTextVariant(AIiLocalizedTextVariant):
    language: str | None
    text: str

    def __post_init__(self) -> None:
        if not isinstance(self.text, str) or not self.text:
            raise ValueError("variant text is required")

    def getLanguage(self) -> str | None:
        return self.language

    def getText(self) -> str:
        return self.text


@dataclass(frozen=True)
class AIcLocalizedText(AIiLocalizedText):
    """Immutable business value for localized text."""

    text: str | None = None
    resource_key: str | None = None
    variants: tuple[AIcLocalizedTextVariant, ...] = ()

    def __post_init__(self) -> None:
        object.__setattr__(self, "variants", tuple(self.variants))
        if self.text is not None and not self.text:
            raise ValueError("text must not be empty")
        if self.resource_key is not None and not self.resource_key:
            raise ValueError("resource key must not be empty")
        if self.text is None and self.resource_key is None and not self.variants:
            raise ValueError("localized text requires a variant or resource key")

    def getResourceKey(self) -> str | None:
        return self.resource_key

    def getVariantsList(self) -> tuple[AIcLocalizedTextVariant, ...]:
        return ((AIcLocalizedTextVariant(None, self.text),) if self.text is not None else ()) + self.variants

    @classmethod
    def from_value(cls, aValue: object) -> AIcLocalizedText | None:
        if aValue is None or isinstance(aValue, cls):
            return aValue
        if isinstance(aValue, str):
            return cls(text=aValue)
        if not isinstance(aValue, dict):
            raise TypeError("Expected localized text mapping")
        locText = aValue.get("Text", aValue.get("text"))
        locVariants = []
        for locItem in aValue.get("Variants", aValue.get("variants", ())):
            if locText is None and locItem.get("Language", locItem.get("language")) is None:
                locText = locItem.get("Text", locItem.get("text"))
            else:
                locVariants.append(AIcLocalizedTextVariant(locItem.get("Language", locItem.get("language")), locItem.get("Text", locItem.get("text"))))
        return cls(locText, aValue.get("ResourceKey", aValue.get("resource_key")), tuple(locVariants))

    @property
    def fallback(self) -> str | None:
        return AIsLocalizationUtils.resolveText(self, None)
