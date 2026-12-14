package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.*;
import eu.algites.lib.common.enums.AIiEnumItem;
import eu.algites.lib.factory.cpdiscovery.*;
import java.math.BigInteger;
import java.util.Optional;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Runtime resolution of independent default declarations through CPDiscovery. */
public class AItcFieldDefaultScalarValueFactoryTest {
    public static class Sample extends AIcTypedSmartDataObject {
        @AIaDataObjectField(dataFieldName = "Number", presence = AInFieldPresenceKind.REQUIRED)
        @AIaDataObjectFieldDefault(kind = AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
                defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                        factoryInterface = AIiFieldDefaultScalarValueFactory.class),
                defaultArguments = {"12345678901234567890"})
        public BigInteger getNumber() { return (BigInteger) get_EffectiveField("Number"); }

        @AIaDataObjectField(dataFieldName = "Fixed")
        @AIaDataObjectFieldDefault(kind = AInDataObjectFieldDefaultKind.CONSTRAINT_DEFAULT,
                defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                        factoryInterface = AIiFieldDefaultScalarValueFactory.class),
                defaultArguments = {"true"})
        public Boolean getFixed() { return (Boolean) get_EffectiveField("Fixed"); }
        public void setFixed(Boolean value) { set_RawField("Fixed", value); }
    }

    @Test
    public void scalarFactoryAndRawPresence() {
        Sample value = new Sample();
        Assert.assertEquals(value.getNumber(), new BigInteger("12345678901234567890"));
        Assert.assertFalse(value.isRawFieldPresent("Number"));
        Assert.assertEquals(value.get_RawNotPresentRequiredFields(), java.util.Set.of("Number"));
        Assert.assertEquals(value.get_EffectiveNotPresentRequiredFields(), java.util.Set.of());
        value.setFixed(true);
        Assert.expectThrows(IllegalArgumentException.class, () -> value.setFixed(false));
        Assert.expectThrows(IllegalArgumentException.class, () -> value.setFixed(null));
    }

    public static class InvalidDeclaration extends AIcTypedSmartDataObject {
        @AIaDataObjectField
        @AIaDataObjectFieldDefault(defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                factoryInterface = AIiFieldDefaultScalarValueFactory.class),
                defaultArguments = {"not-a-number"})
        public BigInteger getNumber() { return (BigInteger) get_EffectiveField("Number"); }
    }

    @Test
    public void resolvedMetadataAndEagerFailure() {
        var locField = AIsSmartDataObjectMetadataRegistry.forType(Sample.class).getField("Number");
        var locDefault = locField.getDefault();
        Assert.assertEquals(locDefault.getKind(), AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT);
        Assert.assertEquals(locDefault.getValue(), new BigInteger("12345678901234567890"));
        Assert.assertSame(locDefault, AIsSmartDataObjectMetadataRegistry.forType(Sample.class)
                .getField("Number").getDefault());
        Assert.expectThrows(IllegalArgumentException.class,
                () -> AIsSmartDataObjectMetadataRegistry.forType(InvalidDeclaration.class));
    }

    public enum BooleanCode implements AIiEnumItem<Boolean> {
        YES(true), NO(false);
        private final Boolean code;
        BooleanCode(Boolean aCode) { code = aCode; }
        @Override public Boolean code() { return code; }
    }

    public enum StringCode implements AIiEnumItem<String> {
        ON("on"), OFF("off");
        private final String code;
        StringCode(String aCode) { code = aCode; }
        @Override public String code() { return code; }
    }

    private Object defaultValue(Class<?> aType, String aText) {
        return new AIcFieldDefaultScalarValueFactory().createInstance("default",
                new AIcFieldDefaultValueFactoryContext(aType, new String[]{aText})).orElseThrow();
    }

    @Test
    public void booleanLexicalConversionAndEnumCodes() {
        for (String locText : new String[]{"1", "on", "oN", " ON ", "true", "TRUE", "yes",
                "i", "Ja", "ano", "si", "oui", "da", "officer"}) {
            Assert.assertEquals(defaultValue(Boolean.class, locText), Boolean.TRUE, locText);
            Assert.assertEquals(defaultValue(boolean.class, locText), Boolean.TRUE, locText);
            Assert.assertEquals(defaultValue(BooleanCode.class, locText), BooleanCode.YES, locText);
        }
        for (String locText : new String[]{"0", "off", "oFf", " OFF ", "false", "FALSE",
                "f", "no", "Ne"}) {
            Assert.assertEquals(defaultValue(Boolean.class, locText), Boolean.FALSE, locText);
            Assert.assertEquals(defaultValue(boolean.class, locText), Boolean.FALSE, locText);
            Assert.assertEquals(defaultValue(BooleanCode.class, locText), BooleanCode.NO, locText);
        }
        for (String locText : new String[]{"", " ", "x", "2", "10", "0abc", "?"}) {
            Assert.expectThrows(IllegalArgumentException.class, () -> defaultValue(Boolean.class, locText));
            Assert.expectThrows(IllegalArgumentException.class, () -> defaultValue(BooleanCode.class, locText));
        }
        Assert.assertEquals(defaultValue(StringCode.class, "off"), StringCode.OFF);
        Assert.expectThrows(IllegalArgumentException.class, () -> defaultValue(StringCode.class, "OFF"));
    }

    public static class CollectionSample extends AIcTypedSmartDataObject {
        @AIaDataObjectField
        @AIaDataObjectFieldDefault(kind = AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
                defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                        factoryInterface = AIiFieldDefaultCollectionValueFactory.class),
                defaultArguments = {"on", "off"})
        @SuppressWarnings("unchecked")
        public eu.algites.lib.common.list.AIiBoundedList<? extends StringCode> getKinds() {
            return (eu.algites.lib.common.list.AIiBoundedList<? extends StringCode>) get_EffectiveField("Kinds");
        }
    }

    public static class InvalidCollection extends AIcTypedSmartDataObject {
        @AIaDataObjectField
        @AIaDataObjectFieldDefault(defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                factoryInterface = AIiFieldDefaultCollectionValueFactory.class),
                defaultArguments = {"unknown"})
        public eu.algites.lib.common.list.AIiBoundedList<StringCode> getKinds() { return null; }
    }

    @Test
    public void typedReadOnlyCollectionDefault() {
        var locValue = new CollectionSample().getKinds();
        Assert.assertEquals(locValue, java.util.List.of(StringCode.ON, StringCode.OFF));
        Assert.assertSame(locValue, new CollectionSample().getKinds());
        Assert.assertTrue(locValue.isReadOnly());
        Assert.assertFalse(new CollectionSample().isRawFieldPresent("Kinds"));
        Assert.expectThrows(UnsupportedOperationException.class, locValue::clear);
        Assert.expectThrows(IllegalArgumentException.class,
                () -> AIsSmartDataObjectMetadataRegistry.forType(InvalidCollection.class));
    }
}
