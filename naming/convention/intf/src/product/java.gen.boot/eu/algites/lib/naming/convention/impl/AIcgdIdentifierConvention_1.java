package eu.algites.lib.naming.convention.impl;

/** Generated mutable implementation of AIigIdentifierConvention_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "IdentifierConvention", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConvention", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConvention", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd", namespaceLocalName = "IdentifierConvention")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.naming.convention.AIigIdentifierConvention_1.class})
public class AIcgdIdentifierConvention_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdIdentifierConvention_1, AIcgdIdentifierConvention_1.ROP> implements eu.algites.lib.naming.convention.impl.intf.AIigdIdentifierConvention_1 {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdIdentifierConvention_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdIdentifierConvention_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public eu.algites.lib.naming.convention.AIngIdentifierConversionStyle_1 getConversionStyle() { return (eu.algites.lib.naming.convention.AIngIdentifierConversionStyle_1) get_EffectiveField("ConversionStyle"); }
    @Override public void setConversionStyle(eu.algites.lib.naming.convention.AIngIdentifierConversionStyle_1 aConversionStyle) { set_RawField("ConversionStyle", aConversionStyle); }
    @Override public eu.algites.lib.naming.convention.AIngIdentifierConversionStyle_1 _getRaw_ConversionStyle() { return (eu.algites.lib.naming.convention.AIngIdentifierConversionStyle_1) get_RawField("ConversionStyle"); }
    @Override public boolean _isPresent_ConversionStyle() { return isPresent_Field("ConversionStyle"); }
    @Override public void _unset_ConversionStyle() { unset_Field("ConversionStyle"); }
    @Override public java.lang.String getName() { return (java.lang.String) get_EffectiveField("Name"); }
    @Override public void setName(java.lang.String aName) { set_RawField("Name", aName); }
    @Override public java.lang.String _getRaw_Name() { return (java.lang.String) get_RawField("Name"); }
    @Override public boolean _isPresent_Name() { return isPresent_Field("Name"); }
    @Override public void _unset_Name() { unset_Field("Name"); }
    @Override public void _setEmpty_Name() { set_EmptyField("Name"); }
    @Override public boolean _isEmpty_Name() { return isEmpty_Field("Name"); }
    @Override public java.lang.String getRegexp() { return (java.lang.String) get_EffectiveField("Regexp"); }
    @Override public void setRegexp(java.lang.String aRegexp) { set_RawField("Regexp", aRegexp); }
    @Override public java.lang.String _getRaw_Regexp() { return (java.lang.String) get_RawField("Regexp"); }
    @Override public boolean _isPresent_Regexp() { return isPresent_Field("Regexp"); }
    @Override public void _unset_Regexp() { unset_Field("Regexp"); }
    @Override public void _setEmpty_Regexp() { set_EmptyField("Regexp"); }
    @Override public boolean _isEmpty_Regexp() { return isEmpty_Field("Regexp"); }
    /** Live, non-writable projection of AIigIdentifierConvention_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdIdentifierConvention_1> implements eu.algites.lib.naming.convention.AIigIdentifierConvention_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdIdentifierConvention_1 aOwner) { super(aOwner); }
        /** Read ConversionStyle without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.naming.convention.AIngIdentifierConversionStyle_1 getConversionStyle() { return (eu.algites.lib.naming.convention.AIngIdentifierConversionStyle_1) getReadOnlyEffectiveField("ConversionStyle"); }
        /** Read Name without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getName() { return (java.lang.String) getReadOnlyEffectiveField("Name"); }
        /** Read Regexp without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getRegexp() { return (java.lang.String) getReadOnlyEffectiveField("Regexp"); }
    }
}
