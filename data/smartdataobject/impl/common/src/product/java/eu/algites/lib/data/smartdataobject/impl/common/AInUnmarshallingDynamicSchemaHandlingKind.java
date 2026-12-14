package eu.algites.lib.data.smartdataobject.impl.common;

/** Controls when a dynamic binding registry is observed during unmarshalling. */
public enum AInUnmarshallingDynamicSchemaHandlingKind {
    SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION,
    SCHEMA_BINDING_ALWAYS_FRESH;

    /** Select the registry view exactly once at operation entry. */
    public AIiSmartDataObjectBindingRegistry selectRegistry(AIiSmartDataObjectBindingRegistry aRegistry) {
        java.util.Objects.requireNonNull(aRegistry, "aRegistry");
        return this == SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION ? aRegistry.snapshot() : aRegistry;
    }
}
