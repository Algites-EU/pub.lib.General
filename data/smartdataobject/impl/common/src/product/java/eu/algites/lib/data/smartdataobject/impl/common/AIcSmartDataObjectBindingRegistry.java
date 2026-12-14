package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.AIcdDataObjectSchemaIdentity;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Dynamically extensible purpose-specific registry of SDO implementations and contract bindings.
 * Registration never rejects a second implementation solely because it
 * implements an already registered read-only contract.
 *
 * @author linhart1
 */
public final class AIcSmartDataObjectBindingRegistry implements AIiSmartDataObjectBindingRegistry {
    private final java.util.concurrent.atomic.AtomicReference<Snapshot> current;
    private final Object writeLock = new Object();
    private final Set<Class<? extends AIcSmartDataObject>> permanent = new LinkedHashSet<>();
    private final Map<String, Set<Class<? extends AIcSmartDataObject>>> owners = new LinkedHashMap<>();

    private AIcSmartDataObjectBindingRegistry(Map<Class<? extends AIcSmartDataObject>,
            AIiSmartDataObjectBinding> aBindings) {
        permanent.addAll(aBindings.keySet());
        current = new java.util.concurrent.atomic.AtomicReference<>(new Snapshot(aBindings));
    }

    @Override public AIiSmartDataObjectBindingRegistry snapshot() { return current.get(); }
    @Override public Collection<? extends AIiSmartDataObjectBinding> getBindings() {
        return current.get().getBindings();
    }
    @Override public AIiSmartDataObjectBinding getBinding(Class<? extends AIcSmartDataObject> aClass) {
        return current.get().getBinding(aClass);
    }
    @Override public Collection<? extends AIiSmartDataObjectBinding> getBindingsForReadContract(
            Class<? extends AIiDataObject> aContract) {
        return current.get().getBindingsForReadContract(aContract);
    }
    @Override public AIiSmartDataObjectBinding resolveBinding(Class<? extends AIiDataObject> aContract,
            AIiSmartDataObjectBinding aOwner, String aField) {
        return current.get().resolveBinding(aContract, aOwner, aField);
    }

    @Override public Collection<? extends AIiSmartDataObjectBinding> getBindingsForSchema(AIcdDataObjectSchemaIdentity aIdentity) {
        return current.get().getBindingsForSchema(aIdentity);
    }

    /** Register a permanent implementation. */
    public void register(Class<? extends AIcSmartDataObject> aClass) {
        registerAll(List.of(aClass), null);
    }

    /** Atomically register permanent implementations. */
    public void registerAll(Collection<? extends Class<? extends AIcSmartDataObject>> aClasses) {
        registerAll(aClasses, null);
    }

    /** Atomically add an owner's contribution; null owner means permanent registration. */
    public void registerAll(Collection<? extends Class<? extends AIcSmartDataObject>> aClasses, String aOwnerId) {
        if (aOwnerId != null && aOwnerId.isBlank()) throw new IllegalArgumentException("Blank owner ID");
        Builder locBatch = builder();
        for (var locClass : aClasses) locBatch.register(locClass);
        synchronized (writeLock) {
            var locMerged = new LinkedHashMap<>(current.get().bindings);
            locBatch.bindings.forEach(locMerged::putIfAbsent);
            Snapshot locNext = new Snapshot(locMerged);
            if (aOwnerId == null) permanent.addAll(locBatch.bindings.keySet());
            else owners.computeIfAbsent(aOwnerId, aIgnored -> new LinkedHashSet<>()).addAll(locBatch.bindings.keySet());
            current.set(locNext);
        }
    }

    /** Remove an owner's contributions without removing shared or permanent implementations. */
    public void unregister(String aOwnerId) {
        Objects.requireNonNull(aOwnerId, "aOwnerId");
        synchronized (writeLock) {
            if (!owners.containsKey(aOwnerId)) return;
            var locRetained = new LinkedHashSet<>(permanent);
            owners.forEach((aOwner, aClasses) -> { if (!aOwner.equals(aOwnerId)) locRetained.addAll(aClasses); });
            var locMerged = new LinkedHashMap<>(current.get().bindings);
            locMerged.keySet().retainAll(locRetained);
            Snapshot locNext = new Snapshot(locMerged);
            owners.remove(aOwnerId);
            current.set(locNext);
        }
    }

    /**
     * Creates a builder that registers only explicitly supplied implementation types.
     *
     * @return new mutable builder
     */
    public static Builder builder() { return new Builder(); }

