from eu.algites.lib.text.localization.base.aii_localized_text_base import AIiLocalizedTextBase
from eu.algites.lib.text.localization.base.aii_localized_text_variant_base import AIiLocalizedTextVariantBase
from eu.algites.lib.text.localization.base.ais_localization_utils import AIsLocalizationUtils
from eu.algites.lib.text.localization.model.aii_localized_text import AIiLocalizedText
from eu.algites.lib.text.localization.model.impl.aicgd_localized_text_1 import AIcgdLocalizedText_1
from eu.algites.lib.text.localization.model.impl.aicgd_localized_text_variant_1 import AIcgdLocalizedTextVariant_1


def test_generated_model_and_read_only_projection():
    locModel = AIcgdLocalizedText_1()
    assert isinstance(locModel, AIiLocalizedText)
    for locLanguage, locText in [(None, 'neutral'), ('cs', 'Czech'), ('cs_CZ', 'exact')]:
        locVariant = AIcgdLocalizedTextVariant_1()
        assert isinstance(locVariant, AIiLocalizedTextVariantBase)
        if locLanguage is not None:
            locVariant.setLanguage(locLanguage)
        locVariant.setText(locText)
        locModel.getVariantsList().add(locVariant)
    for locObject in (locModel, locModel.getReadOnlyProxy()):
        assert isinstance(locObject, AIiLocalizedTextBase)
        assert AIsLocalizationUtils.resolveText(locObject, 'cs-CZ') == 'exact'
        assert AIsLocalizationUtils.resolveText(locObject, 'cs-SK') == 'Czech'
        assert AIsLocalizationUtils.resolveText(locObject, 'en') == 'neutral'

def test_resource_key_fallback_and_immutable_business_value():
    from eu.algites.lib.text.localization.model.aic_localized_text import AIcLocalizedText

    locModel = AIcgdLocalizedText_1()
    locModel.setResourceKey("message.key")
    assert locModel.getReadOnlyProxy().getResourceKey() == "message.key"
    assert AIsLocalizationUtils.resolveText(locModel, "cs") == "message.key"
    locText = AIcLocalizedText.from_value({"ResourceKey": "message.key", "Variants": [
        {"Text": "Default"}, {"Language": "cs", "Text": "Česky"}]})
    assert locText.fallback == "Default"
    assert AIsLocalizationUtils.resolveText(locText, "cs-CZ") == "Česky"
    assert AIcLocalizedText.from_value({"ResourceKey": "message.key"}).fallback == "message.key"
