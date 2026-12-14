package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.data.dataobject.*;
import eu.algites.lib.data.smartdataobject.impl.common.*;
import eu.algites.lib.factory.cpdiscovery.*;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import org.testng.Assert;
import org.testng.annotations.Test;

/** JSON defaults use normal SDO deserialization and one cached read-only value. */
public final class AItcFieldDefaultJsonValueFactoryTest {
    public interface Settings extends AIiDataObject {
        @AIaDataObjectField(dataFieldName = "Name") String getName();
        @AIaDataObjectField(dataFieldName = "Enabled") Boolean getEnabled();
        @AIaDataObjectField(dataFieldName = "Nested") Nested getNested();
    }
    public interface Nested extends AIiDataObject {
        @AIaDataObjectField(dataFieldName = "Count") Integer getCount();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts = {Nested.class})
    public static final class NestedSdo extends AIcTypedSmartDataObject<NestedSdo, NestedSdo.Proxy>
            implements Nested {
        private final Proxy proxy = new Proxy(this);
        @Override public Proxy getReadOnlyProxy() { return proxy; }
        @Override public Integer getCount() { return (Integer) get_EffectiveField("Count"); }
        public static final class Proxy extends AIcSmartDataObjectProxy<NestedSdo> implements Nested {
            public Proxy(NestedSdo aSource) { super(aSource); }
            @Override public Integer getCount() { return (Integer) getReadOnlyEffectiveField("Count"); }
        }
    }
    @AIaSmartDataObjectImplementationBinding(readContracts = {Settings.class})
    public static final class SettingsSdo extends AIcTypedSmartDataObject<SettingsSdo, SettingsSdo.Proxy>
            implements Settings {
        private final Proxy proxy = new Proxy(this);
        @Override public Proxy getReadOnlyProxy() { return proxy; }
        @Override public String getName() { return (String) get_EffectiveField("Name"); }
        @Override public Boolean getEnabled() { return (Boolean) get_EffectiveField("Enabled"); }
        @Override public Nested getNested() { return (Nested) get_EffectiveField("Nested"); }
        public void setName(String aName) { set_RawField("Name", aName); }
        public static final class Proxy extends AIcSmartDataObjectProxy<SettingsSdo> implements Settings {
            public Proxy(SettingsSdo aSource) { super(aSource); }
            @Override public String getName() { return (String) getReadOnlyEffectiveField("Name"); }
            @Override public Boolean getEnabled() { return (Boolean) getReadOnlyEffectiveField("Enabled"); }
            @Override public Nested getNested() { return (Nested) getReadOnlyEffectiveField("Nested"); }
        }
    }

    @AIaCategoryProviderFactory(providerId = "json-default-test", categories = {"default"})
    public static final class TestBindings implements AIiFieldDefaultDeserializationBindingRegistryFactory {
        @Override public Class<AIiSmartDataObjectBindingRegistry> getImplementationInterfaceType() {
            return AIiSmartDataObjectBindingRegistry.class;
        }
        @Override public Class<AIiFieldDefaultValueFactoryContext> getContextInterfaceType() {
            return AIiFieldDefaultValueFactoryContext.class;
        }
        @Override public AIiSmartDataObjectBindingRegistry createInstance(
                String aCategory, AIiFieldDefaultValueFactoryContext aContext) {
            Assert.assertEquals(aContext.getExpectedType(), Settings.class);
            if ("{}".equals(aContext.getDefaultArguments()[0]))
                AIsSmartDataObjectMetadataRegistry.forType(CyclicHolder.class);
            return AIcSmartDataObjectBindingRegistry.builder()
                    .register(SettingsSdo.class).register(NestedSdo.class).build();
        }
    }

