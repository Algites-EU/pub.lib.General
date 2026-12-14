package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.data.smartdataobject.impl.common.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AItcVariantRoundtripTest {
    @Test public void testOpenVariantRoundtrip() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().build();
        var locRoot = new AIcVariantSmartDataObject();
        var locDecimal = new BigDecimal("1.12345678901234567890");
        var locInteger = new BigInteger("9223372036854775808123");
        locRoot.setField("values", Arrays.asList(1, "1", true, null, locDecimal, locInteger));
        locRoot.setField("nullable", null);
        var locProvider = new AIcJsonFormatBindingProvider();
        var locText = locProvider.createMarshaller().marshal(locRoot, locRegistry);
        var locDecoded = locProvider.createUnmarshaller().unmarshalVariant(locText, null, locRegistry);
        var locValues = (java.util.List<?>) locDecoded.getRawValue("values");
        Assert.assertEquals(locValues.size(), 6);
        Assert.assertTrue(locValues.get(0) instanceof Number);
        Assert.assertEquals(locValues.get(0).toString(), "1");
        Assert.assertEquals(locValues.get(1), "1");
        Assert.assertEquals(locValues.get(2), Boolean.TRUE);
        Assert.assertNull(locValues.get(3));
        Assert.assertEquals(locValues.get(4), locDecimal);
        Assert.assertEquals(locValues.get(5), locInteger);
        Assert.assertTrue(locDecoded.isRawFieldPresent("nullable"));
        Assert.assertNull(locDecoded.getRawValue("nullable"));
        Assert.assertFalse(locDecoded.isRawFieldPresent("missing"));
    }
}
