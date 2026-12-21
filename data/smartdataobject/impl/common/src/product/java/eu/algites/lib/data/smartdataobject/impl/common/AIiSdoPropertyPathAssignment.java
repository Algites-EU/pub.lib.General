package eu.algites.lib.data.smartdataobject.impl.common;

/** A textual value and its direct mutable SDO target, independent of CLI syntax. */
public interface AIiSdoPropertyPathAssignment {
    AIcSmartDataObject<?, ?> getTarget();
    String getValue();
}
