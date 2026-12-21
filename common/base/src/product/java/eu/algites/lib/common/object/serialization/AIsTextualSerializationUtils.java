package eu.algites.lib.common.object.serialization;

import java.math.BigDecimal;
import java.math.BigInteger;

/** Converts supported scalar values to locale-independent external text. */
public final class AIsTextualSerializationUtils {
    private AIsTextualSerializationUtils() {}

    public static boolean isTextuallySerializable(Class<?> aType) {
        return aType != null && (AIiTextuallySerializable.class.isAssignableFrom(aType)
                || aType == String.class || aType == Character.class || aType == char.class
                || aType == Boolean.class || aType == boolean.class
                || aType == Byte.class || aType == byte.class
                || aType == Short.class || aType == short.class
                || aType == Integer.class || aType == int.class
                || aType == Long.class || aType == long.class
                || aType == Float.class || aType == float.class
                || aType == Double.class || aType == double.class
                || aType == BigInteger.class || aType == BigDecimal.class);
    }

    /** Rejects null, unsupported values and non-finite floating point values. */
    public static String toSerializedText(Object aValue) {
        if (aValue == null || !isTextuallySerializable(aValue.getClass())) {
            throw new IllegalArgumentException("Unsupported textual serialization value: "
                    + (aValue == null ? "null" : aValue.getClass().getName()));
        }
        if (aValue instanceof AIiTextuallySerializable locValue) {
            String locText = locValue.toSerializedText();
            if (locText == null) throw new IllegalArgumentException("Null serialized text");
            return locText;
        }
        if ((aValue instanceof Double locDouble && !Double.isFinite(locDouble))
                || (aValue instanceof Float locFloat && !Float.isFinite(locFloat))) {
            throw new IllegalArgumentException("Non-finite floating point value");
        }
        if (aValue instanceof BigDecimal locDecimal) return locDecimal.toPlainString();
        return aValue.toString();
    }
}