    private static final class Snapshot implements AIiSmartDataObjectBindingRegistry {
        private final Map<Class<? extends AIcSmartDataObject>, AIiSmartDataObjectBinding> bindings;
        private final Map<Class<? extends AIiDataObject>, List<AIiSmartDataObjectBinding>> byReadContract;
        private record SchemaKey(String id, int version) { }
        private final Map<SchemaKey, List<AIiSmartDataObjectBinding>> bySchema;

        @Override public Collection<? extends AIiSmartDataObjectBinding> getBindingsForSchema(AIcdDataObjectSchemaIdentity aIdentity) {
            return bySchema.getOrDefault(new SchemaKey(aIdentity.schemaId(), aIdentity.schemaVersion()), List.of());
        }

        private Snapshot(Map<Class<? extends AIcSmartDataObject>, AIiSmartDataObjectBinding> aBindings) {
            bindings = Collections.unmodifiableMap(new LinkedHashMap<>(aBindings));
            Map<Class<? extends AIiDataObject>, List<AIiSmartDataObjectBinding>> locIndex = new LinkedHashMap<>();
            for (var locBinding : bindings.values())
                for (var locContract : locBinding.getEffectiveReadContracts())
                    locIndex.computeIfAbsent(locContract, aIgnored -> new ArrayList<>()).add(locBinding);
            locIndex.replaceAll((aKey, aValue) -> List.copyOf(aValue));
            byReadContract = Collections.unmodifiableMap(locIndex);
            Map<SchemaKey, List<AIiSmartDataObjectBinding>> locSchemas = new LinkedHashMap<>();
            for (var locBinding : bindings.values()) {
                var locKeys = AIsSmartDataObjectSchemaBindings.identities(locBinding.getImplementationClass()).stream()
                        .map(aIdentity -> new SchemaKey(aIdentity.schemaId(), aIdentity.schemaVersion())).distinct().toList();
                for (var locKey : locKeys)
                    locSchemas.computeIfAbsent(locKey, aIgnored -> new ArrayList<>()).add(locBinding);
            }
            locSchemas.replaceAll((aKey, aValue) -> List.copyOf(aValue));
            bySchema = Collections.unmodifiableMap(locSchemas);
        }
        /** {@inheritDoc} */
        @Override public Collection<? extends AIiSmartDataObjectBinding> getBindings() {
            return List.copyOf(bindings.values());
        }

        /** {@inheritDoc} */
        @Override public AIiSmartDataObjectBinding getBinding(
                Class<? extends AIcSmartDataObject> aImplementationClass) {
            return bindings.get(aImplementationClass);
        }

        /** {@inheritDoc} */
        @Override public Collection<? extends AIiSmartDataObjectBinding> getBindingsForReadContract(
                Class<? extends AIiDataObject> aReadContract) {
            return byReadContract.getOrDefault(aReadContract, List.of());
        }

        /** {@inheritDoc} */
        @Override public AIiSmartDataObjectBinding resolveBinding(
                Class<? extends AIiDataObject> aReadContract,
                AIiSmartDataObjectBinding aOwningBinding, String aSemanticFieldName) {
            Objects.requireNonNull(aReadContract, "aReadContract");
            if (aOwningBinding != null && aSemanticFieldName != null) {
                AIiSmartDataObjectFieldBinding locField = aOwningBinding.getFieldBinding(aSemanticFieldName);
                if (locField != null && locField.getImplementationClassOverride().isPresent()) {
                    Class<? extends AIcSmartDataObject> locType = locField.getImplementationClassOverride().orElseThrow();
                    AIiSmartDataObjectBinding locSelected = bindings.get(locType);
                    if (locSelected == null)
                        throw new IllegalArgumentException("Explicit field implementation is not registered: " + locType.getName());
                    if (!aReadContract.isAssignableFrom(locType))
                        throw new IllegalArgumentException("Incompatible explicit field implementation: " + locType.getName());
                    return locSelected;
                }
            }
            List<AIiSmartDataObjectBinding> locCandidates = byReadContract.getOrDefault(aReadContract, List.of());
            if (locCandidates.isEmpty())
                throw new IllegalArgumentException("No registered implementation for " + aReadContract.getName());
            List<AIiSmartDataObjectBinding> locPrimary = locCandidates.stream()
                    .filter(binding -> binding.getDeclaredReadContracts().contains(aReadContract)).toList();
            if (locPrimary.size() == 1) return locPrimary.get(0);
            if (locPrimary.isEmpty() && locCandidates.size() == 1) return locCandidates.get(0);
            throw new IllegalArgumentException("Ambiguous SDO implementations for " + aReadContract.getName()
                    + ": " + locCandidates.stream().map(b -> b.getImplementationClass().getName()).toList());
        }

    }

