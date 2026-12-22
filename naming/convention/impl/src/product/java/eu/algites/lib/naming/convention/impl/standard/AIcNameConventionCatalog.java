package eu.algites.lib.naming.convention.impl.standard;

import eu.algites.lib.naming.convention.AIiNameComponentValue;
import eu.algites.lib.naming.convention.AIcdNameParseResult;
import eu.algites.lib.naming.convention.AIcNamingException;
import static eu.algites.lib.naming.convention.AIsNamingDiagnosticIds.*;
import static eu.algites.lib.naming.convention.AIsNamingDiagnostics.*;
import eu.algites.lib.naming.convention.AIcdSingleNameComponentValue;
import eu.algites.lib.naming.convention.AIcdMultipleNameComponentValue;


import eu.algites.lib.naming.convention.AIiNameConventionCatalog;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Resolves YAML naming fragments, matches complete file names and converts names without generator-specific rules. */
public final class AIcNameConventionCatalog implements AIiNameConventionCatalog {
    private static final ObjectMapper MAPPER = new ObjectMapper(new YAMLFactory());
    private static final Pattern CAPTURE = Pattern.compile("\\(\\?<([A-Za-z][A-Za-z0-9_]*)>");
    private static final Pattern CAMEL_BOUNDARY = Pattern.compile("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])");
    private final JsonNode document;
    private final String catalogSource;
    private final Map<String, String> profileFamilies = new LinkedHashMap<>();
    private final Map<String, List<CompiledBranch>> filePatterns = new LinkedHashMap<>();
    private final Map<String, JsonNode> generatedMethodProfiles = new LinkedHashMap<>();
    private final Map<String, JsonNode> profiles = new LinkedHashMap<>();
    private final Map<String, JsonNode> variableConventions = new LinkedHashMap<>();

    private final Map<String, String> applicationRoleBindings;
    private final String generatedMethodProfile;

    /**
 * One recognized filename and its extracted named capture values.
 * @param conventionName name of the matching naming convention
 * @param variables values extracted from named captures in the matched name
 */
    public record AIcdNameMatch(String conventionName, Map<String, AIiNameComponentValue> variables) {
        public AIcdNameMatch { variables = Map.copyOf(variables); }
    }

    /**
     * Converts the XSD-compatible YAML wrapper/array representation into fast,
     * internally indexed maps. A duplicate name or kind is always rejected.
     * The serialized input and its XML/JSON/YAML schema remain unchanged.
     */
    private static JsonNode normalizedDocument(JsonNode aRaw) {
        if (aRaw == null || !aRaw.isObject()) throw error(INVALID_CATALOG_DOCUMENT, "catalogSource", "<in-memory>", "actualType", aRaw == null ? "null" : aRaw.getNodeType());
        var locDoc = (com.fasterxml.jackson.databind.node.ObjectNode) aRaw.deepCopy();
        Map<String, String> locCollections = Map.of(
                "VariableConventions", "VariableConvention",
                "NameFragments", "NameFragment", "NameCompositions", "NameComposition");
        locCollections.forEach((section, entry) -> normalizeCollection(locDoc, section, entry, section.equals("NameCompositions") ? "NameCompositionId" : "name"));
        locDoc.fields().forEachRemaining(family -> {
            if (family.getKey().equals("NameConventions")) return;
            if (!(family.getValue() instanceof com.fasterxml.jackson.databind.node.ObjectNode locFamily)) return;
            normalizeCollection(locFamily, "NameConventions", "NameConvention", "name");
            JsonNode locProfiles = locFamily.path("NameConventions");
            if (!locProfiles.isObject()) return;
            locProfiles.fields().forEachRemaining(profile -> {
                if (!(profile.getValue() instanceof com.fasterxml.jackson.databind.node.ObjectNode locProfile))
                    return;
                normalizeCollection(locProfile, "StructureNaming", "Rule", "StructuralRoleId");
                normalizeCollection(locProfile, "SchemaMetadataNaming", "Rule", "kind");
                for (String section : List.of("StructureNaming", "SchemaMetadataNaming")) {
                    JsonNode locRoles = locProfile.get(section);
                    if (!(locRoles instanceof com.fasterxml.jackson.databind.node.ObjectNode locRoleMap)) continue;
                    var locValues = MAPPER.createObjectNode();
                    locRoles.fields().forEachRemaining(role -> {
                        JsonNode locBody = role.getValue();
                        if (locBody.isObject()) {
                            if (locBody.size() != 1 || !locBody.path("Value").isTextual())
                                throw error(INVALID_ROLE_DEFINITION, "location", section, "role", role.getKey(), "actualValue", locBody);
                            locValues.set(role.getKey(), locBody.path("Value"));
                        } else if (locBody.isTextual()) {
                            locValues.set(role.getKey(), locBody);
                        } else {
                            throw error(INVALID_ROLE_DEFINITION, "location", section, "role", role.getKey(), "actualValue", locBody);
                        }
                    });
                    locProfile.set(section, locValues);
                }
            });
        });
        return locDoc;
    }

    /** Decode one keyed list without losing its encounter order. */
    private static void normalizeCollection(com.fasterxml.jackson.databind.node.ObjectNode aOwner,
            String aSection, String aEntry, String aKey) {
        JsonNode locSection = aOwner.get(aSection);
        if (locSection == null || !locSection.isObject() || !locSection.has(aEntry)) return;
        if (locSection.size() != 1 || !locSection.path(aEntry).isArray())
            throw error(INVALID_NAMED_COLLECTION, "location", aSection + "/" + aEntry, "expectedStructure", "single named list", "actualStructure", locSection);
        var locResult = MAPPER.createObjectNode();
        int locIndex = 0;
        for (JsonNode item : locSection.path(aEntry)) {
            String locPath = aSection + "/" + aEntry + "[" + locIndex++ + "]";
            if (!item.isObject() || !item.path(aKey).isTextual() || item.path(aKey).asText().isBlank())
                throw error(MISSING_DEFINITION_KEY, "location", locPath, "fieldName", aKey);
            String locName = item.path(aKey).asText();
            if (locResult.has(locName))
                throw error(DUPLICATE_DEFINITION, "location", locPath, "definitionId", locName);
            var locDefinition = (com.fasterxml.jackson.databind.node.ObjectNode) item.deepCopy();
            locDefinition.remove(aKey);
            locResult.set(locName, locDefinition);
        }
        aOwner.set(aSection, locResult);
    }

    private static JsonNode readDocument(java.io.InputStream aStream, String aSource) throws IOException {
        try {
            JsonNode result = MAPPER.readTree(aStream);
            if (result == null || !result.isObject())
                throw error(INVALID_CATALOG_DOCUMENT, "catalogSource", aSource, "actualType", result == null ? "null" : result.getNodeType());
            return result;
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            var location = ex.getLocation();
            throw io(INVALID_CATALOG_SYNTAX, ex, "catalogSource", aSource,
                    "line", location == null ? -1 : location.getLineNr(),
                    "column", location == null ? -1 : location.getColumnNr(), "reason", ex.getOriginalMessage());
        } catch (IOException ex) {
            throw io(CATALOG_READ_FAILED, ex, "catalogSource", aSource, "reason", ex.getMessage());
        }
    }

    private static JsonNode readDocument(Path aPath) throws IOException {
        java.io.InputStream stream;
        try { stream = Files.newInputStream(aPath); }
        catch (java.nio.file.NoSuchFileException ex) {
            throw io(CATALOG_NOT_FOUND, ex, "catalogSource", aPath, "searchedLocations", aPath);
        } catch (IOException ex) {
            throw io(CATALOG_READ_FAILED, ex, "catalogSource", aPath, "reason", ex.getMessage());
        }
        try (stream) { return readDocument(stream, aPath.toString()); }
    }

    /** Reads the catalog and resolves its optional standard-conventions sibling document. */
    public static AIcNameConventionCatalog load(Path aPath) throws IOException {
        return load(aPath, true);
    }

    private static AIcNameConventionCatalog load(Path aPath, boolean aResolve) throws IOException {
        Path locPath = aPath.toAbsolutePath().normalize();
        JsonNode locDocument = readDocument(locPath);
        JsonNode locStandard = MAPPER.createObjectNode();
        if (locDocument.has("StandardConventionsFile")) {
            String locName = locDocument.path("StandardConventionsFile").asText();
            if (!locName.matches("[A-Za-z0-9][A-Za-z0-9_.-]*\\.yml"))
                throw io(INVALID_CATALOG_RESOURCE_NAME, null, "resourceName", locName, "resourceKind", "standard convention", "expectedPattern", "[A-Za-z0-9][A-Za-z0-9_.-]*[.]yml");
            Path locSibling = locPath.resolveSibling(locName);
            if (Files.isRegularFile(locSibling)) locStandard = readDocument(locSibling);
            else {
                String locShared = "eu/algites/lib/naming/convention/" + locName;
                try (var locStream = AIcNameConventionCatalog.class.getClassLoader().getResourceAsStream(locShared)) {
                    if (locStream == null) throw io(STANDARD_CONVENTIONS_NOT_FOUND, null, "catalogSource", locPath, "resourceName", locName, "searchedLocations", locSibling + ", " + locShared);
                    locStandard = readDocument(locStream, locName);
                }
            }
        }
        return new AIcNameConventionCatalog(locDocument, locStandard, locPath.toString(), aResolve);
    }

    /**
     * Loads a YAML naming catalog from the artifact classpath, including its standard-conventions sibling.
     * This also works when the artifact is consumed from a JAR rather than a source checkout.
     */
    public static AIcNameConventionCatalog loadResource(String aFilename) throws IOException {
        return loadResource(aFilename, true);
    }

