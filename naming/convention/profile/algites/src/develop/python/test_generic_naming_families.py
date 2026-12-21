"""The shared catalog must work for arbitrary naming domains and style IDs."""

from eu.algites.lib.naming.convention.aii_name_component_value import AIiNameComponentValue
from eu.algites.lib.naming.convention.impl.standard.aic_name_convention_catalog import AIcNameConventionCatalog


def test_arbitrary_domain_and_role_names():
    engine = AIcNameConventionCatalog({
        'NameCompositions': {'sql-table': {'Segments': [
            {'Kind': 'constant_string', 'Value': 'tbl_'},
            {'Kind': 'variable', 'Name': 'identifier', 'Convention': 'custom-prefix'}]}},
        'VariableConventions': {'custom-prefix': {'Regexp': r'[a-z]+'}},
        'SqlObjectConventions': {'NameConventions': {'database_1': {
            'StructureNaming': {'physical_table': 'sql-table'}}}},
    })
    assert engine.profile_names == ('database_1',)
    assert engine.names == ()  # Arbitrary SQL profiles are not filename recognizers.
    assert engine.composition_reference('database_1', 'physical_table') == 'sql-table'
    assert engine.format('database_1', 'physical_table', AIiNameComponentValue.single_values({'identifier': 'orders'})) == 'tbl_orders'
    assert engine.matches('database_1', 'physical_table', 'tbl_orders')
    assert engine.recognize_filename('tbl_orders') is None


def test_conversion_uses_declared_style_not_identifier_name():
    engine = AIcNameConventionCatalog({
        'VariableConventions': {
            'one': {'Regexp': r'[a-z_]+', 'ConversionStyle': 'lower_snake'},
            'two': {'Regexp': r'[A-Z][A-Za-z]+', 'ConversionStyle': 'upper_camel'},
        },
    })
    assert engine.convert_identifier_by_declared_style('user_name', 'one', 'two') == 'UserName'


def test_two_arbitrary_variables_use_independent_conventions():
    def catalog(style, regex):
        return AIcNameConventionCatalog({
            'VariableConventions': {'word': {'Regexp': regex, 'ConversionStyle': style}},
            'NameCompositions': {'pair': {'Segments': [
                {'Kind': 'variable', 'Name': 'region', 'Convention': 'word'},
                {'Kind': 'constant_string', 'Value': '/'},
                {'Kind': 'variable', 'Name': 'category', 'Convention': 'word'}]}},
            'NameConventions': {'pair': {'StructureNaming': {'type_name': 'pair'}}},
        })
    source = catalog('lower_snake', '[a-z_]+')
    target = catalog('upper_camel', '[A-Z][A-Za-z]+')
    assert source.variable_convention('pair', 'type_name', 'region') == 'word'
    assert source.convert('central_europe/user_account', 'pair', target, 'pair', 'type_name') == 'CentralEurope/UserAccount'