    /**
     * Builder for an isolated binding registry.
     * Only classes supplied to this builder enter the resulting registry.
     *
     * @author linhart1
     */
    public static final class Builder {
        private final Map<Class<? extends AIcSmartDataObject>, AIiSmartDataObjectBinding> bindings =
                new LinkedHashMap<>();

        private Builder() { }

        /**
         * Registers a concrete SDO implementation and its inherited read contracts.
         * Repeated registration of an identical class has no effect. Different classes
         * may provide the same contract without error.
         *
         * @param aImplementationClass concrete implementation class
         * @return this builder
         * @throws NullPointerException if the argument is null
         * @throws IllegalArgumentException if the class is abstract, lacks valid
         *         binding declarations or does not implement a declared contract
         */
        public Builder register(Class<? extends AIcSmartDataObject> aImplementationClass) {
            Objects.requireNonNull(aImplementationClass, "aImplementationClass");
            if (aImplementationClass.isInterface() || Modifier.isAbstract(aImplementationClass.getModifiers())) {
                throw new IllegalArgumentException("Cannot register non-concrete SDO: " + aImplementationClass);
            }
            bindings.computeIfAbsent(aImplementationClass, Builder::createBinding);
            return this;
        }

        /**
         * Creates the initial registry with indexes in registration order.
         *
         * @return purpose-scoped binding registry
         */
        public AIcSmartDataObjectBindingRegistry build() {
            return new AIcSmartDataObjectBindingRegistry(bindings);
        }

        private static AIiSmartDataObjectBinding createBinding(
                Class<? extends AIcSmartDataObject> aType) {
            AIiSmartDataObjectMetadata locMetadata = AIsSmartDataObjectMetadataRegistry.forType(aType);
            Set<Class<? extends AIiDataObject>> locDeclared = new LinkedHashSet<>();
            Set<Class<? extends AIiDataObject>> locEffective = new LinkedHashSet<>();
            for (Class<?> locType : AIsSmartDataObjectMetadataRegistry.hierarchy(aType)) {
                if (!AIcSmartDataObject.class.isAssignableFrom(locType)) continue;
                AIaSmartDataObjectImplementationBinding locAnnotation =
                        locType.getDeclaredAnnotation(AIaSmartDataObjectImplementationBinding.class);
                if (locAnnotation == null) continue;
                for (Class<? extends AIiDataObject> locContract : locAnnotation.readContracts()) {
                    if (!locContract.isInterface() || !locContract.isAssignableFrom(aType)) {
                        throw new IllegalArgumentException("Read contract " + locContract.getName()
                                + " is not implemented by " + aType.getName());
                    }
                    if (locType == aType) locDeclared.add(locContract);
                    collectContract(locContract, locEffective);
                }
            }
            if (locEffective.isEmpty()) {
                throw new IllegalArgumentException("Missing @AIaSmartDataObjectImplementationBinding on "
                        + aType.getName() + " or its SDO superclass");
            }
            Map<String, AIiSmartDataObjectFieldBinding> locFields = new LinkedHashMap<>();
            Map<String, Class<? extends AIcSmartDataObject>> locOverrides = fieldOverrides(aType);
            for (AIiSmartDataObjectFieldMetadata locField : locMetadata.getFields()) {
                if (!isSdoValued(locField.getEffectiveReturnType())) continue;
                Class<? extends AIcSmartDataObject> locOverride =
                        locOverrides.get(locField.getSemanticFieldName());
                if (locOverride != null && !compatibleWithField(locField.getEffectiveReturnType(), locOverride)) {
                    throw new IllegalArgumentException("Incompatible implementation override: " + aType.getName()
                            + "." + locField.getSemanticFieldName() + " -> " + locOverride.getName());
                }
                locFields.put(locField.getSemanticFieldName(), new ResolvedFieldBinding(locField, locOverride));
            }
            return new ResolvedBinding(aType, locMetadata, locDeclared, locEffective, locFields);
        }

        private static void collectContract(Class<? extends AIiDataObject> aContract,
                Set<Class<? extends AIiDataObject>> aEffective) {
            if (!aEffective.add(aContract)) return;
            for (Class<?> locParent : aContract.getInterfaces()) {
                if (AIiDataObject.class.isAssignableFrom(locParent)) {
                    @SuppressWarnings("unchecked")
                    Class<? extends AIiDataObject> locTyped = (Class<? extends AIiDataObject>) locParent;
                    collectContract(locTyped, aEffective);
                }
            }
        }

