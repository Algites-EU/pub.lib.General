package eu.algites.lib.naming.convention.impl;

/** Generated mutable implementation of AIigVersionConventions_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "VersionConventions", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/VersionConventions", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/VersionConventions", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd", namespaceLocalName = "VersionConventions")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.naming.convention.AIigVersionConventions_1.class})
public class AIcgdVersionConventions_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObject<AIcgdVersionConventions_1.ROP> implements eu.algites.lib.naming.convention.impl.intf.AIigdVersionConventions_1<eu.algites.lib.naming.convention.impl.intf.AIigdVersionConvention_1> {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdVersionConventions_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdVersionConventions_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public eu.algites.lib.common.list.AIiMultiMappedList<? extends eu.algites.lib.naming.convention.impl.intf.AIigdVersionConvention_1> getVersionConventionList() { return (eu.algites.lib.common.list.AIiMultiMappedList<? extends eu.algites.lib.naming.convention.impl.intf.AIigdVersionConvention_1>) get_OrCreateCollectionField("VersionConventionList", true); }
    @Override public eu.algites.lib.common.list.AIiMultiMappedList<? extends eu.algites.lib.naming.convention.impl.intf.AIigdVersionConvention_1> _getRaw_VersionConventionList() { return (eu.algites.lib.common.list.AIiMultiMappedList<? extends eu.algites.lib.naming.convention.impl.intf.AIigdVersionConvention_1>) get_RawField("VersionConventionList"); }
    @Override public boolean _isPresent_VersionConventionList() { return isPresent_Field("VersionConventionList"); }
    @Override public void _unset_VersionConventionList() { unset_Field("VersionConventionList"); }
    /** Live, non-writable projection of AIigVersionConventions_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdVersionConventions_1> implements eu.algites.lib.naming.convention.AIigVersionConventions_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdVersionConventions_1 aOwner) { super(aOwner); }
        /** Read VersionConventionList without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.common.list.AIiMultiMappedList<? extends eu.algites.lib.naming.convention.AIigVersionConvention_1> getVersionConventionList() { return (eu.algites.lib.common.list.AIiMultiMappedList<? extends eu.algites.lib.naming.convention.AIigVersionConvention_1>) getReadOnlyCollectionField("VersionConventionList", true); }
    }
}
