package eu.algites.lib.diagnostic.catalog;

/**
 * Contract for DiagnosticInformationParameterDefinition.
 *
 * <p>Canonical identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd}DiagnosticInformationParameterDefinition; version: 1.</p>
 */
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition", schemaVersion = 1)
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition", schemaVersion = 1)
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DiagnosticInformationParameterDefinition")
@eu.algites.lib.data.dataobject.AIaDataObject(description = "DiagnosticInformationParameterDefinition")
public interface AIigDiagnosticInformationParameterDefinition_1 extends eu.algites.lib.data.dataobject.AIiDataObject {
    /** Canonical key IDs and field names for this DataObject. */
    interface CONST {
        /** Source identifier Id. */
        String DATA_FIELD_NAME___ID = "Id";
        String SEMANTIC_FIELD_NAME___ID = "Id";
        /** Source identifier Type. */
        String DATA_FIELD_NAME___TYPE = "Type";
        String SEMANTIC_FIELD_NAME___TYPE = "Type";
        /** Source identifier Description. */
        String DATA_FIELD_NAME___DESCRIPTION = "Description";
        String SEMANTIC_FIELD_NAME___DESCRIPTION = "Description";
    }

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Id", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Id", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 0, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Id. Field is required; cardinality 1..1.
     * @return field value in its canonical representation
     */
    String getId();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Type", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Type", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 1, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = false)
    /** Value of schema field Type. Field is required; cardinality 1..1.
     * @return field value in its canonical representation
     */
    AIngDiagnosticInformationParameterType_1 getType();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Description", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Description", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 2, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Description. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getDescription();

}
