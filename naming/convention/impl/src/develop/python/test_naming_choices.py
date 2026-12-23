"""N8.2/N8.3: structural validation and unambiguous full-branch matching."""
from pathlib import Path
from tempfile import TemporaryDirectory

import yaml

from eu.algites.lib.naming.convention.aicd_multiple_name_component_value import AIcdMultipleNameComponentValue as Multiple
from eu.algites.lib.naming.convention.aicd_single_name_component_value import AIcdSingleNameComponentValue as Single
from eu.algites.lib.naming.convention.ais_naming_diagnostic_ids import AIsNamingDiagnosticIds as D
from eu.algites.lib.naming.convention.impl.standard.aic_name_convention_catalog import AIcNameConventionCatalog
from test_naming_diagnostics import rejects


def literal(value):
    return {'Kind': 'constant_string', 'Value': value}


def variable(name, regexp):
    return {'Kind': 'variable', 'Name': name, 'Regexp': regexp}


def sequence(*segments):
    return {'Segments': list(segments)}


def choice(*refs):
    return {'Choice': [{'Ref': ref} for ref in refs]}


def reference(ref, repeat=False):
    return {'Ref': ref, **({'MultiValueContent': {'MinOccurrences': 0, 'MaxOccurrences': 'unbounded'}} if repeat else {})}


def configuration(definitions, roles=None):
    return {
        # The same public wire form as the new schemas (no Content wrapper).
        'NameCompositions': {'NameComposition': [
            {'NameCompositionId': name, **body} for name, body in definitions.items()
        ]},
        'NameConventions': {'profile': {'StructureNaming': roles or {'type_name': 'root'}}},
    }


def catalog(definitions, roles=None):
    return AIcNameConventionCatalog(configuration(definitions, roles))


def versions():
    return {'prefixed': sequence(literal('v'), variable('version', '[0-9]+')),
            'bare': sequence(variable('version', '[0-9]+')),
            'root': choice('prefixed', 'bare')}


def test_choice_with_shared_capture_names_and_mismatch():
    c = catalog(versions())
    for name in ('v123', '123'):
        assert c.extract_variable_values('profile', 'type_name', name) == {'version': Single('123')}
        assert c.is_name_value_matching_convention('profile', 'type_name', name)
        assert c.pattern('profile', 'type_name').fullmatch(name).group('version') == '123'
    assert not c.is_name_value_matching_convention('profile', 'type_name', 'v')
    rejects(D.NAME_DOES_NOT_MATCH, lambda: c.extract_variable_values('profile', 'type_name', 'v'))
    rejects(D.AMBIGUOUS_CHOICE_FORMAT, lambda: c.compose_name_value('profile', 'type_name', {'version': Single('123')}))


def test_nested_choices_in_surrounding_sequence_with_parallel_values():
    defs = {
        'pair': sequence(variable('key', '[a-z]+'), literal('='), variable('value', '[0-9]+'), literal(';')),
        'pairs': sequence(literal('pairs:'), reference('pair', True)),
        'person': sequence(literal('id:'), variable('personId', '[0-9]+')),
        'user': sequence(literal('user:'), variable('userName', '[a-z]+')),
        'inner': choice('person', 'user'),
        'outer': choice('inner', 'pairs'),
        'left': sequence(literal('[')),
        'other': sequence(literal('<')),
        'opening': choice('left', 'other'),
        'root': sequence(reference('opening'), reference('outer'), literal(']')),
    }
    c = catalog(defs)
    assert c.extract_variable_values('profile', 'type_name', '[id:7]') == {'personId': Single('7')}
    assert c.extract_variable_values('profile', 'type_name', '<user:bob]') == {'userName': Single('bob')}
    assert c.extract_variable_values('profile', 'type_name', '[pairs:x=1;y=2;]') == {
        'key': Multiple(['x', 'y']), 'value': Multiple(['1', '2'])}
    assert c.extract_variable_values('profile', 'type_name', '<pairs:]') == {'key': Multiple([]), 'value': Multiple([])}
    assert not c.is_name_value_matching_convention('profile', 'type_name', '[id:7')


