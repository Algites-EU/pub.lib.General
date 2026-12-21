package eu.algites.lib.data.smartdataobject.impl.common;

import java.util.Objects;

/** Immutable assignment to an existing SDO. The path is supplied separately. */
public record AIcSdoPropertyPathAssignment(AIcSmartDataObject<?, ?> target, String value)
        implements AIiSdoPropertyPathAssignment {
    public AIcSdoPropertyPathAssignment {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(value, "value");
    }
    @Override public AIcSmartDataObject<?, ?> getTarget() { return target; }
    @Override public String getValue() { return value; }
}
