package eu.algites.lib.common.object.serialization;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import eu.algites.lib.common.enums.AIiEnumItem;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AItsTextualSerializationUtilsTest {
    private enum AInTestCode implements AIiEnumItem<Integer> {
        ITEM;
        public Integer code() { return 42; }
    }

    @Test
    public void testSupportedValues() {
        Assert.assertEquals(AIsTextualSerializationUtils.toSerializedText(AInTestCode.ITEM), "42");
        Assert.assertEquals(AInTestCode.ITEM.toSerializedText(), "42");
        Assert.assertEquals(AIsTextualSerializationUtils.toSerializedText(true), "true");
        Assert.assertEquals(AIsTextualSerializationUtils.toSerializedText(new BigDecimal("1.2300")), "1.2300");
        Assert.assertEquals(AIsTextualSerializationUtils.toSerializedText(new BigInteger("12345678901234567890")), "12345678901234567890");
        AIiTextuallySerializable locCustom = () -> "external";
        Assert.assertEquals(AIsTextualSerializationUtils.toSerializedText(locCustom), "external");
        Assert.assertTrue(AIsTextualSerializationUtils.isTextuallySerializable(AInTestCode.class));
    }

    @Test
    public void testUnsupportedValues() {
        Assert.assertFalse(AIsTextualSerializationUtils.isTextuallySerializable(ArrayList.class));
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsTextualSerializationUtils.toSerializedText(new ArrayList<>()));
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsTextualSerializationUtils.toSerializedText(null));
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsTextualSerializationUtils.toSerializedText(Double.NaN));
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsTextualSerializationUtils.toSerializedText((AIiTextuallySerializable) () -> null));
    }
}
