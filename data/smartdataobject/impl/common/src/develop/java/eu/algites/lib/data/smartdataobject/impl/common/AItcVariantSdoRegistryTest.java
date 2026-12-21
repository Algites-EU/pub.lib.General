package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.*;
import eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema;
import eu.algites.lib.data.smartdataobject.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import java.util.*;
import java.util.concurrent.*;

/** Tests dynamic binding publication, late plugin materialization and variant metadata. */
public class AItcVariantSdoRegistryTest {
    @AIaDataObjectJsonSchema(schemaId="test.customer", schemaVersion=1)
    interface Customer extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="name", allowsNull=false)
        String getName();
    }

    @AIaSmartDataObjectImplementationBinding(readContracts={Customer.class})
    public static class CustomerSDO extends AIcTypedSmartDataObject<CustomerSDO, CustomerProxy> implements Customer {
        private final CustomerProxy proxy = new CustomerProxy(this);
        @Override public CustomerProxy getReadOnlyProxy() { return proxy; }
        public String getName() { return (String) get_EffectiveField("Name"); }
    }
    public static final class CustomerProxy extends AIcSmartDataObjectProxy<CustomerSDO> implements Customer {
        CustomerProxy(CustomerSDO aSource) { super(aSource); }
        public String getName() { return (String) getReadOnlyEffectiveField("Name"); }
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Customer.class})
    public static class Alternate extends AIcTypedSmartDataObject<Alternate, AlternateProxy> implements Customer {
        public String getName() { return (String) get_EffectiveField("Name"); }
    }
    public static final class AlternateProxy extends AIcSmartDataObjectProxy<Alternate> {
        AlternateProxy(Alternate aSource) { super(aSource); }
    }

    @Test
    public void testTypedVariantEnvelope() {
        var registry = AIcSmartDataObjectBindingRegistry.builder().build();
        registry.register(CustomerSDO.class);
        var fields = Map.of("name", "Ada");
        var result = AIsSmartDataObjectFactory.fromData(Customer.class,
                Map.of("$algitesVariant", Map.of("fields", fields)), registry);
        Assert.assertEquals(result.getName(), "Ada");
        Assert.assertEquals(AIsSmartDataObjectFactory.fromData(Customer.class,
                Map.of("$algitesVariant", Map.of("fields", fields,
                        "schemaId", "test.customer", "schemaVersion", 1)), registry).getName(), "Ada");
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsSmartDataObjectFactory.fromData(Customer.class,
                Map.of("$algitesVariant", Map.of("fields", fields,
                        "schemaId", "test.other", "schemaVersion", 1)), registry));
    }

    @Test
    public void testConcurrentPublication() throws Exception {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().build();
        var locOld = locRegistry.snapshot();
        var locBarrier = new CyclicBarrier(2);
        var locPool = Executors.newFixedThreadPool(2);
        try {
            var locFirst = locPool.submit(() -> {
                locBarrier.await(); locRegistry.registerAll(List.of(CustomerSDO.class), "plugin1"); return null;
            });
            var locSecond = locPool.submit(() -> {
                locBarrier.await(); locRegistry.registerAll(List.of(Alternate.class), "plugin2"); return null;
            });
            locFirst.get(10, TimeUnit.SECONDS);
            locSecond.get(10, TimeUnit.SECONDS);
        } finally {
            locPool.shutdownNow();
        }
        var locIdentity = new AIcdDataObjectSchemaIdentity("test.customer", 1, "alternate-url");
        Assert.assertEquals(locRegistry.getBindingsForSchema(locIdentity).size(), 2);
        Assert.assertTrue(locOld.getBindingsForSchema(locIdentity).isEmpty());
        Assert.expectThrows(IllegalArgumentException.class, () -> locRegistry.resolveSchemaBinding(locIdentity));
        locRegistry.registerAll(List.of(CustomerSDO.class), "shared");
        locRegistry.unregister("plugin1");
        locRegistry.unregister("plugin2");
        Assert.assertEquals(locRegistry.resolveSchemaBinding(locIdentity).getImplementationClass(), CustomerSDO.class);
        Assert.expectThrows(IllegalArgumentException.class,
                () -> locRegistry.registerAll(List.of(Alternate.class, AIcSmartDataObject.class)));
        Assert.assertEquals(locRegistry.getBindings().size(), 1);
        locRegistry.unregister("shared");
        Assert.assertNull(locRegistry.resolveSchemaBinding(locIdentity));
    }

    @Test
    public void testVariantAndMaterialization() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().build();
        var locIdentity = new AIcdDataObjectSchemaIdentity("test.customer", 1, "");
        var locVariant = AIsVariantSmartDataObjects.fromData(locIdentity, Map.of("name", "Ada"), locRegistry);
        Assert.assertFalse(locVariant.isTyped());
        locRegistry.register(CustomerSDO.class);
        var locTyped = AIsVariantSmartDataObjects.materialize(locVariant, locRegistry);
        Assert.assertTrue(locTyped.isTyped());
        Assert.assertFalse(locVariant.isTyped());
        Assert.assertEquals(((CustomerSDO) locTyped.getTypedObject()).getName(), "Ada");
        Assert.assertNull(locVariant.getTypedObject());
        Assert.assertNull(locVariant.getReadOnlyProxy().getTypedObject());
        var locProxy = locTyped.getReadOnlyProxy();
        Assert.assertSame(locProxy, locTyped.getReadOnlyProxy());
        Assert.assertSame(locProxy.getTypedObject(), ((CustomerSDO) locTyped.getTypedObject()).getReadOnlyProxy());
        Assert.assertNotSame(locProxy.getTypedObject(), locTyped.getTypedObject());
        locTyped.setField("Name", "Grace");
        Assert.assertEquals(((CustomerSDO) locTyped.getTypedObject()).getName(), "Grace");
        var locClone = ((AIcVariantSmartDataObject) locTyped).deepClone();
        locClone.setField("Name", "Lin");
        Assert.assertEquals(locTyped.getRawValue("Name"), "Grace");
        locVariant.setField("nullable", null);
        Assert.assertTrue(locVariant.isRawFieldPresent("nullable"));
        Assert.assertFalse(locVariant.isRawFieldPresent("absent"));
        var locDynamic = ((AIcVariantSmartDataObject) locVariant)._getMetadata();
        Assert.assertSame(locDynamic.getField("nullable").getSpecificValueMetadata(null), AIsSdoValueMetadata.NULL_TYPE);
        locVariant.setField("nested", new AIcVariantSmartDataObject());
        Assert.assertEquals(locDynamic.getFields().size(), 3);
        Assert.assertEquals(locDynamic.getField("nested").getSpecificValueMetadata(locVariant.getRawValue("nested")).getKind(),
                AIiSdoValueMetadata.Kind.DYNAMIC_OBJECT);
        Assert.assertFalse(locVariant.getReadOnlyProxy().getRawValue("nested") instanceof AIiVariantSmartDataObject);
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsVariantSmartDataObjects.materialize(locVariant, locRegistry));
        Assert.assertTrue(locVariant.isRawFieldPresent("nullable"));
        Assert.assertTrue(AIsVariantSmartDataObjects.fromData(locIdentity, Map.of("name", "new"), locRegistry).isTyped());
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsVariantSmartDataObjects.fromData(locIdentity, Map.of("unknown", "invalid"), locRegistry));
    }

    @AIaDataObjectJsonSchema(schemaId="test.graph", schemaVersion=1)
    interface Graph extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="left") AIiVariantDataObject getLeft();
        @AIaDataObjectField(dataFieldName="right") AIiVariantDataObject getRight();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Graph.class})
    public static class GraphSDO extends AIcTypedSmartDataObject<GraphSDO, GraphProxy> implements Graph {
        private final GraphProxy proxy = new GraphProxy(this);
        @Override public GraphProxy getReadOnlyProxy() { return proxy; }
        public AIiVariantDataObject getLeft() { return (AIiVariantDataObject) get_EffectiveField("Left"); }
        public AIiVariantDataObject getRight() { return (AIiVariantDataObject) get_EffectiveField("Right"); }
    }
    public static class GraphProxy extends AIcSmartDataObjectProxy<GraphSDO> {
        GraphProxy(GraphSDO aSource) { super(aSource); }
    }
    @Test
    public void testGraphMaterialization() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().build();
        var locIdentity = new AIcdDataObjectSchemaIdentity("test.graph", 1, "");
        var locRoot = AIsVariantSmartDataObjects.create(locIdentity, null, null);
        var locChild = AIsVariantSmartDataObjects.create(locIdentity, null, null);
        locRoot.setField("left", locChild);
        locRoot.setField("right", locChild);
        locChild.setField("left", locRoot);
        locChild.setField("right", locChild);
        locRegistry.register(GraphSDO.class);
        var locResult = AIsVariantSmartDataObjects.materialize(locRoot, locRegistry);
        var locTyped = (GraphSDO) locResult.getTypedObject();
        Assert.assertSame(locTyped.getLeft(), locTyped.getRight());
        var locNested = (AIiVariantSmartDataObject) locTyped.getLeft();
        Assert.assertSame(((GraphSDO) locNested.getTypedObject()).getLeft(), locResult);
        Assert.assertSame(((GraphSDO) locNested.getTypedObject()).getRight(), locNested);
        Assert.assertFalse(locRoot.isTyped());
        Assert.assertSame(locRoot.getRawValue("left"), locChild);
        var locDecoded = AIsVariantSmartDataObjects.fromData(locIdentity, AIsSmartDataObjectDataTree.toGraphData(locRoot, locRegistry), locRegistry);
        var locDecodedTyped = (GraphSDO) locDecoded.getTypedObject();
        Assert.assertSame(locDecodedTyped.getLeft(), locDecodedTyped.getRight());
        Assert.assertSame(((GraphSDO) ((AIiVariantSmartDataObject) locDecodedTyped.getLeft()).getTypedObject()).getLeft(), locDecoded);
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsSmartDataObjectDataTree.toData(locResult, locRegistry));
    }

    @Test
    public void testOperationVisibility() {
        for (var locKind : AInUnmarshallingDynamicSchemaHandlingKind.values()) {
            var locRegistry = AIcSmartDataObjectBindingRegistry.builder().build();
            var locUnmarshaller = AIiSmartDataObjectUnmarshaller.withDynamicSchemaHandling((aText, aContract, aRegistry) -> {
                locRegistry.register(CustomerSDO.class);
                return aRegistry.getBinding(CustomerSDO.class) == null ? null : new CustomerSDO();
            });
            var locResult = locKind == AInUnmarshallingDynamicSchemaHandlingKind.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION
                    ? locUnmarshaller.unmarshal("", Customer.class, locRegistry)
                    : locUnmarshaller.unmarshal("", Customer.class, locRegistry, locKind);
            Assert.assertEquals(locResult != null, locKind == AInUnmarshallingDynamicSchemaHandlingKind.SCHEMA_BINDING_ALWAYS_FRESH);
        }
    }
}
