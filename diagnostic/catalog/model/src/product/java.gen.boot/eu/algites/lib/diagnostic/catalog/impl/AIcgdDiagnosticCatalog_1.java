package eu.algites.lib.diagnostic.catalog.impl;

/** Generated mutable implementation of AIigDiagnosticCatalog_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "DiagnosticCatalog", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.jsondef.schema.json", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.diagnostic.catalog.diagnostic-catalog", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.yamldef.schema.json", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd", namespaceLocalName = "DiagnosticCatalog")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.diagnostic.catalog.AIigDiagnosticCatalog_1.class})
public class AIcgdDiagnosticCatalog_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdDiagnosticCatalog_1, AIcgdDiagnosticCatalog_1.ROP> implements eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticCatalog_1<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationDefinition_1<?, ?>> {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdDiagnosticCatalog_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdDiagnosticCatalog_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationDefinition_1<?, ?>> getDefinitionsList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationDefinition_1<?, ?>>) get_OrCreateCollectionField("DefinitionsList", false); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationDefinition_1<?, ?>> _getRaw_DefinitionsList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.diagnostic.catalog.impl.intf.AIigdDiagnosticInformationDefinition_1<?, ?>>) get_RawField("DefinitionsList"); }
    @Override public boolean _isPresent_DefinitionsList() { return isPresent_Field("DefinitionsList"); }
    @Override public void _unset_DefinitionsList() { unset_Field("DefinitionsList"); }
    @Override public java.lang.String getId() { return (java.lang.String) get_EffectiveField("Id"); }
    @Override public void setId(java.lang.String aId) { set_RawField("Id", aId); }
    @Override public java.lang.String _getRaw_Id() { return (java.lang.String) get_RawField("Id"); }
    @Override public boolean _isPresent_Id() { return isPresent_Field("Id"); }
    @Override public void _unset_Id() { unset_Field("Id"); }
    @Override public void _setEmpty_Id() { set_EmptyField("Id"); }
    @Override public boolean _isEmpty_Id() { return isEmpty_Field("Id"); }
    /** Live, non-writable projection of AIigDiagnosticCatalog_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdDiagnosticCatalog_1> implements eu.algites.lib.diagnostic.catalog.AIigDiagnosticCatalog_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdDiagnosticCatalog_1 aOwner) { super(aOwner); }
        /** Read DefinitionsList without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationDefinition_1> getDefinitionsList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.diagnostic.catalog.AIigDiagnosticInformationDefinition_1>) getReadOnlyCollectionField("DefinitionsList", false); }
        /** Read Id without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getId() { return (java.lang.String) getReadOnlyEffectiveField("Id"); }
    }
}
