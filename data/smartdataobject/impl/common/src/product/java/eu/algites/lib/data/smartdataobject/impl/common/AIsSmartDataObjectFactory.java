package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.enums.AIiEnumItem;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.AInFieldPresenceKind;
import eu.algites.lib.common.list.AIiBoundedList;
import eu.algites.lib.common.list.AIiMultiMappedList;
import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIcReadOnlyBoundedList;
import java.lang.reflect.Method;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.lang.reflect.TypeVariable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Format-independent SDO factory and graph materializer. All concrete type
 * choices are delegated to the explicit binding registry, never inferred
 * from generated class names or from the classpath.
 *
 * @author linhart1
 */
public final class AIsSmartDataObjectFactory {
    private AIsSmartDataObjectFactory() { }

    /**
     * Creates a root SDO of the requested read-only contract.
     * @param aReadContract requested read-only interface
     * @param aProperties semantic or canonical data field names and decoded values
     * @param aRegistry selected available implementation bindings
     * @return initialized SDO object
     * @param <T> data contract
     * @throws IllegalArgumentException for ambiguous, incompatible or missing mappings
     */
    public static <T extends AIiDataObject> T fromData(
            Class<T> aReadContract, Map<String, ?> aProperties,
            AIiSmartDataObjectBindingRegistry aRegistry) {
        Objects.requireNonNull(aReadContract, "aReadContract");
        Objects.requireNonNull(aProperties, "aProperties");
        Objects.requireNonNull(aRegistry, "aRegistry");
        if (aReadContract == eu.algites.lib.data.dataobject.AIiVariantDataObject.class ||
                aReadContract == eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject.class)
            return aReadContract.cast(AIsVariantSmartDataObjects.fromData(null, aProperties, aRegistry));
        var binding = aRegistry.resolveBinding(aReadContract, null, null);
        Object result = materialize(binding, aProperties, aRegistry, new IdentityHashMap<>());
        return aReadContract.cast(result);
    }

    /**
     * Instantiates the exact registered class and populates values.
     * @param aImplementationClass implementation registered in the supplied registry
     * @param aProperties decoded properties
     * @param aRegistry binding registry
     * @return concrete typed instance
     * @param <T> implementation type
     */
    public static <T extends AIcSmartDataObject> T fromImplementationData(
            Class<T> aImplementationClass, Map<String, ?> aProperties,
            AIiSmartDataObjectBindingRegistry aRegistry) {
        Objects.requireNonNull(aImplementationClass, "aImplementationClass");
        AIiSmartDataObjectBinding binding = Objects.requireNonNull(
                aRegistry.getBinding(aImplementationClass), "Implementation class not registered: " + aImplementationClass);
        return aImplementationClass.cast(materialize(binding, aProperties, aRegistry, new IdentityHashMap<>()));
    }

    /** Materialize an already selected binding; do not resolve the root again. */
    public static AIcSmartDataObject fromBindingData(AIiSmartDataObjectBinding aBinding,
            Map<String, ?> aProperties, AIiSmartDataObjectBindingRegistry aRegistry) {
        return materialize(aBinding, aProperties, aRegistry, new IdentityHashMap<>());
    }

    private static AIcSmartDataObject materialize(AIiSmartDataObjectBinding binding,
            Map<String, ?> data, AIiSmartDataObjectBindingRegistry registry,
            IdentityHashMap<Object, Object> visited) {
        var original = data;
        var decoded = AIsVariantSmartDataObjects.unwrap(null, data);
        data = decoded.fields();
        var cls = binding.getImplementationClass();
        if (decoded.identity() != null && registry.getBindingsForSchema(decoded.identity()).stream()
                .noneMatch(candidate -> candidate.getImplementationClass().equals(cls)))
            throw new IllegalArgumentException("Variant schema identity incompatible with target binding");
        Object existing = visited.get(original);
        if (existing == null) existing = visited.get(data);
        if (existing != null) {
            if (!cls.isInstance(existing))
                throw new IllegalArgumentException("Incompatible graph target contracts");
            visited.put(original, existing);
            visited.put(data, existing);
            return (AIcSmartDataObject) existing;
        }
        AIcSmartDataObject result = create(cls);
        visited.put(original, result);
        visited.put(data, result);
        return populate(binding, data, registry, visited, result);
    }

