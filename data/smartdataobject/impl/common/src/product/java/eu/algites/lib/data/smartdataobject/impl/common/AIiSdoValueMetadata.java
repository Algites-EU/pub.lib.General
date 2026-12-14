package eu.algites.lib.data.smartdataobject.impl.common;

/** Effective metadata of one value; not a class registry for observed shapes. */
public interface AIiSdoValueMetadata {
    enum Kind { NULL, TYPED_OBJECT, DYNAMIC_OBJECT, SCALAR, COLLECTION, MAP }
    Kind getKind();
    Class<?> getValueClass();
    default AIiSmartDataObjectMetadata getObjectMetadata() { return null; }
    default AIiSdoValueMetadata getItemMetadata(Object aItem) { return AIsSdoValueMetadata.resolve(aItem); }
}
