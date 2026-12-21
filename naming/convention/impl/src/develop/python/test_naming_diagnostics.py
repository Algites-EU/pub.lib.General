"""The real shared catalog must render diagnostics, not the bootstrap fallback."""
from pathlib import Path
from tempfile import TemporaryDirectory

from eu.algites.lib.naming.convention.ais_naming_diagnostic_ids import AIsNamingDiagnosticIds as D
from eu.algites.lib.naming.convention.ais_naming_diagnostics import AIcNamingException, _catalog, information
from eu.algites.lib.naming.convention.aii_name_component_value import AIiNameComponentValue
from eu.algites.lib.naming.convention.aicd_multiple_name_component_value import AIcdMultipleNameComponentValue
from eu.algites.lib.naming.convention.impl.standard.aic_name_convention_catalog import AIcNameConventionCatalog


def rejects(code, action, expected=None):
    try:
        action()
    except AIcNamingException as exc:
        diagnostic = exc.diagnostic
        assert diagnostic.definitionId == code
        assert diagnostic.hint and 'Hint:' in str(exc)
        assert not diagnostic.message.startswith('Naming diagnostic unavailable')
        if expected:
            for key, value in expected.items():
                assert diagnostic.parameters[key] == value
        return exc
    raise AssertionError(f'Expected {code}')


def test_catalog_definitions_render():
    ids = {value for key, value in vars(D).items() if key.isupper()}
    loaded = set()
    for category in ('ALG-LIB-NAM-ERR', 'ALG-LIB-NAM-FTL'):
        for definition in _catalog(category).getDefinitions():
            code = definition.getId()
            params = {p.getId(): 1 if p.getType().name == 'INTEGER' else 'sample'
                      for p in definition.getParametersList()}
            occurrence = information(code, **params)
            assert occurrence.hint and not occurrence.message.startswith('Naming diagnostic unavailable')
            assert occurrence.parameters == params
            loaded.add(code)
    assert loaded == ids


def test_reference_and_value_diagnostics():
    catalog = AIcNameConventionCatalog({'NameCompositions': {'root': {'Segments': [{'Ref': 'missing'}]}}},
                                      catalog_source='example.yml')
    rejects(D.UNRESOLVED_COMPOSITION_REFERENCE, lambda: catalog.composition('root'),
            {'reference': 'missing', 'referenceChain': 'root -> missing', 'catalogSource': 'example.yml'})
    rejects(D.MISSING_NAMING_VARIABLE, lambda: AIiNameComponentValue.require_single_value({}, 'identifier'),
            {'variableName': 'identifier'})
    rejects(D.INVALID_COMPONENT_VALUE_KIND, lambda: AIiNameComponentValue.require_single_value(
        {'identifier': AIcdMultipleNameComponentValue(['x'])}, 'identifier'),
        {'expectedKind': 'single', 'actualKind': 'multiple'})
    rejects(D.UNKNOWN_NAMING_PROFILE, lambda: catalog.profile('missing'))


def test_loading_and_repetition_diagnostics():
    with TemporaryDirectory() as directory:
        path = Path(directory) / 'catalog.yml'
        assert isinstance(rejects(D.CATALOG_NOT_FOUND, lambda: AIcNameConventionCatalog.load(path)), FileNotFoundError)
        path.write_text('broken: [', encoding='utf-8')
        exc = rejects(D.INVALID_CATALOG_SYNTAX, lambda: AIcNameConventionCatalog.load(path))
        assert isinstance(exc.diagnostic.parameters['line'], int)
        path.write_text('NameCompositions:\n  root:\n    Segments:\n      - Ref: missing\n        MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}\n', encoding='utf-8')
        rejects(D.UNRESOLVED_COMPOSITION_REFERENCE, lambda: AIcNameConventionCatalog.load(path),
                {'catalogSource': str(path.resolve()), 'reference': 'missing'})
    segment = {'Kind': 'variable', 'Name': 'x', 'Regexp': 'a', 'MultiValueContent': {
        'MinOccurrences': 2, 'MaxOccurrences': 1}}
    rejects(D.INVALID_REPETITION_CARDINALITY, lambda: AIcNameConventionCatalog(
        {'NameCompositions': {'root': {'Segments': [segment]}}}),
        {'minOccurrences': '2', 'maxOccurrences': '1'})
    dup = {'Kind': 'variable', 'Name': 'x', 'Regexp': 'a'}
    rejects(D.DUPLICATE_CAPTURE_NAME, lambda: AIcNameConventionCatalog({
        'NameCompositions': {'root': {'Segments': [dup, dup]}},
        'NameConventions': {'profile': {'StructureNaming': {'type_name': 'root'}}}
    }).pattern('profile', 'type_name'), {'captureName': 'x'})