    static AIcSmartDataObject populate(AIiSmartDataObjectBinding binding, Map<String, ?> data,
            AIiSmartDataObjectBindingRegistry registry, IdentityHashMap<Object, Object> visited,
            AIcSmartDataObject result) {
        Map<String, AIiSmartDataObjectFieldMetadata> byData = new LinkedHashMap<>();
        Map<String, AIiSmartDataObjectFieldMetadata> locEmbedded = new LinkedHashMap<>();
        for (AIiSmartDataObjectFieldMetadata field : binding.getMetadata().getFields()) {
            if (field.isEmbedded(AInSmartDataObjectWireFormat.current()) && field.getEffectiveReturnType() instanceof Class<?> locType
                    && !AIsSmartDataObjectChoice.variants(locType).isEmpty()) {
                for (String locName : AIsSmartDataObjectChoice.names(locType)) {
                    if (locEmbedded.putIfAbsent(locName, field) != null)
                        throw new IllegalArgumentException("Overlapping embedded CHOICE data field: " + locName);
                }
            } else {
                byData.put(field.getDataFieldName(), field);
                byData.putIfAbsent(field.getSemanticFieldName(), field);
            }
        }
        if (!java.util.Collections.disjoint(byData.keySet(), locEmbedded.keySet()))
            throw new IllegalArgumentException("Embedded CHOICE collides with ordinary data fields");
        Map<AIiSmartDataObjectFieldMetadata, Map<String, Object>> locGroups = new LinkedHashMap<>();
        java.util.Set<String> assignedSemanticFields = new java.util.HashSet<>();
        for (Map.Entry<String, ?> entry : data.entrySet()) {
            var locEmbeddedField = locEmbedded.get(entry.getKey());
            if (locEmbeddedField != null) {
                locGroups.computeIfAbsent(locEmbeddedField, aField -> new LinkedHashMap<>()).put(entry.getKey(), entry.getValue());
                continue;
            }
            AIiSmartDataObjectFieldMetadata field = byData.get(entry.getKey());
            if (field == null) throw new IllegalArgumentException("Unknown data field " + entry.getKey()
                    + " for " + binding.getImplementationClass().getName());
            if (!assignedSemanticFields.add(field.getSemanticFieldName()))
                throw new IllegalArgumentException("Duplicate aliases for semantic field "
                        + field.getSemanticFieldName() + " on " + binding.getImplementationClass().getName());
            Object decoded;
            var locDefinition = field.getDefinition();
            if (entry.getValue() != null && (!locDefinition.variantSchemaIdField().isEmpty() ||
                    !locDefinition.variantSchemaVersionField().isEmpty())) {
                if (!(entry.getValue() instanceof Map<?, ?> locPayload))
                    throw new IllegalArgumentException("Variant payload must be an object");
                var locId = siblingValue(data, byData, locDefinition.variantSchemaIdField());
                var locVersion = siblingValue(data, byData, locDefinition.variantSchemaVersionField());
                if (!(locId instanceof String) || locVersion == null)
                    throw new IllegalArgumentException("Variant payload requires schema identity and version");
                var locIdentity = new eu.algites.lib.data.dataobject.AIcdDataObjectSchemaIdentity((String) locId,
                        new BigDecimal(locVersion.toString()).intValueExact(), "");
                @SuppressWarnings("unchecked") Map<String, ?> locFields = (Map<String, ?>) locPayload;
                decoded = AIsVariantSmartDataObjects.decode(locIdentity, locFields, registry, null, visited);
            } else decoded = convert(entry.getValue(), field.getEffectiveReturnType(),
                    binding, field.getSemanticFieldName(), registry, visited);
            // Generated collection getters require AIiBoundedList (and sometimes
            // AIiMultiMappedList), not an ordinary ArrayList. Always attach the
            // metadata-driven collection: it carries cardinality and key indexes.
            // This also preserves the same typed list contract when decoding XML.
            if (decoded instanceof List<?> locItems &&
                    eu.algites.lib.common.set.AIiBoundedSet.class.isAssignableFrom(field.getEffectiveGetter().getReturnType())) {
                boolean locIndexed = eu.algites.lib.common.set.AIiMultiMappedSet.class.isAssignableFrom(field.getEffectiveGetter().getReturnType());
                if (java.util.stream.IntStream.range(0, locItems.size())
                        .anyMatch(aIndex -> locItems.subList(0, aIndex).contains(locItems.get(aIndex))))
                    throw new IllegalArgumentException("Duplicate set items: " + field.getSemanticFieldName());
                result.populateSetField(field.getSemanticFieldName(), locIndexed, locItems);
            } else if (decoded instanceof List<?> items &&
                    eu.algites.lib.common.list.AIiBoundedList.class.isAssignableFrom(
                            field.getEffectiveGetter().getReturnType())) {
                boolean indexed = eu.algites.lib.common.list.AIiMultiMappedList.class
                        .isAssignableFrom(field.getEffectiveGetter().getReturnType());
                result.populateListField(field.getSemanticFieldName(), indexed, items);
            } else {
                result.populateField(field.getSemanticFieldName(), decoded);
            }
        }
        for (var locGroup : locGroups.entrySet()) {
            var locField = locGroup.getKey();
            result.populateField(locField.getSemanticFieldName(), convert(locGroup.getValue(), locField.getEffectiveReturnType(),
                    binding, locField.getSemanticFieldName(), registry, visited));
        }
        return result;
    }

