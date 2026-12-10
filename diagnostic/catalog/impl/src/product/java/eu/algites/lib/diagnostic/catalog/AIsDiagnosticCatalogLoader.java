package eu.algites.lib.diagnostic.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.core.JsonParser;
import eu.algites.lib.diagnostic.catalog.impl.*;
import java.io.IOException;
import java.net.URL;
import java.util.Set;

/** Loads a catalog from an explicitly selected product resource. */
public final class AIsDiagnosticCatalogLoader {
    private AIsDiagnosticCatalogLoader() {}
    private static final ObjectMapper MAPPER = new ObjectMapper(new YAMLFactory()
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION));

    public static AIiDiagnosticCatalog load(URL aResource, String aCategory) {
        if (aResource == null) throw new IllegalArgumentException("Missing catalog resource for " + aCategory);
        try (var locStream = aResource.openStream()) {
            var locRoot = MAPPER.readTree(locStream);
            fields(locRoot, Set.of("Id", "Definitions"));
            var locCatalog = new AIcgdDiagnosticCatalog_1();
            locCatalog.setId(text(locRoot, "Id", true));
            if (!aCategory.equals(locCatalog.getId())) throw new IllegalArgumentException("Catalog ID does not match category " + aCategory);
            for (var locNode : array(locRoot, "Definitions")) {
                fields(locNode, Set.of("Id", "Message", "Hint", "DocumentationUrl", "Parameters"));
                var locDefinition = new AIcgdDiagnosticInformationDefinition_1();
                locDefinition.setId(text(locNode, "Id", true));
                locDefinition.setMessage(text(locNode, "Message", true));
                if (locNode.has("Hint")) locDefinition.setHint(text(locNode, "Hint", true));
                if (locNode.has("DocumentationUrl")) locDefinition.setDocumentationUrl(text(locNode, "DocumentationUrl", true));
                for (var locParam : array(locNode, "Parameters")) {
                    fields(locParam, Set.of("Id", "Type", "Description"));
                    var locParameter = new AIcgdDiagnosticInformationParameterDefinition_1();
                    locParameter.setId(text(locParam, "Id", true));
                    locParameter.setType(AIngDiagnosticInformationParameterType_1.valueOf(text(locParam, "Type", true)));
                    if (locParam.has("Description")) locParameter.setDescription(text(locParam, "Description", true));
                    locDefinition.getParametersList().add(locParameter);
                }
                locCatalog.getDefinitionsList().add(locDefinition);
            }
            return new AIcDiagnosticCatalog(locCatalog.getReadOnlyProxy());
        } catch (IOException | RuntimeException aError) {
            throw new IllegalArgumentException("Cannot load diagnostic catalog " + aCategory + " from " + aResource, aError);
        }
    }
    private static void fields(JsonNode aNode, Set<String> aAllowed) {
        if (aNode == null || !aNode.isObject()) throw new IllegalArgumentException("Expected catalog mapping");
        aNode.fieldNames().forEachRemaining(aName -> {
            if (!aAllowed.contains(aName)) throw new IllegalArgumentException("Unknown catalog field " + aName);
        });
    }
    private static String text(JsonNode aNode, String aName, boolean aRequired) {
        var locValue = aNode.get(aName);
        if (locValue == null && !aRequired) return null;
        if (locValue == null || !locValue.isTextual()) throw new IllegalArgumentException("Expected string " + aName);
        return locValue.textValue();
    }
    private static Iterable<JsonNode> array(JsonNode aNode, String aName) {
        var locValue = aNode.get(aName);
        if (locValue == null) return java.util.List.of();
        if (!locValue.isArray()) throw new IllegalArgumentException("Expected array " + aName);
        return locValue;
    }
}
