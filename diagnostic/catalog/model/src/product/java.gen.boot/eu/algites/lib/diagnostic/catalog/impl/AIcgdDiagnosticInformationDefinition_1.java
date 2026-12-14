package eu.algites.lib.diagnostic.catalog.impl;

/** Generated mutable implementation of AIigDiagnosticInformationDefinition_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "DiagnosticInformationDefinition", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DiagnosticInformationDefinition")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationDefinition_1.class})
public class AIcgdDiagnosticInformationDefinition_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdDiagnosticInformationDefinition_1, AIcgdDiagnosticInformationDefinition_1.ROP> implements eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationDefinition_1<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1, java.lang.String> {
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
    @Override public java.lang.String getDeprecatedInVersion() { return (java.lang.String) get_EffectiveField("DeprecatedInVersion"); }
    @Override public void setDeprecatedInVersion(java.lang.String aDeprecatedInVersion) { set_RawField("DeprecatedInVersion", aDeprecatedInVersion); }
    @Override public java.lang.String _getRaw_DeprecatedInVersion() { return (java.lang.String) get_RawField("DeprecatedInVersion"); }
    @Override public boolean _isPresent_DeprecatedInVersion() { return isPresent_Field("DeprecatedInVersion"); }
    @Override public void _unset_DeprecatedInVersion() { unset_Field("DeprecatedInVersion"); }
    @Override public void _setEmpty_DeprecatedInVersion() { set_EmptyField("DeprecatedInVersion"); }
    @Override public boolean _isEmpty_DeprecatedInVersion() { return isEmpty_Field("DeprecatedInVersion"); }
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
    @Override public java.lang.String getIntroducedInVersion() { return (java.lang.String) get_EffectiveField("IntroducedInVersion"); }
    @Override public void setIntroducedInVersion(java.lang.String aIntroducedInVersion) { set_RawField("IntroducedInVersion", aIntroducedInVersion); }
    @Override public java.lang.String _getRaw_IntroducedInVersion() { return (java.lang.String) get_RawField("IntroducedInVersion"); }
    @Override public boolean _isPresent_IntroducedInVersion() { return isPresent_Field("IntroducedInVersion"); }
    @Override public void _unset_IntroducedInVersion() { unset_Field("IntroducedInVersion"); }
    @Override public void _setEmpty_IntroducedInVersion() { set_EmptyField("IntroducedInVersion"); }
    @Override public boolean _isEmpty_IntroducedInVersion() { return isEmpty_Field("IntroducedInVersion"); }
    @Override public eu.algites.lib.diagnostic.catalog.AIngLifecycleStatus_1 getLifecycleStatus() { return (eu.algites.lib.diagnostic.catalog.AIngLifecycleStatus_1) get_EffectiveField("LifecycleStatus"); }
    @Override public void setLifecycleStatus(eu.algites.lib.diagnostic.catalog.AIngLifecycleStatus_1 aLifecycleStatus) { set_RawField("LifecycleStatus", aLifecycleStatus); }
    @Override public eu.algites.lib.diagnostic.catalog.AIngLifecycleStatus_1 _getRaw_LifecycleStatus() { return (eu.algites.lib.diagnostic.catalog.AIngLifecycleStatus_1) get_RawField("LifecycleStatus"); }
    @Override public boolean _isPresent_LifecycleStatus() { return isPresent_Field("LifecycleStatus"); }
    @Override public void _unset_LifecycleStatus() { unset_Field("LifecycleStatus"); }
    @Override public java.lang.String getMessage() { return (java.lang.String) get_EffectiveField("Message"); }
    @Override public void setMessage(java.lang.String aMessage) { set_RawField("Message", aMessage); }
    @Override public java.lang.String _getRaw_Message() { return (java.lang.String) get_RawField("Message"); }
    @Override public boolean _isPresent_Message() { return isPresent_Field("Message"); }
    @Override public void _unset_Message() { unset_Field("Message"); }
    @Override public void _setEmpty_Message() { set_EmptyField("Message"); }
    @Override public boolean _isEmpty_Message() { return isEmpty_Field("Message"); }
    @Override public java.lang.String getNotice() { return (java.lang.String) get_EffectiveField("Notice"); }
    @Override public void setNotice(java.lang.String aNotice) { set_RawField("Notice", aNotice); }
    @Override public java.lang.String _getRaw_Notice() { return (java.lang.String) get_RawField("Notice"); }
    @Override public boolean _isPresent_Notice() { return isPresent_Field("Notice"); }
    @Override public void _unset_Notice() { unset_Field("Notice"); }
    @Override public void _setEmpty_Notice() { set_EmptyField("Notice"); }
    @Override public boolean _isEmpty_Notice() { return isEmpty_Field("Notice"); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1> getParametersList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1>) get_OrCreateCollectionField("ParametersList", false); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1> _getRaw_ParametersList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1>) get_RawField("ParametersList"); }
    @Override public boolean _isPresent_ParametersList() { return isPresent_Field("ParametersList"); }
    @Override public void _unset_ParametersList() { unset_Field("ParametersList"); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<java.lang.String> getReplacedByDefinitionIdsList() { return (eu.algites.lib.common.list.AIiBoundedList<java.lang.String>) get_OrCreateCollectionField("ReplacedByDefinitionIdsList", false); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<java.lang.String> _getRaw_ReplacedByDefinitionIdsList() { return (eu.algites.lib.common.list.AIiBoundedList<java.lang.String>) get_RawField("ReplacedByDefinitionIdsList"); }
    @Override public boolean _isPresent_ReplacedByDefinitionIdsList() { return isPresent_Field("ReplacedByDefinitionIdsList"); }
    @Override public void _unset_ReplacedByDefinitionIdsList() { unset_Field("ReplacedByDefinitionIdsList"); }
    @Override public java.lang.String getRetiredInVersion() { return (java.lang.String) get_EffectiveField("RetiredInVersion"); }
    @Override public void setRetiredInVersion(java.lang.String aRetiredInVersion) { set_RawField("RetiredInVersion", aRetiredInVersion); }
    @Override public java.lang.String _getRaw_RetiredInVersion() { return (java.lang.String) get_RawField("RetiredInVersion"); }
    @Override public boolean _isPresent_RetiredInVersion() { return isPresent_Field("RetiredInVersion"); }
    @Override public void _unset_RetiredInVersion() { unset_Field("RetiredInVersion"); }
    @Override public void _setEmpty_RetiredInVersion() { set_EmptyField("RetiredInVersion"); }
    @Override public boolean _isEmpty_RetiredInVersion() { return isEmpty_Field("RetiredInVersion"); }
    @Override public java.lang.String getSymbolicName() { return (java.lang.String) get_EffectiveField("SymbolicName"); }
    @Override public void setSymbolicName(java.lang.String aSymbolicName) { set_RawField("SymbolicName", aSymbolicName); }
    @Override public java.lang.String _getRaw_SymbolicName() { return (java.lang.String) get_RawField("SymbolicName"); }
    @Override public boolean _isPresent_SymbolicName() { return isPresent_Field("SymbolicName"); }
    @Override public void _unset_SymbolicName() { unset_Field("SymbolicName"); }
    @Override public void _setEmpty_SymbolicName() { set_EmptyField("SymbolicName"); }
    @Override public boolean _isEmpty_SymbolicName() { return isEmpty_Field("SymbolicName"); }
    /** Live, non-writable projection of AIigDiagnosticInformationDefinition_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdDiagnosticInformationDefinition_1> implements eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationDefinition_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdDiagnosticInformationDefinition_1 aOwner) { super(aOwner); }
        /** Read DeprecatedInVersion without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getDeprecatedInVersion() { return (java.lang.String) getReadOnlyEffectiveField("DeprecatedInVersion"); }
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
        /** Read IntroducedInVersion without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getIntroducedInVersion() { return (java.lang.String) getReadOnlyEffectiveField("IntroducedInVersion"); }
        /** Read LifecycleStatus without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.diagnostic.catalog.AIngLifecycleStatus_1 getLifecycleStatus() { return (eu.algites.lib.diagnostic.catalog.AIngLifecycleStatus_1) getReadOnlyEffectiveField("LifecycleStatus"); }
        /** Read Message without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getMessage() { return (java.lang.String) getReadOnlyEffectiveField("Message"); }
        /** Read Notice without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getNotice() { return (java.lang.String) getReadOnlyEffectiveField("Notice"); }
        /** Read ParametersList without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationParameterDefinition_1> getParametersList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationParameterDefinition_1>) getReadOnlyCollectionField("ParametersList", false); }
        /** Read ReplacedByDefinitionIdsList without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.common.list.AIiBoundedList<? extends java.lang.String> getReplacedByDefinitionIdsList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends java.lang.String>) getReadOnlyCollectionField("ReplacedByDefinitionIdsList", false); }
        /** Read RetiredInVersion without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getRetiredInVersion() { return (java.lang.String) getReadOnlyEffectiveField("RetiredInVersion"); }
        /** Read SymbolicName without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getSymbolicName() { return (java.lang.String) getReadOnlyEffectiveField("SymbolicName"); }
    }
}
