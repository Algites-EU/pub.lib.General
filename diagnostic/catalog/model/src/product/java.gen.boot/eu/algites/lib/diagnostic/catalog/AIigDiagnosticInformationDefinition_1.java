package eu.algites.lib.diagnostic.catalog;

/**
 * Contract for DiagnosticInformationDefinition.
 *
 * <p>Canonical identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd}DiagnosticInformationDefinition; version: 1.</p>
 */
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition", schemaVersion = 1)
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition", schemaVersion = 1)
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DiagnosticInformationDefinition")
@eu.algites.lib.data.dataobject.AIaDataObject(description = "DiagnosticInformationDefinition")
public interface AIigDiagnosticInformationDefinition_1 extends eu.algites.lib.data.dataobject.AIiDataObject {
    /** Canonical key IDs and field names for this DataObject. */
    interface CONST {
        /** Source identifier Id. */
        String DATA_FIELD_NAME___ID = "Id";
        String SEMANTIC_FIELD_NAME___ID = "Id";
        /** Source identifier Message. */
        String DATA_FIELD_NAME___MESSAGE = "Message";
        String SEMANTIC_FIELD_NAME___MESSAGE = "Message";
        /** Source identifier Hint. */
        String DATA_FIELD_NAME___HINT = "Hint";
        String SEMANTIC_FIELD_NAME___HINT = "Hint";
        /** Source identifier Parameters. */
        String DATA_FIELD_NAME___PARAMETERS = "Parameters";
        String SEMANTIC_FIELD_NAME___PARAMETERS_LIST = "ParametersList";
        /** Source identifier DocumentationUrl. */
        String DATA_FIELD_NAME___DOCUMENTATION_URL = "DocumentationUrl";
        String SEMANTIC_FIELD_NAME___DOCUMENTATION_URL = "DocumentationUrl";
        /** Source identifier LifecycleStatus. */
        String DATA_FIELD_NAME___LIFECYCLE_STATUS = "LifecycleStatus";
        String SEMANTIC_FIELD_NAME___LIFECYCLE_STATUS = "LifecycleStatus";
        /** Source identifier IntroducedInVersion. */
        String DATA_FIELD_NAME___INTRODUCED_IN_VERSION = "IntroducedInVersion";
        String SEMANTIC_FIELD_NAME___INTRODUCED_IN_VERSION = "IntroducedInVersion";
        /** Source identifier DeprecatedInVersion. */
        String DATA_FIELD_NAME___DEPRECATED_IN_VERSION = "DeprecatedInVersion";
        String SEMANTIC_FIELD_NAME___DEPRECATED_IN_VERSION = "DeprecatedInVersion";
        /** Source identifier RetiredInVersion. */
        String DATA_FIELD_NAME___RETIRED_IN_VERSION = "RetiredInVersion";
        String SEMANTIC_FIELD_NAME___RETIRED_IN_VERSION = "RetiredInVersion";
        /** Source identifier Notice. */
        String DATA_FIELD_NAME___NOTICE = "Notice";
        String SEMANTIC_FIELD_NAME___NOTICE = "Notice";
        /** Source identifier ReplacedByDefinitionIds. */
        String DATA_FIELD_NAME___REPLACED_BY_DEFINITION_IDS = "ReplacedByDefinitionIds";
        String SEMANTIC_FIELD_NAME___REPLACED_BY_DEFINITION_IDS_LIST = "ReplacedByDefinitionIdsList";
        /** Source identifier SymbolicName. */
        String DATA_FIELD_NAME___SYMBOLIC_NAME = "SymbolicName";
        String SEMANTIC_FIELD_NAME___SYMBOLIC_NAME = "SymbolicName";
    }

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Id", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Id", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 0, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Id. Field is required; cardinality 1..1.
     * @return field value in its canonical representation
     */
    String getId();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Message", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Message", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 1, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Message. Field is required; cardinality 1..1.
     * @return field value in its canonical representation
     */
    String getMessage();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Hint", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Hint", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 2, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Hint. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getHint();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Parameters", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Parameters", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 3, minItemCount = 0, maxItemCount = -1)
    /** Value of schema field Parameters. Field is optional; cardinality 0..-1.
     * @return field value in its canonical representation
     */
    eu.algites.lib.common.list.AIiBoundedList<? extends AIigDiagnosticInformationParameterDefinition_1> getParametersList();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DocumentationUrl", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "DocumentationUrl", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 4, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = false)
    /** Value of schema field DocumentationUrl. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(format = "uri")
    java.net.URI getDocumentationUrl();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "LifecycleStatus", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "LifecycleStatus", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED, allowsNull = false, order = 5, minItemCount = 1, maxItemCount = 1, isEmptyAllowed = false)
    /** Value of schema field LifecycleStatus. Field is required; cardinality 1..1.
     * @return field value in its canonical representation
     */
    AIngLifecycleStatus_1 getLifecycleStatus();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "IntroducedInVersion", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "IntroducedInVersion", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 6, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field IntroducedInVersion. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getIntroducedInVersion();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DeprecatedInVersion", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "DeprecatedInVersion", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 7, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field DeprecatedInVersion. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getDeprecatedInVersion();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "RetiredInVersion", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "RetiredInVersion", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 8, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field RetiredInVersion. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getRetiredInVersion();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "Notice", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints(minLength = 1)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "Notice", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 9, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field Notice. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getNotice();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "ReplacedByDefinitionIds", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "ReplacedByDefinitionIds", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 10, minItemCount = 0, maxItemCount = -1)
    /** Value of schema field ReplacedByDefinitionIds. Field is optional; cardinality 0..-1.
     * @return field value in its canonical representation
     */
    eu.algites.lib.common.list.AIiBoundedList<? extends String> getReplacedByDefinitionIdsList();

    @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "SymbolicName", valueKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ELEMENT)
    @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName = "SymbolicName", presence = eu.algites.lib.data.dataobject.AInFieldPresenceKind.ALLOWED, allowsNull = false, order = 11, minItemCount = 0, maxItemCount = 1, isEmptyAllowed = true)
    /** Value of schema field SymbolicName. Field is optional; cardinality 0..1.
     * @return field value in its canonical representation
     */
    String getSymbolicName();

}
