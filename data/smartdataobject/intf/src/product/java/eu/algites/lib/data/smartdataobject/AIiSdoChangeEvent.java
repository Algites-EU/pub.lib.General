package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.common.object.change.AIiChangeEvent;

/** Proposed mutation of an explicit SDO field, possibly propagated to an ancestor. */
public interface AIiSdoChangeEvent extends AIiChangeEvent {
    /** @return the SDO on which the originating change was requested */
    AIiSmartDataObject getOrigin();
    /** @return immutable path from observer to the original changed field */
    AIcdSdoChangePath getPath();
    /** @return semantic name of the original field */
    String getFieldName();
    /** @return whether the original field was explicitly set before the change */
    boolean wasPresent();
    /** @return whether the field will be explicitly set on successful mutation */
    boolean willBePresent();
    /** @return original raw value; consult wasPresent for absent versus null */
    Object getOldValue();
    /** @return proposed raw value; consult willBePresent for unset versus null */
    Object getNewValue();
}
