package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIaDataObjectFieldDefault;
import eu.algites.lib.data.dataobject.AIiFieldDefaultValueFactory;
import eu.algites.lib.data.dataobject.AInDataObjectFieldDefaultKind;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactoryDefinition;
import eu.algites.lib.data.dataobject.AIaDataObjectFieldListConstraints;
import eu.algites.lib.data.dataobject.AIaDataObjectFieldNumericConstraints;
import eu.algites.lib.data.dataobject.AIaDataObjectFieldObjectConstraints;
import eu.algites.lib.data.dataobject.AIaDataObjectFieldStringConstraints;
import eu.algites.lib.data.dataobject.AIaDataObjectListKeyDefinition;

import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactoryMetadata;

import eu.algites.lib.common.techbase.AIsGenericTypeUtils;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Independent schema-neutral metadata registry for SDO implementation classes.
 * The legacy {@code AIcSmartDataMetadata} cache is deliberately not consulted.
 *
 * <p>Metadata are lazily indexed by the Java {@link Class} identity. A binary
 * name shared by different classloaders does not merge their metadata.</p>
 *
 * @author linhart1
 */
public final class AIsSmartDataObjectMetadataRegistry {
    private static final ThreadLocal<Set<Class<?>>> LOADING = ThreadLocal.withInitial(LinkedHashSet::new);
    private static final ClassValue<ResolvedMetadata> METADATA = new ClassValue<>() {
        @Override
        protected ResolvedMetadata computeValue(Class<?> aType) {
            if (!AIcTypedSmartDataObject.class.isAssignableFrom(aType)) {
                throw new IllegalArgumentException("Not a typed SmartDataObject implementation: " + aType);
            }
            @SuppressWarnings("unchecked")
            Class<? extends AIcSmartDataObject> locType =
                    (Class<? extends AIcSmartDataObject>) aType;
            var locLoading = LOADING.get();
            if (!locLoading.add(aType))
                throw new IllegalArgumentException("Cyclic SDO metadata initialization: " + aType.getName());
            try {
                return scan(locType);
            } finally {
                locLoading.remove(aType);
                if (locLoading.isEmpty()) LOADING.remove();
            }
        }
    };

    private AIsSmartDataObjectMetadataRegistry() { }

    /**
     * Retrieves or constructs metadata for a concrete SDO type. Common fields
     * and provider-specific contributions are resolved upon first access; the
     * provider services themselves are discovered and instantiated only once.
     *
     * @param aImplementationClass requested concrete SmartDataObject class
     * @return cached common descriptor with all discovered format contributions
     * @throws NullPointerException if the class is null
     * @throws IllegalArgumentException if metadata contain conflicting fields
     */
    public static AIiSmartDataObjectMetadata forType(
            Class<? extends AIcSmartDataObject> aImplementationClass) {
        Objects.requireNonNull(aImplementationClass, "aImplementationClass");
        ResolvedMetadata locMetadata = METADATA.get(aImplementationClass);
        locMetadata.ensureFormatBindingsInitialized();
        return locMetadata;
    }

