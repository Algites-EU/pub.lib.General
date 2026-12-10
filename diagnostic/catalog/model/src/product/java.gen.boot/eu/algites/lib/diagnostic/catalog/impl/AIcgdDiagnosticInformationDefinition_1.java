package eu.algites.lib.diagnostic.catalog.impl;

/** Generated mutable implementation of AIigDiagnosticInformationDefinition_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "DiagnosticInformationDefinition", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DiagnosticInformationDefinition")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationDefinition_1.class})
public class AIcgdDiagnosticInformationDefinition_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObject<AIcgdDiagnosticInformationDefinition_1, AIcgdDiagnosticInformationDefinition_1.ROP> implements eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationDefinition_1<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1> {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdDiagnosticInformationDefinition_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdDiagnosticInformationDefinition_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public java.lang.String getDocumentationUrl() { return (java.lang.String) get_EffectiveField("DocumentationUrl"); }
    @Override public void setDocumentationUrl(java.lang.String aDocumentationUrl) { set_RawField("DocumentationUrl", aDocumentationUrl); }
    @Override public java.lang.String _getRaw_DocumentationUrl() { return (java.lang.String) get_RawField("DocumentationUrl"); }
    @Override public boolean _isPresent_DocumentationUrl() { return isPresent_Field("DocumentationUrl"); }
    @Override public void _unset_DocumentationUrl() { unset_Field("DocumentationUrl"); }
    @Override public void _setEmpty_DocumentationUrl() { set_EmptyField("DocumentationUrl"); }
    @Override public boolean _isEmpty_DocumentationUrl() { return isEmpty_Field("DocumentationUrl"); }
    @Override public java.lang.String getHint() { return (java.lang.String) get_EffectiveField("Hint"); }
    @Override public void setHint(java.lang.String aHint) { set_RawField("Hint", aHint); }
    @Override public java.lang.String _getRaw_Hint() { return (java.lang.String) get_RawField("Hint"); }
    @Override public boolean _isPresent_Hint() { return isPresent_Field("Hint"); }
    @Override public void _unset_Hint() { unset_Field("Hint"); }
    @Override public void _setEmpty_Hint() { set_EmptyField("Hint"); }
    @Override public boolean _isEmpty_Hint() { return isEmpty_Field("Hint"); }
    @Override public java.lang.String getId() { return (java.lang.String) get_EffectiveField("Id"); }
    @Override public void setId(java.lang.String aId) { set_RawField("Id", aId); }
    @Override public java.lang.String _getRaw_Id() { return (java.lang.String) get_RawField("Id"); }
    @Override public boolean _isPresent_Id() { return isPresent_Field("Id"); }
    @Override public void _unset_Id() { unset_Field("Id"); }
    @Override public void _setEmpty_Id() { set_EmptyField("Id"); }
    @Override public boolean _isEmpty_Id() { return isEmpty_Field("Id"); }
    @Override public java.lang.String getMessage() { return (java.lang.String) get_EffectiveField("Message"); }
    @Override public void setMessage(java.lang.String aMessage) { set_RawField("Message", aMessage); }
    @Override public java.lang.String _getRaw_Message() { return (java.lang.String) get_RawField("Message"); }
    @Override public boolean _isPresent_Message() { return isPresent_Field("Message"); }
    @Override public void _unset_Message() { unset_Field("Message"); }
    @Override public void _setEmpty_Message() { set_EmptyField("Message"); }
    @Override public boolean _isEmpty_Message() { return isEmpty_Field("Message"); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1> getParametersList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1>) get_OrCreateCollectionField("ParametersList", false); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1> _getRaw_ParametersList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1>) get_RawField("ParametersList"); }
    @Override public boolean _isPresent_ParametersList() { return isPresent_Field("ParametersList"); }
    @Override public void _unset_ParametersList() { unset_Field("ParametersList"); }
    /** Live, non-writable projection of AIigDiagnosticInformationDefinition_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdDiagnosticInformationDefinition_1> implements eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationDefinition_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdDiagnosticInformationDefinition_1 aOwner) { super(aOwner); }
        /** Read DocumentationUrl without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getDocumentationUrl() { return (java.lang.String) getReadOnlyEffectiveField("DocumentationUrl"); }
        /** Read Hint without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getHint() { return (java.lang.String) getReadOnlyEffectiveField("Hint"); }
        /** Read Id without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getId() { return (java.lang.String) getReadOnlyEffectiveField("Id"); }
        /** Read Message without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getMessage() { return (java.lang.String) getReadOnlyEffectiveField("Message"); }
        /** Read ParametersList without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationParameterDefinition_1> getParametersList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationParameterDefinition_1>) getReadOnlyCollectionField("ParametersList", false); }
    }
}
