package eu.algites.lib.diagnostic.catalog;

import java.util.*;
import java.lang.reflect.Proxy;
import eu.algites.lib.common.list.AIiBoundedList;
import org.testng.annotations.Test;
import org.testng.annotations.DataProvider;
import static org.testng.Assert.*;

public class AItcDiagnosticCatalogTest {
    private static <T> T contract(Class<T> aType, Map<String, Object> aValues) {
        return aType.cast(Proxy.newProxyInstance(aType.getClassLoader(), new Class<?>[]{aType},
            (aProxy, aMethod, aArgs) -> aValues.get(aMethod.getName())));
    }
    @SuppressWarnings("unchecked")
    private static <T> AIiBoundedList<T> list(List<T> aValues) {
        return (AIiBoundedList<T>) Proxy.newProxyInstance(AIiBoundedList.class.getClassLoader(), new Class<?>[]{AIiBoundedList.class},
            (aProxy, aMethod, aArgs) -> aMethod.invoke(aValues, aArgs));
    }
    private static AIigDiagnosticInformationParameterDefinition_1 param(String aName, AIngDiagnosticInformationParameterType_1 aType) {
        return contract(AIigDiagnosticInformationParameterDefinition_1.class, Map.of("getId", aName, "getType", aType));
    }
    private static AIigDiagnosticInformationDefinition_1 item(String aMessage, String aHint, List<AIigDiagnosticInformationParameterDefinition_1> aParams) {
        var locFields = new HashMap<String, Object>();
        locFields.put("getLifecycleStatus", AIngLifecycleStatus_1.ACTIVE); locFields.put("getId", "item"); locFields.put("getMessage", aMessage); locFields.put("getHint", aHint);
        locFields.put("getParametersList", list(aParams));
        return contract(AIigDiagnosticInformationDefinition_1.class, locFields);
    }
    private static AIigDiagnosticCatalog_1 catalog(List<AIigDiagnosticInformationDefinition_1> aItems) {
        return contract(AIigDiagnosticCatalog_1.class, Map.of("getId", "test", "getDefinitionsList", list(aItems)));
    }
    private static List<AIigDiagnosticInformationParameterDefinition_1> params(AIngDiagnosticInformationParameterType_1 aKind) {
        return List.of(param("Name", AIngDiagnosticInformationParameterType_1.STRING), param("Count", aKind));
    }
    private static AIcDiagnosticCatalog runtime(String aMessage, String aHint, AIngDiagnosticInformationParameterType_1 aKind) {
        return new AIcDiagnosticCatalog(catalog(List.of(item(aMessage, aHint, params(aKind)))));
    }
    @Test public void renderAndSnapshot() {
        var locRuntime = runtime("{{{Name}}}: {Count}", "Use {Name}", AIngDiagnosticInformationParameterType_1.INTEGER);
        var locValues = new HashMap<String,Object>(Map.of("Name", "$1{Count}", "Count", 3));
        var locResult = locRuntime.create("item", locValues);
        locValues.put("Count", 5);
        assertEquals(locResult.message(), "{$1{Count}}: 3");
        assertEquals(locResult.hint(), "Use $1{Count}");
        assertEquals(locResult.parameters().get("Count"), 3);
        expectThrows(UnsupportedOperationException.class, () -> locResult.parameters().put("Count", 4));
    }
    @DataProvider public Object[][] invalidValues() {
        var locNull = new HashMap<String,Object>(); locNull.put("Name", null); locNull.put("Count", 1);
        return new Object[][]{{Map.of("Name","a")},{Map.of("Name","a","Count",true)}, {Map.of("Name","a","Count",1.2)}, {Map.of("Name","a","Count",1,"Extra",0)}, {locNull}};
    }
    @Test(dataProvider="invalidValues") public void invalidValues(Map<String,?> aValues) {
        assertTrue(expectThrows(IllegalArgumentException.class, () -> runtime("{Name}: {Count}", null, AIngDiagnosticInformationParameterType_1.INTEGER).create("item", aValues)).getMessage().contains("Hint:"));
    }
    @DataProvider public Object[][] invalidTemplates() { return new Object[][]{{"{Unknown}"},{"{Name"},{"Name}"},{"{Name!r}"}}; }
    @Test(dataProvider="invalidTemplates") public void invalidTemplate(String aMessage) {
        expectThrows(IllegalArgumentException.class, () -> runtime(aMessage, null, AIngDiagnosticInformationParameterType_1.INTEGER));
    }
    @Test public void duplicateIds() {
        var locItem = item("{Name}", null, params(AIngDiagnosticInformationParameterType_1.INTEGER));
        expectThrows(IllegalArgumentException.class, () -> new AIcDiagnosticCatalog(catalog(List.of(locItem,locItem))));
        var locParam = param("Name", AIngDiagnosticInformationParameterType_1.STRING);
        expectThrows(IllegalArgumentException.class, () -> new AIcDiagnosticCatalog(catalog(List.of(item("{Name}",null,List.of(locParam,locParam))))));
    }
    @Test public void optionalHintAndUnknownItem() {
        var locRuntime = runtime("{Name}: {Count}", null, AIngDiagnosticInformationParameterType_1.INTEGER);
        assertNull(locRuntime.create("item", Map.of("Name","a","Count",1)).hint());
        var locMissing = locRuntime.create("missing", Map.of("Count", 7));
        assertEquals(locMissing.definitionId(), "missing");
        assertEquals(locMissing.parameters(), Map.of("Count", 7));
        assertEquals(locMissing.message(), "*** catalog " + locMissing.catalogId() + " does not contain the diagnostic item definition for code missing ***");
        assertNull(locMissing.hint());
    }
    @DataProvider public Object[][] types() { return new Object[][]{{AIngDiagnosticInformationParameterType_1.BOOLEAN,true,"true"},{AIngDiagnosticInformationParameterType_1.NUMBER,1.25,"1.25"},{AIngDiagnosticInformationParameterType_1.NUMBER,2,"2"}}; }
    @Test(dataProvider="types") public void types(AIngDiagnosticInformationParameterType_1 aKind,Object aValue,String aExpected) {
        assertEquals(runtime("{Name}: {Count}",null,aKind).create("item",Map.of("Name","a","Count",aValue)).message(),"a: "+aExpected);
    }
    @eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory(providerId = "algites-default", categories = {"defs-warning", "defs-error"})
    public static final class AIcTestFactory implements AIiDiagnosticCatalogProviderFactory {
        public Class<AIiDiagnosticCatalog> getImplementationInterfaceType() { return AIiDiagnosticCatalog.class; }
        public Class<eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext> getContextInterfaceType() {
            return eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext.class;
        }
        public AIiDiagnosticCatalog createInstance(String aCategory, eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext aContext) {
            return new AIcDiagnosticCatalog(contract(AIigDiagnosticCatalog_1.class, Map.of("getId", aCategory,
                "getDefinitionsList", list(List.of(item("{Name}: {Count}", null, params(AIngDiagnosticInformationParameterType_1.INTEGER)))))));
        }
    }
    @Test public void cpDiscoveryCategories() throws Exception {
        var locRoot = java.nio.file.Files.createTempDirectory("diagnostic-catalog-test");
        var locService = locRoot.resolve("META-INF/services/eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory");
        java.nio.file.Files.createDirectories(locService.getParent());
        java.nio.file.Files.writeString(locService, AIcTestFactory.class.getName() + "\n");
        try (var locLoader = new java.net.URLClassLoader(new java.net.URL[]{locRoot.toUri().toURL()}, getClass().getClassLoader())) {
            var locRegistry = new eu.algites.lib.factory.cpdiscovery.impl.standard.AIcCategoryProviderRegistry();
            locRegistry.registerClassLoaderFactories(locLoader);
            for (var locCategory : List.of("defs-warning", "defs-error")) {
                var locCatalog = locRegistry.getInstance(AIiDiagnosticCatalogProviderFactory.class, locCategory, "algites-default", null);
                var locResult = locCatalog.create("item", Map.of("Name", "a", "Count", 1));
                assertEquals(locResult.catalogId(), locCategory);
                assertEquals(locResult.definitionId(), "item");
            }
            expectThrows(eu.algites.lib.factory.cpdiscovery.AIxCategoryProviderUnavailableException.class,
                () -> locRegistry.getInstance(AIiDiagnosticCatalogProviderFactory.class, "defs-info", "algites-default", null));
        } finally {
            java.nio.file.Files.deleteIfExists(locService);
            java.nio.file.Files.deleteIfExists(locService.getParent());
            java.nio.file.Files.deleteIfExists(locService.getParent().getParent());
            java.nio.file.Files.deleteIfExists(locRoot);
        }
    }
    @Test public void definitionLookupSnapshot() {
        var locCatalog = new eu.algites.lib.diagnostic.catalog.impl.AIcgdDiagnosticCatalog_1();
        locCatalog.setId("test");
        var locItem = new eu.algites.lib.diagnostic.catalog.impl.AIcgdDiagnosticInformationDefinition_1();
        locItem.setId("first");
        locItem.setMessage("First");
        locItem.setLifecycleStatus(AIngLifecycleStatus_1.ACTIVE);
        locItem.setNotice("Original notice");
        locItem.setIntroducedInVersion("1.0");
        locItem.getReplacedByDefinitionIdsList().add("successor");
        var locParam = new eu.algites.lib.diagnostic.catalog.impl.AIcgdDiagnosticInformationParameterDefinition_1();
        locParam.setId("Name");
        locParam.setType(AIngDiagnosticInformationParameterType_1.STRING);
        locParam.setDescription("Original description");
        locItem.getParametersList().add(locParam);
        locCatalog.getDefinitionsList().add(locItem);
        var locSecond = new eu.algites.lib.diagnostic.catalog.impl.AIcgdDiagnosticInformationDefinition_1();
        locSecond.setId("second");
        locSecond.setMessage("Second");
        locSecond.setLifecycleStatus(AIngLifecycleStatus_1.RETIRED);
        locCatalog.getDefinitionsList().add(locSecond);
        var locRuntime = new AIcDiagnosticCatalog(locCatalog);
        var locRead = locRuntime.getDefinition("first");
        assertSame(locRead, locRuntime.getDefinitions().get(0));
        assertEquals(locRuntime.getDefinitions().stream().map(AIigDiagnosticInformationDefinition_1::getId).toList(), List.of("first", "second"));
        assertNull(locRuntime.getDefinition("missing"));
        assertEquals(locRuntime.getDefinition("second").getLifecycleStatus(), AIngLifecycleStatus_1.RETIRED);
        locItem.setNotice("Changed");
        locItem.setMessage("Changed");
        locParam.setDescription("Changed");
        locItem.getReplacedByDefinitionIdsList().clear();
        locCatalog.getDefinitionsList().clear();
        assertEquals(locRead.getNotice(), "Original notice");
        assertEquals(locRead.getIntroducedInVersion(), "1.0");
        assertEquals(locRead.getParametersList().get(0).getDescription(), "Original description");
        assertEquals(locRead.getReplacedByDefinitionIdsList().get(0), "successor");
        assertEquals(locRuntime.create("first", Map.of("Name", "a")).message(), "First");
        expectThrows(UnsupportedOperationException.class, () -> locRuntime.getDefinitions().clear());
        expectThrows(UnsupportedOperationException.class, () -> locRead.getReplacedByDefinitionIdsList().clear());
        assertTrue(new AIcDiagnosticCatalog(locCatalog).getDefinitions().isEmpty());
    }
}