    private static ResolvedMetadata scan(Class<? extends AIcSmartDataObject> aType) {
        Map<String, FieldBuilder> locFields = new LinkedHashMap<>();
        List<Class<?>> locHierarchy = hierarchy(aType);
        for (Class<?> locType : locHierarchy) {
            Method[] locMethods = locType.getDeclaredMethods();
            Arrays.sort(locMethods, Comparator.comparing(Method::getName)
                    .thenComparing(aMethod -> aMethod.getReturnType().getName()));
            for (Method locMethod : locMethods) {
                if (locMethod.isSynthetic() || locMethod.isBridge() || Modifier.isStatic(locMethod.getModifiers())) {
                    continue;
                }
                String locSemantic = semanticName(locMethod);
                if (locSemantic == null) continue;
                AIaDataObjectField locDefinition = locMethod.getDeclaredAnnotation(AIaDataObjectField.class);
                FieldBuilder locBefore = locFields.get(locSemantic);
                if (locDefinition == null && locBefore == null) continue;
                if (locBefore != null && !locBefore.getter.getReturnType().isAssignableFrom(
                        locMethod.getReturnType())) {
                    // Ignore a less specific declaration from an unrelated path.
                    if (locMethod.getReturnType().isAssignableFrom(locBefore.getter.getReturnType())) continue;
                    throw new IllegalArgumentException("Incompatible getter override for " + locSemantic
                            + " on " + aType.getName());
                }
                FieldBuilder locBuilder = locBefore == null
                        ? new FieldBuilder(locSemantic) : new FieldBuilder(locBefore);
                locBuilder.getter = locMethod;
                if (locDefinition != null) {
                    locBuilder.definition = locDefinition;
                    String locDataName = locDefinition.dataFieldName();
                    if (!locDataName.isBlank()) {
                        if (locBefore != null && !locDataName.equals(locBefore.dataFieldName)) {
                            throw new IllegalArgumentException("Conflicting dataFieldName: " + locSemantic);
                        }
                        locBuilder.dataFieldName = locDataName;
                    }
                    if (locBefore == null) locBuilder.dataFieldName = locDataName.isBlank()
                            ? locSemantic : locDataName;
                }
                for (var locFormat : AInSmartDataObjectWireFormat.values()) {
                    Boolean locEmbedded = locFormat.declaredEmbedding(locMethod);
                    if (locEmbedded != null) locBuilder.embedding.put(locFormat, locEmbedded);
                }
                locBuilder.defaultValue = first(locMethod.getDeclaredAnnotation(AIaDataObjectFieldDefault.class), locBuilder.defaultValue);
                locBuilder.string = first(locMethod.getDeclaredAnnotation(AIaDataObjectFieldStringConstraints.class), locBuilder.string);
                locBuilder.numeric = first(locMethod.getDeclaredAnnotation(AIaDataObjectFieldNumericConstraints.class), locBuilder.numeric);
                locBuilder.list = first(locMethod.getDeclaredAnnotation(AIaDataObjectFieldListConstraints.class), locBuilder.list);
                locBuilder.object = first(locMethod.getDeclaredAnnotation(AIaDataObjectFieldObjectConstraints.class), locBuilder.object);
                AIaDataObjectListKeyDefinition[] locKeys = locMethod.getDeclaredAnnotationsByType(AIaDataObjectListKeyDefinition.class);
                if (locKeys.length > 0) locBuilder.keys = List.of(locKeys);
                locFields.put(locSemantic, locBuilder);
            }
        }
        // A valid DataObject may have no fields (e.g. an empty schema type).
        Map<String, ResolvedField> locBySemantic = new LinkedHashMap<>();
        Set<String> locByData = new LinkedHashSet<>();
        for (String locSemantic : orderedFields(locHierarchy, locFields.keySet())) {
            FieldBuilder locBuilder = locFields.get(locSemantic);
            ResolvedField locField;
            try {
                locField = locBuilder.build(aType);
            } catch (RuntimeException aError) {
                throw new IllegalArgumentException("Invalid metadata for " + aType.getName()
                        + "." + locBuilder.semanticFieldName, aError);
            }
            if (!locByData.add(locField.getDataFieldName())) {
                throw new IllegalArgumentException("Duplicate dataFieldName: " + locField.getDataFieldName());
            }
            locBySemantic.put(locField.getSemanticFieldName(), locField);
        }
        return new ResolvedMetadata(aType, locBySemantic);
    }