    private static AIcNameConventionCatalog loadResource(String aFilename, boolean aResolve) throws IOException {
        if (aFilename == null || !aFilename.matches("[A-Za-z0-9][A-Za-z0-9_.-]*\\.yml"))
            throw error(INVALID_CATALOG_RESOURCE_NAME, "resourceName", aFilename, "resourceKind", "naming catalog", "expectedPattern", "[A-Za-z0-9][A-Za-z0-9_.-]*[.]yml");
        String locDirectory = "eu/algites/lib/naming/convention/sourcecode/";
        ClassLoader locLoader = AIcNameConventionCatalog.class.getClassLoader();
        try (var locCatalog = locLoader.getResourceAsStream(locDirectory + aFilename)) {
            if (locCatalog == null) throw io(CATALOG_NOT_FOUND, null, "catalogSource", aFilename, "searchedLocations", locDirectory);
            JsonNode locDocument = readDocument(locCatalog, aFilename);
            JsonNode locStandard = MAPPER.createObjectNode();
            if (locDocument.has("StandardConventionsFile")) {
                String locSibling = locDocument.path("StandardConventionsFile").asText();
                if (!locSibling.matches("[A-Za-z0-9][A-Za-z0-9_.-]*\\.yml"))
                    throw io(INVALID_CATALOG_RESOURCE_NAME, null, "resourceName", locSibling, "resourceKind", "standard convention", "expectedPattern", "[A-Za-z0-9][A-Za-z0-9_.-]*[.]yml");
                try (var locStream = locLoader.getResourceAsStream("eu/algites/lib/naming/convention/" + locSibling)) {
                    if (locStream == null) throw io(STANDARD_CONVENTIONS_NOT_FOUND, null, "catalogSource", aFilename, "resourceName", locSibling, "searchedLocations", "eu/algites/lib/naming/convention/");
                    locStandard = readDocument(locStream, locSibling);
                }
            }
            return new AIcNameConventionCatalog(locDocument, locStandard, aFilename, aResolve);
        }
    }

    /**
     * Combines external and classpath-packaged naming catalogs into a single lookup.
     *
     * <p>Repeated identical definitions are intentionally deduplicated; conflicting
     * definitions cannot override each other based on the order of source files.
     * The {@code resource:} prefix selects a YAML resource packaged inside the
     * naming-conventions artifact, independently of the current working directory.
     *
     * @param aSources catalog locations, in lookup order; at least one is required
     * @return one resolved naming catalog covering all supplied definitions
     * @throws IOException if a source cannot be read or is not valid YAML
     * @throws IllegalArgumentException if identifiers have conflicting definitions
     */
    public static AIcNameConventionCatalog loadAll(List<String> aSources) throws IOException {
        if (aSources == null || aSources.isEmpty())
            throw error(EMPTY_CATALOG_SOURCE_COLLECTION, "operation", "loadMany");
        var locMerged = MAPPER.createObjectNode();
        Map<String, String> locOrigins = new LinkedHashMap<>();
        for (String locSection : List.of("VariableConventions", "NameFragments",
                "NameCompositions", "NameConventions")) locMerged.putObject(locSection);
        for (String locSource : aSources) {
            AIcNameConventionCatalog locCatalog = locSource.startsWith("resource:")
                    ? loadResource(locSource.substring("resource:".length()), false)
                    : load(Path.of(locSource), false);
            for (String locSection : List.of("VariableConventions", "NameFragments",
                    "NameCompositions", "NameConventions")) {
                JsonNode locEntries = locCatalog.document.path(locSection);
                var locTarget = (com.fasterxml.jackson.databind.node.ObjectNode) locMerged.path(locSection);
                if (locSection.equals("VariableConventions")) {
                    /* A source catalog already imports its standard identifier definitions. */
                    locEntries = MAPPER.createObjectNode();
                }
                final JsonNode locDefinitions = locEntries;
                locDefinitions.fields().forEachRemaining(locEntry -> {
                    JsonNode locOld = locTarget.get(locEntry.getKey());
                    if (locOld != null && !locOld.equals(locEntry.getValue()))
                        throw error(CONFLICTING_DEFINITION, "section", locSection, "definitionId", locEntry.getKey(), "firstSource", locOrigins.get(locSection + "/" + locEntry.getKey()), "secondSource", locSource, "difference", locOld + " != " + locEntry.getValue());
                    locOrigins.putIfAbsent(locSection + "/" + locEntry.getKey(), locSource);
                    locTarget.set(locEntry.getKey(), locEntry.getValue().deepCopy());
                });
            }
            locCatalog.document.fields().forEachRemaining(entry -> {
                String field = entry.getKey();
                if (field.equals("$schema") || field.equals("StandardConventionsFile") || entry.getValue().isObject()) return;
                JsonNode old = locMerged.get(field);
                if (old != null && !old.equals(entry.getValue()))
                    throw error(CONFLICTING_CATALOG_FIELD, "fieldName", field,
                        "firstSource", locOrigins.get(field), "secondSource", locSource,
                        "firstValue", old, "secondValue", entry.getValue());
                locOrigins.putIfAbsent(field, locSource);
                locMerged.set(field, entry.getValue().deepCopy());
            });
            /* Merge every named profile family structurally, not by its domain-specific name. */
            locCatalog.document.fields().forEachRemaining(locSectionEntry -> {
                String locSectionName = locSectionEntry.getKey();
                JsonNode locFamily = locSectionEntry.getValue();
                if (!locFamily.isObject() || !locFamily.path("NameConventions").isObject()) return;
                var locMergedFamily = locMerged.withObject(locSectionName);
                var locTarget = locMergedFamily.withObject("NameConventions");
                locFamily.path("NameConventions").fields().forEachRemaining(locEntry -> {
                    JsonNode locOld = locTarget.get(locEntry.getKey());
                    if (locOld != null && !locOld.equals(locEntry.getValue()))
                        throw error(CONFLICTING_DEFINITION, "section", locSectionName, "definitionId", locEntry.getKey(), "firstSource", locOrigins.get(locSectionName + "/" + locEntry.getKey()), "secondSource", locSource, "difference", locOld + " != " + locEntry.getValue());
                    locOrigins.putIfAbsent(locSectionName + "/" + locEntry.getKey(), locSource);
                    locTarget.set(locEntry.getKey(), locEntry.getValue().deepCopy());
                });
            });
            for (String locSection : List.of("VariableConventions")) {
                var locTarget = (com.fasterxml.jackson.databind.node.ObjectNode) locMerged.path(locSection);
                Map<String, JsonNode> locEntries = locCatalog.variableConventions;
                locEntries.forEach((locName, locDefinition) -> {
                    JsonNode locOld = locTarget.get(locName);
                    if (locOld != null && !locOld.equals(locDefinition))
                        throw error(CONFLICTING_DEFINITION, "section", locSection, "definitionId", locName, "firstSource", locOrigins.get(locSection + "/" + locName), "secondSource", locSource, "difference", locOld + " != " + locDefinition);
                    locOrigins.putIfAbsent(locSection + "/" + locName, locSource);
                    locTarget.set(locName, locDefinition.deepCopy());
                });
            }
        }
        return new AIcNameConventionCatalog(locMerged, MAPPER.createObjectNode(), String.join(", ", aSources), true);
    }

    /**
     * Validates one YAML segment against the same exclusive content model as JSONDEFS.
     * The check is required even for XML-only catalogs, because XSD 1.0 cannot express
     * the dependency between a sibling Kind value and its content alternative.
     *
     * @param aSegment segment to validate
     * @param aLocation diagnostic path to the segment
     * @throws IllegalArgumentException if fields are inconsistent or a regex is invalid
     */
    private static void validateSegment(JsonNode aSegment, String aLocation) {
        if (!aSegment.isObject())
            throw error(INVALID_SEGMENT_STRUCTURE, "location", aLocation, "expectedStructure", "mapping", "actualStructure", aSegment);
        Set<String> locKeys = new java.util.HashSet<>();
        aSegment.fieldNames().forEachRemaining(locKeys::add);
        if (locKeys.remove("MultiValueContent")) {
            if (!locKeys.contains("Ref") && !aSegment.path("Kind").asText().equals("variable"))
                throw error(REPETITION_NOT_ALLOWED_FOR_SEGMENT, "location", aLocation, "segmentKind", aSegment.path("Kind").asText());
            bounds(aSegment.path("MultiValueContent"), aLocation);
        }
        if (locKeys.contains("Ref")) {
            if (!locKeys.equals(Set.of("Ref")) || !aSegment.path("Ref").isTextual()
                    || aSegment.path("Ref").asText().isEmpty())
                throw error(INVALID_SEGMENT_FIELDS, "location", aLocation, "segmentKind", "reference", "expectedFields", "nonempty Ref and optional MultiValueContent", "actualFields", aSegment);
            return;
        }
        String locKind = aSegment.path("Kind").asText();
        Set<String> locExpected;
        switch (locKind) {
            case "constant_string" -> locExpected = Set.of("Kind", "Value");
            case "variable" -> {
                boolean locNamed = locKeys.contains("Convention");
                boolean locCustom = locKeys.contains("Regexp");
                if (locNamed == locCustom)
                    throw error(INVALID_SEGMENT_CHOICE, "location", aLocation, "actualAlternatives", aSegment);
                locExpected = Set.of("Kind", "Name", locNamed ? "Convention" : "Regexp");
            }
            default -> throw error(UNKNOWN_SEGMENT_KIND, "location", aLocation, "segmentKind", locKind, "supportedKinds", "constant_string, variable");
        }
        if (!locKeys.equals(locExpected))
            throw error(INVALID_SEGMENT_FIELDS, "location", aLocation, "segmentKind", locKind, "expectedFields", locExpected, "actualFields", locKeys);
        for (String locKey : locExpected) {
            if (locKey.equals("Kind")) continue;
            if (!aSegment.path(locKey).isTextual() || (!locKey.equals("Value")
                    && aSegment.path(locKey).asText().isEmpty()))
                throw error(INVALID_SEGMENT_FIELD_VALUE, "location", aLocation, "fieldName", locKey, "actualValue", aSegment.path(locKey), "expectedValue", locKey.equals("Value") ? "string" : "nonempty string");
        }
        if (locKind.equals("variable")) {
            String locName = aSegment.path("Name").asText();
            if (!locName.matches("[A-Za-z][A-Za-z0-9_]*"))
                throw error(INVALID_VARIABLE_NAME, "location", aLocation, "variableName", locName, "expectedPattern", "[A-Za-z][A-Za-z0-9_]*");
            if (aSegment.has("Regexp")) validateRegexp(aSegment.path("Regexp").asText(), null, aLocation);
        }
    }

    /**
     * Compiles a Java regular expression and verifies the named group used to
     * recover an identifier, version, or user-defined variable during parsing.
     *
     * @param aRegexp Java regular expression from a naming segment
     * @param aExpectedGroup required named capture
     * @param aLocation diagnostic segment location
     */
    private static void validateRegexp(String aRegexp, String aExpectedGroup, String aLocation) {
        try {
            Pattern.compile(aRegexp);
        } catch (java.util.regex.PatternSyntaxException locError) {
            throw errorCaused(INVALID_REGULAR_EXPRESSION, locError, "location", aLocation, "expression", aRegexp, "reason", locError.getDescription(), "stage", "segment");
        }
        if (aExpectedGroup == null) return;
        Matcher locCapture = CAPTURE.matcher(aRegexp);
        while (locCapture.find()) {
            if (locCapture.group(1).equals(aExpectedGroup)) return;
        }
        throw error(MISSING_NAMED_CAPTURE, "location", aLocation, "expression", aRegexp, "captureName", aExpectedGroup);
    }

