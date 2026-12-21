package eu.algites.lib.data.smartdataobject.impl.common;

import java.util.Map;

/** Assigns text at semantic SDO coordinates, in caller-supplied iteration order. */
public interface AIiSdoPropertyPathValueAssigner {
    void assign(String aPath, AIiSdoPropertyPathAssignment aAssignment);
    default void assign(Map<String, ? extends AIiSdoPropertyPathAssignment> aAssignments) {
        assignAll(aAssignments);
    }
    default void assignAll(Map<String, ? extends AIiSdoPropertyPathAssignment> aAssignments) {
        aAssignments.forEach(this::assign);
    }
}
