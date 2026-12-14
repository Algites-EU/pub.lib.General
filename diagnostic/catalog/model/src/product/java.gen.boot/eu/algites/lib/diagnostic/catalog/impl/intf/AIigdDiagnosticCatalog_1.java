package eu.algites.lib.diagnostic.catalog.impl.intf;

/** Generated mutable contract derived from AIigDiagnosticCatalog_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "DiagnosticCatalog", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.jsondef.schema.json", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.yamldef.schema.json", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DiagnosticCatalog")
public interface AIigdDiagnosticCatalog_1<TDefinitionsListItem extends eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationDefinition_1<?, ?>> extends eu.algites.lib.diagnostic.catalog.AIigDiagnosticCatalog_1, eu.algites.lib.data.smartdataobject.AIiTypedSmartDataObject {
    /** Typed writable access to field DefinitionsList under the published setter policy. */
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Definitions", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 1, minItemCount = 0, maxItemCount = -1, isEmptyAllowed = false, setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
        @eu.algites.lib.common.object.props.labels.AIaFieldLabel(label = "Definitions list")
    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Definitions", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT, embedded = false, collectionItemElementName = "", collectionItemElementNamespace = "")
            @Override eu.algites.lib.common.list.AIiBoundedList<TDefinitionsListItem> getDefinitionsList();
    eu.algites.lib.common.list.AIiBoundedList<TDefinitionsListItem> _getRaw_DefinitionsList();
    boolean _isPresent_DefinitionsList();
    void _unset_DefinitionsList();
    /** Typed writable access to field Id under the published setter policy. */
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Id", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 0, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = true, setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1, maxLength = -1, pattern = "")
        @eu.algites.lib.common.object.props.labels.AIaFieldLabel(label = "Id")
    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Id", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT, embedded = false, collectionItemElementName = "", collectionItemElementNamespace = "")
            @Override java.lang.String getId();
    void setId(java.lang.String aId);
    java.lang.String _getRaw_Id();
    boolean _isPresent_Id();
    void _unset_Id();
    void _setEmpty_Id();
    boolean _isEmpty_Id();
}
