from collections.abc import Iterable

from eu.algites.lib.text.localization.base.aii_localized_text_base import AIiLocalizedTextBase
from eu.algites.lib.text.localization.base.aii_localized_text_variant_base import AIiLocalizedTextVariantBase
from eu.algites.lib.text.localization.base.ais_localization_utils import AIsLocalizationUtils as Utils


class Variant(AIiLocalizedTextVariantBase):
    def __init__(self, aLanguage, aText):
        self.language, self.text = aLanguage, aText

    def getLanguage(self) -> str | None:
        return self.language

    def getText(self) -> str:
        return self.text


class Text(AIiLocalizedTextBase):
    def getVariantsList(self) -> Iterable[AIiLocalizedTextVariantBase]:
        return [Variant('zh-Hant-TW', 'exact'), Variant('zh-Hant', 'script'),
                Variant('zh', 'language'), Variant('en', '  '), Variant(None, 'neutral')]


def test_fallback_without_sdo():
    locText = Text()
    assert Utils.resolveText(locText, 'ZH_hant_tw') == 'exact'
    assert Utils.resolveText(locText, 'zh-Hant-HK') == 'script'
    assert Utils.resolveText(locText, 'zh-CN') == 'language'
    assert Utils.resolveText(locText, 'en') == 'neutral'
    assert Utils.resolveText(locText, None) == 'neutral'
    assert Utils.resolveText(None, 'en') is None