def test_overlapping_alternatives_never_select_first_even_for_same_captures():
    defs = {'a': sequence(variable('value', '[a-z]+')),
            'b': sequence(variable('value', '[a-z0-9]+')),
            'root': choice('a', 'b')}
    for order in (('a', 'b'), ('b', 'a')):
        c = catalog({**defs, 'root': choice(*order)})
        assert c.extract_variable_values('profile', 'type_name', 'abc0') == {'value': Single('abc0')}
        for action in (c.extract_variable_values, c.is_name_value_matching_convention):
            exc = rejects(D.AMBIGUOUS_CHOICE_PARSE, lambda: action('profile', 'type_name', 'abc'),
                          {'compositionId': 'profile/type_name', 'inputName': 'abc'})
            assert 'root -> a' in exc.diagnostic.parameters['matchingAlternatives']
            assert 'root -> b' in exc.diagnostic.parameters['matchingAlternatives']
    c = catalog({'a': sequence(literal('a')), 'b': sequence(literal('a')), 'root': choice('a', 'b')})
    rejects(D.AMBIGUOUS_CHOICE_PARSE, lambda: c.is_name_value_matching_convention('profile', 'type_name', 'a'))


def test_filename_recognition_across_stem_and_suffix_choices():
    defs = {**versions(), 'txt': sequence(literal('.txt')), 'xml': sequence(literal('.xml')),
            'suffix': choice('txt', 'xml')}
    roles = {'file_name_stem': 'root', 'file_name_suffix': 'suffix'}
    config = configuration(defs, roles)
    config['NameConventions']['second'] = {'StructureNaming': {
        'file_name_stem': 'prefixed', 'file_name_suffix': 'txt'}}
    c = AIcNameConventionCatalog(config)
    assert c.recognize_filename('123.xml').variables == {'version': Single('123')}
    assert c.filename_pattern('profile').fullmatch('123.xml') is not None
    assert c.recognize_filename('v123.txt', {'profile'}).convention_name == 'profile'
    assert c.recognize_filename('x.txt') is None
    rejects(D.AMBIGUOUS_FILENAME, lambda: c.recognize_filename('v123.txt'))
    defs['txt2'] = sequence(literal('.txt'))
    defs['suffix'] = choice('txt', 'txt2')
    c = catalog(defs, roles)
    rejects(D.AMBIGUOUS_CHOICE_PARSE, lambda: c.recognize_filename('v123.txt'))


def test_invalid_choice_rejected_at_loading_even_when_unused():
    defs = versions()
    for malformed in (choice('bare'), {'Choice': 'bare'}, {'Choice': [None, {'Ref': 'bare'}]},
                      {'Choice': [{'Ref': 'prefixed', 'MultiValueContent': {}}, {'Ref': 'bare'}]},
                      {**choice('bare', 'prefixed'), **sequence(literal('x'))},
                      {'Choice': [{'Ref': ' '}, {'Ref': 'bare'}]}):
        rejects(D.INVALID_CHOICE_DEFINITION, lambda: catalog({**defs, 'unused': malformed}))
    rejects(D.DUPLICATE_DEFINITION, lambda: catalog({**defs, 'unused': choice('bare', 'bare')}))
    rejects(D.UNRESOLVED_COMPOSITION_REFERENCE, lambda: catalog({**defs, 'unused': choice('bare', 'missing')}),
            {'reference': 'missing', 'referenceChain': 'unused -> missing'})
    rejects(D.CYCLIC_COMPOSITION_REFERENCE, lambda: catalog({
        **defs, 'root': choice('bare', 'loop'), 'loop': sequence(reference('root'))}))
    rejects(D.UNSUPPORTED_REPEATED_CHOICE, lambda: catalog({
        **defs, 'indirect': sequence(reference('root')), 'repeat': sequence(reference('indirect', True))}))
    rejects(D.DUPLICATE_CAPTURE_NAME, lambda: catalog({
        **defs, 'bad': sequence(variable('x', 'a'), variable('x', 'b')), 'unused': choice('bare', 'bad')}))
    config = configuration({**defs, 'unused': choice('bare', 'fragment')})
    config['NameFragments'] = {'fragment': sequence(literal('a'))}
    rejects(D.INVALID_CHOICE_DEFINITION, lambda: AIcNameConventionCatalog(config))


def test_merge_resolves_choice_references_against_complete_catalog():
    with TemporaryDirectory() as directory:
        root = Path(directory)
        first = root / 'first.yml'
        second = root / 'second.yml'
        first.write_text(yaml.safe_dump(configuration({'root': choice('prefixed', 'bare')})), encoding='utf-8')
        second.write_text(yaml.safe_dump({'NameCompositions': {
            'prefixed': versions()['prefixed'], 'bare': versions()['bare']}}), encoding='utf-8')
        rejects(D.UNRESOLVED_COMPOSITION_REFERENCE, lambda: AIcNameConventionCatalog.load(first))
        for paths in ([first, second], [second, first]):
            c = AIcNameConventionCatalog.load_many(paths)
            assert c.extract_variable_values('profile', 'type_name', 'v7') == {'version': Single('7')}
        rejects(D.UNRESOLVED_COMPOSITION_REFERENCE, lambda: AIcNameConventionCatalog.load_many([first]))


