package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.enums.AIiEnumItem;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Schema-neutral conversion between typed SDO values and an ordered tree of
 * scalar, list and map values. Encoding and parsing are left to format codecs.
 *
 * @author linhart1
 */
public final class AIsSmartDataObjectDataTree {
    private AIsSmartDataObjectDataTree() { }

    /**
     * Constructs a canonical field-name tree for a registered SDO instance.
     * @param aRoot root object
     * @param aRegistry allowed implementation bindings
     * @return ordered tree with canonical data-field names
     * @throws IllegalArgumentException on unregistered implementations or cyclic data
     */
    public static Map<String, Object> toData(
            AIiSmartDataObject aRoot, AIiSmartDataObjectBindingRegistry aRegistry) {
        Objects.requireNonNull(aRoot, "aRoot");
        Objects.requireNonNull(aRegistry, "aRegistry");
        return convert(aRoot, aRegistry, new IdentityHashMap<>());
    }

    /** Internal graph projection; never used by text codecs. */
    static Map<String, Object> toGraphData(AIiSmartDataObject aRoot, AIiSmartDataObjectBindingRegistry aRegistry) {
        return (Map<String, Object>) scalarOrComposite(aRoot, aRegistry, new GraphVisit());
    }
    private static final class GraphVisit extends IdentityHashMap<Object, Boolean> {
        final IdentityHashMap<Object, Object> memo = new IdentityHashMap<>();
    }

    /** Format-specific leaf preservation; the canonical JSON/YAML tree remains unchanged. */
    private static final class WireVisit extends IdentityHashMap<Object, Boolean> {
        final java.util.function.Predicate<AIiSmartDataObject> preserve;
        WireVisit(java.util.function.Predicate<AIiSmartDataObject> aPreserve) { preserve = aPreserve; }
    }

    /** Project variant values while allowing a codec to retain registered typed object leaves. */
    public static Object toVariantWireData(Object aValue, AIiSmartDataObjectBindingRegistry aRegistry,
            java.util.function.Predicate<AIiSmartDataObject> aPreserve, boolean aDeclaredObject) {
        var locVisit = new WireVisit(aPreserve);
        if (aDeclaredObject && aValue instanceof AIiSmartDataObject locObject)
            return variantEnvelope(locObject, convert(locObject, aRegistry, locVisit));
        return scalarOrComposite(aValue, aRegistry, locVisit);
    }

    /** Wire representation of a variant, including its optional logical identity. */
    public static Map<String, Object> toVariantData(AIiSmartDataObject aRoot, AIiSmartDataObjectBindingRegistry aRegistry) {
        return variantEnvelope(aRoot, toData(aRoot, aRegistry));
    }

    private static Map<String, Object> variantEnvelope(AIiSmartDataObject aObject, Map<String, Object> aFields) {
        if (!(aObject instanceof eu.algites.lib.data.dataobject.AIiVariantDataObject locVariant)) return aFields;
        var locIdentity = locVariant.getSchemaIdentity();
        if (locIdentity == null && !aFields.containsKey("$algitesVariant")) return aFields;
        Map<String, Object> locEnvelope = new LinkedHashMap<>();
        if (locIdentity != null) {
            locEnvelope.put("schemaId", locIdentity.schemaId());
            locEnvelope.put("schemaVersion", locIdentity.schemaVersion());
            locEnvelope.put("schemaUrl", locIdentity.schemaUrl());
        }
        locEnvelope.put("fields", aFields);
        return Map.of("$algitesVariant", locEnvelope);
    }

