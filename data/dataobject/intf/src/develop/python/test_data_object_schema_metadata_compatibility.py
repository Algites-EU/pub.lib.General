"""Independent XML, JSON and YAML schema annotations on neutral DataObjects.

Only the format-specific schema descriptor varies. Fields and their defaults
remain defined once by the common DataObject getter.
"""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField


@AIcdDataObject(description='Neutral example')
class CommonContract:

    @AIaDataObjectField(field_name='code')
    def getCode(self):
        """Return the code."""
        raise NotImplementedError


@AIaDataObjectJsonSchema(schema_id='json-sample', schema_version=7)
@AIaDataObjectYamlSchema(schema_id='yaml-sample', schema_version=11)
@AIaDataObjectXmlSchema(namespace='urn:example', namespace_local_name='Sample')
class CombinedContract(CommonContract):
    @AIaDataObjectFieldXmlSchema(namespace='urn:example', namespace_local_name='Code', value_kind=AInXmlValueKind.ATTRIBUTE)
    def getCode(self):
        return super().getCode()


def test_json_and_yaml_identities_remain_independent():
    """Two schema definitions on one neutral contract are not overwritten."""
    assert AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract, AIaDataObjectJsonSchema).schema_id == 'json-sample'
    assert AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract, AIaDataObjectJsonSchema).schema_version == 7
    assert AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract, AIaDataObjectYamlSchema).schema_id == 'yaml-sample'
    assert AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract, AIaDataObjectYamlSchema).schema_version == 11
    assert AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract, AIaDataObjectJsonSchema) != AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract, AIaDataObjectYamlSchema)


def test_xml_schema_and_field_metadata_are_separate():
    """XML QName metadata is independent of the JSON and YAML identities."""
    schema = AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract, AIaDataObjectXmlSchema)
    assert schema.definition_kind is AInXmlObjectDefinitionKind.TYPE
    assert (schema.namespace, schema.namespace_local_name) == ('urn:example', 'Sample')
    field = AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract.getCode, AIaDataObjectFieldXmlSchema)
    assert field.value_kind is AInXmlValueKind.ATTRIBUTE
    assert (field.namespace, field.namespace_local_name) == ('urn:example', 'Code')


def test_schema_projections_do_not_define_new_data_objects():
    """One neutral contract owns data fields; formats contribute metadata only."""
    assert AIsAnnotationRegistry.isDeclaredAnnotationPresent(CommonContract, AIcdDataObject)
    assert not AIsAnnotationRegistry.isDeclaredAnnotationPresent(CombinedContract, AIcdDataObject)
    assert (AIsAnnotationRegistry.getDeclaredAnnotation(CommonContract.getCode, AIaDataObjectField) is not None)
    assert '__data_object_field__' not in CombinedContract.getCode.__dict__
    assert set(CommonContract.__dict__).isdisjoint({
        '__json_schema__', '__yaml_schema__', '__xml_schema__',
    })


def test_optional_schema_prefix_and_location():
    @AIcdDataObject(schema_path_prefix='defs-priv.dev.algites.eu')
    @AIaDataObjectXmlSchema(namespace='urn:example', namespace_local_name='Sample',
                           schema_location='https://example.org/sample.xsd')
    class Contract:
        pass

    assert AIsAnnotationRegistry.getDeclaredAnnotation(Contract, AIcdDataObject).schema_path_prefix == 'defs-priv.dev.algites.eu'
    schema = AIsAnnotationRegistry.getDeclaredAnnotation(Contract, AIaDataObjectXmlSchema)
    assert schema.namespace == 'urn:example'
    assert schema.schema_location == 'https://example.org/sample.xsd'
    assert AIsAnnotationRegistry.getDeclaredAnnotation(CommonContract, AIcdDataObject).schema_path_prefix == ''
    assert AIsAnnotationRegistry.getDeclaredAnnotation(CombinedContract, AIaDataObjectXmlSchema).schema_location == ''
