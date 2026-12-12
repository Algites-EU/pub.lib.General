from eu.algites.lib.common.object.props.labels.aia_field_label import AIaFieldLabel
from eu.algites.lib.common.object.props.labels.ais_field_label_utils import AIsFieldLabelUtils


class Example:
    @AIaFieldLabel(label='fallback', labels=(
        AIaFieldLabel.Entry('script', localeCode='zh_Hant'),
        AIaFieldLabel.Entry('language', localeCode='ZH'),
        AIaFieldLabel.Entry('exact', localeCode='zh-Hant-TW')))
    def getName(self):
        pass


def test_normalized_locale_fallback():
    assert AIsFieldLabelUtils.findLabel(Example, 'name', aRenderingOutputLocale='ZH_hant_tw') == 'exact'
    assert AIsFieldLabelUtils.findLabel(Example, 'name', aRenderingOutputLocale='zh-Hant-HK') == 'script'
    assert AIsFieldLabelUtils.findLabel(Example, 'name', aRenderingOutputLocale='zh-CN') == 'language'
    assert AIsFieldLabelUtils.findLabel(Example, 'name', aRenderingOutputLocale='en') == 'fallback'
