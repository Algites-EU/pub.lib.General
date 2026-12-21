import pytest
from eu.algites.lib.diagnostic.catalog.ais_diagnostic_catalog_loader import AIsDiagnosticCatalogLoader

DOCUMENT = """Id: test
Definitions:
  - Id: example
    LifecycleStatus: ACTIVE
    Notice: Historical context
    ReplacedByDefinitionIds: [test-000002]
    Message: 'Value {count}'
    Hint: 'Check {count}'
    Parameters:
      - Id: count
        Type: INTEGER
"""


def test_load_and_render(tmp_path, caplog):
    resource = tmp_path / 'catalog.yml'
    resource.write_text(DOCUMENT)
    result = AIsDiagnosticCatalogLoader.load(resource, 'test').create('example', {'count': 10})
    assert result.message == 'Value 10'
    assert result.hint == 'Check 10'
    assert 'does not match catalog prefix test-' in caplog.text


@pytest.mark.parametrize('document', ['Id: wrong', 'Id: test\nId: test', 'Id: test\nDefinitions: {}', DOCUMENT.replace('INTEGER', 'UNKNOWN'), DOCUMENT.replace('    LifecycleStatus: ACTIVE\n', ''), DOCUMENT.replace('ACTIVE', 'UNKNOWN'), DOCUMENT.replace('{count}', '{missing}'), 'Id: test\nUnknown: true'])
def test_reject_invalid(tmp_path, document, caplog):
    resource = tmp_path / 'catalog.yml'
    resource.write_text(document)
    locCatalog = AIsDiagnosticCatalogLoader.load(resource, 'test')
    assert not locCatalog.getDefinitions()
    assert 'Cannot load diagnostic catalog' in caplog.text
    assert locCatalog.create('missing', {'count': 10}).message == '*** catalog test does not contain the diagnostic item definition for code missing ***'


def test_missing_resource(tmp_path, caplog):
    locCatalog = AIsDiagnosticCatalogLoader.load(tmp_path / 'missing.yml', 'test')
    assert not locCatalog.getDefinitions()
    assert 'Cannot load diagnostic catalog' in caplog.text
    assert locCatalog.create('missing', {}).catalogId == 'test'


@pytest.mark.parametrize('status', ['ACTIVE', 'DEPRECATED', 'RETIRED'])
def test_lifecycle_and_valid_prefix(tmp_path, caplog, status):
    resource = tmp_path / 'catalog.yml'
    resource.write_text(DOCUMENT.replace('Id: example', 'Id: test-000001').replace('ACTIVE', status))
    result = AIsDiagnosticCatalogLoader.load(resource, 'test').create('test-000001', {'count': 10})
    assert result.message == 'Value 10'
    assert 'does not match catalog prefix' not in caplog.text


def test_model_lifecycle_metadata():
    from eu.algites.lib.diagnostic.catalog.aing_lifecycle_status_1 import AIngLifecycleStatus_1
    from eu.algites.lib.diagnostic.catalog.impl.aicgd_diagnostic_information_definition_1 import AIcgdDiagnosticInformationDefinition_1
    model = AIcgdDiagnosticInformationDefinition_1()
    model.setLifecycleStatus(AIngLifecycleStatus_1.DEPRECATED)
    for field in ('IntroducedInVersion', 'DeprecatedInVersion', 'RetiredInVersion', 'Notice'):
        getattr(model, 'set' + field)('example')
        assert getattr(model.getReadOnlyProxy(), 'get' + field)() == 'example'
    model.getReplacedByDefinitionIdsList().append('test-000002')
    assert list(model.getReadOnlyProxy().getReplacedByDefinitionIdsList()) == ['test-000002']
    assert model.getReadOnlyProxy().getLifecycleStatus() is AIngLifecycleStatus_1.DEPRECATED
    model._unset_LifecycleStatus()
    assert not model._isPresent_LifecycleStatus()