    private static Map<String, Object> convert(AIiSmartDataObject aObject,
            AIiSmartDataObjectBindingRegistry registry, IdentityHashMap<Object, Boolean> visiting) {
        if (visiting.put(aObject, Boolean.TRUE) != null)
            throw new IllegalArgumentException("Cyclic SDO graphs require an explicit reference-aware format profile");
        try {
            if (!(aObject instanceof AIcSmartDataObject sdo))
                throw new IllegalArgumentException("Object does not use the new common SDO runtime: " + aObject.getClass());
            AIcSmartDataObject locOwner = sdo.storageOwner();
            var binding = registry.getBinding(locOwner.getClass());
            if (binding == null && !(locOwner instanceof AIcVariantSmartDataObject))
                throw new IllegalArgumentException("Unregistered SDO implementation: " + sdo.getClass().getName());
            Map<String, Object> result = new LinkedHashMap<>();
            if (visiting instanceof GraphVisit locGraph) {
                locGraph.memo.put(aObject, variantEnvelope(aObject, result));
                // Always distinguish the wrapper from its typed fields in graph mode.
                if (aObject instanceof eu.algites.lib.data.dataobject.AIiVariantDataObject &&
                        locGraph.memo.get(aObject) == result)
                    locGraph.memo.put(aObject, Map.of("$algitesVariant", Map.of("fields", result)));
            }
            Map<String, Object> raw = sdo.getRawValues();
            for (var field : locOwner._getMetadata().getFields()) {
                String name = field.getSemanticFieldName();
                if (!raw.containsKey(name)) continue;
                Object locRaw = raw.get(name);
                Object locValue;
                var locDefinition = field.getDefinition();
                if (!(visiting instanceof GraphVisit) && locRaw instanceof AIiSmartDataObject locPayload &&
                        locRaw instanceof eu.algites.lib.data.dataobject.AIiVariantDataObject locVariant &&
                        !locDefinition.variantSchemaIdField().isEmpty()) {
                    Object locId = siblingRaw(locOwner, raw, locDefinition.variantSchemaIdField());
                    Object locVersion = siblingRaw(locOwner, raw, locDefinition.variantSchemaVersionField());
                    var locIdentity = locVariant.getSchemaIdentity();
                    if (!(locId instanceof String) || locVersion == null || locIdentity != null &&
                            (!locIdentity.schemaId().equals(locId) ||
                            locIdentity.schemaVersion() != new java.math.BigDecimal(locVersion.toString()).intValueExact()))
                        throw new IllegalArgumentException("Conflicting or missing variant payload identity");
                    locValue = convert(locPayload, registry, visiting);
                    if (((Map<?, ?>) locValue).containsKey("$algitesVariant"))
                        locValue = Map.of("$algitesVariant", Map.of("fields", locValue));
                } else locValue = collectionOrComposite(locRaw, field.getEffectiveReturnType(), binding, name, registry, visiting);
                if (field.isEmbedded(AInSmartDataObjectWireFormat.current()) && locRaw != null && AIsSmartDataObjectChoice.choiceContract(locRaw) != null) {
                    if (!(locValue instanceof Map<?, ?> locMap) || locMap.isEmpty())
                        throw new IllegalArgumentException("Embedded CHOICE must serialize as a nonempty object: " + name);
                    for (var locMember : locMap.entrySet()) {
                        if (!(locMember.getKey() instanceof String locKey) || result.containsKey(locKey))
                            throw new IllegalArgumentException("Colliding or invalid embedded data field: " + locMember.getKey());
                        result.put(locKey, locMember.getValue());
                    }
                } else {
                    if (result.containsKey(field.getDataFieldName()))
                        throw new IllegalArgumentException("Colliding embedded data field: " + field.getDataFieldName());
                    result.put(field.getDataFieldName(), locValue);
                }
            }
            return result;
        } finally {
            visiting.remove(aObject);
        }
    }

    private static Object siblingRaw(AIcSmartDataObject aOwner, Map<String, Object> aRaw, String aName) {
        for (var locField : aOwner._getMetadata().getFields())
            if (locField.getDataFieldName().equals(aName) || locField.getSemanticFieldName().equals(aName))
                return aRaw.get(locField.getSemanticFieldName());
        throw new IllegalArgumentException("Unknown variant schema sibling: " + aName);
    }

    public static Object toVariantValueData(eu.algites.lib.data.dataobject.AIiVariantValue aValue, AIiSmartDataObjectBindingRegistry aRegistry) {
        return scalarOrComposite(aValue, aRegistry, new IdentityHashMap<>());
    }

    /** Preserve object-map wire shape recursively, including explicitly empty nested maps. */
    private static Object collectionOrComposite(Object value, java.lang.reflect.Type type,
            AIiSmartDataObjectBinding owner, String field, AIiSmartDataObjectBindingRegistry registry,
            IdentityHashMap<Object, Boolean> visiting) {
        if (value instanceof eu.algites.lib.common.list.AIiMultiMappedList<?> list
                && AInSmartDataObjectWireFormat.current() != AInSmartDataObjectWireFormat.XML
                && type instanceof java.lang.reflect.ParameterizedType parameterized) {
            var item = parameterized.getActualTypeArguments()[0];
            if (item instanceof java.lang.reflect.WildcardType wildcard) item = wildcard.getUpperBounds()[0];
            var binding = item instanceof Class<?> contract && eu.algites.lib.data.dataobject.AIiDataObject.class.isAssignableFrom(contract)
                    ? registry.resolveBinding(contract.asSubclass(eu.algites.lib.data.dataobject.AIiDataObject.class), owner, field) : null;
            var key = binding == null ? null : AIsSdoSyntheticMapAccess.find(binding.getImplementationClass(), AIaSdoSyntheticMapAccessor.Role.KEY);
            if (key != null) {
                if (visiting.put(value, Boolean.TRUE) != null)
                    throw new IllegalArgumentException("Cyclic indexed map");
                try {
                    var val = AIsSdoSyntheticMapAccess.find(binding.getImplementationClass(), AIaSdoSyntheticMapAccessor.Role.VALUE);
                    Map<String, Object> map = new LinkedHashMap<>();
                    for (Object element : list) {
                        String externalKey = String.valueOf(scalarOrComposite(AIsSdoSyntheticMapAccess.read(key, element), registry, visiting));
                        if (map.containsKey(externalKey)) throw new IllegalArgumentException("Duplicate indexed map key: " + externalKey);
                        map.put(externalKey, val == null ? scalarOrComposite(element, registry, visiting)
                                : collectionOrComposite(AIsSdoSyntheticMapAccess.read(val, element),
                                        val.getGenericReturnType(), binding, field, registry, visiting));
                    }
                    return map;
                } finally {
                    visiting.remove(value);
                }
            }
        }
        return scalarOrComposite(value, registry, visiting);
    }