    private static Object siblingValue(Map<String, ?> aData,
            Map<String, AIiSmartDataObjectFieldMetadata> aFields, String aName) {
        var locField = aFields.get(aName);
        if (locField == null) throw new IllegalArgumentException("Unknown variant schema sibling: " + aName);
        return aData.containsKey(locField.getDataFieldName()) ? aData.get(locField.getDataFieldName())
                : aData.get(locField.getSemanticFieldName());
    }

    static AIcSmartDataObject create(Class<? extends AIcSmartDataObject> type) {
        try {
            Constructor<? extends AIcSmartDataObject> constructor = type.getDeclaredConstructor();
            if (!constructor.canAccess(null) && !constructor.trySetAccessible())
                throw new IllegalArgumentException("SDO no-arg constructor inaccessible: " + type.getName());
            return constructor.newInstance();
        } catch (ReflectiveOperationException error) {
            throw new IllegalArgumentException("Cannot instantiate SDO class " + type.getName()
                    + ": a zero-argument constructor is required", error);
        }
    }

    // Shared with incremental semantic-path assignment; preserves factory scalar conversion rules.
    static Object convert(Object value, Type required, AIiSmartDataObjectBinding owner,
            String field, AIiSmartDataObjectBindingRegistry registry,
            IdentityHashMap<Object, Object> visited) {
        if (required == eu.algites.lib.data.dataobject.AIiVariantValue.class) {
            if (value instanceof eu.algites.lib.data.dataobject.AIiVariantValue) return value;
            if (value instanceof eu.algites.lib.data.dataobject.AIiVariantDataObject locObject)
                return new eu.algites.lib.data.dataobject.AIiVariantValue.ObjectValue(locObject);
            if (value instanceof Map<?, ?> locMap) return new eu.algites.lib.data.dataobject.AIiVariantValue.ObjectValue(
                (eu.algites.lib.data.dataobject.AIiVariantDataObject) convert(locMap, eu.algites.lib.data.dataobject.AIiVariantDataObject.class, owner, field, registry, visited));
            if (value instanceof List<?> locList) {
                List<eu.algites.lib.data.dataobject.AIiVariantValue> locItems = new ArrayList<>();
                for (Object locItem : locList) locItems.add((eu.algites.lib.data.dataobject.AIiVariantValue) convert(locItem, required, owner, field, registry, visited));
                return new eu.algites.lib.data.dataobject.AIiVariantValue.ListValue(locItems);
            }
            return new eu.algites.lib.data.dataobject.AIiVariantValue.ScalarValue(eu.algites.lib.common.scalar.AIiVariantScalar.fromValue(value));
        }
        if (value == null) return null;
        if (required instanceof WildcardType wildcard) {
            Type[] upper = wildcard.getUpperBounds();
            return upper.length == 0 ? value : convert(value, upper[0], owner, field, registry, visited);
        }
        if (required instanceof TypeVariable<?> variable) {
            Type[] upper = variable.getBounds();
            return upper.length == 0 ? value : convert(value, upper[0], owner, field, registry, visited);
        }
        if (required instanceof ParameterizedType parameterized) {
            Type raw = parameterized.getRawType();
            if (raw instanceof Class<?> cls && AIiMultiMappedList.class.isAssignableFrom(cls) && value instanceof Map<?, ?> values) {
                Type item = parameterized.getActualTypeArguments()[0];
                if (item instanceof WildcardType wildcard) item = wildcard.getUpperBounds()[0];
                if (!(item instanceof Class<?> contract) || !AIiDataObject.class.isAssignableFrom(contract))
                    throw new IllegalArgumentException("Invalid indexed map item type: " + item);
                var binding = registry.resolveBinding(contract.asSubclass(AIiDataObject.class), owner, field);
                var implementation = binding.getImplementationClass();
                var key = AIsSdoSyntheticMapAccess.find(implementation, AIaSdoSyntheticMapAccessor.Role.KEY);
                var val = AIsSdoSyntheticMapAccess.find(implementation, AIaSdoSyntheticMapAccessor.Role.VALUE);
                if (key == null) throw new IllegalArgumentException("Map representation requires a synthetic key: " + field);
                List<Object> result = new ArrayList<>();
                for (var entry : values.entrySet()) {
                    Object decodedKey = convert(entry.getKey(), key.getGenericReturnType(), binding, field, registry, visited);
                    try {
                        if (val != null) {
                            Method declaration = contract.getMethod(val.getName());
                            Object decodedValue = convertSyntheticValue(entry.getValue(), declaration, binding, field, registry, visited);
                            result.add(implementation.getConstructor(key.getReturnType(), val.getReturnType()).newInstance(decodedKey, decodedValue));
                        } else {
                            if (!(entry.getValue() instanceof Map<?, ?> payload))
                                throw new IllegalArgumentException("Expected indexed object value: " + field);
                            @SuppressWarnings("unchecked") Map<String, ?> fields = (Map<String, ?>) payload;
                            var instance = implementation.getConstructor(key.getReturnType()).newInstance(decodedKey);
                            result.add(populate(binding, fields, registry, visited, instance));
                        }
                    } catch (ReflectiveOperationException error) {
                        throw new IllegalArgumentException("Cannot construct indexed map entry: " + field, error);
                    }
                }
                return result;
            }
            if (raw instanceof Class<?> cls && Collection.class.isAssignableFrom(cls) && value instanceof List<?> values) {
                Object existing = visited.get(value);
                if (existing != null) return existing;
                List<Object> result = new ArrayList<>();
                visited.put(value, result);
                Type item = parameterized.getActualTypeArguments()[0];
                for (Object element : values) result.add(convert(element, item, owner, field, registry, visited));
                return result;
            }
            if (raw instanceof Class<?> cls && Map.class.isAssignableFrom(cls) && value instanceof Map<?, ?> values) {
                Object existing = visited.get(value);
                if (existing != null) return existing;
                Map<Object, Object> result = new LinkedHashMap<>();
                visited.put(value, result);
                Type[] args = parameterized.getActualTypeArguments();
                for (Map.Entry<?, ?> entry : values.entrySet())
                    result.put(convert(entry.getKey(), args[0], owner, field, registry, visited),
                            convert(entry.getValue(), args[1], owner, field, registry, visited));
                return result;
            }
            return convert(value, raw, owner, field, registry, visited);
        }
        if (!(required instanceof Class<?> cls)) return value;
        if (cls == eu.algites.lib.common.scalar.AIiVariantScalar.class)
            return eu.algites.lib.common.scalar.AIiVariantScalar.fromValue(value);
        if (!AIsSmartDataObjectChoice.variants(cls).isEmpty() && !(value instanceof Map<?, ?>)) {
            var locVariant = AIsSmartDataObjectChoice.selectTransparentVariant(cls, value);
            var locField = AIsSmartDataObjectChoice.transparentField(locVariant);
            return AIsSmartDataObjectChoice.instantiate(locVariant, java.util.Collections.singletonList(
                    convertChoiceComponent(value, locField.getter().getGenericReturnType(), owner, field, registry, visited, locField.definition())));
        }
        if (!AIsSmartDataObjectChoice.variants(cls).isEmpty() && value instanceof Map<?, ?> locData) {
            var locVariant = AIsSmartDataObjectChoice.selectVariant(cls, locData);
            List<Object> locValues = new ArrayList<>();
            for (var locField : AIsSmartDataObjectChoice.fields(locVariant)) {
                String locName = locField.definition().dataFieldName();
                Object locRaw = locData.get(locName);
                if (locRaw == null && locData.containsKey(locName) && !locField.definition().allowsNull())
                    throw new IllegalArgumentException("Required CHOICE component is null: " + locName);
                locValues.add(convertChoiceComponent(locRaw, locField.getter().getGenericReturnType(), owner, field, registry, visited, locField.definition()));
            }
            return AIsSmartDataObjectChoice.instantiate(locVariant, locValues);
        }
        if ((cls == eu.algites.lib.data.dataobject.AIiVariantDataObject.class ||
                cls == eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject.class) && value instanceof Map<?, ?> locMap) {
            @SuppressWarnings("unchecked") Map<String, ?> locData = (Map<String, ?>) locMap;
            return AIsVariantSmartDataObjects.decode(null, locData, registry, null, visited);
        }
        if (AIiDataObject.class.isAssignableFrom(cls) && value instanceof Map<?, ?> map) {
            @SuppressWarnings("unchecked") Class<? extends AIiDataObject> contract = (Class<? extends AIiDataObject>) cls;
            var binding = registry.resolveBinding(contract, owner, field);
            // Preserve the identity of the original input map. Copying it loses
            // shared references and breaks cyclic in-memory graphs.
            for (Object key : map.keySet())
                if (!(key instanceof String))
                    throw new IllegalArgumentException("SDO object field names must be strings: " + key);
            @SuppressWarnings("unchecked") Map<String, ?> locValues = (Map<String, ?>) map;
            return materialize(binding, locValues, registry, visited);
        }
        if (cls.isArray() && value instanceof List<?> values) {
            Object result = Array.newInstance(cls.getComponentType(), values.size());
            for (int i = 0; i < values.size(); i++)
                Array.set(result, i, convert(values.get(i), cls.getComponentType(), owner, field, registry, visited));
            return result;
        }
        if (cls.isInstance(value)) return value;
        // XML text nodes and attributes are lexical strings; JSON/YAML numeric
        // nodes already arrive as Number. Apply the same strict conversion for
        // either representation without lossy implicit rounding.
        if (value instanceof String text) {
            if (cls == java.net.URI.class) return java.net.URI.create(text);
            if (cls == Boolean.class || cls == boolean.class) {
                if (text.equals("true") || text.equals("1")) return true;
                if (text.equals("false") || text.equals("0")) return false;
                throw new IllegalArgumentException("Invalid boolean for " + field + ": " + text);
            }
            if (cls == Character.class || cls == char.class) {
                if (text.length() == 1) return text.charAt(0);
                throw new IllegalArgumentException("Invalid character for " + field);
            }
            if (cls == Integer.class || cls == int.class || cls == Long.class || cls == long.class ||
                    cls == Short.class || cls == short.class || cls == Byte.class || cls == byte.class ||
                    cls == BigDecimal.class || cls == BigInteger.class ||
                    cls == Double.class || cls == double.class || cls == Float.class || cls == float.class) {
                try {
                    return convert(new BigDecimal(text), required, owner, field, registry, visited);
                } catch (NumberFormatException error) {
                    throw new IllegalArgumentException("Invalid numeric value for " + field + ": " + text, error);
                }
            }
        }
        if (cls.isEnum() && value instanceof String text) {
            if (!AIiEnumItem.class.isAssignableFrom(cls))
                throw new IllegalArgumentException("Externally serialized enum must implement AIiEnumItem: " + cls.getName());
            for (Object constant : cls.getEnumConstants()) {
                AIiEnumItem<?> item = (AIiEnumItem<?>) constant;
                if (text.equals(String.valueOf(item.code()))) return constant;
            }
            throw new IllegalArgumentException("Unrecognized enum code " + text + " for " + cls.getName());
        }
        if (value instanceof Number number) {
            BigDecimal decimal = new BigDecimal(number.toString());
            if (cls == Integer.class || cls == int.class) return decimal.intValueExact();
            if (cls == Long.class || cls == long.class) return decimal.longValueExact();
            if (cls == Short.class || cls == short.class) return decimal.shortValueExact();
            if (cls == Byte.class || cls == byte.class) return decimal.byteValueExact();
            if (cls == BigDecimal.class) return decimal;
            if (cls == BigInteger.class) return decimal.toBigIntegerExact();
            if (cls == Double.class || cls == double.class) return decimal.doubleValue();
            if (cls == Float.class || cls == float.class) return decimal.floatValue();
        }
        throw new IllegalArgumentException("Value of type " + value.getClass().getName()
                + " cannot be converted to " + cls.getName() + " at " + field);
    }

