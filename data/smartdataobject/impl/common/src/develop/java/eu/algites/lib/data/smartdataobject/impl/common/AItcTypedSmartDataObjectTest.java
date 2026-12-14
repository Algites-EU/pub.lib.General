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
}
