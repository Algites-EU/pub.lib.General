"""Naming contract tests use the artifact's normal installed product."""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.naming.convention.aiig_name_compositions_1 import AIigNameCompositions_1
from eu.algites.lib.naming.convention.aiig_name_fragments_segment_choice_1 import AIigNameFragmentsSegmentChoice_1
from eu.algites.lib.naming.convention.aiig_name_fragments_segment_value_content_1 import AIigNameFragmentsSegmentValueContent_1


def test_unified_name_compositions():
    for name in (AIcdDataObject, AIaDataObjectJsonSchema, AIaDataObjectYamlSchema, AIaDataObjectXmlSchema):
        assert AIsAnnotationRegistry.isDeclaredAnnotationPresent(AIigNameCompositions_1, name)


def test_choice_markers_are_not_dataobject_definitions():
    for choice in (AIigNameFragmentsSegmentChoice_1, AIigNameFragmentsSegmentValueContent_1):
        assert not AIsAnnotationRegistry.isDeclaredAnnotationPresent(choice, AIcdDataObject)


def test_generated_mutable_contracts():
    import importlib
    for name, module in (
        ('VariableConventions', 'variable_conventions'),
        ('NameCompositions', 'name_compositions'),
        ('NameFragments', 'name_fragments'),
        ('CommonNamingConventions', 'common_naming_conventions'),
        ('StandardConventions', 'standard_conventions'),
    ):
        base = 'eu.algites.lib.naming.convention.'
        read = getattr(importlib.import_module(base + 'aiig_' + module + '_1'), 'AIig' + name + '_1')
        mutable = getattr(importlib.import_module(base + 'impl.intf.aiigd_' + module + '_1'), 'AIigd' + name + '_1')
        impl = getattr(importlib.import_module(base + 'impl.aicgd_' + module + '_1'), 'AIcgd' + name + '_1')
        assert issubclass(mutable, read)
        assert issubclass(impl, mutable)
