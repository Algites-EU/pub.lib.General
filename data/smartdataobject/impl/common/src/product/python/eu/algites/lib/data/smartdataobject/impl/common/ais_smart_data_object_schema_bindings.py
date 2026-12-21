"""Extract declared logical identities without depending on format providers."""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity

def identities(aClass):
    result = []
    for annotation_type in (AIaDataObjectJsonSchema, AIaDataObjectYamlSchema):
        schema = next((annotation for c in aClass.__mro__ if (annotation := AIsAnnotationRegistry.getDeclaredAnnotation(c, annotation_type)) is not None), None)
        if schema is not None and getattr(schema, 'schema_id', '') and getattr(schema, 'schema_version', -1) > 0:
            result.append(AIcdDataObjectSchemaIdentity(schema.schema_id, schema.schema_version, schema.schema_url))
    return tuple(result)
