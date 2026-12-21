package eu.algites.lib.naming.convention;

import eu.algites.lib.data.dataobject.AIaDataObject;
import eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema;
import eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Uses generated contracts on the standard artifact classpath, never gen.boot. */
public class AItcGeneratedNamingContractTest {
    @Test
    public void testUnifiedNameCompositions() {
        Class<?> locType = AIigNameCompositions_1.class;
        Assert.assertNotNull(locType.getDeclaredAnnotation(AIaDataObject.class));
        Assert.assertNotNull(locType.getDeclaredAnnotation(AIaDataObjectJsonSchema.class));
        Assert.assertNotNull(locType.getDeclaredAnnotation(AIaDataObjectYamlSchema.class));
        Assert.assertNotNull(locType.getDeclaredAnnotation(AIaDataObjectXmlSchema.class));
    }

    @Test
    public void testChoiceMarkersAreNotDataObjectDefinitions() {
        for (Class<?> locType : new Class<?>[]{AIigNameFragmentsSegmentChoice_1.class,
                AIigNameFragmentsSegmentValueContent_1.class}) {
            Assert.assertTrue(locType.isInterface());
            Assert.assertNull(locType.getDeclaredAnnotation(AIaDataObject.class));
        }
    }
    @Test
    public void testGeneratedMutableContracts() {
        Assert.assertTrue(AIigVariableConventions_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.intf.AIigdVariableConventions_1.class));
        Assert.assertTrue(eu.algites.lib.naming.convention.impl.intf.AIigdVariableConventions_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.AIcgdVariableConventions_1.class));
        Assert.assertTrue(AIigNameCompositions_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.intf.AIigdNameCompositions_1.class));
        Assert.assertTrue(eu.algites.lib.naming.convention.impl.intf.AIigdNameCompositions_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.AIcgdNameCompositions_1.class));
        Assert.assertTrue(AIigNameFragments_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.intf.AIigdNameFragments_1.class));
        Assert.assertTrue(eu.algites.lib.naming.convention.impl.intf.AIigdNameFragments_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.AIcgdNameFragments_1.class));
        Assert.assertTrue(AIigCommonNamingConventions_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.intf.AIigdCommonNamingConventions_1.class));
        Assert.assertTrue(eu.algites.lib.naming.convention.impl.intf.AIigdCommonNamingConventions_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.AIcgdCommonNamingConventions_1.class));
        Assert.assertTrue(AIigStandardConventions_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.intf.AIigdStandardConventions_1.class));
        Assert.assertTrue(eu.algites.lib.naming.convention.impl.intf.AIigdStandardConventions_1.class.isAssignableFrom(
                eu.algites.lib.naming.convention.impl.AIcgdStandardConventions_1.class));
    }
}