    /**
     * Removes the serialized Choice variant discriminator from one naming segment.
     * The historical internal segment representation is deliberately preserved
     * so parsing and formatting use identical logic across Java and Python.
     *
     * @param aSegment mapping containing one named variant, or an unwrapped legacy segment
     * @return validated variant content or the unchanged legacy segment
     * @throws IllegalArgumentException when the wrapper contains conflicting or invalid variants
     */
    private static JsonNode unwrapSegment(JsonNode aSegment, String aLocation) {
        if (!aSegment.isObject()) return aSegment;
        boolean locValue = aSegment.has("NameFragmentsSegmentValue");
        boolean locReference = aSegment.has("NameFragmentsSegmentReference");
        if (!locValue && !locReference) return aSegment;
        if (locValue == locReference || aSegment.size() != 1)
            throw error(INVALID_SEGMENT_CHOICE, "location", aLocation, "actualAlternatives", aSegment);
        String locName = locValue ? "NameFragmentsSegmentValue" : "NameFragmentsSegmentReference";
        JsonNode locPayload = aSegment.path(locName);
        if (!locPayload.isObject())
            throw error(INVALID_SEGMENT_STRUCTURE, "location", aLocation, "expectedStructure", "mapping", "actualStructure", locPayload);
        if (locValue && locPayload.has("Ref"))
            throw error(INVALID_SEGMENT_FIELDS, "location", aLocation, "segmentKind", "value", "expectedFields", "Kind and Content", "actualFields", locPayload);
        if (locReference && (!locPayload.has("Ref") || locPayload.size() != (locPayload.has("MultiValueContent") ? 2 : 1)))
            throw error(INVALID_SEGMENT_FIELDS, "location", aLocation, "segmentKind", "reference", "expectedFields", "Ref and optional MultiValueContent", "actualFields", locPayload);
        if (locValue) {
            if (locPayload.size() != 2 || !locPayload.has("Kind") || !locPayload.has("Content"))
                throw error(INVALID_SEGMENT_FIELDS, "location", aLocation, "segmentKind", "value", "expectedFields", "Kind and Content", "actualFields", locPayload);
            JsonNode locContent = locPayload.path("Content");
            if (!locContent.isObject() || locContent.size() != 1)
                throw error(INVALID_SEGMENT_CHOICE, "location", aLocation, "actualAlternatives", locContent);
            var locFields = locContent.fields();
            var locAlternative = locFields.next();
            String locVariant = locAlternative.getKey();
            ObjectNode locFlattened = JsonNodeFactory.instance.objectNode();
            locFlattened.set("Kind", locPayload.path("Kind").deepCopy());
            if (Set.of("NameRegexp", "NameConvention").contains(locVariant)) {
                String locField = "NameRegexp".equals(locVariant) ? "Regexp" : "Convention";
                JsonNode locPair = locAlternative.getValue();
                if (!locPair.isObject() || locPair.size() != (locPair.has("MultiValueContent") ? 3 : 2) || !locPair.has("Name") || !locPair.has(locField))
                    throw error(INVALID_SEGMENT_FIELDS, "location", aLocation, "segmentKind", locVariant, "expectedFields", "Name, " + locField + ", optional MultiValueContent", "actualFields", locPair);
                locFlattened.set("Name", locPair.path("Name").deepCopy());
                locFlattened.set(locField, locPair.path(locField).deepCopy());
                if (locPair.has("MultiValueContent"))
                    locFlattened.set("MultiValueContent", locPair.get("MultiValueContent").deepCopy());
            } else if ("Value".equals(locVariant)) {
                locFlattened.set(locVariant, locAlternative.getValue().deepCopy());
            } else {
                throw error(INVALID_SEGMENT_CHOICE, "location", aLocation, "actualAlternatives", locVariant);
            }
            return locFlattened;
        }
        return locPayload.deepCopy();
    }

    /** Validates every defined segment, including fragments not selected by a profile. */
    private static void validateSegmentDefinitions(JsonNode aDocument) {
        for (String locSection : List.of("NameFragments", "NameCompositions")) {
            aDocument.path(locSection).fields().forEachRemaining(locEntry -> {
                JsonNode definition = locEntry.getValue();
                String location = locSection + "/" + locEntry.getKey();
                if (definition.has("Choice")) {
                    JsonNode choices = definition.path("Choice");
                    if (!locSection.equals("NameCompositions") || definition.size() != (definition.has("ChoiceResolutionKind") ? 2 : 1)
                            || (definition.has("ChoiceResolutionKind") &&
                                !Set.of("unique_match", "first_match").contains(definition.path("ChoiceResolutionKind").asText()))
                            || !choices.isArray() || choices.size() < 2)
                        throw error(INVALID_CHOICE_DEFINITION, "compositionId", locEntry.getKey(), "location", location,
                                "reason", "expected Choice with at least two references and optional valid ChoiceResolutionKind, without Segments or Content");
                    Set<String> seen = new java.util.HashSet<>();
                    int index = 0;
                    for (JsonNode choice : choices) {
                        String where = location + "/Choice[" + index++ + "]";
                        if (!choice.isObject() || choice.size() != 1 || !choice.path("Ref").isTextual()
                                || choice.path("Ref").asText().isBlank())
                            throw error(INVALID_CHOICE_DEFINITION, "compositionId", locEntry.getKey(), "location", where,
                                    "reason", "expected exactly one nonempty Ref");
                        String ref = choice.path("Ref").asText();
                        if (!seen.add(ref)) throw error(DUPLICATE_DEFINITION, "location", where, "definitionId", ref);
                    }
                    return;
                }
                JsonNode locSegments = definition.path("Segments");
                if (!definition.isObject() || definition.size() != 1 || !locSegments.isArray())
                    throw error(INVALID_COMPOSITION_DEFINITION, "location", locSection, "compositionId", locEntry.getKey(), "reason", "expected Segments array");
                for (int locIndex = 0; locIndex < locSegments.size(); locIndex++) {
                    JsonNode locSegment = unwrapSegment(locSegments.get(locIndex), locSection + "/" + locEntry.getKey() + "/Segments[" + locIndex + "]");
                    validateSegment(locSegment, locSection + "/" + locEntry.getKey()
                            + "/Segments[" + locIndex + "]");
                    ((com.fasterxml.jackson.databind.node.ArrayNode) locSegments).set(locIndex, locSegment);
                }
            });
        }
    }

    private AIcNameConventionCatalog(JsonNode aDocument, JsonNode aStandard, String aCatalogSource, boolean aResolve) {
        catalogSource = aCatalogSource;
        applicationRoleBindings = Map.of();
        generatedMethodProfile = null;
        aDocument = normalizedDocument(aDocument);
        aStandard = normalizedDocument(aStandard);
        document = aDocument.deepCopy();
        validateSegmentDefinitions(document);
        mergeConventions(variableConventions, aStandard.path("VariableConventions"), aDocument.path("VariableConventions"));
        registerProfiles(aDocument.path("NameConventions"), "NameConventions");
        aDocument.fields().forEachRemaining(locEntry -> {
            JsonNode locFamily = locEntry.getValue();
            if (!locFamily.isObject() || !locFamily.path("NameConventions").isObject()) return;
            registerProfiles(locFamily.path("NameConventions"), locEntry.getKey());
            if (locEntry.getKey().equals("GeneratedDataObjectMethodNameConventions"))
                locFamily.path("NameConventions").fields().forEachRemaining(locMethod ->
                        generatedMethodProfiles.put(locMethod.getKey(), locMethod.getValue()));
        });
        // A multi-source catalog is resolved only after all documents are merged.
        if (aResolve) {
            for (String locSection : List.of("NameFragments", "NameCompositions")) {
                document.path(locSection).fields().forEachRemaining(locEntry -> {
                    if (locEntry.getValue().has("Choice")) {
                        if (document.path("NameFragments").has(locEntry.getKey()))
                            throw error(INVALID_CHOICE_DEFINITION, "compositionId", locEntry.getKey(),
                                    "location", "NameCompositions/" + locEntry.getKey(),
                                    "reason", "Choice composition name also identifies a NameFragment");
                        compileBranches(branches(locEntry.getKey()), locEntry.getKey());
                    } else {
                        for (JsonNode locSegment : locEntry.getValue().path("Segments")) {
                            if (locSegment.has("MultiValueContent")) {
                                compileBranches(branches(locEntry.getKey()), locEntry.getKey());
                                break;
                            }
                        }
                    }
                });
            }
            profiles.forEach((name, definition) -> {
                if (definition.path("StructureNaming").hasNonNull("file_name_stem") &&
                        definition.path("StructureNaming").hasNonNull("file_name_suffix"))
                    filePatterns.put(name, filenamePattern(name));
            });
        }
    }

    /** Registers the profile definitions before resolving their composition references. */
    private void registerProfiles(JsonNode aProfiles, String aSection) {
        aProfiles.fields().forEachRemaining(locEntry -> {
            String locName = locEntry.getKey();
            JsonNode locDefinition = locEntry.getValue();
            if (!locDefinition.isObject()) throw error(INVALID_PROFILE_DEFINITION, "location", aSection, "profileId", locName, "reason", "expected mapping");
            JsonNode locOld = profiles.putIfAbsent(locName, locDefinition);
            if (locOld != null && !locOld.equals(locDefinition))
                throw error(CONFLICTING_DEFINITION, "section", aSection, "definitionId", locName, "firstSource", profileFamilies.get(locName), "secondSource", aSection, "difference", locOld + " != " + locDefinition);
            profileFamilies.putIfAbsent(locName, aSection);
        });
    }

    private AIcNameConventionCatalog(AIcNameConventionCatalog aSource, Map<String, String> aApplicationRoles) {
        document = aSource.document;
        catalogSource = aSource.catalogSource;
        profileFamilies.putAll(aSource.profileFamilies);
        filePatterns.putAll(aSource.filePatterns);
        generatedMethodProfiles.putAll(aSource.generatedMethodProfiles);
        profiles.putAll(aSource.profiles);
        variableConventions.putAll(aSource.variableConventions);
        applicationRoleBindings = Map.copyOf(aApplicationRoles);
        generatedMethodProfile = aSource.generatedMethodProfile;
        for (String locName : applicationRoleBindings.values()) {
            if (!filePatterns.containsKey(locName))
                throw error(INVALID_ROLE_PROFILE_BINDING, "role", applicationRoleBindings.entrySet().stream().filter(e -> e.getValue().equals(locName)).map(Map.Entry::getKey).findFirst().orElse("<unknown>"), "profileId", locName, "expectedProfileKind", "filename profile");
        }
    }

