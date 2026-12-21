"""YAML sequence syntax parity with the Java provider."""
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_format_binding_provider import _Unmarshaller
import pytest
import yaml


def test_indentless_sequence_and_following_mapping():
    locExpected = {'Tags': ['alpha', 'beta'], 'Name': 'example'}
    assert _Unmarshaller._parse('Tags:\n- alpha\n- beta\nName: example\n') == locExpected
    assert _Unmarshaller._parse('Tags:\n  - alpha\n  - beta\nName: example\n') == locExpected


def test_nested_indentless_sequence():
    assert _Unmarshaller._parse('Outer:\n  Tags:\n  - alpha\n  Name: example\n') == {
        'Outer': {'Tags': ['alpha'], 'Name': 'example'}}


def test_unexpected_sequence_after_scalar_is_rejected():
    with pytest.raises(yaml.YAMLError):
        _Unmarshaller._parse('Name: example\n- alpha\n')
