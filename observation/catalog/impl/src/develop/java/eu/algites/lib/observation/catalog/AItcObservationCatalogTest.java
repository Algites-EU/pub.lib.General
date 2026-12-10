package eu.algites.lib.observation.catalog;

import java.util.*;
import java.lang.reflect.Proxy;
import eu.algites.lib.common.list.AIiBoundedList;
import org.testng.annotations.Test;
import org.testng.annotations.DataProvider;
import static org.testng.Assert.*;

public class AItcObservationCatalogTest {
    private static <T> T contract(Class<T> aType, Map<String, Object> aValues) {
        return aType.cast(Proxy.newProxyInstance(aType.getClassLoader(), new Class<?>[]{aType},
            (aProxy, aMethod, aArgs) -> aValues.get(aMethod.getName())));
    }
    @SuppressWarnings("unchecked")
    private static <T> AIiBoundedList<T> list(List<T> aValues) {
        return (AIiBoundedList<T>) Proxy.newProxyInstance(AIiBoundedList.class.getClassLoader(), new Class<?>[]{AIiBoundedList.class},
            (aProxy, aMethod, aArgs) -> aMethod.invoke(aValues, aArgs));
    }
    private static AIigObservationParameterDefinition_1 param(String aName, AIngObservationParameterType_1 aType) {
        return contract(AIigObservationParameterDefinition_1.class, Map.of("getId", aName, "getType", aType));
    }
    private static AIigObservationCatalogItem_1 item(String aMessage, String aHint, List<AIigObservationParameterDefinition_1> aParams) {
        var locFields = new HashMap<String, Object>();
        locFields.put("getId", "item"); locFields.put("getMessage", aMessage); locFields.put("getHint", aHint);
        locFields.put("getParametersList", list(aParams));
        return contract(AIigObservationCatalogItem_1.class, locFields);
    }
    private static AIigObservationCatalog_1 catalog(List<AIigObservationCatalogItem_1> aItems) {
        return contract(AIigObservationCatalog_1.class, Map.of("getId", "test", "getItemsList", list(aItems)));
    }
    private static List<AIigObservationParameterDefinition_1> params(AIngObservationParameterType_1 aKind) {
        return List.of(param("Name", AIngObservationParameterType_1.STRING), param("Count", aKind));
    }
    private static AIcObservationCatalog runtime(String aMessage, String aHint, AIngObservationParameterType_1 aKind) {
        return new AIcObservationCatalog(catalog(List.of(item(aMessage, aHint, params(aKind)))));
    }
    @Test public void renderAndSnapshot() {
        var locRuntime = runtime("{{{Name}}}: {Count}", "Use {Name}", AIngObservationParameterType_1.INTEGER);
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
        assertTrue(expectThrows(IllegalArgumentException.class, () -> runtime("{Name}: {Count}", null, AIngObservationParameterType_1.INTEGER).create("item", aValues)).getMessage().contains("Hint:"));
    }
    @DataProvider public Object[][] invalidTemplates() { return new Object[][]{{"{Unknown}"},{"{Name"},{"Name}"},{"{Name!r}"}}; }
    @Test(dataProvider="invalidTemplates") public void invalidTemplate(String aMessage) {
        expectThrows(IllegalArgumentException.class, () -> runtime(aMessage, null, AIngObservationParameterType_1.INTEGER));
    }
    @Test public void duplicateIds() {
        var locItem = item("{Name}", null, params(AIngObservationParameterType_1.INTEGER));
        expectThrows(IllegalArgumentException.class, () -> new AIcObservationCatalog(catalog(List.of(locItem,locItem))));
        var locParam = param("Name", AIngObservationParameterType_1.STRING);
        expectThrows(IllegalArgumentException.class, () -> new AIcObservationCatalog(catalog(List.of(item("{Name}",null,List.of(locParam,locParam))))));
    }
    @Test public void optionalHintAndUnknownItem() {
        var locRuntime = runtime("{Name}: {Count}", null, AIngObservationParameterType_1.INTEGER);
        assertNull(locRuntime.create("item", Map.of("Name","a","Count",1)).hint());
        expectThrows(IllegalArgumentException.class, () -> locRuntime.create("missing", Map.of()));
    }
    @DataProvider public Object[][] types() { return new Object[][]{{AIngObservationParameterType_1.BOOLEAN,true,"true"},{AIngObservationParameterType_1.NUMBER,1.25,"1.25"},{AIngObservationParameterType_1.NUMBER,2,"2"}}; }
    @Test(dataProvider="types") public void types(AIngObservationParameterType_1 aKind,Object aValue,String aExpected) {
        assertEquals(runtime("{Name}: {Count}",null,aKind).create("item",Map.of("Name","a","Count",aValue)).message(),"a: "+aExpected);
    }
}