    private AIcNameConventionCatalog(AIcNameConventionCatalog aSource, String aMethodProfile) {
        document = aSource.document;
        catalogSource = aSource.catalogSource;
        profileFamilies.putAll(aSource.profileFamilies);
        filePatterns.putAll(aSource.filePatterns);
        generatedMethodProfiles.putAll(aSource.generatedMethodProfiles);
        profiles.putAll(aSource.profiles);
        variableConventions.putAll(aSource.variableConventions);
        applicationRoleBindings = aSource.applicationRoleBindings;
        if (!generatedMethodProfiles.containsKey(aMethodProfile))
            throw error(UNKNOWN_NAMING_PROFILE, "profileId", aMethodProfile, "profileFamily", "generated method");
        generatedMethodProfile = aMethodProfile;
    }

    /**
     * Selects independent Common and Defs/SDO profiles for a code generator.
     *
     * <p>The combined view is used only by the existing contract-generation
     * naming API: the original Common/Defs/SDO documents remain independent,
     * and no mixed naming catalog is written or registered globally. Shared
     * getter/setter methods and schema metadata come exclusively from Common;
     * Defs or SDO contributes only its own structural roles.
     *
     * @param aCommonId exact CommonCodegenNameConventions identifier
     * @param aSpecificId exact DefsCodegenNameConventions or SdoCodegenNameConventions identifier
     * @param aDomain generator domain, either {@code defs} or {@code sdo}
     * @return a new catalog view with the selected, validated naming composition
     * @throws IllegalArgumentException when profiles are absent, inconsistent, or contain foreign roles
     */
    public AIcNameConventionCatalog withCodegenNamingProfiles(
            String aCommonId, String aSpecificId, String aDomain) {
        if (!Set.of("defs", "sdo").contains(aDomain))
            throw error(INVALID_CODEGEN_NAMING_DOMAIN, "domain", aDomain, "supportedDomains", "defs, sdo");
        if (aCommonId == null || aCommonId.isBlank() || aSpecificId == null || aSpecificId.isBlank())
            throw error(MISSING_CODEGEN_PROFILE_SELECTION, "domain", aDomain, "commonProfileId", aCommonId, "specializedProfileId", aSpecificId);
        String locFamily = aDomain.equals("defs")
                ? "DefsCodegenNameConventions" : "SdoCodegenNameConventions";
        JsonNode locCommon = document.path("CommonCodegenNameConventions")
                .path("NameConventions").path(aCommonId);
        JsonNode locSpecific = document.path(locFamily).path("NameConventions").path(aSpecificId);
        if (!locCommon.isObject() || !locSpecific.isObject())
            throw error(UNKNOWN_NAMING_PROFILE, "profileId", !locCommon.isObject() ? aCommonId : aSpecificId, "profileFamily", !locCommon.isObject() ? "Common" : locFamily);
        if (!aCommonId.equals(locSpecific.path("CommonNamingConvention").asText()))
            throw error(INCOMPATIBLE_COMMON_NAMING_PROFILE, "domain", aDomain, "specializedProfileId", aSpecificId, "selectedCommonProfileId", aCommonId, "declaredCommonProfileId", locSpecific.path("CommonNamingConvention").asText());
        Set<String> locSharedRoles = Set.of("standard_getter", "standard_setter", "list_getter", "set_getter",
                "multi_mapped_list_key_synthetic_getter", "multi_mapped_list_value_synthetic_getter",
                "positional_item_synthetic_getter", "const_container_interface", "data_field_name_constant", "semantic_field_name_constant", "key_id_constant", "enum_item_code_constant");
        Set<String> locDomainRoles = aDomain.equals("defs")
                ? Set.of("synthetic_property_type", "synthetic_collection_item_type", "synthetic_map_value_type",
                        "synthetic_positional_item_type", "synthetic_choice_variant_type",
                        "synthetic_group_type", "synthetic_inline_enum_type", "string_enum_item", "non_string_enum_item")
                : Set.of("raw_getter", "raw_presence_checker_method", "raw_unsetter", "raw_empty_setter", "raw_empty_checker_method", "read_only_proxy_class",
                        "generic_field_type_parameter_name", "generic_list_item_type_parameter_name");
        JsonNode locCommonRoles = locCommon.path("StructureNaming");
        JsonNode locSpecificRoles = locSpecific.path("StructureNaming");
        if (!locCommonRoles.isObject() || !locSpecificRoles.isObject())
            throw error(INVALID_CODEGEN_ROLE, "domain", aDomain, "profileId", aSpecificId, "role", "StructureNaming", "reason", "expected mapping and required getter/setter roles");
        for (String role : List.of("standard_getter", "standard_setter"))
            if (!locCommonRoles.hasNonNull(role))
                throw error(MISSING_REQUIRED_CODEGEN_ROLE, "domain", aDomain, "profileId", aCommonId, "role", role);
        var locMerged = MAPPER.createObjectNode();
        var locRoles = locMerged.putObject("StructureNaming");
        for (var locEntry : List.of(Map.entry(locCommonRoles, locSharedRoles),
                                    Map.entry(locSpecificRoles, locDomainRoles))) {
            locEntry.getKey().fields().forEachRemaining(locRole -> {
                if (!locEntry.getValue().contains(locRole.getKey())
                        || !locRole.getValue().isTextual() || locRole.getValue().asText().isBlank())
                    throw error(INVALID_CODEGEN_ROLE, "domain", aDomain, "profileId", locEntry.getKey() == locCommonRoles ? aCommonId : aSpecificId, "role", locRole.getKey(), "reason", "unknown role or invalid value: " + locRole.getValue());
                locRoles.set(locRole.getKey(), locRole.getValue().deepCopy());
            });
        }
        JsonNode locMetadata = locCommon.path("SchemaMetadataNaming");
        if (locMetadata.isObject()) {
            locMerged.set("SchemaMetadataNaming", locMetadata.deepCopy());
            for (String locSuffix : List.of("url", "identifier", "version")) {
                if (!locMetadata.path("data_source_schema_" + locSuffix).asText().isBlank()
                        && locMetadata.path("schema_source_schema_" + locSuffix).asText().isBlank())
                    throw error(MISSING_SOURCE_SCHEMA_METADATA_MAPPING, "profileId", aCommonId, "dataRole", "data_source_schema_" + locSuffix, "requiredSourceRole", "schema_source_schema_" + locSuffix);
            }
        }
        AIcNameConventionCatalog locSelected = new AIcNameConventionCatalog(this, Map.copyOf(applicationRoleBindings));
        locSelected.generatedMethodProfiles.put(aSpecificId, locMerged);
        locSelected.profiles.put(aSpecificId, locMerged);
        return new AIcNameConventionCatalog(locSelected, aSpecificId);
    }

    /**
     * Selects the same explicit DO/SDO method naming profile for all field-specific methods.
     * @param aMethodProfile ID under GeneratedDataObjectMethodNameConventions.NameConventions
     * @return immutable catalog view sharing every parsed composition and source profile
     * @throws IllegalArgumentException when the method profile is unavailable
     */
    @Deprecated
    public AIcNameConventionCatalog withGeneratedMethodProfile(String aMethodProfile) {
        return new AIcNameConventionCatalog(this, aMethodProfile);
    }

    /**
     * Returns the selected method-profile identifier, if any.
     * @return exact profile ID or null when source-structure naming alone is configured
     */
    @Override
    public String generatedMethodProfile() { return generatedMethodProfile; }

    /**
     * Return the configured literal generated-method name; no fallback is applied.
     *
     * @param aStructuralRole method naming role to resolve
     * @return the literal method name or an empty string when unconfigured
     * @throws IllegalArgumentException if a configured role is not a Java identifier
     */
    @Override
    public String generatedMethodLiteral(String aStructuralRole) {
        String name = generatedMethodReference(aStructuralRole);
        if (name == null) return "";
        if (!name.matches("[A-Za-z_][A-Za-z0-9_]*"))
            throw error(INVALID_GENERATED_METHOD_NAME, "profileId", generatedMethodProfile, "role", aStructuralRole, "methodName", name, "expectedPattern", "[A-Za-z_][A-Za-z0-9_]*");
        return name;
    }

    /**
     * Retrieves the composition ID assigned to an optional generated method role.
     * An absent or blank value explicitly disables that method and must not be
     * replaced by a generator-specific default. The selected profile must exist.
     *
     * @param aStructuralRole generated method role, such as {@code raw_getter}
     * @return the composition ID or {@code null} when the role is disabled or no
     *         generated-method profile is selected
     */
    @Override
    public String generatedMethodReference(String aStructuralRole) {
        if (generatedMethodProfile == null) return null;
        JsonNode locValue = generatedMethodProfiles.get(generatedMethodProfile)
                .path("StructureNaming").path(aStructuralRole);
        return locValue.isTextual() && !locValue.asText().isBlank() ? locValue.asText() : null;
    }

    /**
     * Binds semantic generation roles to exact identifiers without altering their definitions.
     * @param aApplicationRoles role-to-convention mapping; an absent role stays disabled
     * @return a catalog view carrying the requested role bindings
     */
    public AIcNameConventionCatalog withApplicationRoles(Map<String, String> aApplicationRoles) {
        return new AIcNameConventionCatalog(this, aApplicationRoles);
    }

    /**
     * Resolves a semantic codegen role using its configured naming identifier.
     * @param aApplicationRole semantic role, such as {@code xmldefs_type}
     * @return selected naming convention identifier
     * @throws IllegalArgumentException if this role is not configured
     */
    @Override
    public String selectedApplicationRole(String aApplicationRole) {
        String locSelected = applicationRoleBindings.get(aApplicationRole);
        if (locSelected == null)
            throw error(UNCONFIGURED_NAMING_ROLE, "profileId", "<role bindings>", "role", aApplicationRole);
        return locSelected;
    }

    /**
     * Reports the lexical convention of the first identifier in a configured structure.
     * @param aProfile exact naming profile identifier
     * @param aStructuralRole structural name to inspect
     * @return identifier convention ID, or {@code null} for a custom regexp / no identifier
     */
    public String identifierConvention(String aProfile, String aStructuralRole) {
        return variableConvention(aProfile, aStructuralRole, "identifier");
    }