    /** Order is local to the declaring contract; overrides retain their first slot. */
    private static Set<String> orderedFields(List<Class<?>> aHierarchy, Set<String> aFields) {
        Set<String> result = new LinkedHashSet<>();
        for (Class<?> owner : aHierarchy) {
            Map<String, Integer> declaration = new LinkedHashMap<>();
            for (String name : AIsSdoFieldDeclarationOrder.declaredGetters(owner))
                declaration.putIfAbsent(name, declaration.size());
            Map<String, Integer> local = new LinkedHashMap<>();
            Map<Integer, String> explicit = new LinkedHashMap<>();
            for (Method method : owner.getDeclaredMethods()) {
                if (method.isSynthetic() || method.isBridge() || Modifier.isStatic(method.getModifiers())) continue;
                String name = semanticName(method);
                AIaDataObjectField definition = method.getDeclaredAnnotation(AIaDataObjectField.class);
                if (name == null || definition == null || !aFields.contains(name)) continue;
                int order = definition.order();
                if (order < -1) throw new IllegalArgumentException("Invalid field order on " + owner.getName() + "." + name);
                // Redeclared inherited fields keep their original slot, not a local slot.
                if (result.contains(name)) continue;
                if (order >= 0 && explicit.putIfAbsent(order, name) != null)
                    throw new IllegalArgumentException("Duplicate field order " + order + " on " + owner.getName());
                local.put(name, order);
            }
            var names = new ArrayList<>(local.keySet());
            names.sort(Comparator.comparingInt((String name) -> local.get(name) < 0 ? 1 : 0)
                    .thenComparingInt(local::get)
                    .thenComparingInt(name -> declaration.getOrDefault(name, Integer.MAX_VALUE))
                    .thenComparing(Comparator.naturalOrder()));
            result.addAll(names);
        }
        result.addAll(aFields);
        return result;
    }

    private static <T> T first(T aNew, T aInherited) {
        return aNew == null ? aInherited : aNew;
    }

    static List<Class<?>> hierarchy(Class<?> aType) {
        List<Class<?>> locTypes = new ArrayList<>();
        Set<Class<?>> locSeen = Collections.newSetFromMap(new IdentityHashMap<>());
        collect(aType, locTypes, locSeen);
        return locTypes;
    }

    private static void collect(Class<?> aType, List<Class<?>> aTypes, Set<Class<?>> aSeen) {
        if (aType == null || aType == Object.class || !aSeen.add(aType)) return;
        collect(aType.getSuperclass(), aTypes, aSeen);
        for (Class<?> locInterface : aType.getInterfaces()) collect(locInterface, aTypes, aSeen);
        aTypes.add(aType);
    }

    static String semanticName(Method aMethod) {
        String locName = aMethod.getName();
        if (aMethod.getParameterCount() != 0 || aMethod.getReturnType() == void.class ||
                !locName.startsWith("get") || locName.length() < 4 ||
                !Character.isUpperCase(locName.charAt(3))) return null;
        return locName.substring(3);
    }

    private static final class FieldBuilder {
        final String semanticFieldName;
        String dataFieldName;
        AIaDataObjectField definition;
        AIaDataObjectFieldDefault defaultValue;
        Method getter;
        final java.util.EnumMap<AInSmartDataObjectWireFormat, Boolean> embedding = new java.util.EnumMap<>(AInSmartDataObjectWireFormat.class);
        AIaDataObjectFieldStringConstraints string;
        AIaDataObjectFieldNumericConstraints numeric;
        AIaDataObjectFieldListConstraints list;
        AIaDataObjectFieldObjectConstraints object;
        List<AIaDataObjectListKeyDefinition> keys = List.of();
        FieldBuilder(String aSemantic) { semanticFieldName = aSemantic; }
        FieldBuilder(FieldBuilder aOriginal) {
            semanticFieldName = aOriginal.semanticFieldName;
            dataFieldName = aOriginal.dataFieldName;
            definition = aOriginal.definition;
            defaultValue = aOriginal.defaultValue;
            getter = aOriginal.getter;
            embedding.putAll(aOriginal.embedding);
            string = aOriginal.string;
            numeric = aOriginal.numeric;
            list = aOriginal.list;
            object = aOriginal.object;
            keys = aOriginal.keys;
        }
        ResolvedField build(Class<?> aType) {
            Type locReturnType = AIsGenericTypeUtils.resolve(getter.getGenericReturnType(), getter.getDeclaringClass(), aType);
            ResolvedField locField = new ResolvedField(semanticFieldName, dataFieldName, getter, locReturnType,
                    definition, null, string, numeric, list, object, List.copyOf(keys), Map.copyOf(embedding));
            return new ResolvedField(semanticFieldName, dataFieldName, getter, locReturnType, definition,
                    resolveDefault(locField, defaultValue), string, numeric, list, object, List.copyOf(keys), Map.copyOf(embedding));
        }
    }

