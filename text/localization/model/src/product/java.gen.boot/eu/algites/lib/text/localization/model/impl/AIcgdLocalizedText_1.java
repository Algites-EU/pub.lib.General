package eu.algites.lib.text.localization.model.impl;

/** Generated mutable implementation of AIigLocalizedText_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "LocalizedText", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.text.localization.model.localized-text", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/text/localization/model/localized-text_1.jsondef.schema.json", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.text.localization.model.localized-text", schemaVersion = 1, schemaUrl = "https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/text/localization/model/localized-text_1.yamldef.schema.json", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd", namespaceLocalName = "LocalizedText")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.text.localization.model.AIigLocalizedText_1.class})
public class AIcgdLocalizedText_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdLocalizedText_1, AIcgdLocalizedText_1.ROP> implements eu.algites.lib.text.localization.model.impl.intf.AIigdLocalizedText_1<eu.algites.lib.text.localization.model.impl.intf.AIigdLocalizedTextVariant_1> {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdLocalizedText_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdLocalizedText_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public java.lang.String getResourceKey() { return (java.lang.String) get_EffectiveField("ResourceKey"); }
    @Override public void setResourceKey(java.lang.String aResourceKey) { set_RawField("ResourceKey", aResourceKey); }
    @Override public java.lang.String _getRaw_ResourceKey() { return (java.lang.String) get_RawField("ResourceKey"); }
    @Override public boolean _isPresent_ResourceKey() { return isPresent_Field("ResourceKey"); }
    @Override public void _unset_ResourceKey() { unset_Field("ResourceKey"); }
    @Override public void _setEmpty_ResourceKey() { set_EmptyField("ResourceKey"); }
    @Override public boolean _isEmpty_ResourceKey() { return isEmpty_Field("ResourceKey"); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.text.localization.model.impl.intf.AIigdLocalizedTextVariant_1> getVariantsList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.text.localization.model.impl.intf.AIigdLocalizedTextVariant_1>) get_OrCreateCollectionField("VariantsList", false); }
    @Override public eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.text.localization.model.impl.intf.AIigdLocalizedTextVariant_1> _getRaw_VariantsList() { return (eu.algites.lib.common.list.AIiBoundedList<eu.algites.lib.text.localization.model.impl.intf.AIigdLocalizedTextVariant_1>) get_RawField("VariantsList"); }
    @Override public boolean _isPresent_VariantsList() { return isPresent_Field("VariantsList"); }
    @Override public void _unset_VariantsList() { unset_Field("VariantsList"); }
    /** Live, non-writable projection of AIigLocalizedText_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdLocalizedText_1> implements eu.algites.lib.text.localization.model.AIigLocalizedText_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdLocalizedText_1 aOwner) { super(aOwner); }
        /** Read ResourceKey without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getResourceKey() { return (java.lang.String) getReadOnlyEffectiveField("ResourceKey"); }
        /** Read VariantsList without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.text.localization.model.AIigLocalizedTextVariant_1> getVariantsList() { return (eu.algites.lib.common.list.AIiBoundedList<? extends eu.algites.lib.text.localization.model.AIigLocalizedTextVariant_1>) getReadOnlyCollectionField("VariantsList", false); }
    }
}
