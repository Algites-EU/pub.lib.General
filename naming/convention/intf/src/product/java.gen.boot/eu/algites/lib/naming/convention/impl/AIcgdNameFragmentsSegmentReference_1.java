package eu.algites.lib.naming.convention.impl;

/** Generated mutable implementation of AIigNameFragmentsSegmentReference_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "NameFragmentsSegmentReference", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentReference", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentReference", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd", namespaceLocalName = "NameFragmentsSegmentReference")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.naming.convention.AIigNameFragmentsSegmentReference_1.class})
public class AIcgdNameFragmentsSegmentReference_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdNameFragmentsSegmentReference_1, AIcgdNameFragmentsSegmentReference_1.ROP> implements eu.algites.lib.naming.convention.impl.intf.AIigdNameFragmentsSegmentReference_1 {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdNameFragmentsSegmentReference_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdNameFragmentsSegmentReference_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public java.lang.String getRef() { return (java.lang.String) get_EffectiveField("Ref"); }
    @Override public void setRef(java.lang.String aRef) { set_RawField("Ref", aRef); }
    @Override public java.lang.String _getRaw_Ref() { return (java.lang.String) get_RawField("Ref"); }
    @Override public boolean _isPresent_Ref() { return isPresent_Field("Ref"); }
    @Override public void _unset_Ref() { unset_Field("Ref"); }
    @Override public void _setEmpty_Ref() { set_EmptyField("Ref"); }
    @Override public boolean _isEmpty_Ref() { return isEmpty_Field("Ref"); }
    /** Live, non-writable projection of AIigNameFragmentsSegmentReference_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdNameFragmentsSegmentReference_1> implements eu.algites.lib.naming.convention.AIigNameFragmentsSegmentReference_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdNameFragmentsSegmentReference_1 aOwner) { super(aOwner); }
        /** Read Ref without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getRef() { return (java.lang.String) getReadOnlyEffectiveField("Ref"); }
    }
}