    private record ResolvedField(String semanticFieldName, String dataFieldName,
            Method getter, Type effectiveReturnType, AIaDataObjectField definition, AIiSmartDataObjectFieldDefaultMetadata defaultValue,
            AIaDataObjectFieldStringConstraints string,
            AIaDataObjectFieldNumericConstraints numeric,
            AIaDataObjectFieldListConstraints list,
            AIaDataObjectFieldObjectConstraints object,
            List<AIaDataObjectListKeyDefinition> keys, Map<AInSmartDataObjectWireFormat, Boolean> embedding) implements AIiSmartDataObjectFieldMetadata {
        @Override public String getSemanticFieldName() { return semanticFieldName; }
        @Override public String getDataFieldName() { return dataFieldName; }
        @Override public Method getEffectiveGetter() { return getter; }
        @Override public Type getEffectiveReturnType() { return effectiveReturnType; }
        @Override public boolean isEmbedded(AInSmartDataObjectWireFormat aFormat) { return embedding.getOrDefault(aFormat, false); }
        @Override public AIaDataObjectField getDefinition() { return definition; }
        @Override public AIiSmartDataObjectFieldDefaultMetadata getDefault() { return defaultValue; }
        @Override public AIaDataObjectFieldStringConstraints getStringConstraints() { return string; }
        @Override public AIaDataObjectFieldNumericConstraints getNumericConstraints() { return numeric; }
        @Override public AIaDataObjectFieldListConstraints getListConstraints() { return list; }
        @Override public AIaDataObjectFieldObjectConstraints getObjectConstraints() { return object; }
        @Override public List<AIaDataObjectListKeyDefinition> getKeyDefinitions() { return keys; }
    }

    private static AIiSmartDataObjectFieldDefaultMetadata resolveDefault(AIiSmartDataObjectFieldMetadata field, AIaDataObjectFieldDefault declared) {
        if (declared == null) return null;
        AIaCategoryProviderFactoryDefinition selection = declared.defaultValueFactory();
        if (!AIiFieldDefaultValueFactory.class.isAssignableFrom(selection.factoryInterface()))
            throw new IllegalArgumentException("Invalid field default factory SPI: " + selection.factoryInterface());
        @SuppressWarnings("unchecked")
        Class<? extends AIiFieldDefaultValueFactory> factoryType =
                (Class<? extends AIiFieldDefaultValueFactory>) selection.factoryInterface();
        var context = new AIcFieldDefaultValueFactoryContext(
                field.getEffectiveReturnType(), declared.defaultArguments());
        // Resolve once during metadata initialization.
        java.util.Optional<?> result = AIsCategoryProviderDiscovery.getRegistry().getInstance(
                factoryType, selection.factoryCategory().isBlank() ? "default" : selection.factoryCategory(),
                selection.factoryProviderId().isBlank() ? null : selection.factoryProviderId(), context);
        Object value = result.orElse(null);
        if (value == null && !field.getDefinition().allowsNull())
            throw new IllegalArgumentException("Null default is not allowed: " + field.getSemanticFieldName());
        if (value != null && !AIcSmartDataObject.boxed(field.getEffectiveGetter().getReturnType()).isInstance(value))
            throw new IllegalArgumentException("Incorrect default type for " + field.getSemanticFieldName());
        AIcSmartDataObject.validateDefaultConstraints(field, value);
        // The factory transfers ownership of the value to metadata. Publish only
        // its read-only projection, never the mutable backing SDO or list.
        Object locReadOnly = AIcSmartDataObject.readOnlyValue(value);
        if (locReadOnly != null && !AIcSmartDataObject.boxed(field.getEffectiveGetter().getReturnType()).isInstance(locReadOnly))
            throw new IllegalArgumentException("Default read-only view is incompatible with " + field.getSemanticFieldName());
        return new ResolvedDefault(declared.kind(), locReadOnly);
    }

