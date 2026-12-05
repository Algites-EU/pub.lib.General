"""Naming contract tests use the artifact's normal installed product."""
from eu.algites.lib.naming.convention.aiig_name_compositions_1 import AIigNameCompositions_1
from eu.algites.lib.naming.convention.aiig_name_fragments_segment_choice_1 import AIigNameFragmentsSegmentChoice_1
from eu.algites.lib.naming.convention.aiig_name_fragments_segment_value_content_1 import AIigNameFragmentsSegmentValueContent_1


def test_unified_name_compositions():
    for name in ('__data_object__', '__json_schema__', '__yaml_schema__', '__xml_schema__'):
        assert name in vars(AIigNameCompositions_1)


def test_choice_markers_are_not_dataobject_definitions():
    for choice in (AIigNameFragmentsSegmentChoice_1, AIigNameFragmentsSegmentValueContent_1):
        assert '__data_object__' not in vars(choice)