    public String variableConvention(String aProfile, String aStructuralRole, String aName) {
        Set<String> conventions = new java.util.HashSet<>();
        for (Branch branch : structureBranches(aProfile, aStructuralRole)) {
            String convention = null;
            for (JsonNode segment : flat(branch.segments())) {
                if (segment.path("Kind").asText().equals("variable") && aName.equals(segment.path("Name").asText())) {
                    convention = segment.path("Convention").asText(null);
                    break;
                }
            }
            conventions.add(convention);
        }
        if (conventions.size() > 1)
            throw error(CHOICE_REQUIRES_BRANCH_SELECTION, "compositionId", aProfile + "/" + aStructuralRole,
                    "operation", "variable convention for " + aName);
        return conventions.iterator().next();
    }

    private static void mergeConventions(Map<String, JsonNode> aResult, JsonNode aBase, JsonNode aLocal) {
        aBase.fields().forEachRemaining(aItem -> aResult.put(aItem.getKey(), aItem.getValue()));
        aLocal.fields().forEachRemaining(aItem -> {
            if (aResult.putIfAbsent(aItem.getKey(), aItem.getValue()) != null)
                throw error(DUPLICATE_DEFINITION, "location", "VariableConventions", "definitionId", aItem.getKey());
        });
    }

    /** Returns the configured profile identifiers in stable YAML order. */
    public Set<String> names() { return Collections.unmodifiableSet(filePatterns.keySet()); }

    /**
     * Names of generated DataObject method profiles, which do not participate in filename recognition.
     * @return configured method-profile identifiers in deterministic document order
     */
    @Deprecated
    public Set<String> generatedMethodNames() {
        return Collections.unmodifiableSet(generatedMethodProfiles.keySet());
    }

    /** Returns the structural kind declared by the profile. */
    public String containerStructureType(String aProfile) {
        return profile(aProfile).path("ContainerStructureType").asText();
    }


    /**
     * Returns a value in a named profile section without interpreting its role.
     * A profile family decides which section and keys are valid via its own schema.
     *
     * @param aProfile profile identifier
     * @param aSection optional profile section, or empty string for the profile root
     * @param aKey exact key within the selected section
     * @return text value or an empty string when not declared
     */
    public String profileValue(String aProfile, String aSection, String aKey) {
        JsonNode locProfile = profile(aProfile);
        JsonNode locMap = aSection == null || aSection.isBlank()
                ? locProfile : locProfile.path(aSection);
        return locMap.path(aKey).asText("");
    }

    private JsonNode profile(String aName) {
        JsonNode locProfile = profiles.get(aName);
        if (locProfile == null) throw error(UNKNOWN_NAMING_PROFILE, "profileId", aName, "profileFamily", "any");
        return locProfile;
    }

    /** Returns all registered profile names, including non-file-naming profile families. */
    public Set<String> profileNames() { return Collections.unmodifiableSet(profiles.keySet()); }

    /** Resolves a declared structural role without assigning domain meaning to it. */
    public String compositionReference(String aProfile, String aStructuralRole) {
        return profileValue(aProfile, "StructureNaming", aStructuralRole);
    }

    /** One selected alternative at a particular position in branch traversal. */
    private record ChoiceDecision(String composition, String reference, boolean firstMatch) {
        @Override public String toString() { return composition + " -> " + reference; }
    }

    /** One linear composition and its ordered choice decisions and referenced compositions. */
    private record Branch(List<JsonNode> segments, List<ChoiceDecision> decisions, List<String> compositions) {
        private Branch(List<JsonNode> aSegments, List<ChoiceDecision> aDecisions) {
            this(aSegments, aDecisions, List.of());
        }
        private Branch {
            segments = List.copyOf(segments);
            decisions = List.copyOf(decisions);
            compositions = List.copyOf(compositions);
        }

        Branch then(Branch aOther) {
            var locCombined = new ArrayList<>(segments);
            locCombined.addAll(aOther.segments);
            var locPath = new ArrayList<>(decisions);
            locPath.addAll(aOther.decisions);
            var locCompositions = new ArrayList<>(compositions);
            locCompositions.addAll(aOther.compositions);
            return new Branch(locCombined, locPath, locCompositions);
        }
    }

    private record CompiledBranch(Branch branch, Pattern pattern) {}
    private record SelectedBranch(CompiledBranch compiled, Matcher match) {}

    private List<Branch> branches(String aComposition) {
        return expand(aComposition, List.of());
    }

    private static List<JsonNode> linear(List<Branch> aBranches, String aComposition) {
        if (aBranches.size() != 1)
            throw error(CHOICE_REQUIRES_BRANCH_SELECTION, "compositionId", aComposition, "operation", "linear segment access");
        return aBranches.getFirst().segments();
    }

    private List<Branch> expand(String aName, List<String> aStack) {
        var path = new ArrayList<>(aStack);
        path.add(aName);
        if (aStack.contains(aName)) throw error(CYCLIC_COMPOSITION_REFERENCE, "referenceChain", String.join(" -> ", path), "catalogSource", catalogSource);
        JsonNode locDefinition = document.path("NameFragments").path(aName);
        if (locDefinition.isMissingNode()) locDefinition = document.path("NameCompositions").path(aName);
        if (locDefinition.isMissingNode()) throw error(UNRESOLVED_COMPOSITION_REFERENCE, "reference", aName, "referenceChain", String.join(" -> ", path), "catalogSource", catalogSource);
        if (locDefinition.has("Choice")) {
            List<Branch> alternatives = new ArrayList<>();
            for (JsonNode choice : locDefinition.path("Choice")) {
                String ref = choice.path("Ref").asText();
                if (document.path("NameFragments").has(ref))
                    throw error(INVALID_CHOICE_DEFINITION, "compositionId", aName, "location", String.join(" -> ", path) + " -> " + ref,
                            "reason", "Choice Ref must identify an unambiguous NameComposition, not a NameFragment");
                if (!document.path("NameCompositions").has(ref))
                    throw error(UNRESOLVED_COMPOSITION_REFERENCE, "reference", ref,
                            "referenceChain", String.join(" -> ", path) + " -> " + ref, "catalogSource", catalogSource);
                for (Branch branch : expand(ref, path)) {
                    var locDecisions = new ArrayList<ChoiceDecision>();
                    locDecisions.add(new ChoiceDecision(aName, ref,
                            "first_match".equals(locDefinition.path("ChoiceResolutionKind").asText())));
                    locDecisions.addAll(branch.decisions());
                    var locCompositions = new ArrayList<String>();
                    locCompositions.add(aName);
                    locCompositions.addAll(branch.compositions());
                    alternatives.add(new Branch(branch.segments(), locDecisions, locCompositions));
                }
            }
            return List.copyOf(alternatives);
        }
        List<Branch> result = List.of(new Branch(List.of(), List.of(), List.of(aName)));
        for (JsonNode locSegment : locDefinition.path("Segments")) {
            List<Branch> bodies;
            if (locSegment.has("Ref")) {
                bodies = expand(locSegment.get("Ref").asText(), path);
            } else {
                ObjectNode locLeaf = locSegment.deepCopy();
                locLeaf.remove("MultiValueContent");
                bodies = List.of(new Branch(List.of(locLeaf), List.of()));
            }
            if (locSegment.has("MultiValueContent")) {
                if (bodies.stream().anyMatch(branch -> !branch.decisions().isEmpty()))
                    throw error(UNSUPPORTED_REPEATED_CHOICE, "compositionId", aName, "reference", locSegment.path("Ref").asText());
                List<JsonNode> locBody = bodies.getFirst().segments();
                if (locBody.stream().anyMatch(item -> item.has("Repeat")))
                    throw error(UNSUPPORTED_NESTED_REPETITION, "location", aName, "outerCompositionId", aName, "innerCompositionId", locSegment.path("Ref").asText(locSegment.path("Name").asText()));
                if (locBody.stream().noneMatch(item -> item.path("Kind").asText().equals("variable")))
                    throw error(REPEATED_COMPOSITION_WITHOUT_VARIABLES, "location", aName, "compositionId", locSegment.path("Ref").asText(aName));
                Pattern occurrence = compile(locBody, aName);
                if (occurrence.matcher("").matches())
                    throw error(EMPTY_REPETITION_MATCH, "location", aName, "expression", occurrence.pattern());
                ObjectNode locBlock = MAPPER.createObjectNode();
                var locOccurrences = locBlock.putArray("Repeat");
                locBody.forEach(locOccurrences::add);
                locBlock.set("MultiValueContent", locSegment.get("MultiValueContent").deepCopy());
                bodies = List.of(new Branch(List.of(locBlock), List.of(), bodies.getFirst().compositions()));
            }
            // Keep every path, even if two alternatives expand to identical segments.
            List<Branch> combined = new ArrayList<>();
            for (Branch prefix : result)
                for (Branch body : bodies) combined.add(prefix.then(body));
            result = combined;
        }
        return List.copyOf(result);
    }


    private List<Branch> structureBranches(String aProfile, String aStructuralRole) {
        JsonNode locValue = profile(aProfile).path("StructureNaming").path(aStructuralRole);
        if (!locValue.isTextual() || locValue.asText().isBlank()) throw error(UNCONFIGURED_NAMING_ROLE, "profileId", aProfile, "role", aStructuralRole);
        return branches(locValue.asText());
    }

    private List<JsonNode> structureSegments(String aProfile, String aStructuralRole) {
        return linear(structureBranches(aProfile, aStructuralRole), aProfile + "/" + aStructuralRole);
    }

    private String expression(JsonNode aSegment) {
        String locKind = aSegment.path("Kind").asText();
        if (locKind.equals("constant_string")) {
            if (!aSegment.has("Value")) throw fatal(INVALID_NORMALIZED_SEGMENT, "compositionId", "<expanded>", "segmentKind", locKind, "internalRepresentation", aSegment);
            return Pattern.quote(aSegment.path("Value").asText());
        }
        if (!locKind.equals("variable"))
            throw fatal(INVALID_NORMALIZED_SEGMENT, "compositionId", "<expanded>", "segmentKind", locKind, "internalRepresentation", aSegment);
        String locName = aSegment.path("Name").asText();
        String locExpression;
        if (aSegment.has("Regexp")) locExpression = aSegment.path("Regexp").asText();
        else {
            JsonNode locEntry = variableConventions.get(aSegment.path("Convention").asText());
            if (locEntry == null) throw error(UNRESOLVED_VARIABLE_CONVENTION, "location", "<expanded>", "variableName", locName, "conventionId", aSegment.path("Convention").asText());
            if (!locEntry.path("Regexp").isTextual() || locEntry.path("Regexp").asText().isEmpty())
                throw error(INVALID_SEGMENT_FIELD_VALUE, "location", aSegment.path("Convention").asText(),
                    "fieldName", "Regexp", "actualValue", locEntry.path("Regexp"), "expectedValue", "nonempty string");
            locExpression = locEntry.path("Regexp").asText();
        }
        return "(?<" + locName + ">" + locExpression + ")";
    }

