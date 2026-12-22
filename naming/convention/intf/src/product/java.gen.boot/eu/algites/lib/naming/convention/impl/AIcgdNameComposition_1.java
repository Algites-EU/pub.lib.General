package eu.algites.lib.naming.convention.impl;

/** Generated mutable implementation of AIigNameComposition_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "NameComposition", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd", namespaceLocalName = "NameComposition")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.naming.convention.AIigNameComposition_1.class})
public class AIcgdNameComposition_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdNameComposition_1, AIcgdNameComposition_1.ROP> implements eu.algites.lib.naming.convention.impl.intf.AIigdNameComposition_1<eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1> {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdNameComposition_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdNameComposition_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public java.lang.String getNameCompositionId() { return (java.lang.String) get_EffectiveField("NameCompositionId"); }
    @Override public void setNameCompositionId(java.lang.String aNameCompositionId) { set_RawField("NameCompositionId", aNameCompositionId); }
    @Override public java.lang.String _getRaw_NameCompositionId() { return (java.lang.String) get_RawField("NameCompositionId"); }
    @Override public boolean _isPresent_NameCompositionId() { return isPresent_Field("NameCompositionId"); }
    @Override public void _unset_NameCompositionId() { unset_Field("NameCompositionId"); }
    @Override public void _setEmpty_NameCompositionId() { set_EmptyField("NameCompositionId"); }
    @Override public boolean _isEmpty_NameCompositionId() { return isEmpty_Field("NameCompositionId"); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1> getSegmentsList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1>) get_OrCreateCollectionField("SegmentsList", false); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1> _getRaw_SegmentsList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1>) get_RawField("SegmentsList"); }
    @Override public boolean _isPresent_SegmentsList() { return isPresent_Field("SegmentsList"); }
    @Override public void _unset_SegmentsList() { unset_Field("SegmentsList"); }
    /** Live, non-writable projection of AIigNameComposition_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdNameComposition_1> implements eu.algites.lib.naming.convention.AIigNameComposition_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdNameComposition_1 aOwner) { super(aOwner); }
        /** Read NameCompositionId without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getNameCompositionId() { return (java.lang.String) getReadOnlyEffectiveField("NameCompositionId"); }
        /** Read SegmentsList without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1> getSegmentsList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1>) getReadOnlyCollectionField("SegmentsList", false); }
    }
}
