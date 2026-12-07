package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.AInDataObjectFieldDefaultKind;

/** Resolved field default. Presence of this descriptor distinguishes an explicit
 * null default from a field without a default. Structured values are read-only. */
public interface AIiSmartDataObjectFieldDefaultMetadata {
    AInDataObjectFieldDefaultKind getKind();
    Object getValue();
}