    /** Bound -1 represents the unbounded maximum, never a finite occurrence count. */
    private record Bounds(int min, int max) {
        String quantifier() { return "{" + min + "," + (max < 0 ? "" : Integer.toString(max)) + "}"; }
    }

    private static Bounds bounds(JsonNode aContent, String aLocation) {
        if (!aContent.isObject() || aContent.size() != 2
                || !aContent.has("MinOccurrences") || !aContent.has("MaxOccurrences"))
            throw error(INVALID_REPETITION_CARDINALITY, "location", aLocation, "minOccurrences", aContent.path("MinOccurrences"), "maxOccurrences", aContent.path("MaxOccurrences"), "reason", "both bounds required");
        JsonNode locMin = aContent.get("MinOccurrences");
        JsonNode locMax = aContent.get("MaxOccurrences");
        if (!locMin.isIntegralNumber() || !locMin.canConvertToInt() || locMin.intValue() < 0)
            throw error(INVALID_REPETITION_CARDINALITY, "location", aLocation, "minOccurrences", locMin, "maxOccurrences", locMax, "reason", "invalid bounds");
        if (locMax.isTextual() && locMax.asText().equals("unbounded"))
            return new Bounds(locMin.intValue(), -1);
        if (!locMax.isIntegralNumber() || !locMax.canConvertToInt() || locMax.intValue() < locMin.intValue())
            throw error(INVALID_REPETITION_CARDINALITY, "location", aLocation, "minOccurrences", locMin, "maxOccurrences", locMax, "reason", "invalid bounds");
        return new Bounds(locMin.intValue(), locMax.intValue());
    }

    private static List<JsonNode> flat(List<JsonNode> segments) {
        List<JsonNode> result = new ArrayList<>();
        for (JsonNode segment : segments) {
            if (segment.has("Repeat")) segment.path("Repeat").forEach(result::add);
            else result.add(segment);
        }
        return result;
    }

    private record OffsetCount(int offset, int count) {}

    private Map<String, AIiNameComponentValue> captureRepeated(List<JsonNode> segments, Pattern pattern, Matcher match, String composition) {
        Map<String, AIiNameComponentValue> result = new LinkedHashMap<>(capture(pattern, match));
        String prefix = repeatCapturePrefix(segments);
        for (int i = 0; i < segments.size(); i++) {
            JsonNode segment = segments.get(i);
            if (!segment.has("Repeat")) continue;
            String region = match.group(prefix + i);
            result.remove(prefix + i);
            List<JsonNode> body = new ArrayList<>();
            segment.path("Repeat").forEach(body::add);
            Pattern occurrence = compile(body);
            Bounds bounds = bounds(segment.path("MultiValueContent"), composition);
            int maximum = bounds.max() < 0 ? region.length() : Math.min(bounds.max(), region.length());
            Map<OffsetCount, List<List<Integer>>> states = new LinkedHashMap<>();
            states.put(new OffsetCount(0, 0), new ArrayList<>(List.of(List.of())));
            for (int start = 0; start < region.length(); start++) {
                final int offset = start;
                var active = states.entrySet().stream().filter(e -> e.getKey().offset() == offset && e.getKey().count() < maximum).toList();
                for (int end = start + 1; end <= region.length(); end++) {
                    if (active.isEmpty() || !occurrence.matcher(region.substring(start, end)).matches()) continue;
                    for (var entry : active) {
                        var target = states.computeIfAbsent(new OffsetCount(end, entry.getKey().count() + 1), k -> new ArrayList<>());
                        for (var path : entry.getValue()) {
                            if (target.size() == 2) break;
                            var next = new ArrayList<>(path);
                            next.add(end);
                            target.add(next);
                        }
                    }
                }
            }
            var solutions = states.entrySet().stream().filter(e -> e.getKey().offset() == region.length() && e.getKey().count() >= bounds.min() && e.getKey().count() <= maximum).flatMap(e -> e.getValue().stream()).limit(2).toList();
            if (solutions.size() != 1) throw error(AMBIGUOUS_REPETITION_BOUNDARIES, "compositionId", composition, "inputName", region, "expression", occurrence.pattern());
            Map<String, List<String>> values = new LinkedHashMap<>();
            Matcher groups = CAPTURE.matcher(occurrence.pattern());
            while (groups.find()) values.put(groups.group(1), new ArrayList<>());
            int start = 0;
            for (int end : solutions.get(0)) {
                Matcher item = occurrence.matcher(region.substring(start, end));
                item.matches();
                for (var entry : values.entrySet()) {
                    String value = item.group(entry.getKey());
                    if (value == null) throw error(AMBIGUOUS_REPETITION_BOUNDARIES, "compositionId", composition, "inputName", region, "expression", occurrence.pattern());
                    entry.getValue().add(value);
                }
                start = end;
            }
            values.forEach((name, items) -> result.put(name, new AIcdMultipleNameComponentValue(items)));
        }
        return Map.copyOf(result);
    }

    /** Select a prefix disjoint from all user-defined and nested captures. */
    private String repeatCapturePrefix(List<JsonNode> aSegments) {
        Set<String> locNames = new java.util.HashSet<>();
        for (JsonNode locSegment : aSegments) {
            Iterable<JsonNode> locItems = locSegment.has("Repeat") ? locSegment.path("Repeat") : List.of(locSegment);
            for (JsonNode locItem : locItems) {
                Matcher locCapture = CAPTURE.matcher(expression(locItem));
                while (locCapture.find()) locNames.add(locCapture.group(1));
            }
        }
        String locPrefix = "RepeatBlock";
        while (true) {
            final String locCandidate = locPrefix;
            if (locNames.stream().noneMatch(name -> name.startsWith(locCandidate))) return locCandidate;
            locPrefix += "X";
        }
    }

    /** Preserve each complete repeated region for the second extraction pass. */
    private Pattern compile(List<JsonNode> aSegments) { return compile(aSegments, "<expanded>"); }

    private Pattern compile(List<JsonNode> aSegments, String aCompositionId) {
        StringBuilder locExpression = new StringBuilder("\\A(?:");
        String locPrefix = aSegments.stream().anyMatch(segment -> segment.has("Repeat"))
                ? repeatCapturePrefix(aSegments) : "";
        for (int i = 0; i < aSegments.size(); i++) {
            JsonNode locSegment = aSegments.get(i);
            if (!locSegment.has("Repeat")) {
                locExpression.append(expression(locSegment));
                continue;
            }
            locExpression.append("(?<").append(locPrefix).append(i).append(">(?:");
            for (JsonNode locItem : locSegment.path("Repeat")) locExpression.append(expression(locItem));
            locExpression.append(")").append(bounds(locSegment.path("MultiValueContent"), "Repeated composition").quantifier()).append(")");
        }
        locExpression.append(")\\z");
        String expression = locExpression.toString();
        try { return Pattern.compile(expression); }
        catch (java.util.regex.PatternSyntaxException ex) {
            if (ex.getDescription().contains("already defined")) {
                var seen = new HashMap<String, Integer>();
                var groups = CAPTURE.matcher(expression);
                while (groups.find()) {
                    Integer first = seen.putIfAbsent(groups.group(1), groups.start());
                    if (first != null) throw errorCaused(DUPLICATE_CAPTURE_NAME, ex,
                            "compositionId", aCompositionId, "captureName", groups.group(1),
                            "firstLocation", first, "secondLocation", groups.start());
                }
            }
            throw errorCaused(INVALID_REGULAR_EXPRESSION, ex, "location", aCompositionId,
                    "expression", expression, "reason", ex.getDescription(), "stage", "composition");
        }
    }

    /** Returns fully expanded immutable YAML segments for reuse by compatibility adapters. */
    public List<JsonNode> expandedSegments(String aProfile, String aStructuralRole) {
        return List.copyOf(structureSegments(aProfile, aStructuralRole));
    }

    private List<CompiledBranch> compileBranches(List<Branch> aBranches, String aComposition) {
        return aBranches.stream()
                .map(branch -> new CompiledBranch(branch, compile(branch.segments(), aComposition)))
                .toList();
    }

    private List<CompiledBranch> structurePatterns(String aProfile, String aStructuralRole) {
        return compileBranches(structureBranches(aProfile, aStructuralRole), aProfile + "/" + aStructuralRole);
    }

    /** Match complete branches, then resolve each Choice locally in traversal order. */
    private static SelectedBranch selectBranch(List<CompiledBranch> aAlternatives, String aComposition, String aName) {
        List<SelectedBranch> locMatches = new ArrayList<>();
        for (CompiledBranch locAlternative : aAlternatives) {
            Matcher locMatch = locAlternative.pattern().matcher(aName);
            if (locMatch.matches()) locMatches.add(new SelectedBranch(locAlternative, locMatch));
        }
        for (int locDepth = 0; locMatches.size() > 1; locDepth++) {
            var locDecisions = locMatches.getFirst().compiled().branch().decisions();
            if (locDepth >= locDecisions.size()) break;
            var locFirst = locDecisions.get(locDepth);
            final int locIndex = locDepth;
            if (locMatches.stream().anyMatch(aMatch -> aMatch.compiled().branch().decisions().size() <= locIndex
                    || !aMatch.compiled().branch().decisions().get(locIndex).composition().equals(locFirst.composition()))) break;
            boolean locDifferent = locMatches.stream().anyMatch(aMatch ->
                    !aMatch.compiled().branch().decisions().get(locIndex).equals(locFirst));
            if (locDifferent) {
                if (!locFirst.firstMatch()) break;
                locMatches.removeIf(aMatch -> !aMatch.compiled().branch().decisions().get(locIndex).equals(locFirst));
            }
        }
        if (locMatches.size() > 1)
            throw error(AMBIGUOUS_CHOICE_PARSE, "compositionId", aComposition, "inputName", aName,
                    "matchingAlternatives", locMatches.stream().map(aMatch -> aMatch.compiled().branch().decisions()).toList());
        return locMatches.isEmpty() ? null : locMatches.getFirst();
    }

    /** Matches exactly one complete branch for a selected structural role. */
    public boolean matches(String aProfile, String aStructuralRole, String aName) {
        return selectBranch(structurePatterns(aProfile, aStructuralRole), aProfile + "/" + aStructuralRole, aName) != null;
    }

