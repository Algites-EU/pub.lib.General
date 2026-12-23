"""Regression coverage for the shared exclusive naming-segment grammar."""
from __future__ import annotations

from eu.algites.lib.naming.convention.aii_name_component_value import AIiNameComponentValue
import json
from pathlib import Path
import pytest
from jsonschema import Draft202012Validator
from eu.algites.lib.naming.convention.impl.standard.aic_name_convention_catalog import AIcNameConventionCatalog


REPOSITORY = Path(__file__).resolve().parents[7]
SCHEMAS = REPOSITORY / 'naming/convention/intf/src/product'


def segment_document(value: dict) -> dict:
    """Wrap internal test alternatives in the real named wire representation."""
    variant = 'NameFragmentsSegmentReference' if 'Ref' in value else 'NameFragmentsSegmentValue'
    if variant == 'NameFragmentsSegmentValue':
        payload = dict(value)
        content = {}
        if 'Name' in payload or 'Regexp' in payload:
            field = 'Convention' if 'Convention' in payload else 'Regexp'
            content['NameConvention' if field == 'Convention' else 'NameRegexp'] = {k: payload.pop(k) for k in ('Name', field) if k in payload}
        content.update({k: payload.pop(k) for k in ('Value', 'Convention', 'CustomConventionRegexp') if k in payload})
        payload['Content'] = content
    else:
        payload = value
    return {'NameFragments': {'NameFragment': [{'name': 'fragment', 'Segments': [{variant: payload}]}]}}


GOOD = [
    {'Ref': 'fragment_1'},
    {'Kind': 'constant_string', 'Value': ''},
    {'Kind': 'variable', 'Name': 'identifier', 'Convention': 'upper_camel_case_1'},
    {'Kind': 'variable', 'Name': 'version', 'Convention': 'positive_integer_1'},
    {'Kind': 'variable', 'Name': 'identifier', 'Regexp': r'[A-Z][a-z]+'},
    {'Kind': 'variable', 'Name': 'version', 'Regexp': r'[0-9]+'},
    {'Kind': 'variable', 'Name': 'region', 'Regexp': r'[a-z]+'},
]
BAD = [
    {'Kind': 'constant_string'},
    {'Kind': 'constant_string', 'Value': 'x', 'Convention': 'any'},
    {'Kind': 'identifier', 'Value': 'x'},
    {'Kind': 'identifier', 'Convention': 'a', 'CustomConventionRegexp': '(?<identifier>.*)'},
    {'Kind': 'identifier', 'Convention': 'a', 'Name': 'some'},
    {'Kind': 'identifier', 'Convention': 'a', 'Value': 'x'},
    {'Kind': 'version', 'Convention': 'a', 'Regexp': 'anything'},
    {'Kind': 'variable', 'Name': 'region'},
    {'Kind': 'variable', 'Name': 'region', 'Regexp': '[a-z]+', 'Value': 'x'},
    {'Ref': 'fragment_1', 'Kind': 'identifier'},
    {'Kind': 'version'},
]


@pytest.mark.parametrize('kind', ['jsondefs', 'yamldefs'])
def test_json_schema_segment_alternatives(kind):
    suffix = 'jsondef' if kind == 'jsondefs' else 'yamldef'
    file = SCHEMAS / kind / 'eu/algites/lib/naming/convention' / f'common-naming-conventions_1.{suffix}.schema.json'
    validator = Draft202012Validator(json.loads(file.read_text()))
    for value in GOOD:
        assert validator.is_valid(segment_document(value)), value
    for value in BAD:
        assert not validator.is_valid(segment_document(value)), value


@pytest.mark.parametrize('value', GOOD)
def test_python_catalog_accepts_valid_variants(value):
    AIcNameConventionCatalog(segment_document(value))


@pytest.mark.parametrize('value', BAD)
def test_python_catalog_rejects_invalid_variants(value):
    with pytest.raises(ValueError):
        AIcNameConventionCatalog(segment_document(value))


@pytest.mark.parametrize('regex', [r'([a-z]+', r'(?<part>[0-9]+)(?<part>[0-9]+)'])
def test_custom_regexp_requires_valid_syntax(regex):
    with pytest.raises(ValueError, match='regular expression'):
        AIcNameConventionCatalog(segment_document({'Kind': 'variable', 'Name': 'region', 'Regexp': regex}))


def test_custom_regexp_parses_and_formats():
    c = AIcNameConventionCatalog({'NameCompositions': {
        'example': {'Segments': [{'Kind': 'variable', 'Name': 'identifier', 'Regexp': r'[a-z]+'}]}
    }, 'NameConventions': {'profile': {'StructureNaming': {'type_name': 'example'}}}})
    assert c.extract_variable_values('profile', 'type_name', 'customer') == AIiNameComponentValue.single_values({'identifier': 'customer'})
    assert c.compose_name_value('profile', 'type_name', AIiNameComponentValue.single_values({'identifier': 'customer'})) == 'customer'
    with pytest.raises(ValueError):
        c.compose_name_value('profile', 'type_name', AIiNameComponentValue.single_values({'identifier': 'Customer'}))


def test_xml_xsd_enforces_exclusive_structure():
    """XSD 1.0 rejects structural conflicts in both fragment and composition segments."""
    from lxml import etree
    xsd = SCHEMAS / 'xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd'
    xml = xsd.read_text()
    tree = etree.fromstring(xml.encode())
    etree.SubElement(tree, '{http://www.w3.org/2001/XMLSchema}element',
                     name='Document', type='tns:CommonNamingConventions')
    validator = etree.XMLSchema(tree)

    def valid_segment(name: str, contents: str) -> bool:
        entry = 'NameFragment' if name == 'NameFragments' else 'NameComposition'
        key = 'name' if entry == 'NameFragment' else 'NameCompositionId'
        value = (f'<Document xmlns="https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd">'
                 f'<{name} xmlns=""><{entry} {key}="sample"><Segments>'
                 f'{contents}</Segments></{entry}></{name}></Document>')
        return validator.validate(etree.fromstring(value.encode()))

    for name in ('NameFragments', 'NameCompositions'):
        assert valid_segment(name, '<NameFragmentsSegmentReference><Ref>other</Ref></NameFragmentsSegmentReference>')
        assert valid_segment(name, '<NameFragmentsSegmentValue><Kind>constant_string</Kind><Content><Value>X</Value></Content></NameFragmentsSegmentValue>')
        assert valid_segment(name, '<NameFragmentsSegmentValue><Kind>variable</Kind><Content><NameConvention><Name>identifier</Name><Convention>lower_1</Convention></NameConvention></Content></NameFragmentsSegmentValue>')
        assert valid_segment(name, '<NameFragmentsSegmentValue><Kind>variable</Kind><Content><NameRegexp><Name>region</Name><Regexp>[a-z]+</Regexp></NameRegexp></Content></NameFragmentsSegmentValue>')
        assert not valid_segment(name, '<NameFragmentsSegmentValue><Kind>identifier</Kind><Content><Value>x</Value><Convention>a</Convention></Content></NameFragmentsSegmentValue>')
        assert not valid_segment(name, '<NameFragmentsSegmentValue><Kind>variable</Kind><Content><NameRegexp><Name>region</Name></NameRegexp></Content></NameFragmentsSegmentValue>')
        assert not valid_segment(name, '<NameFragmentsSegmentReference><Ref>other</Ref></NameFragmentsSegmentReference><NameFragmentsSegmentValue><Kind>version</Kind><Content><Value>1</Value></Content></NameFragmentsSegmentValue>')
