from eu.algites.lib.naming.convention.aicd_multiple_name_component_value import AIcdMultipleNameComponentValue as Multiple
"""N7a/N7b: catalog validation and complete repeated-region matching."""
from eu.algites.lib.naming.convention.impl.standard.aic_name_convention_catalog import AIcNameConventionCatalog


def variable(name, regex, bounds=None, *, reference=False):
    key, field = ('NameConvention', 'Convention') if reference else ('NameRegexp', 'Regexp')
    payload = {'Name': name, field: regex}
    if bounds is not None:
        payload['MultiValueContent'] = bounds
    return {'NameFragmentsSegmentValue': {'Kind': 'variable', 'Content': {key: payload}}}


def literal(value):
    return {'NameFragmentsSegmentValue': {'Kind': 'constant_string', 'Content': {'Value': value}}}


def ref(name, bounds=None):
    payload = {'Ref': name}
    if bounds is not None:
        payload['MultiValueContent'] = bounds
    return {'NameFragmentsSegmentReference': payload}


def cardinality(lo=0, hi='unbounded'):
    return {'MinOccurrences': lo, 'MaxOccurrences': hi}


def catalog(compositions):
    return AIcNameConventionCatalog({
        'VariableConventions': {'letter': {'Regexp': '[a-z]'}},
        'NameCompositions': {name: {'Segments': segments} for name, segments in compositions.items()},
        'NameConventions': {'profile': {'StructureNaming': {'type_name': 'root'}}},
    })


def rejects(action):
    try:
        action()
    except ValueError:
        return
    raise AssertionError('Expected invalid repeated naming declaration or unsupported operation')


def test_direct_repetition():
    for segment in (variable('letter', '[a-z]', cardinality(1, 3)),
                    variable('letter', 'letter', cardinality(1, 3), reference=True)):
        c = catalog({'root': [segment]})
        assert c.is_name_value_matching_convention('profile', 'type_name', 'a')
        assert c.is_name_value_matching_convention('profile', 'type_name', 'abc')
        assert not c.is_name_value_matching_convention('profile', 'type_name', '')
        assert not c.is_name_value_matching_convention('profile', 'type_name', 'abcd')
        assert not c.is_name_value_matching_convention('profile', 'type_name', 'A')
        assert c.extract_variable_values('profile', 'type_name', 'abc') == {'letter': Multiple(['a', 'b', 'c'])}
        assert c.compose_name_value('profile', 'type_name', {'letter': Multiple(['a', 'b', 'c'])}) == 'abc'
        rejects(lambda: c.compose_name_value('profile', 'type_name', {}))


def test_repeated_composition_retains_entire_region():
    c = catalog({
        'pair': [variable('key', '[a-z]+'), literal('='), variable('value', '[0-9]+'), literal(';')],
        'alias': [ref('pair')],
        'root': [literal('['), ref('alias', cardinality()), literal(']')],
    })
    m = c.pattern('profile', 'type_name').fullmatch('[width=100;height=200;]')
    assert m is not None and m.group('RepeatBlock1') == 'width=100;height=200;'
    assert c.is_name_value_matching_convention('profile', 'type_name', '[]')
    assert not c.is_name_value_matching_convention('profile', 'type_name', '[width=100;height=200]')
    assert len(c.segments('profile', 'type_name')[1]['Repeat']) == 4


def test_repetition_path_and_zero_cardinality():
    defs = {'path': [variable('schemaPath', '[^/]+'), literal('/')]}
    c = catalog({**defs, 'root': [ref('path', cardinality())]})
    assert c.is_name_value_matching_convention('profile', 'type_name', 'eu/algites/example/')
    assert not c.is_name_value_matching_convention('profile', 'type_name', 'eu/algites/example')
    c = catalog({**defs, 'root': [ref('path', cardinality(0, 0))]})
    assert c.is_name_value_matching_convention('profile', 'type_name', '')
    assert not c.is_name_value_matching_convention('profile', 'type_name', 'eu/')


def test_invalid_repetition_rejected_at_loading():
    for bounds in (cardinality(-1), cardinality(2, 1), cardinality(0, '5'),
                   cardinality(True), cardinality(0, 2147483648), {'MinOccurrences': 0}):
        rejects(lambda: catalog({'root': [variable('x', '[a-z]', bounds)]}))
    for body in ([literal('/')], [variable('x', 'a*')], [variable('x', 'a', cardinality())]):
        rejects(lambda: catalog({'body': body, 'root': [ref('body', cardinality())]}))
    rejects(lambda: catalog({'root': [ref('missing', cardinality())]}))
    rejects(lambda: catalog({'root': [ref('loop', cardinality())], 'loop': [ref('root')]}))
    # Duplicate captures in a repeated block cannot be represented by the value map.
    rejects(lambda: catalog({'root': [ref('body', cardinality())],
                             'body': [variable('x', 'a'), variable('x', 'b')]}))


def test_filename_recognition_does_not_return_last_capture():
    c = AIcNameConventionCatalog({
        'NameCompositions': {
            'stem': {'Segments': [variable('letter', '[a-z]', cardinality(1, 3))]},
            'suffix': {'Segments': [literal('.txt')]},
        },
        'NameConventions': {'profile': {'StructureNaming': {
            'file_name_stem': 'stem', 'file_name_suffix': 'suffix'}}},
    })
    assert c.filename_pattern('profile').fullmatch('abc.txt') is not None
    assert c.recognize_filename('abcd.txt') is None
    assert c.recognize_filename('abc.txt').variables == {'letter': Multiple(['a', 'b', 'c'])}


def test_parallel_values_roundtrip():
    c = catalog({'pair': [variable('key', '[a-z]+'), literal('='), variable('value', '[0-9]+'), literal(';')], 'root': [ref('pair', cardinality())]})
    values = {'key': Multiple(['width', 'height', 'width']), 'value': Multiple(['100', '200', '100'])}
    assert c.extract_variable_values('profile', 'type_name', 'width=100;height=200;width=100;') == values
    assert c.compose_name_value('profile', 'type_name', values) == 'width=100;height=200;width=100;'
    assert c.extract_variable_values('profile', 'type_name', '') == {'key': Multiple([]), 'value': Multiple([])}
    rejects(lambda: c.compose_name_value('profile', 'type_name', {'key': Multiple(['x']), 'value': Multiple([])}))
    c = catalog({'root': [variable('x', '[a-z]+', cardinality())]})
    rejects(lambda: c.extract_variable_values('profile', 'type_name', 'abc'))