    private static final String JSON = "{\"Name\":\"Standard\",\"Enabled\":true,\"Nested\":{\"Count\":3}}";
    public static class Holder extends AIcTypedSmartDataObject {
        @AIaDataObjectField
        @AIaDataObjectFieldDefault(kind = AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
                defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                        factoryInterface = AIiFieldDefaultJsonValueFactory.class, factoryCategory = "json"),
                defaultArguments = {JSON})
        public Settings getSettings() { return (Settings) get_EffectiveField("Settings"); }
    }
    public static class GeneralHolder extends AIcTypedSmartDataObject {
        @AIaDataObjectField
        @AIaDataObjectFieldDefault(defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                factoryInterface = AIiFieldDefaultValueDeserializationFactory.class, factoryCategory = "json"),
                defaultArguments = {JSON})
        public Settings getSettings() { return (Settings) get_EffectiveField("Settings"); }
    }
    public static class InvalidHolder extends AIcTypedSmartDataObject {
        @AIaDataObjectField
        @AIaDataObjectFieldDefault(defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                factoryInterface = AIiFieldDefaultJsonValueFactory.class, factoryCategory = "json"),
                defaultArguments = {"{\"Unknown\":1}"})
        public Settings getSettings() { return (Settings) get_EffectiveField("Settings"); }
    }

    public static class CyclicHolder extends AIcTypedSmartDataObject {
        @AIaDataObjectField
        @AIaDataObjectFieldDefault(defaultValueFactory = @AIaCategoryProviderFactoryDefinition(
                factoryInterface = AIiFieldDefaultJsonValueFactory.class, factoryCategory = "json"),
                defaultArguments = {"{}"})
        public Settings getSettings() { return (Settings) get_EffectiveField("Settings"); }
    }

    @Test public void testResolvedDefaultThroughDiscovery() throws Exception {
        Path locRoot = Files.createTempDirectory("sdo-default-bindings-");
        Path locServices = locRoot.resolve("META-INF/services/" + AIiCategoryProviderFactory.class.getName());
        Files.createDirectories(locServices.getParent());
        Files.writeString(locServices, TestBindings.class.getName() + "\n");
        var locDiscovery = AIsCategoryProviderDiscovery.getRegistry();
        try (var locLoader = new URLClassLoader(new java.net.URL[]{locRoot.toUri().toURL()}, getClass().getClassLoader())) {
            locDiscovery.registerClassLoaderFactories(locLoader);
            try {
                for (int locAttempt = 0; locAttempt < 2; locAttempt++) {
                    var locError = Assert.expectThrows(IllegalArgumentException.class,
                            () -> AIsSmartDataObjectMetadataRegistry.forType(CyclicHolder.class));
                    Throwable locCause = locError;
                    while (locCause != null && (locCause.getMessage() == null
                            || !locCause.getMessage().contains("Cyclic SDO metadata initialization")))
                        locCause = locCause.getCause();
                    Assert.assertNotNull(locCause);
                }
                var locField = AIsSmartDataObjectMetadataRegistry.forType(Holder.class).getField("Settings");
                Settings locDefault = (Settings) locField.getDefault().getValue();
                Assert.assertEquals(locDefault.getName(), "Standard");
                Assert.assertEquals(locDefault.getEnabled(), Boolean.TRUE);
                Assert.assertEquals(locDefault.getNested().getCount(), Integer.valueOf(3));
                Assert.assertTrue(locDefault instanceof SettingsSdo.Proxy);
                Assert.assertTrue(locDefault.getNested() instanceof NestedSdo.Proxy);
                Assert.assertSame(new Holder().getSettings(), locDefault);
                Assert.assertSame(new Holder().getSettings(), locDefault);
                Assert.assertFalse(new Holder().isRawFieldPresent("Settings"));
                var locGeneral = AIsSmartDataObjectMetadataRegistry.forType(GeneralHolder.class).getField("Settings");
                Assert.assertEquals(((Settings) locGeneral.getDefault().getValue()).getName(), "Standard");
                Assert.assertNull(new GeneralHolder().getSettings());
                Assert.expectThrows(IllegalArgumentException.class,
                        () -> AIsSmartDataObjectMetadataRegistry.forType(InvalidHolder.class));
                var locFactory = new AIcFieldDefaultJsonValueFactory();
                for (String locText : new String[]{"{", "[]", "null", "{\"Name\":\"a\",\"Name\":\"b\"}"}) {
                    Assert.expectThrows(IllegalArgumentException.class, () -> locFactory.createInstance("json",
                            new AIcFieldDefaultValueFactoryContext(Settings.class, new String[]{locText})));
                }
            } finally {
                locDiscovery.unregisterClassLoaderFactories(locLoader);
            }
            Assert.expectThrows(AIxCategoryProviderUnavailableException.class,
                    () -> new AIcFieldDefaultJsonValueFactory().createInstance("json",
                            new AIcFieldDefaultValueFactoryContext(Settings.class, new String[]{JSON})));
        } finally {
            try (var locEntries = Files.walk(locRoot)) {
                for (Path locPath : locEntries.sorted(Comparator.reverseOrder()).toList()) Files.delete(locPath);
            }
        }
    }
}
