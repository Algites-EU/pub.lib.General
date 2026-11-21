package eu.algites.lib.naming.convention.impl;

/** Generated mutable implementation of AIigNameComposition_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "NameComposition", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd", namespaceLocalName = "NameComposition")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.naming.convention.AIigNameComposition_1.class})
public class AIcgdNameComposition_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObject<AIcgdNameComposition_1.ROP> implements eu.algites.lib.naming.convention.impl.intf.AIigdNameComposition_1<eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1> {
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
    @Override public java.lang.String getName() { return (java.lang.String) get_EffectiveField("Name"); }
    @Override public void setName(java.lang.String aName) { set_RawField("Name", aName); }
    @Override public java.lang.String _getRaw_Name() { return (java.lang.String) get_RawField("Name"); }
    @Override public boolean _isPresent_Name() { return isPresent_Field("Name"); }
    @Override public void _unset_Name() { unset_Field("Name"); }
    @Override public void _setEmpty_Name() { set_EmptyField("Name"); }
    @Override public boolean _isEmpty_Name() { return isEmpty_Field("Name"); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1> getSegmentsList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1>) get_OrCreateCollectionField("SegmentsList", false); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1> _getRaw_SegmentsList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1>) get_RawField("SegmentsList"); }
    @Override public boolean _isPresent_SegmentsList() { return isPresent_Field("SegmentsList"); }
    @Override public void _unset_SegmentsList() { unset_Field("SegmentsList"); }
    /** Live, non-writable projection of AIigNameComposition_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdNameComposition_1> implements eu.algites.lib.naming.convention.AIigNameComposition_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdNameComposition_1 aOwner) { super(aOwner); }
        /** Read Name without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getName() { return (java.lang.String) getReadOnlyEffectiveField("Name"); }
        /** Read SegmentsList without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1> getSegmentsList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.naming.convention.AIigNameFragmentsSegmentChoice_1>) getReadOnlyCollectionField("SegmentsList", false); }
    }
}
