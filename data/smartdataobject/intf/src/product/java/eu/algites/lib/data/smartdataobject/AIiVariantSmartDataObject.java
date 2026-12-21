package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.data.dataobject.AIiVariantDataObject;

/** Mutable variant contract; typed-backed variants use their delegate's declaration. */
public interface AIiVariantSmartDataObject extends AIiSmartDataObject, AIiVariantDataObject {
    void setField(String aName, Object aValue);
    void unsetField(String aName);
    @Override AIiTypedSmartDataObject getTypedObject();
    AIiVariantDataObject getReadOnlyProxy();
}
