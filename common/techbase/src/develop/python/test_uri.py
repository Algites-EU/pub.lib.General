"""Contract tests for the immutable URI scalar."""
import pytest
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri


@pytest.mark.parametrize('value,absolute', [
    ('https://example.org/a%20b?q=x#section', True),
    ('file:///tmp/catalog.yml', True), ('urn:example:catalog', True),
    ('../standard.yml', False), ('#anchor', False), ('', False),
])
def test_uri_reference(value, absolute):
    uri = AIcUri(value)
    assert str(uri) == value
    assert uri.isAbsolute() is absolute


@pytest.mark.parametrize('value', ['a b', 'https://example.org/%zz', '1abc:x', 'http://[bad'])
def test_invalid_uri(value):
    with pytest.raises(ValueError):
        AIcUri(value)


def test_uri_equality():
    assert AIcUri('HTTP://EXAMPLE.ORG/a%2f') == AIcUri('http://example.org/a%2F')
    assert len({AIcUri('HTTP://EXAMPLE.ORG/a%2f'), AIcUri('http://example.org/a%2F')}) == 1
    assert AIcUri('urn:example:a') != 'urn:example:a'
