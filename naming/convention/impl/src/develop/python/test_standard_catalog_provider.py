"""Exercise the standard provider catalog through the typed factory contract."""
import pytest
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from eu.algites.lib.naming.convention.aii_name_convention_catalog import AIiNameConventionCatalog
from eu.algites.lib.naming.convention.aii_name_convention_catalog_provider_factory import AIiNameConventionCatalogProviderFactory
from eu.algites.lib.naming.convention.impl.standard.aic_abstract_standard_name_convention_catalog import AIcAbstractStandardNameConventionCatalog


class Catalog(AIcAbstractStandardNameConventionCatalog):
    def __init__(self, urls):
        super().__init__()
        self.urls = urls

    def get_catalog_source_urls(self) -> list[str]:
        return self.urls


class Factory(AIiNameConventionCatalogProviderFactory[AIiNameConventionCatalog, AIiCategoryProviderResolutionContext]):
    def __init__(self, urls):
        self.urls = urls

    def get_implementation_interface_type(self) -> type[AIiNameConventionCatalog]:
        return AIiNameConventionCatalog

    def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]:
        return AIiCategoryProviderResolutionContext

    def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiNameConventionCatalog:
        catalog = Catalog(self.urls)
        catalog.initialize_catalog()
        return catalog


def test_factory_loads_multiple_sources(tmp_path):
    urls = []
    for name in ('first', 'second'):
        path = tmp_path / (name + '.yml')
        path.write_text(f'SourceStructureNameConventions:\n  NameConventions:\n    NameConvention:\n      - name: {name}_1\n        StructureNaming:\n          Rule:\n            - StructuralRoleId: example\n              Value: example-stem\n', encoding='utf-8')
        urls.append(path.as_uri())
    factory = Factory(urls)
    catalog = factory.create_instance('example', None)
    assert set(catalog.get_name_convention_ids({'example'})) == {'first_1', 'second_1'}
    with pytest.raises(RuntimeError):
        catalog.initialize_catalog()


def test_provider_resolves_relative_standard_uri(tmp_path):
    from eu.algites.lib.naming.convention.impl.standard.aic_name_convention_catalog import AIcNameConventionCatalog
    standard = tmp_path / 'shared grammar.yml'
    standard.write_text(AIcNameConventionCatalog._read_standard_resource('standard-conventions.yml'), encoding='utf-8')
    directory = tmp_path / 'specific'
    directory.mkdir()
    source = directory / 'catalog.yml'
    source.write_text('StandardConventionsFile: "../shared%20grammar.yml"\n', encoding='utf-8')
    catalog = Factory([source.as_uri()]).create_instance('example', None)
    assert catalog.convert_variable_value_between_conventions('CustomerAddress', 'upper_camel_case_1', 'all_lower_1') == 'customeraddress'


def test_shared_source_and_duplicate_definition(tmp_path):
    from eu.algites.lib.naming.convention.ais_naming_diagnostics import AIcNamingException
    from eu.algites.lib.naming.convention.ais_naming_diagnostic_ids import AIsNamingDiagnosticIds as D
    standard = tmp_path / 'standard.yml'
    standard.write_text('VariableConventions: {}\n')
    first = tmp_path / 'first.yml'
    second = tmp_path / 'second.yml'
    first.write_text('StandardConventionsFile: standard.yml\nNameCompositions: {shared: {Segments: [{Kind: constant_string, Value: x}]}}\n')
    second.write_text('StandardConventionsFile: ./standard.yml\n')
    Factory([first.as_uri(), second.as_uri(), first.as_uri()]).create_instance('example', None)
    second.write_text(first.read_text())
    with pytest.raises(AIcNamingException) as exc:
        Factory([first.as_uri(), second.as_uri()]).create_instance('example', None)
    assert exc.value.diagnostic.definitionId == D.CONFLICTING_DEFINITION


def test_cyclic_source_reference(tmp_path):
    source = tmp_path / 'cycle.yml'
    source.write_text('StandardConventionsFile: ./cycle.yml\n')
    with pytest.raises(ValueError, match='Cyclic catalog source'):
        Factory([source.as_uri()]).create_instance('example', None)


def test_custom_catalog_application(tmp_path):
    from eu.algites.lib.naming.convention.impl.standard.aic_custom_name_convention_catalog import AIcCustomNameConventionCatalog
    from eu.algites.lib.naming.convention.ais_naming_diagnostics import AIcNamingException
    base = tmp_path / 'base.yml'
    base.write_text('''NameCompositions:
  original: {Segments: [{Kind: constant_string, Value: old}]}
  shared: {Segments: [{Kind: constant_string, Value: shared}]}
NameConventions:
  example: {StructureNaming: {type_name: original}}
''')
    custom = tmp_path / 'custom.yml'
    custom.write_text('''NameCompositions:
  original: {Segments: [{Kind: constant_string, Value: new}]}
  additional: {Segments: [{Ref: shared}]}
NameConventions:
  extra: {StructureNaming: {type_name: additional}}
''')
    standard = Factory([base.as_uri()]).create_instance('example', None)
    overlay = AIcCustomNameConventionCatalog([custom.as_uri()])
    effective = standard.create_new_catalog_by_apply_of(overlay)
    assert effective.compose_name_value('example', 'type_name', {}) == 'new'
    assert effective.compose_name_value('extra', 'type_name', {}) == 'shared'
    assert standard.compose_name_value('example', 'type_name', {}) == 'old'
    assert standard.get_name_convention_ids() == ('example',)
    assert effective is not standard.create_new_catalog_by_apply_of(overlay)
    custom.write_text('NameCompositions: {original: {Segments: [{Ref: missing}]}}\n')
    with pytest.raises(AIcNamingException):
        standard.create_new_catalog_by_apply_of(AIcCustomNameConventionCatalog([custom.as_uri()]))
    assert standard.compose_name_value('example', 'type_name', {}) == 'old'
