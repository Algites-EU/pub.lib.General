import pytest

from eu.algites.lib.common.uri.ais_uri_utils import extract_identity_path_components


@pytest.mark.parametrize("identifier, expected", [
    ('https://provider-a.org/a/b/c', ('provider-a.org', 'a', 'b', 'c')),
    ('https://example.org/a/config_2.xsd', ('example.org', 'a', 'config_2.xsd')),
    ('urn:example:a.b.c', ('example', 'a', 'b', 'c')),
    ('URN:example:a..b:c', ('example', 'a', 'b', 'c')),
    ('configuration', ('configuration',)),
    ('a.b.c', ('a.b.c',)),
    ('https://example.org:8443/a//b/?q=1#x', ('example.org:8443', 'a', 'b')),
    ('https://[::1]:8080/a%2Fb/%2E', ('[::1]:8080', 'a%2Fb', '%2E')),
    ('file:///a/b', ('a', 'b')),
    ('https://example.org/', ('example.org',)),
    ('urn:example:a.b?+r?=q#f', ('example', 'a', 'b')),
    ('mailto:a@example.org', ('mailto:a@example.org',)),
    ('file:///', ('file:///',)),
    ('urn:', ('urn:',)),
    ('https://example.org/a.b', ('example.org', 'a.b')),
])
def test_extract_identity_path_components(identifier, expected):
    assert extract_identity_path_components(identifier) == expected


@pytest.mark.parametrize("identifier", [None, ""])
def test_empty_identifier(identifier):
    with pytest.raises(ValueError):
        extract_identity_path_components(identifier)
