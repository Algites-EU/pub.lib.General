package eu.algites.lib.naming.convention;

/**
 * Contract for CommonNamingConventions.
 *
 * <p>Canonical identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd}CommonNamingConventions; version: 1.</p>
 */
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/naming/convention/common-naming-conventions_1.jsondef.schema.json")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.yamldef.schema.json")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd", namespaceLocalName = "CommonNamingConventions")
@eu.algites.lib.data.dataobject.AIaDataObject(description = "CommonNamingConventions")
public interface AIigCommonNamingConventions_1 extends eu.algites.lib.data.dataobject.AIiDataObject {
    /** Canonical key IDs and field names for this DataObject. */
    interface CONST {
        /** Source identifier StandardConventionsFile. */
        String DATA_FIELD_NAME___STANDARD_CONVENTIONS_FILE = "StandardConventionsFile";
        String SEMANTIC_FIELD_NAME___STANDARD_CONVENTIONS_FILE = "StandardConventionsFile";
        /** Source identifier IdentifierConventions. */
        String DATA_FIELD_NAME___IDENTIFIER_CONVENTIONS = "IdentifierConventions";
        String SEMANTIC_FIELD_NAME___IDENTIFIER_CONVENTIONS = "IdentifierConventions";
        /** Source identifier VersionConventions. */
        String DATA_FIELD_NAME___VERSION_CONVENTIONS = "VersionConventions";
        String SEMANTIC_FIELD_NAME___VERSION_CONVENTIONS = "VersionConventions";
        /** Source identifier NameFragments. */
        String DATA_FIELD_NAME___NAME_FRAGMENTS = "NameFragments";
        String SEMANTIC_FIELD_NAME___NAME_FRAGMENTS = "NameFragments";
        /** Source identifier NameCompositions. */
        String DATA_FIELD_NAME___NAME_COMPOSITIONS = "NameCompositions";
        String SEMANTIC_FIELD_NAME___NAME_COMPOSITIONS = "NameCompositions";
        /** Source identifier UniqueIdentifierConventionNames. */
        String KEY_ID___UNIQUE_IDENTIFIER_CONVENTION_NAMES = "UniqueIdentifierConventionNames";
        /** Source identifier name. */
        String DATA_FIELD_NAME___NAME = "name";
        /** Source identifier UniqueVersionConventionNames. */
        String KEY_ID___UNIQUE_VERSION_CONVENTION_NAMES = "UniqueVersionConventionNames";
        /** Source identifier UniqueNameFragmentNames. */
        String KEY_ID___UNIQUE_NAME_FRAGMENT_NAMES = "UniqueNameFragmentNames";
        /** Source identifier UniqueNameCompositionNames. */
        String KEY_ID___UNIQUE_NAME_COMPOSITION_NAMES = "UniqueNameCompositionNames";
    }

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "", namespaceLocalName = "StandardConventionsFile", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "StandardConventionsFile", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 0, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Optional reference to standard identifier/version definitions. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    java.net.URI getStandardConventionsFile();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "", namespaceLocalName = "IdentifierConventions", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectListKeyDefinition(name = CONST.KEY_ID___UNIQUE_IDENTIFIER_CONVENTION_NAMES, selector = "IdentifierConvention", fields = {CONST.DATA_FIELD_NAME___NAME}, required = true)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "IdentifierConventions", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 1, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = false)
    /** Named identifier conventions. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    AIigIdentifierConventions_1 getIdentifierConventions();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "", namespaceLocalName = "VersionConventions", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectListKeyDefinition(name = CONST.KEY_ID___UNIQUE_VERSION_CONVENTION_NAMES, selector = "VersionConvention", fields = {CONST.DATA_FIELD_NAME___NAME}, required = true)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "VersionConventions", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 2, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = false)
    /** Named version conventions. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    AIigVersionConventions_1 getVersionConventions();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "", namespaceLocalName = "NameFragments", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectListKeyDefinition(name = CONST.KEY_ID___UNIQUE_NAME_FRAGMENT_NAMES, selector = "NameFragment", fields = {CONST.DATA_FIELD_NAME___NAME}, required = true)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "NameFragments", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 3, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = false)
    /** Reusable fragment definitions. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    AIigNameFragments_1 getNameFragments();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "", namespaceLocalName = "NameCompositions", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectListKeyDefinition(name = CONST.KEY_ID___UNIQUE_NAME_COMPOSITION_NAMES, selector = "NameComposition", fields = {CONST.DATA_FIELD_NAME___NAME}, required = true)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "NameCompositions", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 4, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = false)
    /** Reusable name composition definitions. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    AIigNameCompositions_1 getNameCompositions();

}
