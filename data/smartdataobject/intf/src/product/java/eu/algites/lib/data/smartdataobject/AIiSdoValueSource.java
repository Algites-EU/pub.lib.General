package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.data.dataobject.AIiDataObject;
/** Marker for a runtime SDO or its generated read-only proxy.
 * It does not expose a writable delegate. */
public interface AIiSdoValueSource extends AIiDataObject { }
