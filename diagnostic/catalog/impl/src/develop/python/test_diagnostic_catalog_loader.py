import pytest
from eu.algites.lib.diagnostic.catalog.ais_diagnostic_catalog_loader import AIsDiagnosticCatalogLoader

DOCUMENT = """Id: test
Definitions:
  - Id: example
    Message: 'Value {count}'
    Hint: 'Check {count}'
    Parameters:
      - Id: count
        Type: INTEGER
"""


def test_load_and_render(tmp_path):
    resource = tmp_path / 'catalog.yml'
    resource.write_text(DOCUMENT)
    result = AIsDiagnosticCatalogLoader.load(resource, 'test').create('example', {'count': 10})
    assert result.message == 'Value 10'
    assert result.hint == 'Check 10'


@pytest.mark.parametrize('document', ['Id: wrong', 'Id: test\nId: test', 'Id: test\nDefinitions: {}', DOCUMENT.replace('INTEGER', 'UNKNOWN'), DOCUMENT.replace('{count}', '{missing}'), 'Id: test\nUnknown: true'])
def test_reject_invalid(tmp_path, document):
    resource = tmp_path / 'catalog.yml'
    resource.write_text(document)
    with pytest.raises(ValueError, match='Cannot load diagnostic catalog'):
        AIsDiagnosticCatalogLoader.load(resource, 'test')


def test_missing_resource(tmp_path):
    with pytest.raises(ValueError, match='Cannot load diagnostic catalog'):
        AIsDiagnosticCatalogLoader.load(tmp_path / 'missing.yml', 'test')
