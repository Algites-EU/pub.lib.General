package eu.algites.lib.data.smartdataobject.impl.common;

/** Value-local resolution; no dynamic metadata is retained globally. */
public final class AIsSdoValueMetadata {
    private AIsSdoValueMetadata() { }
    public static final AIiSdoValueMetadata NULL_TYPE = new Scalar(AIiSdoValueMetadata.Kind.NULL, Void.class);
    private record Scalar(AIiSdoValueMetadata.Kind getKind, Class<?> getValueClass) implements AIiSdoValueMetadata {}
    private record ObjectValue(AIiSdoValueMetadata.Kind getKind, Class<?> getValueClass,
            AIiSmartDataObjectMetadata getObjectMetadata) implements AIiSdoValueMetadata {}
    public static AIiSdoValueMetadata resolve(Object aValue) {
        if (aValue == null) return NULL_TYPE;
        if (aValue instanceof AIcSmartDataObjectProxy<?> locProxy) aValue = locProxy.sdoBackingObject();
        if (aValue instanceof AIcSmartDataObject<?, ?> locObject) {
            var locOwner = locObject.storageOwner();
            return new ObjectValue(locOwner instanceof AIcVariantSmartDataObject
                    ? AIiSdoValueMetadata.Kind.DYNAMIC_OBJECT : AIiSdoValueMetadata.Kind.TYPED_OBJECT,
                    locOwner.getClass(), locOwner._getMetadata());
        }
        if (aValue instanceof java.util.Map<?, ?>)
            return new Scalar(AIiSdoValueMetadata.Kind.MAP, aValue.getClass());
        if (aValue instanceof java.util.Collection<?> || aValue.getClass().isArray())
            return new Scalar(AIiSdoValueMetadata.Kind.COLLECTION, aValue.getClass());
        if (aValue instanceof eu.algites.lib.data.dataobject.AIiVariantValue.ScalarValue locValue) return resolve(locValue.value());
        if (aValue instanceof eu.algites.lib.data.dataobject.AIiVariantValue.ObjectValue locValue) return resolve(locValue.value());
        if (aValue instanceof eu.algites.lib.data.dataobject.AIiVariantValue.ListValue locValue) return resolve(locValue.value());
        if (aValue instanceof eu.algites.lib.common.scalar.AIiVariantScalar locScalar) return resolve(locScalar.toWireValue());
        if (aValue instanceof java.net.URI || aValue instanceof String || aValue instanceof Number || aValue instanceof Boolean ||
                aValue instanceof Character || aValue instanceof Enum<?>)
            return new Scalar(AIiSdoValueMetadata.Kind.SCALAR, aValue.getClass());
        throw new IllegalArgumentException("Unsupported variant value: " + aValue.getClass().getName());
    }
}
