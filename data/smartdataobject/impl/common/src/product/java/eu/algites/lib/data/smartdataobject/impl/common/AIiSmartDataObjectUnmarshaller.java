package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject;
import eu.algites.lib.data.dataobject.AIcdDataObjectSchemaIdentity;

/** Reconstruct a typed SDO graph from a supported external format.
 * @author linhart1
 */
public interface AIiSmartDataObjectUnmarshaller {
    /** @param aText external representation
     * @param aReadContract effective requested read-only data contract
     * @param aRegistry implementation bindings available for reconstruction
     * @return materialized SDO
     * @throws IllegalArgumentException on invalid or ambiguous data */
    AIiSmartDataObject unmarshal(String aText,
            Class<? extends eu.algites.lib.data.dataobject.AIiDataObject> aReadContract,
            AIiSmartDataObjectBindingRegistry aRegistry);

    /** Select explicit binding visibility for this operation. */
    default AIiSmartDataObject unmarshal(String aText,
            Class<? extends eu.algites.lib.data.dataobject.AIiDataObject> aReadContract,
            AIiSmartDataObjectBindingRegistry aRegistry, AInUnmarshallingDynamicSchemaHandlingKind aHandlingKind) {
        return unmarshal(aText, aReadContract, aHandlingKind.selectRegistry(aRegistry));
    }

    /** Decode a variant using the identity supplied by the enclosing protocol. */
    default AIiVariantSmartDataObject unmarshalVariant(String aText, AIcdDataObjectSchemaIdentity aIdentity,
            AIiSmartDataObjectBindingRegistry aRegistry) {
        return unmarshalVariant(aText, aIdentity, aRegistry,
                AInUnmarshallingDynamicSchemaHandlingKind.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION);
    }
    default AIiVariantSmartDataObject unmarshalVariant(String aText, AIcdDataObjectSchemaIdentity aIdentity,
            AIiSmartDataObjectBindingRegistry aRegistry, AInUnmarshallingDynamicSchemaHandlingKind aKind) {
        throw new UnsupportedOperationException("This format does not support variant decoding");
    }

    @FunctionalInterface
    interface VariantOperation {
        AIiVariantSmartDataObject unmarshal(String aText, AIcdDataObjectSchemaIdentity aIdentity,
                AIiSmartDataObjectBindingRegistry aRegistry);
    }

    /** Decorate a raw operation with a default snapshot and an explicit live option. */
    static AIiSmartDataObjectUnmarshaller withDynamicSchemaHandling(AIiSmartDataObjectUnmarshaller aOperation) {
        return withDynamicSchemaHandling(aOperation, null);
    }
    static AIiSmartDataObjectUnmarshaller withDynamicSchemaHandling(AIiSmartDataObjectUnmarshaller aOperation,
            VariantOperation aVariantOperation) {
        return new AIiSmartDataObjectUnmarshaller() {
            @Override public AIiVariantSmartDataObject unmarshalVariant(String aText,
                    AIcdDataObjectSchemaIdentity aIdentity, AIiSmartDataObjectBindingRegistry aRegistry,
                    AInUnmarshallingDynamicSchemaHandlingKind aKind) {
                if (aVariantOperation == null) throw new UnsupportedOperationException("Variant decoding is unsupported");
                return aVariantOperation.unmarshal(aText, aIdentity, aKind.selectRegistry(aRegistry));
            }
            @Override public AIiSmartDataObject unmarshal(String aText,
                    Class<? extends eu.algites.lib.data.dataobject.AIiDataObject> aContract,
                    AIiSmartDataObjectBindingRegistry aRegistry) {
                return unmarshal(aText, aContract, aRegistry,
                        AInUnmarshallingDynamicSchemaHandlingKind.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION);
            }
            @Override public AIiSmartDataObject unmarshal(String aText,
                    Class<? extends eu.algites.lib.data.dataobject.AIiDataObject> aContract,
                    AIiSmartDataObjectBindingRegistry aRegistry, AInUnmarshallingDynamicSchemaHandlingKind aKind) {
                return aOperation.unmarshal(aText, aContract, aKind.selectRegistry(aRegistry));
            }
        };
    }
}
