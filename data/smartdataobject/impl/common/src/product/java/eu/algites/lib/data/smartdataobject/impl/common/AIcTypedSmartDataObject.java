package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.smartdataobject.AIiTypedSmartDataObject;
import eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Abstract base for schema-typed SDOs with class-owned metadata and compiled keys. */
public abstract class AIcTypedSmartDataObject<
        SELF extends AIcTypedSmartDataObject<SELF, ROP>,
        ROP extends AIcSmartDataObjectProxy<SELF>>
        extends AIcSmartDataObject<SELF, ROP> implements AIiTypedSmartDataObject {

    /** Initializes an empty typed SDO. */
    protected AIcTypedSmartDataObject() { }

    /** Initializes a typed SDO from a semantic field mapping.
     * @param aMapping initial field values, or null
     */
    protected AIcTypedSmartDataObject(Map<String, AIidVirtualFieldValue> aMapping) {
        super(aMapping);
    }

    /** {@inheritDoc} */
    @Override
    public final AIiSmartDataObjectMetadata _getMetadata() {
        return AIsSmartDataObjectMetadataRegistry.forType(getClass());
    }

    /**
     * Allocates a distinct instance of the concrete generated SDO type. Its
     * constructor initializes a fresh read-only proxy owned by the new instance.
     * Subclasses with nonstandard construction can override this method.
     * @return empty clone of exactly the same runtime class
     */
    @Override
    @SuppressWarnings("unchecked")
    protected SELF createEmptyClone() {
        try {
            var constructor = getClass().getDeclaredConstructor();
            return (SELF) constructor.newInstance();
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot construct SDO clone of "
                    + getClass().getName() + "; a no-argument constructor is required", error);
        }
    }

    /** Class-local compiled schema keys; shared by all instances of a generated SDO type. */
    private static final ClassValue<Map<String,
            List<eu.algites.lib.common.list.AIiKeyDefinition<Object, ?>>>> INDEX_DEFINITIONS =
            new ClassValue<>() {
        @Override protected Map<String, List<eu.algites.lib.common.list.AIiKeyDefinition<Object, ?>>>
                computeValue(Class<?> aType) {
            Map<String, List<eu.algites.lib.common.list.AIiKeyDefinition<Object, ?>>> result =
                    new LinkedHashMap<>();
            @SuppressWarnings("unchecked")
            Class<? extends AIcSmartDataObject> concrete =
                    (Class<? extends AIcSmartDataObject>) aType;
            for (var field : AIsSmartDataObjectMetadataRegistry.forType(concrete).getFields()) {
                var definitions = new ArrayList<eu.algites.lib.common.list.AIiKeyDefinition<Object, ?>>();
                for (var key : field.getKeyDefinitions()) {
                    if (!key.selector().isEmpty()) continue;
                    definitions.add(new AIcSdoResolvedKeyDefinition(
                            key.name(), key.fields(), key.required()));
                }
                result.put(field.getSemanticFieldName(), List.copyOf(definitions));
            }
            return Collections.unmodifiableMap(result);
        }
    };

    /** Returns compiled direct schema keys for the named collection field. */
    @Override
    protected final List<eu.algites.lib.common.list.AIiKeyDefinition<Object, ?>>
            indexDefinitions(AIiSmartDataObjectFieldMetadata aField) {
        return INDEX_DEFINITIONS.get(getClass()).getOrDefault(
                aField.getSemanticFieldName(), List.of());
    }

}
