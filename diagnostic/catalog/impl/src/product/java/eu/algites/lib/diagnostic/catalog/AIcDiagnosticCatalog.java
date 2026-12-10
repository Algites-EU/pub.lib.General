package eu.algites.lib.diagnostic.catalog;

import java.util.*;
import java.util.regex.*;
import java.math.*;

/** Validated immutable catalog snapshot; independent of logging and severity. */
public final class AIcDiagnosticCatalog implements AIiDiagnosticCatalog {
    private static final Pattern TOKEN = Pattern.compile("\\{\\{|\\}\\}|\\{([A-Za-z_][A-Za-z0-9_]*)\\}|[{}]");
    private static final Pattern ID = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private record Item(String message, String hint, String url, Map<String, AIngDiagnosticInformationParameterType_1> types) {}
    private final String id;
    private final Map<String, Item> items;

    private static IllegalArgumentException fail(String aMessage) {
        return new IllegalArgumentException(aMessage + ". Hint: check the catalog definition and supplied parameter names and types.");
    }
    private static boolean empty(String aValue) { return aValue == null || aValue.isEmpty(); }
    private static String render(String aText, Map<String, String> aValues) {
        if (aText == null) return null;
        var locMatcher = TOKEN.matcher(aText);
        var locResult = new StringBuilder();
        while (locMatcher.find()) {
            String locToken = locMatcher.group();
            String locName = locMatcher.group(1);
            String locValue;
            if (locToken.equals("{{") || locToken.equals("}}")) locValue = locToken.substring(0, 1);
            else {
                if (locName == null || !aValues.containsKey(locName)) throw fail("Invalid or undeclared placeholder " + locToken);
                locValue = aValues.get(locName);
            }
            locMatcher.appendReplacement(locResult, Matcher.quoteReplacement(locValue));
        }
        return locMatcher.appendTail(locResult).toString();
    }
    private static String value(AIngDiagnosticInformationParameterType_1 aKind, Object aValue) {
        if (aKind == AIngDiagnosticInformationParameterType_1.STRING && aValue instanceof String locString) return locString;
        if (aKind == AIngDiagnosticInformationParameterType_1.BOOLEAN && aValue instanceof Boolean locBoolean) return locBoolean.toString();
        if (aKind == AIngDiagnosticInformationParameterType_1.INTEGER || aKind == AIngDiagnosticInformationParameterType_1.NUMBER) {
            if (aValue instanceof Byte || aValue instanceof Short || aValue instanceof Integer || aValue instanceof Long || aValue instanceof BigInteger) return aValue.toString();
        }
        if (aKind == AIngDiagnosticInformationParameterType_1.NUMBER && aValue instanceof Double locDouble && Double.isFinite(locDouble)) return BigDecimal.valueOf(locDouble).toPlainString();
        throw fail("Invalid parameter value for " + aKind);
    }
    public AIcDiagnosticCatalog(AIigDiagnosticCatalog_1 aCatalog) {
        id = aCatalog.getId();
        if (empty(id)) throw fail("Missing catalog ID");
        var locItems = new LinkedHashMap<String, Item>();
        for (var locItem : aCatalog.getDefinitionsList()) {
            var locId = locItem.getId();
            var locMessage = locItem.getMessage();
            var locHint = locItem.getHint();
            if (empty(locId) || locItems.containsKey(locId) || empty(locMessage) || "".equals(locHint)) throw fail("Invalid or duplicate diagnostic information definition " + locId);
            var locTypes = new LinkedHashMap<String, AIngDiagnosticInformationParameterType_1>();
            var locDummy = new HashMap<String, String>();
            for (var locParam : locItem.getParametersList()) {
                var locName = locParam.getId();
                var locKind = locParam.getType();
                if (empty(locName) || !ID.matcher(locName).matches() || locTypes.containsKey(locName) || locKind == null) throw fail("Invalid or duplicate parameter " + locName);
                locTypes.put(locName, locKind);
                locDummy.put(locName, "");
            }
            render(locMessage, locDummy);
            render(locHint, locDummy);
            locItems.put(locId, new Item(locMessage, locHint, locItem.getDocumentationUrl(), Map.copyOf(locTypes)));
        }
        items = Map.copyOf(locItems);
    }
    @Override public AIcdDiagnosticInformation create(String aDefinitionId, Map<String, ?> aParameters) {
        var locItem = items.get(aDefinitionId);
        if (locItem == null) throw fail("Unknown diagnostic information definition " + aDefinitionId);
        var locValues = new LinkedHashMap<String, Object>(aParameters);
        if (!locValues.keySet().equals(locItem.types().keySet())) throw fail("Parameter names do not match declaration");
        var locRendered = new HashMap<String, String>();
        locValues.forEach((locName, locValue) -> locRendered.put(locName, value(locItem.types().get(locName), locValue)));
        return new AIcdDiagnosticInformation(id, aDefinitionId, locValues, render(locItem.message(), locRendered), render(locItem.hint(), locRendered), locItem.url());
    }
}
