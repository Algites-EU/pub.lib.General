"""Extract declared logical identities without depending on format providers."""
from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity

def identities(aClass):
    result = []
    for name in ('__json_schema__', '__yaml_schema__'):
        schema = next((c.__dict__[name] for c in aClass.__mro__ if name in c.__dict__), None)
        if schema is not None and getattr(schema, 'schema_id', '') and getattr(schema, 'schema_version', -1) > 0:
            result.append(AIcdDataObjectSchemaIdentity(schema.schema_id, schema.schema_version, schema.schema_url))
    return tuple(result)