def test_format_choice_selects_most_components_and_validates_values():
    c = catalog({'plain': sequence(variable('name', '[a-z]+')),
                 'qualified': sequence(variable('prefix', '[0-9]+'), literal(':'), variable('name', '[a-z]+')),
                 'root': choice('plain', 'qualified')})
    assert c.compose_name_value('profile', 'type_name', {'name': Single('abc')}) == 'abc'
    assert c.compose_name_value('profile', 'type_name', {'name': Single('abc'), 'prefix': Single('7')}) == '7:abc'
    rejects(D.NO_FORMATTABLE_CHOICE_VARIANT, lambda: c.compose_name_value('profile', 'type_name', {}))


def test_standard_identity_choice_roundtrip():
    c = AIcNameConventionCatalog.load_resource('standard-schema-identity-conventions.yml')
    for value in ('https://example.org/a/b', 'http://example.org/a/b', 'file:///a/b',
                  'file://server/a/b', 'git+ssh://server/a/b', 'urn:example:a.b', 'urnicefalus.a.b'):
        components = c.extract_variable_values('standard-schema-identity_1', 'schema_identity', value)
        assert c.compose_name_value('standard-schema-identity_1', 'schema_identity', components) == value


def test_conversion_choice_and_explicit_target_values():
    c = catalog(versions(), {'type_name': 'root', 'bare': 'bare', 'prefixed': 'prefixed'})
    assert c.convert('v123', 'profile', c, 'profile', 'bare', 'type_name') == '123'
    assert c.convert('123', 'profile', c, 'profile', 'prefixed', 'bare', {'version': Single('456')}) == 'v456'
    rejects(D.AMBIGUOUS_CHOICE_CONVERSION, lambda: c.convert('123', 'profile', c, 'profile', 'type_name', 'bare'),
            {'sourceCompositionId': 'profile/bare', 'targetCompositionId': 'profile/type_name', 'inputName': '123'})
    rejects(D.NO_CONVERTIBLE_CHOICE_VARIANT, lambda: c.convert('123', 'profile', c, 'profile', 'type_name', 'bare', {'version': Single('bad')}))


def test_standard_identity_conversion():
    c = AIcNameConventionCatalog.load_resource('standard-schema-identity-conventions.yml')
    role = 'schema_identity'
    root = 'standard-schema-identity_1'
    for value in ('https://example.org/a/b', 'file:///a/b', 'urn:example:a.b', 'urnicefalus.a.b'):
        assert c.convert(value, root, c, root, role) == value
    assert c.convert('person', root, c, root, role, a_target_convention_component_values={
        'uriScheme': Single('https'), 'uriEmptyAuthoritySeparator': Single(''),
        'schemaPath': Multiple(['example.org', 'schemas'])}) == 'https://example.org/schemas/person'
    assert c.convert('https://example.org/a/b', root, c, 'standard-urn-schema-identity_1', role,
                     a_target_convention_component_values={'uriScheme': Single('urn'),
                         'schemaPath': Multiple(['example', 'org', 'a']),
                         'schemaPathSeparator': Multiple(['.', ':', '.'])}) == 'urn:example.org:a.b'


def test_nested_choice_conversion_of_parallel_components():
    def named(name, convention):
        return {'NameFragmentsSegmentValue': {'Kind': 'variable', 'Content': {
            'NameConvention': {'Name': name, 'Convention': convention}}}}
    defs = {
        'sourcePair': sequence(named('key', 'camel'), literal('='), variable('value', '[0-9]+'), literal(';')),
        'targetPair': sequence(named('key', 'snake'), literal('='), variable('value', '[0-9]+'), literal(';')),
        'sourceList': sequence(literal('src:'), reference('sourcePair', True)),
        'targetList': sequence(literal('dst:'), reference('targetPair', True)),
        'plain': sequence(variable('plain', '[a-z]+')),
        'inner': choice('targetList', 'plain'),
        'other': sequence(literal('other:'), variable('other', '[0-9]+')),
        'outer': choice('inner', 'other'),
        'source': choice('sourceList', 'plain'),
        'target': sequence(literal('['), reference('outer'), literal(']')),
    }
    config = configuration(defs, {'type_name': 'source', 'target': 'target'})
    config['VariableConventions'] = {
        'camel': {'Regexp': '[A-Z][A-Za-z0-9]*', 'ConversionStyle': 'upper_camel'},
        'snake': {'Regexp': '[a-z]+(?:_[a-z]+)*', 'ConversionStyle': 'lower_snake'},
    }
    c = AIcNameConventionCatalog(config)
    assert c.convert('src:FirstName=1;LastName=2;', 'profile', c, 'profile', 'target', 'type_name') == '[dst:first_name=1;last_name=2;]'
    assert c.convert('src:', 'profile', c, 'profile', 'target', 'type_name') == '[dst:]'
    assert c.convert('abc', 'profile', c, 'profile', 'target', 'type_name') == '[abc]'
    assert c.convert('src:FirstName=1;', 'profile', c, 'profile', 'target', 'type_name', {'key': Multiple(['custom_key'])}) == '[dst:custom_key=1;]'
    rejects(D.NO_CONVERTIBLE_CHOICE_VARIANT, lambda: c.convert('src:FirstName=1;', 'profile', c, 'profile', 'target', 'type_name', {'key': Multiple([])}))


