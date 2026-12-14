package eu.algites.lib.text.localization.model.impl;

/** Generated mutable implementation of AIigLocalizedTextVariant_1. */
@eu.algites.lib.data.dataobject.AIaDataObject(title = "", description = "LocalizedTextVariant", setterInheritancePolicy = eu.algites.lib.data.dataobject.AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema(schemaId = "eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema(schemaId = "eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant", schemaVersion = 1, schemaUrl = "", dataSourceSchemaUrlField = "", dataSourceSchemaIdentifierField = "", dataSourceSchemaVersionField = "")
@eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema(definitionKind = eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind.TYPE, namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd", namespaceLocalName = "LocalizedTextVariant")
@eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {eu.algites.lib.text.localization.model.AIigLocalizedTextVariant_1.class})
public class AIcgdLocalizedTextVariant_1 extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject<AIcgdLocalizedTextVariant_1, AIcgdLocalizedTextVariant_1.ROP> implements eu.algites.lib.text.localization.model.impl.intf.AIigdLocalizedTextVariant_1 {
    /** One stable read-only proxy belonging to this mutable SDO. */
    private final ROP readOnlyProxy = new ROP(this);
    /** Return this instance's live read-only projection, preserving identity across cycles.
     * @return the same non-null proxy on every invocation
     */
    @Override public final ROP getReadOnlyProxy() { return readOnlyProxy; }
    /** Create an object whose raw fields are initially absent. */
    public AIcgdLocalizedTextVariant_1() { super(); }
    /** Reconstruct an identity-preserving typed SmartDataObject graph. */
    public AIcgdLocalizedTextVariant_1(java.util.Map<String, eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue> aMapping) { super(aMapping); }
    @Override public java.lang.String getLanguage() { return (java.lang.String) get_EffectiveField("Language"); }
    @Override public void setLanguage(java.lang.String aLanguage) { set_RawField("Language", aLanguage); }
    @Override public java.lang.String _getRaw_Language() { return (java.lang.String) get_RawField("Language"); }
    @Override public boolean _isPresent_Language() { return isPresent_Field("Language"); }
    @Override public void _unset_Language() { unset_Field("Language"); }
    @Override public void _setEmpty_Language() { set_EmptyField("Language"); }
    @Override public boolean _isEmpty_Language() { return isEmpty_Field("Language"); }
    @Override public java.lang.String getText() { return (java.lang.String) get_EffectiveField("Text"); }
    @Override public void setText(java.lang.String aText) { set_RawField("Text", aText); }
    @Override public java.lang.String _getRaw_Text() { return (java.lang.String) get_RawField("Text"); }
    @Override public boolean _isPresent_Text() { return isPresent_Field("Text"); }
    @Override public void _unset_Text() { unset_Field("Text"); }
    @Override public void _setEmpty_Text() { set_EmptyField("Text"); }
    @Override public boolean _isEmpty_Text() { return isEmpty_Field("Text"); }
    /** Live, non-writable projection of AIigLocalizedTextVariant_1. Nested SDO values are returned as their own stable read-only proxies. */
    public static final class ROP extends eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObjectProxy<AIcgdLocalizedTextVariant_1> implements eu.algites.lib.text.localization.model.AIigLocalizedTextVariant_1 {
        /** Hold only the owning SDO reference; never inspect incomplete constructor state.
         * @param aOwner non-null mutable SDO owning this proxy
         */
        private ROP(AIcgdLocalizedTextVariant_1 aOwner) { super(aOwner); }
        /** Read Language without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getLanguage() { return (java.lang.String) getReadOnlyEffectiveField("Language"); }
        /** Read Text without exposing mutable SDOs or materializing unset fields.
         * @return read-only view of the schema field
         */
        @Override @SuppressWarnings("unchecked") public java.lang.String getText() { return (java.lang.String) getReadOnlyEffectiveField("Text"); }
    }
}