    /** Parses the named capture variables of the selected complete branch. */
    public Map<String, AIiNameComponentValue> parse(String aProfile, String aStructuralRole, String aName) {
        return new LinkedHashMap<>(parseWithConventions(aProfile, aStructuralRole, aName).components());
    }

    @Override
    public AIcdNameParseResult parseWithConventions(String aProfile, String aStructuralRole, String aName) {
        String locComposition = aProfile + "/" + aStructuralRole;
        List<CompiledBranch> locAlternatives = structurePatterns(aProfile, aStructuralRole);
        SelectedBranch locSelected = selectBranch(locAlternatives, locComposition, aName);
        if (locSelected == null)
            throw error(NAME_DOES_NOT_MATCH, "profileId", aProfile, "structureRole", aStructuralRole, "inputName", aName,
                    "expression", String.join(" | ", locAlternatives.stream().map(aItem -> aItem.pattern().pattern()).toList()));
        var locBranch = locSelected.compiled().branch();
        var locComponents = captureRepeated(locBranch.segments(), locSelected.compiled().pattern(), locSelected.match(), locComposition);
        var locIds = new java.util.LinkedHashSet<String>();
        locIds.add(aProfile);
        for (String locReference : locBranch.compositions()) {
            profiles.entrySet().stream()
                    .filter(aEntry -> locReference.equals(aEntry.getValue().path("StructureNaming").path(aStructuralRole).asText()))
                    .map(Map.Entry::getKey).sorted().forEach(locIds::add);
        }
        return new AIcdNameParseResult(locComponents, List.copyOf(locIds));
    }

    private List<CompiledBranch> filenamePattern(String aProfile) {
        var roles = profile(aProfile).path("StructureNaming");
        var missing = List.of("file_name_stem", "file_name_suffix").stream()
                .filter(role -> !roles.hasNonNull(role)).toList();
        if (!missing.isEmpty()) throw error(INCOMPLETE_FILENAME_PROFILE, "profileId", aProfile, "missingRoles", missing);
        List<Branch> combined = new ArrayList<>();
        for (Branch stem : structureBranches(aProfile, "file_name_stem"))
            for (Branch suffix : structureBranches(aProfile, "file_name_suffix"))
                combined.add(stem.then(suffix));
        return compileBranches(combined, aProfile);
    }

    /** Recognizes a complete filename. Rejects overlapping alternatives or profiles. */
    public AIcdNameMatch recognizeFilename(String aFilename, Set<String> aAllowed) {
        Map<String, SelectedBranch> matching = new LinkedHashMap<>();
        for (var entry : filePatterns.entrySet()) {
            if (aAllowed != null && !aAllowed.contains(entry.getKey())) continue;
            SelectedBranch selection = selectBranch(entry.getValue(), entry.getKey(), aFilename);
            if (selection != null) matching.put(entry.getKey(), selection);
        }
        if (matching.size() > 1) throw error(AMBIGUOUS_FILENAME, "filename", aFilename, "matchingProfiles", matching.keySet());
        if (matching.isEmpty()) return null;
        var entry = matching.entrySet().iterator().next();
        SelectedBranch selection = entry.getValue();
        return new AIcdNameMatch(entry.getKey(), captureRepeated(selection.compiled().branch().segments(),
                selection.compiled().pattern(), selection.match(), entry.getKey()));
    }

    private static Map<String, AIiNameComponentValue> capture(Pattern aPattern, Matcher aMatch) {
        Map<String, AIiNameComponentValue> locResult = new LinkedHashMap<>();
        Matcher locGroups = CAPTURE.matcher(aPattern.pattern());
        while (locGroups.find()) {
            String locName = locGroups.group(1);
            String locValue;
            try { locValue = aMatch.group(locName); }
            catch (IllegalArgumentException ex) {
                throw fatal(EXPECTED_CAPTURE_NOT_AVAILABLE, "compositionId", "<expanded>", "captureName", locName, "expression", aPattern.pattern());
            }
            if (locValue != null) locResult.put(locName, new AIcdSingleNameComponentValue(locValue));
        }
        return Map.copyOf(locResult);
    }

    /** Deletes only files matching the requested output conventions, in the entire subtree. */
    public List<Path> clean(Path aRoot, Set<String> aAllowed) throws IOException {
        Path locRoot = aRoot.toAbsolutePath().normalize();
        if (!Files.isDirectory(locRoot)) return List.of();
        List<Path> locDeleted = new ArrayList<>();
        try (var locFiles = Files.walk(locRoot)) {
            for (Path locPath : locFiles.filter(Files::isRegularFile).sorted().toList()) {
                if (Files.isSymbolicLink(locPath)) continue;
                if (recognizeFilename(locPath.getFileName().toString(), aAllowed) == null) continue;
                Files.delete(locPath);
                locDeleted.add(locPath);
            }
        }
        return List.copyOf(locDeleted);
    }

    /** Formats values through a composition; validates each interpolated value against its regex. */
    public String format(String aProfile, String aStructuralRole, Map<String, AIiNameComponentValue> aValues, String aSourceIdentifierConvention) {
        return formatWithConventions(aProfile, aStructuralRole, aValues,
                aSourceIdentifierConvention == null ? Map.of() : Map.of("identifier", aSourceIdentifierConvention));
    }

    public String formatWithConventions(String aProfile, String aStructuralRole,
            Map<String, AIiNameComponentValue> aValues, Map<String, String> aSourceConventions) {
        List<Branch> branches = structureBranches(aProfile, aStructuralRole);
        if (branches.size() == 1)
            return formatSegments(branches.get(0).segments(), aProfile, aStructuralRole, aValues, aSourceConventions);
        String composition = aProfile + "/" + aStructuralRole;
        List<String> failures = new ArrayList<>();
        List<String> best = new ArrayList<>();
        int bestScore = -1;
        String result = null;
        for (Branch branch : branches) {
            String candidate;
            try {
                candidate = formatSegments(branch.segments(), aProfile, aStructuralRole, aValues, aSourceConventions);
            } catch (AIcNamingException ex) {
                if (!Set.of(MISSING_NAMING_VARIABLE, INVALID_COMPONENT_VALUE_KIND,
                        INVALID_NAMING_VARIABLE_VALUE, REPETITION_CARDINALITY_VIOLATION,
                        INCONSISTENT_PARALLEL_COLLECTION_LENGTHS, MISSING_CONVERSION_STYLE)
                        .contains(ex.getDiagnostic().definitionId())) throw ex;
                failures.add(branch.decisions() + ": " + ex.getMessage());
                continue;
            }
            int score = (int) flat(branch.segments()).stream()
                    .filter(s -> s.path("Kind").asText().equals("variable"))
                    .map(s -> s.path("Name").asText()).distinct().filter(aValues::containsKey).count();
            if (score > bestScore) {
                bestScore = score;
                best.clear();
                result = candidate;
            }
            if (score == bestScore) best.add(branch.decisions().toString());
        }
        if (best.isEmpty()) throw error(NO_FORMATTABLE_CHOICE_VARIANT, "compositionId", composition, "alternativeFailures", failures);
        if (best.size() != 1) throw error(AMBIGUOUS_CHOICE_FORMAT, "compositionId", composition, "matchingAlternatives", best);
        return result;
    }

    private String formatSegments(List<JsonNode> locSegments, String aProfile, String aStructuralRole,
            Map<String, AIiNameComponentValue> aValues, Map<String, String> aSourceConventions) {
        StringBuilder locResult = new StringBuilder();
        for (JsonNode locSegment : locSegments) {
            if (locSegment.has("Repeat")) {
                List<JsonNode> body = new ArrayList<>();
                locSegment.path("Repeat").forEach(body::add);
                Map<String, List<String>> collections = new LinkedHashMap<>();
                Map<String, Integer> lengths = new LinkedHashMap<>();
                for (JsonNode item : body) {
                    if (!item.path("Kind").asText().equals("variable")) continue;
                    String name = item.path("Name").asText();
                    if (!aValues.containsKey(name)) throw error(MISSING_NAMING_VARIABLE, "variableName", name);
                    if (!(aValues.get(name) instanceof AIcdMultipleNameComponentValue multiple))
                        throw error(INVALID_COMPONENT_VALUE_KIND, "variableName", name, "expectedKind", "multiple", "actualKind", "single");
                    collections.put(name, multiple.values());
                    lengths.put(name, multiple.values().size());
                }
                String composition = aProfile + "/" + aStructuralRole;
                if (lengths.values().stream().distinct().count() != 1)
                    throw error(INCONSISTENT_PARALLEL_COLLECTION_LENGTHS, "compositionId", composition, "variableLengths", lengths);
                int count = lengths.values().iterator().next();
                Bounds bounds = bounds(locSegment.path("MultiValueContent"), composition);
                if (count < bounds.min() || (bounds.max() >= 0 && count > bounds.max()))
                    throw error(REPETITION_CARDINALITY_VIOLATION, "compositionId", composition, "actualOccurrences", count, "minOccurrences", bounds.min(), "maxOccurrences", bounds.max() < 0 ? "unbounded" : bounds.max());
                for (int i = 0; i < count; i++) {
                    Map<String, AIiNameComponentValue> occurrence = new LinkedHashMap<>();
                    for (var entry : collections.entrySet()) occurrence.put(entry.getKey(), new AIcdSingleNameComponentValue(entry.getValue().get(i)));
                    locResult.append(formatSegments(body, aProfile, aStructuralRole, occurrence, aSourceConventions));
                }
                continue;
            }
            String locKind = locSegment.path("Kind").asText();
            if (locKind.equals("constant_string")) {
                locResult.append(locSegment.path("Value").asText());
                continue;
            }
            String locName = locSegment.path("Name").asText();
            String locValue = AIiNameComponentValue.requireSingleValue(aValues, locName);
            String locOrigin = aSourceConventions.get(locName);
            if (locOrigin != null && locSegment.has("Convention"))
                locValue = convertVariableByDeclaredStyle(locValue, locOrigin, locSegment.get("Convention").asText());
            if (!Pattern.compile("\\A(?:" + expression(locSegment) + ")\\z").matcher(locValue).matches())
                throw error(INVALID_NAMING_VARIABLE_VALUE, "profileId", aProfile, "structureRole", aStructuralRole, "variableName", locName, "actualValue", locValue, "expression", expression(locSegment));
            locResult.append(locValue);
        }
        return locResult.toString();
    }

    /** Converts between declared lexical styles without interpreting naming profile IDs. */
    public String convertIdentifierByDeclaredStyle(String aValue, String aSource, String aTarget) {
        return convertVariableByDeclaredStyle(aValue, aSource, aTarget);
    }

