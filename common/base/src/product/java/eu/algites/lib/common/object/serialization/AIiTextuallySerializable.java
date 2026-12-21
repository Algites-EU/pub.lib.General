package eu.algites.lib.common.object.serialization;

import java.io.Serializable;

/** A value exposing its stable external textual representation. */
public interface AIiTextuallySerializable extends Serializable {
    String toSerializedText();
}