    private record ResolvedDefault(AInDataObjectFieldDefaultKind kind, Object value)
            implements AIiSmartDataObjectFieldDefaultMetadata {
        @Override public AInDataObjectFieldDefaultKind getKind() { return kind; }
        @Override public Object getValue() { return value; }
    }

    private static final class ResolvedMetadata implements AIiSmartDataObjectMetadata {
        private final Class<? extends AIcSmartDataObject> implementationClass;
        private final Map<String, ResolvedField> fields;
        private final ConcurrentHashMap<Class<?>, Optional<AIiSmartDataObjectFormatBindingMetadata>>
                formatContributions = new ConcurrentHashMap<>();
        private volatile boolean formatBindingsInitialized;
        ResolvedMetadata(Class<? extends AIcSmartDataObject> aType, Map<String, ResolvedField> aFields) {
            implementationClass = aType;
            fields = Collections.unmodifiableMap(new LinkedHashMap<>(aFields));
        }
        @Override public Class<? extends AIcSmartDataObject> getImplementationClass() {
            return implementationClass;
        }
        @Override public Collection<? extends AIiSmartDataObjectFieldMetadata> getFields() {
            return List.copyOf(fields.values());
        }
        @Override public AIiSmartDataObjectFieldMetadata getField(String aSemanticFieldName) {
            return fields.get(aSemanticFieldName);
        }
        void ensureFormatBindingsInitialized() {
            if (formatBindingsInitialized) return;
            synchronized (this) {
                if (formatBindingsInitialized) return;
                for (AIiCategoryProviderFactoryMetadata locRegistration :
                        AIsCategoryProviderDiscovery.getAvailableFactoryMetadata(
                                AIiSmartDataObjectFormatBindingProviderFactory.class)) {
                    AIiSmartDataObjectFormatBindingProvider locProvider =
                            AIsCategoryProviderDiscovery.getRegistry().getInstance(
                                    AIiSmartDataObjectFormatBindingProviderFactory.class,
                                    locRegistration.category(), locRegistration.providerId(), null);
                    if (!locRegistration.category().equals(locProvider.getFormatId()) ||
                            !locRegistration.providerId().equals(locProvider.getProviderId())) {
                        throw new IllegalArgumentException("Inconsistent format provider identity: "
                                + locRegistration.category() + "/" + locRegistration.providerId());
                    }
                    formatContributions.computeIfAbsent(locProvider.getClass(), aIgnored -> {
                        Optional<? extends AIiSmartDataObjectFormatBindingMetadata> locResolved =
                                Objects.requireNonNull(locProvider.resolveMetadata(this), "provider metadata result");
                        locResolved.ifPresent(aValue -> {
                            if (!locProvider.getFormatId().equals(aValue.getFormatId()) ||
                                    !locProvider.getProviderId().equals(aValue.getProviderId())) {
                                throw new IllegalArgumentException("Inconsistent format provider metadata IDs: "
                                        + locProvider.getClass().getName());
                            }
                        });
                        return locResolved.map(aValue -> (AIiSmartDataObjectFormatBindingMetadata)aValue);
                    });
                }
                formatBindingsInitialized = true;
            }
        }
        @Override public Collection<? extends AIiSmartDataObjectFormatBindingMetadata> getFormatBindings() {
            return formatContributions.values().stream().flatMap(Optional::stream).toList();
        }
        @Override public Optional<? extends AIiSmartDataObjectFormatBindingMetadata> getFormatBinding(
                String aFormatId, String aProviderId) {
            Objects.requireNonNull(aFormatId, "aFormatId");
            Objects.requireNonNull(aProviderId, "aProviderId");
            List<? extends AIiSmartDataObjectFormatBindingMetadata> locMatching =
                getFormatBindings().stream().filter(aBinding ->
                        aFormatId.equals(aBinding.getFormatId()) && aProviderId.equals(aBinding.getProviderId())).toList();
            if (locMatching.size() > 1) {
                throw new IllegalStateException("Ambiguous format binding provider: " + aFormatId + "/" + aProviderId);
            }
            return locMatching.stream().findFirst();
        }
    }
}
