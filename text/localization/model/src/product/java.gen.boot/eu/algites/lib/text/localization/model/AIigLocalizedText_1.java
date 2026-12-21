package eu.algites.lib.text.localization.model;

/**
 * Contract for LocalizedText.
 *
 * <p>Canonical identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd}LocalizedText; version: 1.</p>
 */
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.text.localization.model.localized-text", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/text/localization/model/localized-text_1.jsondef.schema.json")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.text.localization.model.localized-text", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/text/localization/model/localized-text_1.yamldef.schema.json")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd", namespaceLocalName = "LocalizedText")
@eu.algites.lib.data.dataobject.AIaDataObject(description = "LocalizedText")
public interface AIigLocalizedText_1 extends eu.algites.lib.data.dataobject.AIiDataObject, AIiLocalizedText {
    /** Canonical key IDs and field names for this DataObject. */
    interface CONST {
        /** Source identifier ResourceKey. */
        String DATA_FIELD_NAME___RESOURCE_KEY = "ResourceKey";
        String SEMANTIC_FIELD_NAME___RESOURCE_KEY = "ResourceKey";
        /** Source identifier Variants. */
        String DATA_FIELD_NAME___VARIANTS = "Variants";
        String SEMANTIC_FIELD_NAME___VARIANTS_LIST = "VariantsList";
    }

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd", namespaceLocalName = "ResourceKey", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "ResourceKey", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 0, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field ResourceKey. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getResourceKey();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd", namespaceLocalName = "Variants", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Variants", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 1, minItemCount = 0, maxItemCount = -1)
    /** Value of schema field Variants. Field is optional; cardinality 0..-1.
     * @return field value in its canonical representation
     */
    eu.algites.lib.common.list.AIiBoundedList<? extends AIigLocalizedTextVariant_1> getVariantsList();

}
