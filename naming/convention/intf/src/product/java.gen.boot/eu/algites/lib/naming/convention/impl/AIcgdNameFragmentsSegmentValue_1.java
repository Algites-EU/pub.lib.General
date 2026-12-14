package eu.algites.lib.naming.convention.impl;

/** Generated mutable implementation of AIigNameFragmentsSegmentValue_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "NameFragmentsSegmentValue", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentValue", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentValue", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd", namespaceLocalName = "NameFragmentsSegmentValue")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValue_1.class})
public class AIcgdNameFragmentsSegmentValue_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdNameFragmentsSegmentValue_1, AIcgdNameFragmentsSegmentValue_1.ROP> implements eu.algites.lib.naming.convention.impl.intf.AIigdNameFragmentsSegmentValue_1 {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdNameFragmentsSegmentValue_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdNameFragmentsSegmentValue_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValueContent_1 getContent() { return (eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValueContent_1) get_EffectiveField("Content"); }
    @Override public void setContent(eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValueContent_1 aContent) { set_RawField("Content", aContent); }
    @Override public eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValueContent_1 _getRaw_Content() { return (eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValueContent_1) get_RawField("Content"); }
    @Override public boolean _isPresent_Content() { return isPresent_Field("Content"); }
    @Override public void _unset_Content() { unset_Field("Content"); }
    @Override public eu.algites.lib.naming.convention.AIngNameFragmentsSegmentValueKind_1 getKind() { return (eu.algites.lib.naming.convention.AIngNameFragmentsSegmentValueKind_1) get_EffectiveField("Kind"); }
    @Override public void setKind(eu.algites.lib.naming.convention.AIngNameFragmentsSegmentValueKind_1 aKind) { set_RawField("Kind", aKind); }
    @Override public eu.algites.lib.naming.convention.AIngNameFragmentsSegmentValueKind_1 _getRaw_Kind() { return (eu.algites.lib.naming.convention.AIngNameFragmentsSegmentValueKind_1) get_RawField("Kind"); }
    @Override public boolean _isPresent_Kind() { return isPresent_Field("Kind"); }
    @Override public void _unset_Kind() { unset_Field("Kind"); }
    /** Live, non-writable projection of AIigNameFragmentsSegmentValue_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdNameFragmentsSegmentValue_1> implements eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValue_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdNameFragmentsSegmentValue_1 aOwner) { super(aOwner); }
        /** Read Content without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValueContent_1 getContent() { return (eu.algites.lib.naming.convention.AIigNameFragmentsSegmentValueContent_1) getReadOnlyEffectiveField("Content"); }
        /** Read Kind without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.naming.convention.AIngNameFragmentsSegmentValueKind_1 getKind() { return (eu.algites.lib.naming.convention.AIngNameFragmentsSegmentValueKind_1) getReadOnlyEffectiveField("Kind"); }
    }
}
