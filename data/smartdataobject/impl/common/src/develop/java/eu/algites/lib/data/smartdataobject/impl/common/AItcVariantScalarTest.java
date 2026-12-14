package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.scalar.AIiVariantScalar;
import java.math.BigDecimal;
import java.math.BigInteger;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AItcVariantScalarTest {
    @Test public void testSmallestExactIntegerRepresentation() {
        Assert.assertTrue(AIiVariantScalar.fromValue(42) instanceof AIiVariantScalar.IntValue);
        Assert.assertTrue(AIiVariantScalar.fromValue(new BigInteger("-2147483648")) instanceof AIiVariantScalar.IntValue);
        Assert.assertTrue(AIiVariantScalar.fromValue(2147483648L) instanceof AIiVariantScalar.LongValue);
        Assert.assertTrue(AIiVariantScalar.fromValue(new BigInteger("9223372036854775808")) instanceof AIiVariantScalar.BigIntegerValue);
    }
    @Test public void testScalarMetadata() {
        var locDecimal = new BigDecimal("1.234567890123456789012345678901");
        Assert.assertEquals(AIiVariantScalar.fromValue(locDecimal).toWireValue(), locDecimal);
        Assert.assertSame(AIsSdoValueMetadata.resolve(AIiVariantScalar.fromValue(null)), AIsSdoValueMetadata.NULL_TYPE);
        Assert.assertSame(AIiVariantScalar.fromValue(true), AIiVariantScalar.fromValue(true));
        Assert.expectThrows(IllegalArgumentException.class, () -> AIiVariantScalar.fromValue(java.util.List.of()));
    }
}
