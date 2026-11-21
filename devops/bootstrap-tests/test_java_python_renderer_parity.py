"""Java/Python parity guards for the renderer SPI and distribution metadata.

This is a static cross-language contract check. The behavioral renderer tests
are separate (Java TestNG and Python pytest) and remain required.
"""
from __future__ import annotations

import ast
import re
import tomllib
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[2]
SPI = 'eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory'
PROVIDERS = (
    ('impl/format/json', 'AIcJsonSdoStringRendererFactory', 'aic_json_sdo_string_renderer_factory',
     'algites-json', {'json-standard-1', 'json-dotnet-preserve-1', 'json-diagnostic-1'},
     'algites_json_sdo_renderer'),
    ('impl/format/yaml', 'AIcYamlSdoStringRendererFactory', 'aic_yaml_sdo_string_renderer_factory',
     'algites-yaml', {'yaml-standard-1', 'yaml-native-references-1', 'yaml-diagnostic-1'},
     'algites_yaml_sdo_renderer'),
    ('impl/format/xml', 'AIcXmlSdoStringRendererFactory', 'aic_xml_sdo_string_renderer_factory',
     'algites-xml-diagnostic', {'xml-diagnostic-1'}, 'algites_xml_sdo_renderer'),
    ('impl/common', 'AIcDefaultSdoStringRendererFactory',
     'aic_default_sdo_string_renderer_factory', 'algites-sdo-default-output',
     {'algites-sdo-default-output_1'}, 'algites_sdo_default_renderer'),
    ('impl/format/xml', 'AIcXmlXsdSdoStringRendererFactory',
     'aic_xml_xsd_sdo_string_renderer_factory', 'algites-xml-xsd', {'xml-xsd-1'},
     'algites_xml_xsd_sdo_renderer'),
)


def _paths(artifact: str, java_name: str, python_name: str):
    path = ROOT / 'data/smartdataobject' / artifact
    java_package = ('eu/algites/lib/data/smartdataobject/impl/common' if artifact == 'impl/common'
                    else 'eu/algites/lib/data/smartdataobject/impl/format/' + artifact.split('/')[-1])
    return (path,
            path / 'src/product/java' / java_package / f'{java_name}.java',
            path / 'src/product/python' / java_package / f'{python_name}.py')


@pytest.mark.parametrize('artifact,java_name,python_name,provider_id,expected,entry', PROVIDERS)
def test_java_and_python_factory_ids_and_categories_match(
        artifact, java_name, python_name, provider_id, expected, entry):
    """The public category set and provider ID must be identical in both languages."""
    _, java_path, python_path = _paths(artifact, java_name, python_name)
    source = java_path.read_text(encoding='utf-8')
    annotation = re.search(
        r'@AIaCategoryProviderFactory\s*\(\s*providerId\s*=\s*"([^"]+)"\s*,\s*'
        r'categories\s*=\s*\{([^}]+)\}', source, re.S)
    assert annotation, java_path
    java_id, categories = annotation.groups()
    java_categories = set(re.findall(r'"([^"]+)"', categories))

    tree = ast.parse(python_path.read_text(encoding='utf-8'))
    factory = next(item for item in tree.body if isinstance(item, ast.ClassDef)
                   and item.name == java_name)
    decorator = next(item for item in factory.decorator_list if isinstance(item, ast.Call)
                     and isinstance(item.func, ast.Name)
                     and item.func.id == 'category_provider_factory')
    arguments = {key.arg: ast.literal_eval(key.value) for key in decorator.keywords}
    assert java_id == arguments['provider_id'] == provider_id
    assert java_categories == set(arguments['categories']) == expected


@pytest.mark.parametrize('artifact,java_name,python_name,provider_id,expected,entry', PROVIDERS)
def test_factory_registration_is_complete_in_both_packages(
        artifact, java_name, python_name, provider_id, expected, entry):
    """Factories must be discoverable from Java services and installed Python wheels."""
    path, java_path, python_path = _paths(artifact, java_name, python_name)
    fqcn = re.search(r'^package\s+([^;]+);', java_path.read_text(), re.M).group(1)
    service = path / 'src/product/config.java/META-INF/services' / SPI
    registered = {line.strip() for line in service.read_text().splitlines()
                  if line.strip() and not line.lstrip().startswith('#')}
    assert f'{fqcn}.{java_name}' in registered

    configuration = path / 'src/develop/config.python/pyproject-entry-points.toml'
    entrypoints = tomllib.loads(configuration.read_text())['project']['entry-points']
    assert entrypoints['eu.algites.lib.factory.cpdiscovery.factories'][entry] == (
        f'{fqcn}.{python_name}:{java_name}')
