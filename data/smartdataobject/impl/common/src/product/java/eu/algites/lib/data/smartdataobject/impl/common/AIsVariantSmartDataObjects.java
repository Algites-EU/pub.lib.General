package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.*;
import eu.algites.lib.data.smartdataobject.*;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import java.util.*;

/** Explicit creation and late materialization through the selected CPDiscovery factory. */
public final class AIsVariantSmartDataObjects {
    private AIsVariantSmartDataObjects() { }
    public static AIiVariantSmartDataObject create(AIcdDataObjectSchemaIdentity aIdentity,
            AIiTypedSmartDataObject aDelegate, String aProviderId) {
        return AIsCategoryProviderDiscovery.getRegistry().getInstance(AIiVariantSmartDataObjectFactory.class,
                AIiVariantSmartDataObjectFactory.CATEGORY, aProviderId,
                new AIcdVariantSmartDataObjectFactoryContext(aIdentity, aDelegate));
    }

    /** Decode a format-neutral mapping. Unknown schemas retain their identity; ambiguity propagates. */
    public static AIiVariantSmartDataObject fromData(AIcdDataObjectSchemaIdentity aIdentity,
            Map<String, ?> aData, AIiSmartDataObjectBindingRegistry aRegistry) {
        return fromData(aIdentity, aData, aRegistry, null);
    }
    public static AIiVariantSmartDataObject fromData(AIcdDataObjectSchemaIdentity aIdentity,
            Map<String, ?> aData, AIiSmartDataObjectBindingRegistry aRegistry, String aProviderId) {
        var locVisited = new GraphVisit();
        var locResult = decode(aIdentity, aData, aRegistry, aProviderId, locVisited);
        validateGraph(locVisited);
        return locResult;
    }

    @SuppressWarnings("unchecked")
    static AIiVariantSmartDataObject decode(AIcdDataObjectSchemaIdentity aIdentity, Map<String, ?> aData,
            AIiSmartDataObjectBindingRegistry aRegistry, String aProviderId, IdentityHashMap<Object, Object> aVisited) {
        var locOriginal = aData;
        Object locExisting = aVisited.get(locOriginal);
        if (locExisting != null) {
            if (!(locExisting instanceof AIiVariantSmartDataObject locVariant))
                throw new IllegalArgumentException("Incompatible graph target contracts");
            return locVariant;
        }
        var locDecoded = unwrap(aIdentity, aData);
        aIdentity = locDecoded.identity();
        aData = locDecoded.fields();
        var locBinding = aIdentity == null ? null : aRegistry.resolveSchemaBinding(aIdentity);
        if (locBinding != null) {
            var locObject = AIsSmartDataObjectFactory.create(locBinding.getImplementationClass());
            if (!(locObject instanceof AIiTypedSmartDataObject locTyped))
                throw new IllegalArgumentException("Schema binding is not a typed SDO");
            var locResult = create(aIdentity, locTyped, aProviderId);
            aVisited.put(locOriginal, locResult);
            if (locOriginal != aData) aVisited.put(aData, locObject);
            AIsSmartDataObjectFactory.populate(locBinding, aData, aRegistry, aVisited, locObject);
            if (!(aVisited instanceof GraphVisit) && !locTyped.is_DeeplyByEffectiveValuesValid())
                throw new IllegalArgumentException("Invalid materialized SDO for " + aIdentity.versionedSchemaId());
            return locResult;
        }
        var locResult = open(aIdentity, aData, locOriginal, aRegistry, aProviderId, aVisited);
        aVisited.put(locOriginal, locResult);
        return locResult;
    }

    record Envelope(AIcdDataObjectSchemaIdentity identity, Map<String, ?> fields) { }

