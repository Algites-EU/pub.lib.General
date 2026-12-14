package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.*;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.List;

/** Schema-neutral metadata for one effective field of a concrete SDO class.
 * @author linhart1
 */
public interface AIiSmartDataObjectFieldMetadata {
    /** @return normalized semantic identity, e.g. PostalCode */
    String getSemanticFieldName();
    /** @return canonical external data name, e.g. postal_code */
    String getDataFieldName();
    /** @return effective getter after interface and class override resolution */
    Method getEffectiveGetter();
    /** Runtime assignment class; open declarations have no reflective getter. */
    default Class<?> getValueClass() { return getEffectiveGetter().getReturnType(); }
    /** Resolve metadata of the actual value without registering observed instance shapes. */
    default AIiSdoValueMetadata getSpecificValueMetadata(Object aValue) {
        return AIsSdoValueMetadata.resolve(aValue);
    }
    /** @return generic type of the effective getter, before choosing a concrete implementation */
    Type getEffectiveReturnType();
    /** @return whether this field omits its wrapper in the selected format */
    default boolean isEmbedded(AInSmartDataObjectWireFormat aFormat) { return false; }
    /** @return effective common field definition */
    AIaDataObjectField getDefinition();
    /** @return validated, resolved field default, or null if absent */
    AIiSmartDataObjectFieldDefaultMetadata getDefault();
    /** @return optional effective string constraints or null */
    AIaDataObjectFieldStringConstraints getStringConstraints();
    /** @return optional effective numeric constraints or null */
    AIaDataObjectFieldNumericConstraints getNumericConstraints();
    /** @return optional effective list constraints or null */
    AIaDataObjectFieldListConstraints getListConstraints();
    /** @return optional effective object constraints or null */
    AIaDataObjectFieldObjectConstraints getObjectConstraints();
    /** @return effective key definitions, never null */
    List<AIaDataObjectListKeyDefinition> getKeyDefinitions();
}
