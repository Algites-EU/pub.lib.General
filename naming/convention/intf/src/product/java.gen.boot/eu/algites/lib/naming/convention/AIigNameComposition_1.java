package eu.algites.lib.naming.convention;

/**
 * Contract for NameComposition.
 *
 * <p>Canonical identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd}NameComposition; version: 1.</p>
 */
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition", schemaVersion = 1)
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition", schemaVersion = 1)
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd", namespaceLocalName = "NameComposition")
@eu.algites.lib.data.dataobject.AIaDataObject(description = "NameComposition")
public interface AIigNameComposition_1 extends eu.algites.lib.data.dataobject.AIiDataObject {
    /** Canonical key IDs and field names for this DataObject. */
    interface CONST {
        /** Source identifier Segments. */
        String DATA_FIELD_NAME___SEGMENTS = "Segments";
        String SEMANTIC_FIELD_NAME___SEGMENTS_LIST = "SegmentsList";
        /** Source identifier NameCompositionId. */
        String DATA_FIELD_NAME___NAME_COMPOSITION_ID = "NameCompositionId";
        String SEMANTIC_FIELD_NAME___NAME_COMPOSITION_ID = "NameCompositionId";
    }

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "", namespaceLocalName = "Segments", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldListConstraints(minItems = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Segments", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 0, minItemCount = 1, maxItemCount = -1)
    /** Value of schema field Segments. Field is required; cardinality 1..-1.
     * @return field value in its canonical representation
     */
    eu.algites.lib.common.list.AIiBoundedList<? extends AIigNameFragmentsSegmentChoice_1> getSegmentsList();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "", namespaceLocalName = "NameCompositionId", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ATTRIBUTE)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "NameCompositionId", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 1, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field NameCompositionId. Field is required; cardinality 1..1.
     * @return field value in its canonical representation
     */
    String getNameCompositionId();

}