    private static Object scalarOrComposite(Object input,
            AIiSmartDataObjectBindingRegistry registry, IdentityHashMap<Object, Boolean> visiting) {
        if (input instanceof eu.algites.lib.data.dataobject.AIiVariantValue.ScalarValue locValue) return scalarOrComposite(locValue.value(), registry, visiting);
        if (input instanceof eu.algites.lib.data.dataobject.AIiVariantValue.ObjectValue locValue) return scalarOrComposite(locValue.value(), registry, visiting);
        if (input instanceof eu.algites.lib.data.dataobject.AIiVariantValue.ListValue locValue) return scalarOrComposite(locValue.value(), registry, visiting);
        if (input instanceof eu.algites.lib.common.scalar.AIiVariantScalar locScalar) return locScalar.toWireValue();
        if (input == null || input instanceof String || input instanceof Number || input instanceof Boolean) return input;
        if (visiting instanceof GraphVisit locGraph && locGraph.memo.containsKey(input)) return locGraph.memo.get(input);
        if (input instanceof AIiSmartDataObject sdo) {
            if (visiting instanceof WireVisit locWire && locWire.preserve.test(sdo)) return sdo;
            var locFields = convert(sdo, registry, visiting);
            return visiting instanceof GraphVisit locGraph ? locGraph.memo.get(input) : variantEnvelope(sdo, locFields);
        }
        if (input instanceof java.net.URI locUri) return locUri.toString();
        if (input instanceof AIiEnumItem<?> enumItem) return enumItem.code() instanceof java.net.URI locUri ? locUri.toString() : enumItem.code();
        if (input instanceof Enum<?> enumValue)
            throw new IllegalArgumentException("Externally serialized enum must implement AIiEnumItem: "
                    + enumValue.getDeclaringClass().getName());
        if (input instanceof Character character) return character.toString();
        if (visiting.put(input, Boolean.TRUE) != null)
            throw new IllegalArgumentException("Cyclic collections require reference-aware format profile");
        try {
            Class<?> locContract = AIsSmartDataObjectChoice.choiceContract(input);
            if (locContract != null) {
                if (AInSmartDataObjectWireFormat.current().isEmbedded(input.getClass())) {
                    var locField = AIsSmartDataObjectChoice.transparentField(input.getClass());
                    Object locValue = scalarOrComposite(AIsSmartDataObjectChoice.read(locField, input), registry, visiting);
                    if (AIsSmartDataObjectChoice.selectTransparentVariant(locContract, locValue) != input.getClass())
                        throw new IllegalArgumentException("Ambiguous transparent CHOICE alternative");
                    return locValue;
                }
                Map<String, Object> locResult = new LinkedHashMap<>();
                for (var locField : AIsSmartDataObjectChoice.fields(input.getClass())) {
                    Object locValue = AIsSmartDataObjectChoice.read(locField, input);
                    if (locValue == null) {
                        if (locField.definition().presence() == eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED) {
                            if (!locField.definition().allowsNull())
                                throw new IllegalArgumentException("Required CHOICE component is null: " + locField.definition().dataFieldName());
                            locResult.put(locField.definition().dataFieldName(), null);
                        }
                    } else locResult.put(locField.definition().dataFieldName(), scalarOrComposite(locValue, registry, visiting));
                }
                if (AIsSmartDataObjectChoice.selectVariant(locContract, locResult) != input.getClass())
                    throw new IllegalArgumentException("Serialized CHOICE does not identify its actual variant");
                return locResult;
            }
            if (input instanceof Map<?, ?> map) {
                Map<String, Object> result = new LinkedHashMap<>();
                if (visiting instanceof GraphVisit locGraph) locGraph.memo.put(input, result);
                for (var entry : map.entrySet()) {
                    if (!(entry.getKey() instanceof String key))
                        throw new IllegalArgumentException("Non-string map key cannot be represented by a text object format");
                    result.put(key, scalarOrComposite(entry.getValue(), registry, visiting));
                }
                return result;
            }
            if (input instanceof Iterable<?> iterable) {
                List<Object> result = new ArrayList<>();
                if (visiting instanceof GraphVisit locGraph) locGraph.memo.put(input, result);
                for (Object element : iterable) result.add(scalarOrComposite(element, registry, visiting));
                return result;
            }
            if (input.getClass().isArray()) {
                List<Object> result = new ArrayList<>();
                if (visiting instanceof GraphVisit locGraph) locGraph.memo.put(input, result);
                for (int i = 0; i < Array.getLength(input); i++)
                    result.add(scalarOrComposite(Array.get(input, i), registry, visiting));
                return result;
            }
            throw new IllegalArgumentException("Unsupported scalar type: " + input.getClass());
        } finally {
            visiting.remove(input);
        }
    }
}