    /** Materialize the virtual collection using the same bounds and named indexes as a real field. */
    private static Object convertSyntheticValue(Object aValue, Method aGetter, AIiSmartDataObjectBinding aOwner,
            String aField, AIiSmartDataObjectBindingRegistry aRegistry, IdentityHashMap<Object, Object> aVisited) {
        if (aGetter.getReturnType() == eu.algites.lib.common.scalar.AIiVariantScalar.class)
            return eu.algites.lib.common.scalar.AIiVariantScalar.fromValue(aValue);
        Object decoded = convert(aValue, aGetter.getGenericReturnType(), aOwner, aField, aRegistry, aVisited);
        Class<?> raw = aGetter.getReturnType();
        if (!AIiBoundedList.class.isAssignableFrom(raw)
                && !eu.algites.lib.common.set.AIiBoundedSet.class.isAssignableFrom(raw)) return decoded;
        if (!(decoded instanceof List<?> items))
            throw new IllegalArgumentException("Expected collection-valued map entry: " + aField);
        var bounds = aGetter.getAnnotation(eu.algites.lib.data.dataobject.AIaDataObjectFieldListConstraints.class);
        Integer min = bounds == null || bounds.minItems() < 0 ? null : bounds.minItems();
        Integer max = bounds == null || bounds.maxItems() < 0 ? null : bounds.maxItems();
        if ((min != null && items.size() < min) || (max != null && items.size() > max))
            throw new IllegalArgumentException("Indexed-map value cardinality constraint violated: " + aField);
        List<eu.algites.lib.common.list.AIiKeyDefinition<Object, ?>> keys = new ArrayList<>();
        for (var key : aGetter.getAnnotationsByType(eu.algites.lib.data.dataobject.AIaDataObjectListKeyDefinition.class))
            keys.add(new AIcSdoResolvedKeyDefinition(key.name(), key.fields(), key.required()));
        if (eu.algites.lib.common.set.AIiBoundedSet.class.isAssignableFrom(raw)) {
            var result = eu.algites.lib.common.set.AIiMultiMappedSet.class.isAssignableFrom(raw)
                    ? new eu.algites.lib.common.set.AIcMultiMappedSet<Object>(min, max,
                        eu.algites.lib.common.list.AInBoundsMutationPolicy.PREVENT_WORSENING, keys.isEmpty(), keys)
                    : new eu.algites.lib.common.set.AIcBoundedSet<Object>(min, max);
            if (java.util.stream.IntStream.range(0, items.size()).anyMatch(i -> items.subList(0, i).contains(items.get(i))))
                throw new IllegalArgumentException("Duplicate indexed-map set value: " + aField);
            result.addAll(items);
            return result;
        }
        AIiBoundedList<Object> result = AIiMultiMappedList.class.isAssignableFrom(raw)
                ? new eu.algites.lib.common.list.AIcMultiMappedList<>(min, max,
                    eu.algites.lib.common.list.AInBoundsMutationPolicy.PREVENT_WORSENING, keys.isEmpty(), keys)
                : new AIcBoundedList<>(min, max);
        result.addAll(items);
        return result;
    }

