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
}