    public String convertVariableByDeclaredStyle(String aValue, String aSource, String aTarget) {
        if (aSource.equals(aTarget)) return aValue;
        JsonNode locSource = variableConventions.get(aSource);
        JsonNode locTarget = variableConventions.get(aTarget);
        if (locSource == null || locTarget == null)
            throw error(UNKNOWN_LEXICAL_CONVENTION, "sourceConventionId", aSource, "targetConventionId", aTarget, "unknownConventionId", locSource == null ? aSource : aTarget);
        String locSourceStyle = locSource.path("ConversionStyle").asText();
        String locTargetStyle = locTarget.path("ConversionStyle").asText();
        if (locSourceStyle.isBlank() && locTargetStyle.isBlank()) return aValue;
        if (locSourceStyle.isBlank() || locTargetStyle.isBlank())
            throw error(MISSING_CONVERSION_STYLE, "variableName", "<conversion>", "sourceConventionId", aSource, "targetConventionId", aTarget, "sourceStyle", locSourceStyle, "targetStyle", locTargetStyle);
        return convertIdentifierStyle(aValue, locSourceStyle, locTargetStyle);
    }

    /** Performs conversion based on documented lexical style tokens, not convention identifiers. */
    private static String convertIdentifierStyle(String aValue, String aSourceStyle, String aTargetStyle) {
        String[] locWords;
        if (aSourceStyle.equals("optionally_qualified_lower_snake")) {
            if (aTargetStyle.equals(aSourceStyle)) return aValue;
            if (aTargetStyle.equals("upper_snake")) return aValue.replace(":", "__").toUpperCase(Locale.ROOT);
            locWords = aValue.split("[_:]");
        } else if (aSourceStyle.endsWith("_snake")) locWords = aValue.split("_+");
        else if (aSourceStyle.endsWith("_kebab")) locWords = aValue.split("-");
        else if (aSourceStyle.endsWith("_camel")) locWords = CAMEL_BOUNDARY.split(aValue);
        else if (aSourceStyle.endsWith("_flat")) locWords = new String[]{aValue};
        else throw error(UNSUPPORTED_CONVERSION_STYLE, "conversionStyle", aSourceStyle, "conversionDirection", "source");
        List<String> locLower = new ArrayList<>();
        for (String locWord : locWords) locLower.add(locWord.toLowerCase(Locale.ROOT));
        return switch (aTargetStyle) {
            case "lower_snake", "optionally_qualified_lower_snake" -> String.join("_", locLower);
            case "upper_snake" -> String.join("_", locLower).toUpperCase(Locale.ROOT);
            case "lower_kebab" -> String.join("-", locLower);
            case "upper_kebab" -> String.join("-", locLower).toUpperCase(Locale.ROOT);
            case "lower_flat" -> String.join("", locLower);
            case "upper_flat" -> String.join("", locLower).toUpperCase(Locale.ROOT);
            case "lower_camel", "upper_camel" -> {
                StringBuilder locBuilder = new StringBuilder();
                for (int i = 0; i < locLower.size(); i++) {
                    String locWord = locLower.get(i);
                    if (locWord.isEmpty()) continue;
                    if (i == 0 && aTargetStyle.equals("lower_camel")) locBuilder.append(locWord);
                    else locBuilder.append(Character.toUpperCase(locWord.charAt(0))).append(locWord.substring(1));
                }
                yield locBuilder.toString();
            }
            default -> throw error(UNSUPPORTED_CONVERSION_STYLE, "conversionStyle", aTargetStyle, "conversionDirection", "target");
        };
    }

    /** Convert named captures between independently loaded catalogs. */
    public String convert(String aValue, String aSourceProfile, AIcNameConventionCatalog aTarget,
            String aTargetProfile, String aStructuralRole) {
        return convert(aValue, aSourceProfile, aTarget, aTargetProfile, aStructuralRole, aStructuralRole, Map.of());
    }

    public String convert(String aValue, String aSourceProfile, AIcNameConventionCatalog aTarget,
            String aTargetProfile, String aStructuralRole, Map<String, AIiNameComponentValue> aTargetConventionComponentValues) {
        return convert(aValue, aSourceProfile, aTarget, aTargetProfile, aStructuralRole, aStructuralRole, aTargetConventionComponentValues);
    }

    public String convert(String aValue, String aSourceProfile, AIcNameConventionCatalog aTarget,
            String aTargetProfile, String aStructuralRole, String aSourceStructuralRole,
            Map<String, AIiNameComponentValue> aTargetConventionComponentValues) {
        String locComposition = aSourceProfile + "/" + aSourceStructuralRole;
        List<CompiledBranch> locAlternatives = structurePatterns(aSourceProfile, aSourceStructuralRole);
        SelectedBranch locSelected = selectBranch(locAlternatives, locComposition, aValue);
        if (locSelected == null)
            throw error(NAME_DOES_NOT_MATCH, "profileId", aSourceProfile, "structureRole", aSourceStructuralRole, "inputName", aValue,
                    "expression", String.join(" | ", locAlternatives.stream().map(item -> item.pattern().pattern()).toList()));
        Map<String, AIiNameComponentValue> locValues = captureRepeated(locSelected.compiled().branch().segments(), locSelected.compiled().pattern(), locSelected.match(), locComposition);
        Map<String, String> locOrigins = new LinkedHashMap<>();
        for (JsonNode locSegment : flat(locSelected.compiled().branch().segments())) {
            if (locSegment.path("Kind").asText().equals("variable") && locSegment.has("Convention"))
                locOrigins.put(locSegment.path("Name").asText(), locSegment.path("Convention").asText());
        }
        List<Branch> locBranches = aTarget.structureBranches(aTargetProfile, aStructuralRole);
        List<String> locFailures = new ArrayList<>(), locBest = new ArrayList<>();
        int locBestScore = -1;
        String locResult = null;
        for (Branch locBranch : locBranches) {
            Map<String, AIiNameComponentValue> locCandidate = new LinkedHashMap<>(locValues);
            locCandidate.putAll(aTargetConventionComponentValues);
            String locRendered;
            try {
                for (JsonNode locSegment : flat(locBranch.segments())) {
                    String locName = locSegment.path("Name").asText();
                    if (aTargetConventionComponentValues.containsKey(locName) || !locOrigins.containsKey(locName) || !locSegment.has("Convention")) continue;
                    String locOriginStyle = variableConventions.get(locOrigins.get(locName)).path("ConversionStyle").asText();
                    String locTargetStyle = aTarget.variableConventions.get(locSegment.path("Convention").asText()).path("ConversionStyle").asText();
                    if (locOriginStyle.equals(locTargetStyle)) continue;
                    if (locOriginStyle.isBlank() || locTargetStyle.isBlank())
                        throw error(MISSING_CONVERSION_STYLE, "variableName", locName, "sourceConventionId", locOrigins.get(locName), "targetConventionId", locSegment.path("Convention").asText(), "sourceStyle", locOriginStyle, "targetStyle", locTargetStyle);
                    if (locValues.get(locName) instanceof AIcdMultipleNameComponentValue locMultiple)
                        locCandidate.put(locName, new AIcdMultipleNameComponentValue(locMultiple.values().stream().map(v -> convertIdentifierStyle(v, locOriginStyle, locTargetStyle)).toList()));
                    else locCandidate.put(locName, new AIcdSingleNameComponentValue(convertIdentifierStyle(
                            AIiNameComponentValue.requireSingleValue(locValues, locName), locOriginStyle, locTargetStyle)));
                }
                locRendered = aTarget.formatSegments(locBranch.segments(), aTargetProfile, aStructuralRole, locCandidate, Map.of());
            } catch (AIcNamingException locException) {
                if (locBranches.size() == 1 || !Set.of(MISSING_NAMING_VARIABLE, INVALID_COMPONENT_VALUE_KIND,
                        INVALID_NAMING_VARIABLE_VALUE, REPETITION_CARDINALITY_VIOLATION,
                        INCONSISTENT_PARALLEL_COLLECTION_LENGTHS, MISSING_CONVERSION_STYLE)
                        .contains(locException.getDiagnostic().definitionId())) throw locException;
                locFailures.add(locBranch.decisions() + ": " + locException.getMessage());
                continue;
            }
            int locScore = (int) flat(locBranch.segments()).stream().filter(s -> s.path("Kind").asText().equals("variable"))
                    .map(s -> s.path("Name").asText()).distinct().filter(locCandidate::containsKey).count();
            if (locScore > locBestScore) {
                locBestScore = locScore;
                locBest.clear();
                locResult = locRendered;
            }
            if (locScore == locBestScore) locBest.add(locBranch.decisions().toString());
        }
        String locTargetComposition = aTargetProfile + "/" + aStructuralRole;
        if (locBest.isEmpty()) throw error(NO_CONVERTIBLE_CHOICE_VARIANT, "sourceCompositionId", locComposition, "targetCompositionId", locTargetComposition, "inputName", aValue, "alternativeFailures", locFailures);
        if (locBest.size() != 1) throw error(AMBIGUOUS_CHOICE_CONVERSION, "sourceCompositionId", locComposition, "targetCompositionId", locTargetComposition, "inputName", aValue, "matchingAlternatives", locBest);
        return locResult;
    }

    /** Normalizes only the lexical identifier: custom regex formats require already formatted values. */
    public static String convertIdentifier(String aValue, String aSource, String aTarget) {
        if (aSource.equals(aTarget)) return aValue;
        String locSourceStyle = legacyStyle(aSource);
        String locTargetStyle = legacyStyle(aTarget);
        return convertIdentifierStyle(aValue, locSourceStyle, locTargetStyle);
    }

    /** Compatibility mapping for older callers using the static utility. */
    @Deprecated
    private static String legacyStyle(String aIdentifier) {
        return switch (aIdentifier) {
            case "all_lower_1" -> "lower_flat";
            case "all_upper_1" -> "upper_flat";
            case "optionally_qualified_lower_snake_case_1" -> "optionally_qualified_lower_snake";
            case "lower_snake_case_1" -> "lower_snake";
            case "upper_snake_case_1" -> "upper_snake";
            case "lower_kebab_case_1" -> "lower_kebab";
            case "upper_kebab_case_1" -> "upper_kebab";
            case "lower_camel_case_1" -> "lower_camel";
            case "upper_camel_case_1" -> "upper_camel";
            default -> throw error(UNKNOWN_LEGACY_LEXICAL_STYLE, "conventionId", aIdentifier);
        };
    }
}