    @SuppressWarnings("unchecked")
    static Envelope unwrap(AIcdDataObjectSchemaIdentity aIdentity, Map<String, ?> aData) {
        if (aData.size() == 1 && aData.containsKey("$algitesVariant")) {
            if (!(aData.get("$algitesVariant") instanceof Map<?, ?> locEnvelope)
                    || !(locEnvelope.get("fields") instanceof Map<?, ?> locFields)
                    || !Set.of("fields", "schemaId", "schemaVersion", "schemaUrl").containsAll(locEnvelope.keySet()))
                throw new IllegalArgumentException("Invalid variant identity envelope");
            if (locEnvelope.containsKey("schemaId") || locEnvelope.containsKey("schemaVersion")) {
                if (!(locEnvelope.get("schemaId") instanceof String locId)
                        || !(locEnvelope.get("schemaVersion") instanceof Number locVersion))
                    throw new IllegalArgumentException("Invalid variant schema identity");
                var locIdentity = new AIcdDataObjectSchemaIdentity(locId,
                        new java.math.BigDecimal(locVersion.toString()).intValueExact(),
                        Objects.toString(locEnvelope.get("schemaUrl"), ""));
                if (aIdentity != null && !aIdentity.versionedSchemaId().equals(locIdentity.versionedSchemaId()))
                    throw new IllegalArgumentException("Conflicting variant schema identities");
                if (aIdentity == null) aIdentity = locIdentity;
            }
            aData = (Map<String, ?>) locFields;
        }
        return new Envelope(aIdentity, aData);
    }

    /** Explicitly convert a previously open object; leave the source intact on all outcomes. */
    public static AIiVariantSmartDataObject materialize(AIiVariantSmartDataObject aSource,
            AIiSmartDataObjectBindingRegistry aRegistry) {
        if (aSource.isTyped()) return aSource;
        var locRegistry = aRegistry.snapshot();
        var locIdentity = aSource.getSchemaIdentity();
        if (locIdentity == null || locRegistry.resolveSchemaBinding(locIdentity) == null)
            throw new IllegalArgumentException("No registered typed binding for variant identity");
        var locVisited = new GraphVisit();
        var locResult = decode(locIdentity, AIsSmartDataObjectDataTree.toGraphData(aSource, locRegistry), locRegistry, null, locVisited);
        validateGraph(locVisited);
        return locResult;
    }

    private static void validateGraph(GraphVisit aVisited) {
        for (Object locValue : aVisited.values())
            if (locValue instanceof AIiVariantSmartDataObject locVariant && locVariant.isTyped()
                    && !locVariant.getTypedObject().is_DeeplyByEffectiveValuesValid())
                throw new IllegalArgumentException("Invalid materialized SDO for " + locVariant.getSchemaIdentity());
    }

    private static final class GraphVisit extends IdentityHashMap<Object, Object> { }

    private static AIiVariantSmartDataObject open(AIcdDataObjectSchemaIdentity aIdentity, Map<String, ?> aData, Map<String, ?> aOriginal,
            AIiSmartDataObjectBindingRegistry aRegistry, String aProvider, IdentityHashMap<Object, Object> aVisited) {
        Object locExisting = aVisited.get(aData);
        if (locExisting != null) {
            if (!(locExisting instanceof AIiVariantSmartDataObject locVariant))
                throw new IllegalArgumentException("Incompatible graph target contracts");
            return locVariant;
        }
        var locResult = create(aIdentity, null, aProvider);
        aVisited.put(aData, locResult);
        aVisited.put(aOriginal, locResult);
        aData.forEach((aName, aValue) -> locResult.setField(aName, openValue(aValue, aRegistry, aProvider, aVisited)));
        return locResult;
    }
    @SuppressWarnings("unchecked")
    private static Object openValue(Object aValue, AIiSmartDataObjectBindingRegistry aRegistry, String aProvider, IdentityHashMap<Object, Object> aVisited) {
        if (aValue == null) return null;
        Object locExisting = aVisited.get(aValue);
        if (locExisting != null) return locExisting;
        if (aValue instanceof Map<?, ?> locMap) {
            if (locMap.keySet().stream().anyMatch(k -> !(k instanceof String)))
                throw new IllegalArgumentException("Variant object keys must be strings");
            return decode(null, (Map<String, ?>) locMap, aRegistry, aProvider, aVisited);
        }
        if (aValue instanceof List<?> locList) {
            var locResult = new ArrayList<Object>();
            aVisited.put(aValue, locResult);
            for (var locItem : locList) locResult.add(openValue(locItem, aRegistry, aProvider, aVisited));
            return locResult;
        }
        return aValue;
    }
}
