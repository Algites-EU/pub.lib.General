package eu.algites.lib.diagnostic.catalog;

/**
 * Contract for DiagnosticCatalogElement.
 *
 * <p>Canonical identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd}DiagnosticCatalog#element; version: 1.</p>
 */
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.ELEMENT, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DiagnosticCatalog")
@eu.algites.lib.data.dataobject.AIaDataObject(description = "DiagnosticCatalogElement")
public interface AIigDiagnosticCatalogElement_1 extends eu.algites.lib.data.dataobject.AIiDataObject {
    /** Canonical key IDs and field names for this DataObject. */
    interface CONST {
        /** Source identifier Id. */
        String DATA_FIELD_NAME___ID = "Id";
        String SEMANTIC_FIELD_NAME___ID = "Id";
        /** Source identifier Definitions. */
        String DATA_FIELD_NAME___DEFINITIONS = "Definitions";
        String SEMANTIC_FIELD_NAME___DEFINITIONS_LIST = "DefinitionsList";
    }

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Id", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Id", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 0, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Id. Field is required; cardinality 1..1.
     * @return field value in its canonical representation
     */
    String getId();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Definitions", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Definitions", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 1, minItemCount = 0, maxItemCount = -1)
    /** Value of schema field Definitions. Field is optional; cardinality 0..-1.
     * @return field value in its canonical representation
     */
    eu.algites.lib.common.list.AIiBoundedList<? extends AIigDiagnosticInformationDefinition_1> getDefinitionsList();

}