    /** Constructs an independent bounded collection for an immutable variant. */
    private static Object convertChoiceComponent(Object aValue, Type aType, AIiSmartDataObjectBinding aOwner,
            String aField, AIiSmartDataObjectBindingRegistry aRegistry, IdentityHashMap<Object, Object> aVisited,
            eu.algites.lib.data.dataobject.AIaDataObjectField aDefinition) {
        if (aValue != null && aType instanceof ParameterizedType locSetType &&
                locSetType.getRawType() == eu.algites.lib.common.set.AIiBoundedSet.class) {
            if (!(aValue instanceof List<?> locItems))
                throw new IllegalArgumentException("Expected CHOICE set array: " + aField);
            var locSet = new eu.algites.lib.common.set.AIcBoundedSet<Object>();
            for (Object locItem : locItems)
                if (!locSet.add(convert(locItem, locSetType.getActualTypeArguments()[0], aOwner, aField, aRegistry, aVisited)))
                    throw new IllegalArgumentException("Duplicate CHOICE set item: " + aField);
            return new eu.algites.lib.common.set.AIcReadOnlyBoundedSet<>(locSet);
        }
        if (aValue != null && aType instanceof ParameterizedType locParameterized &&
                locParameterized.getRawType() instanceof Class<?> locRaw && AIiBoundedList.class.isAssignableFrom(locRaw)) {
            if (AIiMultiMappedList.class.isAssignableFrom(locRaw) || !(aValue instanceof List<?> locItems))
                throw new IllegalArgumentException("Unsupported CHOICE collection: " + aField);
            Integer minimum = aDefinition.minItemCount() < 0 ? null : aDefinition.minItemCount();
            Integer maximum = aDefinition.maxItemCount() < 0 ? null : aDefinition.maxItemCount();
            if ((minimum != null && locItems.size() < minimum) || (maximum != null && locItems.size() > maximum))
                throw new IllegalArgumentException("CHOICE collection cardinality constraint violated: " + aField);
            AIcBoundedList<Object> locList = new AIcBoundedList<>(minimum, maximum);
            for (Object locItem : locItems) locList.add(convert(locItem, locParameterized.getActualTypeArguments()[0],
                    aOwner, aField, aRegistry, aVisited));
            return new AIcReadOnlyBoundedList<>(locList);
        }
        return convert(aValue, aType, aOwner, aField, aRegistry, aVisited);
    }

}
