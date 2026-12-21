package eu.algites.lib.text.localization.model;

/**
 * Contract for LocalizedTextVariant.
 *
 * <p>Canonical identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd}LocalizedTextVariant; version: 1.</p>
 */
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant", schemaVersion = 1)
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant", schemaVersion = 1)
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd", namespaceLocalName = "LocalizedTextVariant")
@eu.algites.lib.data.dataobject.AIaDataObject(description = "LocalizedTextVariant")
public interface AIigLocalizedTextVariant_1 extends eu.algites.lib.data.dataobject.AIiDataObject, AIiLocalizedTextVariant {
    /** Canonical key IDs and field names for this DataObject. */
    interface CONST {
        /** Source identifier Language. */
        String DATA_FIELD_NAME___LANGUAGE = "Language";
        String SEMANTIC_FIELD_NAME___LANGUAGE = "Language";
        /** Source identifier Text. */
        String DATA_FIELD_NAME___TEXT = "Text";
        String SEMANTIC_FIELD_NAME___TEXT = "Text";
    }

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd", namespaceLocalName = "Language", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Language", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 0, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Language. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getLanguage();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd", namespaceLocalName = "Text", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Text", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 1, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Text. Field is required; cardinality 1..1.
     * @return field value in its canonical representation
     */
    String getText();

}
