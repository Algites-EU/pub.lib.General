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
    assert engine.get_name_convention_ids() == ('database_1',)
    assert engine.get_name_convention_ids({'file_name_stem', 'file_name_suffix'}) == ()  # Arbitrary SQL profiles are not filename recognizers.
    assert engine.composition_reference('database_1', 'physical_table') == 'sql-table'
    assert engine.compose_name_value('database_1', 'physical_table', AIiNameComponentValue.single_values({'identifier': 'orders'})) == 'tbl_orders'
    assert engine.is_name_value_matching_convention('database_1', 'physical_table', 'tbl_orders')
    assert engine.recognize_filename('tbl_orders') is None


def test_conversion_uses_declared_style_not_identifier_name():
    engine = AIcNameConventionCatalog({
        'VariableConventions': {
            'one': {'Regexp': r'[a-z_]+', 'ConversionStyle': 'lower_snake'},
            'two': {'Regexp': r'[A-Z][A-Za-z]+', 'ConversionStyle': 'upper_camel'},
        },
    })
    assert engine.convert_variable_value_between_conventions('user_name', 'one', 'two') == 'UserName'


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
    assert source.resolve_variable_convention_id('pair', 'type_name', 'region') == 'word'
    assert source.convert('central_europe/user_account', 'pair', target, 'pair', 'type_name') == 'CentralEurope/UserAccount'


def test_compose_name_value_with_independent_variable_conventions():
    catalog = AIcNameConventionCatalog({
        'VariableConventions': {
            'snake': {'Regexp': '[a-z_]+', 'ConversionStyle': 'lower_snake'},
            'camel': {'Regexp': '[A-Z][A-Za-z]+', 'ConversionStyle': 'upper_camel'},
            'kebab': {'Regexp': '[a-z-]+', 'ConversionStyle': 'lower_kebab'},
        },
        'NameCompositions': {'pair': {'Segments': [
            {'Kind': 'variable', 'Name': 'region', 'Convention': 'camel'},
            {'Kind': 'constant_string', 'Value': '/'},
            {'Kind': 'variable', 'Name': 'category', 'Convention': 'camel'},
        ]}},
        'NameConventions': {
            'pair': {'StructureNaming': {'qualified_name': 'pair'}},
            'disabled': {'StructureNaming': {'qualified_name': ''}},
        },
    })
    assert catalog.get_name_convention_ids() == ('pair', 'disabled')
    assert catalog.get_name_convention_ids({'qualified_name'}) == ('pair',)
    assert catalog.has_structural_role('pair', 'qualified_name')
    assert not catalog.has_structural_role('disabled', 'qualified_name')
    assert catalog.resolve_variable_convention_id('pair', 'qualified_name', 'region') == 'camel'
    assert catalog.resolve_variable_convention_id('pair', 'qualified_name', 'missing') is None
    original = AIiNameComponentValue.single_values({'region': 'central_europe', 'category': 'user-account'})
    name = catalog.compose_name_value('pair', 'qualified_name', original,
                                      {'region': 'snake', 'category': 'kebab'})
    assert name == 'CentralEurope/UserAccount'
    assert catalog.extract_variable_values('pair', 'qualified_name', name) == AIiNameComponentValue.single_values({
        'region': 'CentralEurope', 'category': 'UserAccount'})
    assert catalog.is_name_value_matching_convention('pair', 'qualified_name', name)
