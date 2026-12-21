"""Unit regressions for category-based renderer resolution and default output.

These tests do not import optional JSON/YAML/XML distributions: the common
runtime must work when no format-specific implementation is installed.
"""
import pytest
from eu.algites.lib.data.smartdataobject.aii_smart_data_object import AIiSmartDataObject
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory import AIiSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory_context import AIiSdoStringRendererFactoryContext
from eu.algites.lib.data.smartdataobject.impl.common.ais_sdo_string_renderer_discovery import AIsSdoStringRendererDiscovery
from eu.algites.lib.data.smartdataobject.impl.common.ais_sdo_string_rendering_defaults import AIsSdoStringRenderingDefaults
from eu.algites.lib.data.smartdataobject.impl.common.aic_default_sdo_string_renderer_factory import AIcDefaultSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode
from eu.algites.lib.text.format.ain_text_reference_encoding import AInTextReferenceEncoding
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode
from eu.algites.lib.text.format.aicd_standard_text_format_profile import AIcdStandardTextFormatProfile


_PROFILE = AIcdStandardTextFormatProfile('test-render-profile_1', 'TEST',
        AInTextReferenceEncoding.NONE, True, frozenset(AInTextOutputObjectReferenceMode))


class _Renderer(AIiSdoStringRenderer):
    def getTextFormatProfile(self):
        return _PROFILE

    def render(self, aObject: AIiSmartDataObject, aValueMode: AInSdoFieldValueLoadingMode, aReferenceMode: AInTextOutputObjectReferenceMode) -> str:
        return self.getTextFormatProfile().getId()


@category_provider_factory(provider_id='test-one', categories=('test-render-profile_1',))
class _FirstFactory(AIiSdoStringRendererFactory):
    def get_implementation_interface_type(self) -> type[AIiSdoStringRenderer]:
        return AIiSdoStringRenderer

    def get_context_interface_type(self) -> type[AIiSdoStringRendererFactoryContext]:
        return AIiSdoStringRendererFactoryContext

    def create_instance(self, category: str, context: AIiSdoStringRendererFactoryContext) -> AIiSdoStringRenderer:
        assert category == _PROFILE.getId()
        assert not hasattr(context, 'getProfile')
        return _Renderer()


@category_provider_factory(provider_id='test-two', categories=('test-render-profile_1',))
class _SecondFactory(_FirstFactory):
    pass


def test_category_controls_renderer_profile_and_provider_selection():
    before = AIsCategoryProviderDiscovery._registry
    registry = AIcCategoryProviderRegistry()
    try:
        registry.register_factories('test', (_FirstFactory(), _SecondFactory()))
        AIsCategoryProviderDiscovery.set_registry(registry)
        assert AIsSdoStringRendererDiscovery.createRenderer(_PROFILE, 'test-one').getTextFormatProfile() is _PROFILE
        assert AIsSdoStringRendererDiscovery.createRenderer(_PROFILE, 'test-two').getTextFormatProfile() is _PROFILE
        with pytest.raises(Exception):
            AIsSdoStringRendererDiscovery.createRenderer(_PROFILE)
        default_key = f'{AIiSdoStringRendererFactory.__module__}.{AIiSdoStringRendererFactory.__qualname__}.{_PROFILE.getId()}'
        registry.unregister_factories('test')
        registry.register_factories('default', (_FirstFactory(), _SecondFactory()), {default_key: 'test-two'})
        assert AIsSdoStringRendererDiscovery.createRenderer(_PROFILE).getTextFormatProfile() is _PROFILE
    finally:
        AIsCategoryProviderDiscovery.set_registry(before)


def test_default_profile_is_format_independent():
    old = AIsSdoStringRenderingDefaults.getDefaultProfile()
    try:
        builtin = AIsSdoStringRenderingDefaults.BUILTIN_DEFAULT_PROFILE
        assert builtin.getId() == 'algites-sdo-default-output_1'
        AIsSdoStringRenderingDefaults.setDefaultProfile(_PROFILE)
        assert AIsSdoStringRenderingDefaults.getDefaultProfile() is _PROFILE
        with pytest.raises(ValueError):
            AIsSdoStringRenderingDefaults.setDefaultProfile(None)
    finally:
        AIsSdoStringRenderingDefaults.setDefaultProfile(old)


def test_default_renderer_does_not_need_a_format_library():
    before = AIsCategoryProviderDiscovery._registry
    registry = AIcCategoryProviderRegistry()
    try:
        registry.register_factories('default', (AIcDefaultSdoStringRendererFactory(),))
        AIsCategoryProviderDiscovery.set_registry(registry)
        class EmptySDO(AIcTypedSmartDataObject):
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            pass
        obj = EmptySDO()
        output = AIsSdoStringRendererDiscovery.createRenderer(
            AIsSdoStringRenderingDefaults.BUILTIN_DEFAULT_PROFILE).render(
                obj, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.NO_REFERENCES)
        assert output == 'EmptySDO{}'
    finally:
        AIsCategoryProviderDiscovery.set_registry(before)


def test_blank_profile_identifiers_are_rejected_like_java():
    original = AIsSdoStringRenderingDefaults.getDefaultProfile()
    try:
        for profile_id, format_code in (('   ', 'TEST'), ('custom', '  ')):
            with pytest.raises(ValueError):
                AIcdStandardTextFormatProfile(profile_id, format_code,
                    AInTextReferenceEncoding.NONE, True,
                    frozenset(AInTextOutputObjectReferenceMode))
        assert AIsSdoStringRenderingDefaults.getDefaultProfile() is original
    finally:
        AIsSdoStringRenderingDefaults.setDefaultProfile(original)


def test_registry_reports_assignable_factory_categories_and_provider_filter():
    """Base-factory queries include all specializations, provider filter narrows them."""
    from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory
    registry = AIcCategoryProviderRegistry()
    registry.register_factories('builtins', (AIcDefaultSdoStringRendererFactory(),))
    expected = {'algites-sdo-default-output_1'}
    assert registry.get_available_categories(AIiCategoryProviderFactory) == expected
    assert registry.get_available_categories(AIiSdoStringRendererFactory) == expected
    assert registry.get_available_categories_for_provider(
        AIiCategoryProviderFactory, 'algites-sdo-default-output') == expected
    assert not registry.get_available_categories_for_provider(
        AIiCategoryProviderFactory, 'nonexistent')
