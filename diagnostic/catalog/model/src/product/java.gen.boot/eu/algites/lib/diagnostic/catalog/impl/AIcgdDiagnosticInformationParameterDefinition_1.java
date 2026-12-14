package eu.algites.lib.diagnostic.catalog.impl;

/** Generated mutable implementation of AIigDiagnosticInformationParameterDefinition_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "DiagnosticInformationParameterDefinition", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DiagnosticInformationParameterDefinition")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationParameterDefinition_1.class})
public class AIcgdDiagnosticInformationParameterDefinition_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdDiagnosticInformationParameterDefinition_1, AIcgdDiagnosticInformationParameterDefinition_1.ROP> implements eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationParameterDefinition_1 {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdDiagnosticInformationParameterDefinition_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdDiagnosticInformationParameterDefinition_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public java.lang.String getDescription() { return (java.lang.String) get_EffectiveField("Description"); }
    @Override public void setDescription(java.lang.String aDescription) { set_RawField("Description", aDescription); }
    @Override public java.lang.String _getRaw_Description() { return (java.lang.String) get_RawField("Description"); }
    @Override public boolean _isPresent_Description() { return isPresent_Field("Description"); }
    @Override public void _unset_Description() { unset_Field("Description"); }
    @Override public void _setEmpty_Description() { set_EmptyField("Description"); }
    @Override public boolean _isEmpty_Description() { return isEmpty_Field("Description"); }
    @Override public java.lang.String getId() { return (java.lang.String) get_EffectiveField("Id"); }
    @Override public void setId(java.lang.String aId) { set_RawField("Id", aId); }
    @Override public java.lang.String _getRaw_Id() { return (java.lang.String) get_RawField("Id"); }
    @Override public boolean _isPresent_Id() { return isPresent_Field("Id"); }
    @Override public void _unset_Id() { unset_Field("Id"); }
    @Override public void _setEmpty_Id() { set_EmptyField("Id"); }
    @Override public boolean _isEmpty_Id() { return isEmpty_Field("Id"); }
    @Override public eu.algites.lib.diagnostic.catalog.AIngDiagnosticInformationParameterType_1 getType() { return (eu.algites.lib.diagnostic.catalog.AIngDiagnosticInformationParameterType_1) get_EffectiveField("Type"); }
    @Override public void setType(eu.algites.lib.diagnostic.catalog.AIngDiagnosticInformationParameterType_1 aType) { set_RawField("Type", aType); }
    @Override public eu.algites.lib.diagnostic.catalog.AIngDiagnosticInformationParameterType_1 _getRaw_Type() { return (eu.algites.lib.diagnostic.catalog.AIngDiagnosticInformationParameterType_1) get_RawField("Type"); }
    @Override public boolean _isPresent_Type() { return isPresent_Field("Type"); }
    @Override public void _unset_Type() { unset_Field("Type"); }
    /** Live, non-writable projection of AIigDiagnosticInformationParameterDefinition_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdDiagnosticInformationParameterDefinition_1> implements eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationParameterDefinition_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdDiagnosticInformationParameterDefinition_1 aOwner) { super(aOwner); }
        /** Read Description without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getDescription() { return (java.lang.String) getReadOnlyEffectiveField("Description"); }
        /** Read Id without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getId() { return (java.lang.String) getReadOnlyEffectiveField("Id"); }
        /** Read Type without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.diagnostic.catalog.AIngDiagnosticInformationParameterType_1 getType() { return (eu.algites.lib.diagnostic.catalog.AIngDiagnosticInformationParameterType_1) getReadOnlyEffectiveField("Type"); }
    }
}