        private static Map<String, Class<? extends AIcSmartDataObject>> fieldOverrides(Class<?> aType) {
            Map<String, Class<? extends AIcSmartDataObject>> locOverrides = new LinkedHashMap<>();
            // A method annotation is not @Inherited. Walk the complete type hierarchy
            // from base to derived and retain the nearest explicit declaration.
            for (Class<?> locType : AIsSmartDataObjectMetadataRegistry.hierarchy(aType)) {
                for (Method locMethod : locType.getDeclaredMethods()) {
                    if (locMethod.isBridge() || locMethod.isSynthetic()) continue;
                    String locSemantic = AIsSmartDataObjectMetadataRegistry.semanticName(locMethod);
                    if (locSemantic == null) continue;
                    AIaSmartDataObjectFieldImplementationBinding locAnnotation =
                            locMethod.getDeclaredAnnotation(AIaSmartDataObjectFieldImplementationBinding.class);
                    if (locAnnotation != null) {
                        locOverrides.put(locSemantic, locAnnotation.implementationClass());
                    }
                }
            }
            return locOverrides;
        }

        private static boolean isSdoValued(Type aType) {
            if (aType instanceof Class<?> locClass) return AIiDataObject.class.isAssignableFrom(locClass);
            if (aType instanceof ParameterizedType locParameterization) {
                for (Type locArg : locParameterization.getActualTypeArguments()) {
                    if (isSdoValued(locArg)) return true;
                }
            }
            if (aType instanceof java.lang.reflect.WildcardType locWildcard) {
                for (Type locBound : locWildcard.getUpperBounds()) {
                    if (isSdoValued(locBound)) return true;
                }
            }
            return false;
        }

        private static boolean compatibleWithField(Type aFieldType,
                Class<? extends AIcSmartDataObject> aImplementation) {
            if (aFieldType instanceof Class<?> locClass) {
                return AIiDataObject.class.isAssignableFrom(locClass) &&
                        locClass.isAssignableFrom(aImplementation);
            }
            if (aFieldType instanceof ParameterizedType locGeneric) {
                for (Type locArg : locGeneric.getActualTypeArguments()) {
                    if (compatibleWithField(locArg, aImplementation)) return true;
                }
            }
            if (aFieldType instanceof java.lang.reflect.WildcardType locWildcard) {
                for (Type locBound : locWildcard.getUpperBounds()) {
                    if (compatibleWithField(locBound, aImplementation)) return true;
                }
            }
            return false;
        }
    }

    private record ResolvedBinding(
            Class<? extends AIcSmartDataObject> implementationClass,
            AIiSmartDataObjectMetadata metadata,
            Set<Class<? extends AIiDataObject>> declaredContracts,
            Set<Class<? extends AIiDataObject>> effectiveContracts,
            Map<String, AIiSmartDataObjectFieldBinding> fields) implements AIiSmartDataObjectBinding {
        private ResolvedBinding {
            declaredContracts = Collections.unmodifiableSet(new LinkedHashSet<>(declaredContracts));
            effectiveContracts = Collections.unmodifiableSet(new LinkedHashSet<>(effectiveContracts));
            fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
        }
        @Override public Class<? extends AIcSmartDataObject> getImplementationClass() { return implementationClass; }
        @Override public AIiSmartDataObjectMetadata getMetadata() { return metadata; }
        @Override public Set<Class<? extends AIiDataObject>> getDeclaredReadContracts() { return declaredContracts; }
        @Override public Set<Class<? extends AIiDataObject>> getEffectiveReadContracts() { return effectiveContracts; }
        @Override public Collection<? extends AIiSmartDataObjectFieldBinding> getFieldBindings() {
            return List.copyOf(fields.values());
        }
        @Override public AIiSmartDataObjectFieldBinding getFieldBinding(String aSemanticFieldName) {
            return fields.get(aSemanticFieldName);
        }
    }

    private record ResolvedFieldBinding(
            AIiSmartDataObjectFieldMetadata fieldMetadata,
            Class<? extends AIcSmartDataObject> implementationOverride) implements AIiSmartDataObjectFieldBinding {
        @Override public AIiSmartDataObjectFieldMetadata getFieldMetadata() { return fieldMetadata; }
        @Override public Optional<Class<? extends AIcSmartDataObject>> getImplementationClassOverride() {
            return Optional.ofNullable(implementationOverride);
        }
    }
}
