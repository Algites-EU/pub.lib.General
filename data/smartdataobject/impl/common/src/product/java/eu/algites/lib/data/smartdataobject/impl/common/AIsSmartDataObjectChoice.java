package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.AInFieldPresenceKind;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Explicit immutable CHOICE metadata for the common data-tree codecs. */
public final class AIsSmartDataObjectChoice {
    private AIsSmartDataObjectChoice() { }

    /** One canonical wire member and its constructor position. */
    public record VariantField(AIaDataObjectField definition, Method getter) { }

    public static List<Class<?>> variants(Class<?> aContract) {
        if (!aContract.isInterface() || !aContract.isSealed() || !AIiDataObject.class.isAssignableFrom(aContract))
            return List.of();
        var locVariants = List.<Class<?>>of(aContract.getPermittedSubclasses());
        if (locVariants.isEmpty() || locVariants.stream().anyMatch(aVariant -> !aVariant.isRecord()))
            return List.of();
        return locVariants;
    }

    public static Class<?> choiceContract(Object aValue) {
        if (aValue == null) return null;
        Class<?> locType = aValue.getClass();
        if (!locType.isRecord()) return null;
        return Arrays.stream(locType.getInterfaces()).filter(aInterface -> variants(aInterface).contains(locType))
                .findFirst().orElse(null);
    }

    public static List<VariantField> fields(Class<?> aVariant) {
        List<VariantField> locFields = new ArrayList<>();
        for (Method locGetter : aVariant.getDeclaredMethods()) {
            var locDefinition = locGetter.getAnnotation(AIaDataObjectField.class);
            if (locDefinition == null) continue;
            if (locDefinition.dataFieldName().isBlank() || locGetter.getParameterCount() != 0)
                throw new IllegalArgumentException("CHOICE variant requires named wire properties: " + aVariant);
            locFields.add(new VariantField(locDefinition, locGetter));
        }
        locFields.sort(Comparator.comparingInt(aField -> aField.definition().order()));
        var locComponents = aVariant.getRecordComponents();
        if (locComponents.length != locFields.size())
            throw new IllegalArgumentException("Incomplete CHOICE component metadata: " + aVariant);
        Set<String> locNames = new LinkedHashSet<>();
        for (int locIndex = 0; locIndex < locFields.size(); locIndex++) {
            var locField = locFields.get(locIndex);
            if (locField.definition().order() != locIndex || !locNames.add(locField.definition().dataFieldName()) ||
                    !locField.getter().getGenericReturnType().equals(locComponents[locIndex].getGenericType()))
                throw new IllegalArgumentException("Ambiguous CHOICE component metadata: " + aVariant);
        }
        return List.copyOf(locFields);
    }

    static Set<String> names(Class<?> aContract) {
        Set<String> locNames = new LinkedHashSet<>();
        for (Class<?> locVariant : variants(aContract))
            for (VariantField locField : fields(locVariant)) locNames.add(locField.definition().dataFieldName());
        return locNames;
    }

    /** A transparent choice branch must have one explicitly declared component. */
    public static VariantField transparentField(Class<?> aVariant) {
        var locFields = fields(aVariant);
        if (locFields.size() != 1) throw new IllegalArgumentException("Embedded CHOICE alternative must have one component: " + aVariant);
        return locFields.get(0);
    }

    /** Select an explicitly transparent scalar alternative without guessing a named wrapper. */
    static Class<?> selectTransparentVariant(Class<?> aContract, Object aValue) {
        var locMatches = variants(aContract).stream().filter(aVariant -> AInSmartDataObjectWireFormat.current().isEmbedded(aVariant))
                .filter(aVariant -> {
                    Class<?> locType = transparentField(aVariant).getter().getReturnType();
                    return aValue instanceof String locText && locType == java.net.URI.class && isUri(locText)
                            || aValue instanceof String && (locType == String.class || locType == Character.class || locType == char.class || locType.isEnum())
                            || aValue instanceof Boolean && (locType == Boolean.class || locType == boolean.class)
                            || aValue instanceof Number && (Number.class.isAssignableFrom(locType) || locType.isPrimitive() && locType != boolean.class && locType != char.class);
                }).toList();
        if (locMatches.size() != 1) throw new IllegalArgumentException("Expected exactly one transparent CHOICE alternative: " + aContract);
        return locMatches.get(0);
    }

    private static boolean isUri(String aValue) {
        try { java.net.URI.create(aValue); return true; }
        catch (IllegalArgumentException aError) { return false; }
    }

    static Class<?> selectVariant(Class<?> aContract, Map<?, ?> aData) {
        List<Class<?>> locCandidates = new ArrayList<>();
        for (Class<?> locVariant : variants(aContract)) {
            if (AInSmartDataObjectWireFormat.current().isEmbedded(locVariant)) continue;
            Set<String> locAllowed = new LinkedHashSet<>(), locRequired = new LinkedHashSet<>();
            for (VariantField locField : fields(locVariant)) {
                var locDefinition = locField.definition();
                locAllowed.add(locDefinition.dataFieldName());
                if (locDefinition.presence() == AInFieldPresenceKind.REQUIRED)
                    locRequired.add(locDefinition.dataFieldName());
            }
            if (locAllowed.containsAll(aData.keySet()) && aData.keySet().containsAll(locRequired))
                locCandidates.add(locVariant);
        }
        if (locCandidates.size() != 1)
            throw new IllegalArgumentException("Expected exactly one CHOICE variant for " + aContract.getName()
                    + "; supplied fields: " + aData.keySet());
        return locCandidates.get(0);
    }

    public static Object read(VariantField aField, Object aValue) {
        try {
            Method locGetter = aField.getter();
            if (!locGetter.canAccess(aValue) && !locGetter.trySetAccessible())
                throw new IllegalArgumentException("CHOICE getter inaccessible: " + locGetter);
            return locGetter.invoke(aValue);
        } catch (ReflectiveOperationException aError) {
            throw new IllegalArgumentException("Cannot read CHOICE component " + aField.definition().dataFieldName(), aError);
        }
    }

    static Object instantiate(Class<?> aVariant, List<Object> aComponents) {
        try {
            var locTypes = Arrays.stream(aVariant.getRecordComponents()).map(aComponent -> aComponent.getType()).toArray(Class<?>[]::new);
            var locConstructor = aVariant.getDeclaredConstructor(locTypes);
            if (!locConstructor.canAccess(null) && !locConstructor.trySetAccessible())
                throw new IllegalArgumentException("CHOICE constructor inaccessible: " + aVariant);
            return locConstructor.newInstance(aComponents.toArray());
        } catch (ReflectiveOperationException aError) {
            throw new IllegalArgumentException("Cannot construct CHOICE variant " + aVariant, aError);
        }
    }
}
