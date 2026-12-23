"""Functional naming grammar and keyed-list tests; independent of bootstrap."""
from pathlib import Path
import pytest
from eu.algites.lib.naming.convention.impl.standard.aic_name_convention_catalog import AIcNameConventionCatalog


def test_shared_grammar_converts_to_flat_lowercase(tmp_path: Path):
    catalog = tmp_path / 'catalog.yml'
    catalog.write_text('StandardConventionsFile: standard-conventions.yml\n', encoding='utf-8')
    # No sibling standard file: the real installed intf resource must be used.
    engine = AIcNameConventionCatalog.load(catalog)
    assert engine.convert_variable_value_between_conventions(
        'CustomerAddress', 'upper_camel_case_1', 'all_lower_1') == 'customeraddress'


def _profile(*rules):
    return {'name': 'example_1', 'StructureNaming': {'Rule': list(rules)}}


def _catalog(*profiles):
    return {'SourceStructureNameConventions': {'NameConventions': {'NameConvention': list(profiles)}}}


def test_named_rules_are_resolved_without_bootstrap_helpers():
    engine = AIcNameConventionCatalog(_catalog(_profile({'StructuralRoleId': 'file_name_stem', 'Value': 'example-stem'})))
    assert engine.composition_reference('example_1', 'file_name_stem') == 'example-stem'


def test_duplicate_profile_and_structure_role_are_rejected():
    rule = {'StructuralRoleId': 'file_name_stem', 'Value': 'example-stem'}
    with pytest.raises(ValueError, match='ALG-LIB-NAM-ERR-00004'):
        AIcNameConventionCatalog(_catalog(_profile(rule), _profile(rule)))
    with pytest.raises(ValueError, match='ALG-LIB-NAM-ERR-00004'):
        AIcNameConventionCatalog(_catalog(_profile(rule, {'StructuralRoleId': 'file_name_stem', 'Value': 'other-stem'})))


@pytest.mark.parametrize('absolute', [False, True])
def test_standard_conventions_uri(tmp_path: Path, absolute: bool):
    standard = tmp_path / 'shared grammar.yml'
    standard.write_text(AIcNameConventionCatalog._read_standard_resource('standard-conventions.yml'), encoding='utf-8')
    directory = tmp_path / 'specific'
    directory.mkdir()
    catalog = directory / 'catalog.yml'
    reference = standard.as_uri() if absolute else '../shared%20grammar.yml'
    catalog.write_text(f'StandardConventionsFile: "{reference}"\n', encoding='utf-8')
    assert AIcNameConventionCatalog.load(catalog).convert_variable_value_between_conventions(
        'CustomerAddress', 'upper_camel_case_1', 'all_lower_1') == 'customeraddress'
