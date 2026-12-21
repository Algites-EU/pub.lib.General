package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.smartdataobject.AIiTypedSmartDataObject;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import java.lang.reflect.Modifier;
import org.testng.Assert;
import org.testng.annotations.Test;

/** The common runtime is independent of the concrete typed metadata source. */
public final class AItcTypedSmartDataObjectTest {

    /** Minimal manually implemented typed SDO. */
    public static final class Sample extends AIcTypedSmartDataObject {
        /** Returns the semantic Name field. */
        @AIaDataObjectField(dataFieldName = "Name")
        public String getName() { return (String) get_EffectiveField("Name"); }

        /** Assigns the semantic Name field.
         * @param aName value to assign
         */
        public void setName(String aName) { set_RawField("Name", aName); }
    }

    /** Metadata is shared by class while stored values remain per instance. */
    @Test public void testTypedMetadataAndStorage() {
        var locFirst = new Sample();
        var locSecond = new Sample();
        Assert.assertTrue(Modifier.isAbstract(AIcTypedSmartDataObject.class.getModifiers()));
        Assert.assertTrue(AIiTypedSmartDataObject.class.isAssignableFrom(Sample.class));
        Assert.assertTrue(AIiSmartDataObject.class.isAssignableFrom(Sample.class));
        Assert.assertSame(locFirst._getMetadata(), locSecond._getMetadata());
        Assert.assertSame(locFirst._getMetadata(), AIsSmartDataObjectMetadataRegistry.forType(Sample.class));
        locFirst.setName("One");
        Assert.assertEquals(locFirst.getName(), "One");
        Assert.assertFalse(locSecond.isRawFieldPresent("Name"));
        Assert.expectThrows(IllegalArgumentException.class,
                () -> AIsSmartDataObjectMetadataRegistry.forType(AIcSmartDataObject.class));
    }

    public interface OrderRoot {
        @AIaDataObjectField(order = Integer.MAX_VALUE) default String getZulu() { return ""; }
        @AIaDataObjectField(order = 1) default String getAlpha() { return ""; }
        @AIaDataObjectField default String getYankee() { return ""; }
        @AIaDataObjectField default String getBeta() { return ""; }
    }
    public interface OrderLeft extends OrderRoot {
        @AIaDataObjectField(order = 1) default String getLeft() { return ""; }
    }
    public interface OrderRight extends OrderRoot {
        @AIaDataObjectField(order = 1) default String getRight() { return ""; }
    }
    public static final class Both extends AIcTypedSmartDataObject implements OrderLeft, OrderRight {
        @AIaDataObjectField(order = 16) public String getOwn() { return ""; }
        @Override public String getAlpha() { return "override"; }
    }
    public static final class Reversed extends AIcTypedSmartDataObject implements OrderRight, OrderLeft { }
    public static final class Duplicate extends AIcTypedSmartDataObject {
        @AIaDataObjectField(order = 8) public String getA() { return ""; }
        @AIaDataObjectField(order = 8) public String getB() { return ""; }
    }
    public static final class Negative extends AIcTypedSmartDataObject {
        @AIaDataObjectField(order = -2) public String getA() { return ""; }
    }
    private static java.util.List<String> names(Class<? extends AIcSmartDataObject> type) {
        return AIsSmartDataObjectMetadataRegistry.forType(type).getFields().stream()
                .map(AIiSmartDataObjectFieldMetadata::getSemanticFieldName).toList();
    }
    @Test public void testLocalFieldOrderAndDiamond() {
        Assert.assertEquals(names(Both.class), java.util.List.of("Alpha", "Zulu", "Yankee", "Beta", "Left", "Right", "Own"));
        Assert.assertEquals(names(Reversed.class), java.util.List.of("Alpha", "Zulu", "Yankee", "Beta", "Right", "Left"));
    }
    @Test public void testInvalidLocalFieldOrder() {
        Assert.expectThrows(IllegalArgumentException.class, () -> names(Duplicate.class));
        Assert.expectThrows(IllegalArgumentException.class, () -> names(Negative.class));
    }
}
