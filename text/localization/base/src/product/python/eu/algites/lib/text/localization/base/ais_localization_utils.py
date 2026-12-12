"""Stateless locale selection, independent of SDO and rendering."""
from .aii_localized_text_base import AIiLocalizedTextBase


class AIsLocalizationUtils:
    @staticmethod
    def normalizeLanguage(aLanguage: str | None) -> str | None:
        locCode = (aLanguage or '').strip().replace('_', '-').lower()
        return locCode if locCode and locCode != 'und' else None

    @staticmethod
    def localeCandidateCodes(aLanguage: str | None) -> list[str | None]:
        locCodes = []
        locCode = AIsLocalizationUtils.normalizeLanguage(aLanguage)
        while locCode:
            locCodes.append(locCode)
            locCode = locCode.rpartition('-')[0]
        return [*locCodes, None]

    @staticmethod
    def select(aLanguage, aLookup):
        for locCode in AIsLocalizationUtils.localeCandidateCodes(aLanguage):
            locValue = aLookup(locCode)
            if locValue is not None:
                return locValue
        return None

    @staticmethod
    def resolveText(aText: AIiLocalizedTextBase | None, aLanguage: str | None) -> str | None:
        if aText is None:
            return None
        locVariants = aText.getVariantsList()
        if locVariants is None:
            return aText.getResourceKey()
        locTexts = {}
        for locVariant in locVariants:
            if locVariant is None:
                continue
            locText = locVariant.getText()
            if locText is not None and locText.strip():
                locTexts.setdefault(AIsLocalizationUtils.normalizeLanguage(locVariant.getLanguage()), locText)
        return AIsLocalizationUtils.select(aLanguage, locTexts.get) or aText.getResourceKey()
