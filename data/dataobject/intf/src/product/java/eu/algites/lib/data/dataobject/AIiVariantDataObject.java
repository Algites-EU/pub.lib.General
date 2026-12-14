package eu.algites.lib.data.dataobject;

import java.util.Set;

/** Read-only contract of an open or typed-backed variant object. */
public interface AIiVariantDataObject extends AIiDataObject {
    /** Logical schema identity, or null if unknown. */
    AIcdDataObjectSchemaIdentity getSchemaIdentity();
    boolean isTyped();
    Set<String> getFieldNames();
    boolean isRawFieldPresent(String aName);
    Object getRawValue(String aName);
    Object getEffectiveValue(String aName);
    /** Read-only projection of the typed delegate, or null for an open variant. */
    AIiDataObject getTypedReadOnlyObject();
}
