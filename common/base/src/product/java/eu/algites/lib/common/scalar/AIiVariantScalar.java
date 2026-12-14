package eu.algites.lib.common.scalar;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;

/** Immutable, transparent choice of scalar values; never an object or collection. */
public sealed interface AIiVariantScalar {
    record StringValue(String value) implements AIiVariantScalar {
        public StringValue { Objects.requireNonNull(value); }
    }
    record IntValue(int value) implements AIiVariantScalar {}
    record LongValue(long value) implements AIiVariantScalar {}
    record BigIntegerValue(BigInteger value) implements AIiVariantScalar {
        public BigIntegerValue { Objects.requireNonNull(value); }
    }
    record DecimalValue(BigDecimal value) implements AIiVariantScalar {
        public DecimalValue { Objects.requireNonNull(value); }
    }
    record BooleanValue(boolean value) implements AIiVariantScalar {}
    record NullValue() implements AIiVariantScalar {}

    /** Converts decoded scalar data without truncating or coercing its kind. */
    static AIiVariantScalar fromValue(Object aValue) {
        if (aValue instanceof AIiVariantScalar locValue) return locValue;
        if (aValue == null) return Constants.NULL;
        if (aValue instanceof Boolean locValue) return locValue ? Constants.TRUE : Constants.FALSE;
        if (aValue instanceof String locValue) return new StringValue(locValue);
        if (aValue instanceof Byte || aValue instanceof Short || aValue instanceof Integer)
            return new IntValue(((Number) aValue).intValue());
        if (aValue instanceof Long locValue)
            return locValue >= Integer.MIN_VALUE && locValue <= Integer.MAX_VALUE
                ? new IntValue(locValue.intValue()) : new LongValue(locValue);
        if (aValue instanceof BigInteger locValue) {
            if (locValue.bitLength() <= 31) return new IntValue(locValue.intValue());
            if (locValue.bitLength() <= 63) return new LongValue(locValue.longValue());
            return new BigIntegerValue(locValue);
        }
        if (aValue instanceof BigDecimal locValue) return new DecimalValue(locValue);
        if (aValue instanceof Float || aValue instanceof Double)
            return new DecimalValue(new BigDecimal(aValue.toString()));
        throw new IllegalArgumentException("Not a supported scalar: " + aValue.getClass().getName());
    }

    /** Internal wire/metadata projection, not the public typed getter contract. */
    default Object toWireValue() {
        if (this instanceof StringValue locValue) return locValue.value();
        if (this instanceof IntValue locValue) return locValue.value();
        if (this instanceof LongValue locValue) return locValue.value();
        if (this instanceof BigIntegerValue locValue) return locValue.value();
        if (this instanceof DecimalValue locValue) return locValue.value();
        if (this instanceof BooleanValue locValue) return locValue.value();
        return null;
    }

    final class Constants {
        private Constants() {}
        public static final NullValue NULL = new NullValue();
        public static final BooleanValue TRUE = new BooleanValue(true);
        public static final BooleanValue FALSE = new BooleanValue(false);
    }
}