def test_first_match_is_local_and_reports_registered_conventions():
    defs = {'a': sequence(variable('value', '[a-z]+')),
            'b': sequence(variable('value', '[a-z0-9]+')),
            'inner': {**choice('a', 'b'), 'ChoiceResolutionKind': 'first_match'},
            'other': sequence(literal('!')),
            'root': choice('inner', 'other')}
    config = configuration(defs)
    config['NameConventions'].update({
        name: {'StructureNaming': {'type_name': name}} for name in ('a', 'b', 'inner')})
    c = AIcNameConventionCatalog(config)
    result = c.extract_variable_values_with_conventions('profile', 'type_name', 'abc')
    assert result.components == {'value': Single('abc')}
    assert result.matched_convention_ids == ('profile', 'inner', 'a')
    assert c.extract_variable_values_with_conventions('profile', 'type_name', 'abc0').matched_convention_ids == ('profile', 'inner', 'b')
    rejects(D.AMBIGUOUS_CHOICE_FORMAT, lambda: c.compose_name_value('profile', 'type_name', {'value': Single('abc')}))
    rejects(D.INVALID_CHOICE_DEFINITION, lambda: catalog({**defs, 'root': {**choice('inner', 'other'), 'ChoiceResolutionKind': 'unknown'}}))
    rejects(D.INVALID_COMPOSITION_DEFINITION, lambda: catalog({**defs, 'root': {**sequence(literal('!')), 'ChoiceResolutionKind': 'first_match'}}))
    # Outer first-match cannot hide ambiguity within the selected inner unique choice.
    defs['root'] = {**choice('inner', 'other'), 'ChoiceResolutionKind': 'first_match'}
    defs['inner'] = choice('a', 'b')
    rejects(D.AMBIGUOUS_CHOICE_PARSE, lambda: catalog(defs).extract_variable_values('profile', 'type_name', 'abc'))


def test_standard_versioned_schema_identity_conventions():
    c = AIcNameConventionCatalog.load_resource('standard-schema-identity-conventions.yml')
    root, role = 'standard-schema-identity_1', 'schema_identity'
    for raw, protocol, variant, version in (
            ('HTTPS://example.org/a/model_1.2', 'https', 'versioned-underscore', '1.2'),
            ('http://example.org/model-v2', 'http', 'versioned-v-suffix', '2'),
            ('file:///a/model/2.1', 'file', 'versioned-path', '2.1'),
            ('git+ssh://server/v2/model', 'url', 'versioned-v-prefix-path', '2'),
            ('https://example.org/model/v2', 'https', 'versioned-v-path', '2'),
            ('URN:example:model:2.1', 'urn', 'versioned-path', '2.1'),
            ('model-2', 'plain', 'versioned-hyphen', '2'),
            ('model', 'plain', 'unversioned', None)):
        result = c.extract_variable_values_with_conventions(root, role, raw)
        assert result.components['schemaName'] == Single('model')
        assert result.components.get('schemaVersion') == (Single(version) if version else None)
        assert result.matched_convention_ids == (
            root, f'standard-{protocol}-schema-identity_1',
            f'standard-{protocol}-{variant}-schema-identity_1')
        assert c.compose_name_value(result.matched_convention_ids[-1], role, result.components) == raw
        assert c.extract_variable_values(root, role, raw) == result.components
        if protocol not in ('url', 'plain'):
            assert not c.is_name_value_matching_convention('standard-url-schema-identity_1', role, raw)
