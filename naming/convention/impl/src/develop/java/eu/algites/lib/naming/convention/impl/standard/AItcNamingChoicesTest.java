package eu.algites.lib.naming.convention.impl.standard;

import eu.algites.lib.naming.convention.AIcNamingException;
import eu.algites.lib.naming.convention.AIcdMultipleNameComponentValue;
import eu.algites.lib.naming.convention.AIcdSingleNameComponentValue;
import static eu.algites.lib.naming.convention.AIsNamingDiagnosticIds.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.Test;

/** N8.2/N8.3: structural validation and unambiguous full-branch matching. */
public final class AItcNamingChoicesTest {
    private static final String VERSIONS = """
            NameCompositions:
              NameComposition:
              - NameCompositionId: prefixed
                Segments:
                - NameFragmentsSegmentValue:
                    Kind: constant_string
                    Content: {Value: v}
                - NameFragmentsSegmentValue:
                    Kind: variable
                    Content: {NameRegexp: {Name: version, Regexp: '[0-9]+'}}
              - NameCompositionId: bare
                Segments:
                - NameFragmentsSegmentValue:
                    Kind: variable
                    Content: {NameRegexp: {Name: version, Regexp: '[0-9]+'}}
              - NameCompositionId: root
                Choice: [{Ref: prefixed}, {Ref: bare}]
            """;
    private static final String TYPE_PROFILE = """
            NameConventions:
              profile:
                StructureNaming:
                  type_name: root
            """;

    private static AIcNameConventionCatalog catalog(String yaml) throws Exception {
        Path path = Files.createTempFile("naming-choice-", ".yml");
        try {
            Files.writeString(path, yaml);
            return AIcNameConventionCatalog.load(path);
        } finally { Files.deleteIfExists(path); }
    }

    private static AIcNamingException rejects(String id, org.testng.Assert.ThrowingRunnable action) {
        var ex = Assert.expectThrows(AIcNamingException.class, action);
        Assert.assertEquals(ex.getDiagnostic().definitionId(), id);
        Assert.assertNotNull(ex.getDiagnostic().hint());
        return ex;
    }

    @Test
    public void testSharedCaptureNamesAndMismatch() throws Exception {
        var c = catalog(VERSIONS + TYPE_PROFILE);
        for (String name : List.of("v123", "123")) {
            Assert.assertEquals(c.extractVariableValues("profile", "type_name", name),
                    Map.of("version", new AIcdSingleNameComponentValue("123")));
            Assert.assertTrue(c.isNameValueMatchingConvention("profile", "type_name", name));
        }
        Assert.assertFalse(c.isNameValueMatchingConvention("profile", "type_name", "v"));
        rejects(NAME_DOES_NOT_MATCH, () -> c.extractVariableValues("profile", "type_name", "v"));
        rejects(AMBIGUOUS_CHOICE_FORMAT, () -> c.composeNameValue("profile", "type_name",
                Map.of("version", new AIcdSingleNameComponentValue("123"))));
    }

    @Test
    public void testNestedChoicesAndParallelRepetition() throws Exception {
        var c = catalog("""
                NameCompositions:
                  pair:
                    Segments:
                    - {Kind: variable, Name: key, Regexp: '[a-z]+'}
                    - {Kind: constant_string, Value: '='}
                    - {Kind: variable, Name: value, Regexp: '[0-9]+'}
                    - {Kind: constant_string, Value: ';'}
                  pairs:
                    Segments:
                    - {Kind: constant_string, Value: 'pairs:'}
                    - Ref: pair
                      MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}
                  person:
                    Segments:
                    - {Kind: constant_string, Value: 'id:'}
                    - {Kind: variable, Name: personId, Regexp: '[0-9]+'}
                  user:
                    Segments:
                    - {Kind: constant_string, Value: 'user:'}
                    - {Kind: variable, Name: userName, Regexp: '[a-z]+'}
                  inner:
                    Choice: [{Ref: person}, {Ref: user}]
                  outer:
                    Choice: [{Ref: inner}, {Ref: pairs}]
                  left:
                    Segments: [{Kind: constant_string, Value: '['}]
                  other:
                    Segments: [{Kind: constant_string, Value: '<'}]
                  opening:
                    Choice: [{Ref: left}, {Ref: other}]
                  root:
                    Segments:
                    - {Ref: opening}
                    - {Ref: outer}
                    - {Kind: constant_string, Value: ']'}
                """ + TYPE_PROFILE);
        Assert.assertEquals(c.extractVariableValues("profile", "type_name", "[id:7]"),
                Map.of("personId", new AIcdSingleNameComponentValue("7")));
        Assert.assertEquals(c.extractVariableValues("profile", "type_name", "<user:bob]"),
                Map.of("userName", new AIcdSingleNameComponentValue("bob")));
        Assert.assertEquals(c.extractVariableValues("profile", "type_name", "[pairs:x=1;y=2;]"),
                Map.of("key", new AIcdMultipleNameComponentValue(List.of("x", "y")),
                        "value", new AIcdMultipleNameComponentValue(List.of("1", "2"))));
        Assert.assertEquals(c.extractVariableValues("profile", "type_name", "<pairs:]"),
                Map.of("key", new AIcdMultipleNameComponentValue(List.of()),
                        "value", new AIcdMultipleNameComponentValue(List.of())));
        Assert.assertFalse(c.isNameValueMatchingConvention("profile", "type_name", "[id:7"));
    }

    @Test
    public void testAmbiguousChoiceDoesNotDependOnOrder() throws Exception {
        String defs = """
                NameCompositions:
                  a:
                    Segments: [{Kind: variable, Name: value, Regexp: '[a-z]+'}]
                  b:
                    Segments: [{Kind: variable, Name: value, Regexp: '[a-z0-9]+'}]
                  root:
                    Choice: %s
                """;
        for (String order : List.of("[{Ref: a}, {Ref: b}]", "[{Ref: b}, {Ref: a}]")) {
            var c = catalog(defs.formatted(order) + TYPE_PROFILE);
            Assert.assertEquals(c.extractVariableValues("profile", "type_name", "abc0"),
                    Map.of("value", new AIcdSingleNameComponentValue("abc0")));
            var error = rejects(AMBIGUOUS_CHOICE_PARSE, () -> c.extractVariableValues("profile", "type_name", "abc"));
            Assert.assertEquals(error.getDiagnostic().parameters().get("compositionId"), "profile/type_name");
            String paths = error.getDiagnostic().parameters().get("matchingAlternatives").toString();
            Assert.assertTrue(paths.contains("root -> a") && paths.contains("root -> b"));
            rejects(AMBIGUOUS_CHOICE_PARSE, () -> c.isNameValueMatchingConvention("profile", "type_name", "abc"));
        }
        var identical = catalog(defs.replace("[a-z0-9]+", "[a-z]+")
                .formatted("[{Ref: a}, {Ref: b}]") + TYPE_PROFILE);
        rejects(AMBIGUOUS_CHOICE_PARSE, () -> identical.isNameValueMatchingConvention("profile", "type_name", "abc"));
    }

    @Test
    public void testFilenameRecognition() throws Exception {
        String defs = VERSIONS + """
              - NameCompositionId: txt
                Segments: [{Kind: constant_string, Value: .txt}]
              - NameCompositionId: xml
                Segments: [{Kind: constant_string, Value: .xml}]
              - NameCompositionId: suffix
                Choice: [{Ref: txt}, {Ref: xml}]
            NameConventions:
              profile:
                StructureNaming: {file_name_stem: root, file_name_suffix: suffix}
              second:
                StructureNaming: {file_name_stem: prefixed, file_name_suffix: txt}
            """;
        var c = catalog(defs);
        Assert.assertEquals(c.recognizeFilename("123.xml", null).variables(),
                Map.of("version", new AIcdSingleNameComponentValue("123")));
        Assert.assertEquals(c.recognizeFilename("v123.txt", Set.of("profile")).conventionName(), "profile");
        Assert.assertNull(c.recognizeFilename("x.txt", null));
        rejects(AMBIGUOUS_FILENAME, () -> c.recognizeFilename("v123.txt", null));
        var ambiguous = catalog(defs.replace("Value: .xml", "Value: .txt"));
        rejects(AMBIGUOUS_CHOICE_PARSE, () -> ambiguous.recognizeFilename("v123.txt", Set.of("profile")));
    }

    @Test
    public void testInvalidUnusedChoicesAndReferences() throws Exception {
        for (String malformed : List.of(
                "Choice: [{Ref: bare}]",
                "Choice: bare",
                "Choice: [null, {Ref: bare}]",
                "Choice: [{Ref: bare, Extra: true}, {Ref: prefixed}]",
                "Choice: [{Ref: ' '}, {Ref: bare}]")) {
            rejects(INVALID_CHOICE_DEFINITION, () -> catalog(VERSIONS + "  - NameCompositionId: unused\n    " + malformed + "\n"));
        }
        rejects(INVALID_CHOICE_DEFINITION, () -> catalog(VERSIONS + """
                  - NameCompositionId: unused
                    Choice: [{Ref: bare}, {Ref: prefixed}]
                    Segments: [{Kind: constant_string, Value: x}]
                """));
        rejects(DUPLICATE_DEFINITION, () -> catalog(VERSIONS + "  - NameCompositionId: unused\n    Choice: [{Ref: bare}, {Ref: bare}]\n"));
        rejects(UNRESOLVED_COMPOSITION_REFERENCE, () -> catalog(VERSIONS + "  - NameCompositionId: unused\n    Choice: [{Ref: bare}, {Ref: missing}]\n"));
        rejects(CYCLIC_COMPOSITION_REFERENCE, () -> catalog(VERSIONS + """
                  - NameCompositionId: unused
                    Choice: [{Ref: bare}, {Ref: loop}]
                  - NameCompositionId: loop
                    Segments: [{Ref: unused}]
                """));
        rejects(UNSUPPORTED_REPEATED_CHOICE, () -> catalog(VERSIONS + """
                  - NameCompositionId: indirect
                    Segments: [{Ref: root}]
                  - NameCompositionId: repeat
                    Segments:
                    - Ref: indirect
                      MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}
                """));
        rejects(DUPLICATE_CAPTURE_NAME, () -> catalog(VERSIONS + """
                  - NameCompositionId: bad
                    Segments:
                    - {Kind: variable, Name: x, Regexp: a}
                    - {Kind: variable, Name: x, Regexp: b}
                  - NameCompositionId: unused
                    Choice: [{Ref: bare}, {Ref: bad}]
                """));
        rejects(INVALID_CHOICE_DEFINITION, () -> catalog(VERSIONS + """
                  - NameCompositionId: unused
                    Choice: [{Ref: bare}, {Ref: fragment}]
                NameFragments:
                  fragment:
                    Segments: [{Kind: constant_string, Value: a}]
                """));
    }

    @Test
    public void testCrossCatalogChoiceResolution() throws Exception {
        Path first = Files.createTempFile("naming-choice-main-", ".yml");
        Path second = Files.createTempFile("naming-choice-branches-", ".yml");
        try {
            Files.writeString(first, """
                    NameCompositions:
                      root:
                        Choice: [{Ref: prefixed}, {Ref: bare}]
                    """ + TYPE_PROFILE);
            Files.writeString(second, VERSIONS.substring(0, VERSIONS.indexOf("  - NameCompositionId: root")));
            rejects(UNRESOLVED_COMPOSITION_REFERENCE, () -> AIcNameConventionCatalog.load(first));
            for (List<String> sources : List.of(
                    List.of(first.toString(), second.toString()), List.of(second.toString(), first.toString()))) {
                var c = AIcNameConventionCatalog.loadAll(sources);
                Assert.assertEquals(c.extractVariableValues("profile", "type_name", "v7"),
                        Map.of("version", new AIcdSingleNameComponentValue("7")));
            }
            rejects(UNRESOLVED_COMPOSITION_REFERENCE, () -> AIcNameConventionCatalog.loadAll(List.of(first.toString())));
        } finally {
            Files.deleteIfExists(first);
            Files.deleteIfExists(second);
        }
    }

    @Test
    public void testChoiceConversionDiagnosticsAndOverrides() throws Exception {
        var c = catalog(VERSIONS + """
                NameConventions:
                  profile:
                    StructureNaming: {type_name: root, file_name_stem: bare, file_name_suffix: prefixed}
                """);
        Assert.assertEquals(c.convert("v123", "profile", c, "profile", "file_name_stem", "type_name", Map.of()), "123");
        Assert.assertEquals(c.convert("123", "profile", c, "profile", "file_name_suffix", "file_name_stem",
                Map.of("version", new AIcdSingleNameComponentValue("456"))), "v456");
        rejects(AMBIGUOUS_CHOICE_CONVERSION, () -> c.convert("123", "profile", c, "profile", "type_name", "file_name_stem", Map.of()));
        rejects(NO_CONVERTIBLE_CHOICE_VARIANT, () -> c.convert("123", "profile", c, "profile", "type_name", "file_name_stem",
                Map.of("version", new AIcdSingleNameComponentValue("bad"))));
    }
    @Test
    public void testNestedChoiceConversionOfParallelComponents() throws Exception {
        var locCatalog = catalog("""
                VariableConventions:
                  camel: {Regexp: '[A-Z][A-Za-z0-9]*', ConversionStyle: upper_camel}
                  snake: {Regexp: '[a-z]+(?:_[a-z]+)*', ConversionStyle: lower_snake}
                NameCompositions:
                  sourcePair:
                    Segments:
                    - {Kind: variable, Name: key, Convention: camel}
                    - {Kind: constant_string, Value: '='}
                    - {Kind: variable, Name: value, Regexp: '[0-9]+'}
                    - {Kind: constant_string, Value: ';'}
                  targetPair:
                    Segments:
                    - {Kind: variable, Name: key, Convention: snake}
                    - {Kind: constant_string, Value: '='}
                    - {Kind: variable, Name: value, Regexp: '[0-9]+'}
                    - {Kind: constant_string, Value: ';'}
                  sourceList:
                    Segments:
                    - {Kind: constant_string, Value: 'src:'}
                    - {Ref: sourcePair, MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}}
                  targetList:
                    Segments:
                    - {Kind: constant_string, Value: 'dst:'}
                    - {Ref: targetPair, MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}}
                  plain:
                    Segments: [{Kind: variable, Name: plain, Regexp: '[a-z]+'}]
                  other:
                    Segments: [{Kind: constant_string, Value: 'other:'}, {Kind: variable, Name: other, Regexp: '[0-9]+'}]
                  inner:
                    Choice: [{Ref: targetList}, {Ref: plain}]
                  outer:
                    Choice: [{Ref: inner}, {Ref: other}]
                  source:
                    Choice: [{Ref: sourceList}, {Ref: plain}]
                  target:
                    Segments: [{Kind: constant_string, Value: '['}, {Ref: outer}, {Kind: constant_string, Value: ']'}]
                NameConventions:
                  profile:
                    StructureNaming: {type_name: source, target: target}
                """);
        Assert.assertEquals(locCatalog.convert("src:FirstName=1;LastName=2;", "profile", locCatalog, "profile", "target", "type_name", Map.of()), "[dst:first_name=1;last_name=2;]");
        Assert.assertEquals(locCatalog.convert("src:", "profile", locCatalog, "profile", "target", "type_name", Map.of()), "[dst:]");
        Assert.assertEquals(locCatalog.convert("abc", "profile", locCatalog, "profile", "target", "type_name", Map.of()), "[abc]");
        Assert.assertEquals(locCatalog.convert("src:FirstName=1;", "profile", locCatalog, "profile", "target", "type_name", Map.of("key", new AIcdMultipleNameComponentValue(List.of("custom_key")))), "[dst:custom_key=1;]");
        rejects(NO_CONVERTIBLE_CHOICE_VARIANT, () -> locCatalog.convert("src:FirstName=1;", "profile", locCatalog, "profile", "target", "type_name", Map.of("key", new AIcdMultipleNameComponentValue(List.of()))));
    }
    @Test
    public void testFirstMatchAndRegisteredConventions() throws Exception {
        var locCatalog = catalog("""
                NameCompositions:
                  a:
                    Segments: [{Kind: variable, Name: value, Regexp: '[a-z]+'}]
                  b:
                    Segments: [{Kind: variable, Name: value, Regexp: '[a-z0-9]+'}]
                  inner:
                    ChoiceResolutionKind: first_match
                    Choice: [{Ref: a}, {Ref: b}]
                  other:
                    Segments: [{Kind: constant_string, Value: '!'}]
                  root:
                    Choice: [{Ref: inner}, {Ref: other}]
                NameConventions:
                  profile:
                    StructureNaming: {type_name: root}
                  a:
                    StructureNaming: {type_name: a}
                  b:
                    StructureNaming: {type_name: b}
                  inner:
                    StructureNaming: {type_name: inner}
                """);
        var locResult = locCatalog.extractVariableValuesWithConventions("profile", "type_name", "abc");
        Assert.assertEquals(locResult.components(), Map.of("value", new AIcdSingleNameComponentValue("abc")));
        Assert.assertEquals(locResult.matchedConventionIds(), List.of("profile", "inner", "a"));
        Assert.assertEquals(locCatalog.extractVariableValuesWithConventions("profile", "type_name", "abc0").matchedConventionIds(),
                List.of("profile", "inner", "b"));
        rejects(AMBIGUOUS_CHOICE_FORMAT, () -> locCatalog.composeNameValue("profile", "type_name", locResult.components()));
        rejects(INVALID_CHOICE_DEFINITION, () -> catalog(VERSIONS.replace("Choice: [{Ref: prefixed}", "ChoiceResolutionKind: unknown\n    Choice: [{Ref: prefixed}") + TYPE_PROFILE));
    }

    @Test
    public void testVersionedSchemaIdentityConventions() throws Exception {
        var locCatalog = AIcNameConventionCatalog.loadResource("standard-schema-identity-conventions.yml");
        String locRoot = "standard-schema-identity_1";
        String locRole = "schema_identity";
        for (String[] locCase : new String[][] {
                {"HTTPS://example.org/a/model_1.2", "https", "versioned-underscore", "1.2"},
                {"http://example.org/model-v2", "http", "versioned-v-suffix", "2"},
                {"file:///a/model/2.1", "file", "versioned-path", "2.1"},
                {"git+ssh://server/v2/model", "url", "versioned-v-prefix-path", "2"},
                {"https://example.org/model/v2", "https", "versioned-v-path", "2"},
                {"URN:example:model:2.1", "urn", "versioned-path", "2.1"},
                {"model-2", "plain", "versioned-hyphen", "2"},
                {"model", "plain", "unversioned", null}}) {
            var locResult = locCatalog.extractVariableValuesWithConventions(locRoot, locRole, locCase[0]);
            String locLeaf = "standard-" + locCase[1] + "-" + locCase[2] + "-schema-identity_1";
            Assert.assertEquals(locResult.components().get("schemaName"), new AIcdSingleNameComponentValue("model"));
            Assert.assertEquals(locResult.components().get("schemaVersion"),
                    locCase[3] == null ? null : new AIcdSingleNameComponentValue(locCase[3]));
            Assert.assertEquals(locResult.matchedConventionIds(), List.of(locRoot,
                    "standard-" + locCase[1] + "-schema-identity_1", locLeaf));
            Assert.assertEquals(locCatalog.composeNameValue(locLeaf, locRole, locResult.components()), locCase[0]);
            Assert.assertEquals(locCatalog.extractVariableValues(locRoot, locRole, locCase[0]), locResult.components());
            if (!Set.of("url", "plain").contains(locCase[1]))
                Assert.assertFalse(locCatalog.isNameValueMatchingConvention("standard-url-schema-identity_1", locRole, locCase[0]));
        }
    }

    /** Each variable can use a different input lexical convention, independent of domain. */
    @Test
    public void testComposeNameValueWithIndependentVariableConventions() throws Exception {
        var c = catalog("""
                VariableConventions:
                  snake: {Regexp: '[a-z_]+', ConversionStyle: lower_snake}
                  camel: {Regexp: '[A-Z][A-Za-z]+', ConversionStyle: upper_camel}
                  kebab: {Regexp: '[a-z-]+', ConversionStyle: lower_kebab}
                NameCompositions:
                  pair:
                    Segments:
                    - {Kind: variable, Name: region, Convention: camel}
                    - {Kind: constant_string, Value: '/'}
                    - {Kind: variable, Name: category, Convention: camel}
                NameConventions:
                  pair:
                    StructureNaming: {qualified_name: pair}
                  disabled:
                    StructureNaming: {qualified_name: ''}
                """);
        Assert.assertEquals(c.getNameConventionIds(), Set.of("pair", "disabled"));
        Assert.assertEquals(c.getNameConventionIds(Set.of("qualified_name")), Set.of("pair"));
        Assert.assertTrue(c.hasStructuralRole("pair", "qualified_name"));
        Assert.assertFalse(c.hasStructuralRole("disabled", "qualified_name"));
        Assert.assertEquals(c.resolveVariableConventionId("pair", "qualified_name", "region"), "camel");
        Assert.assertNull(c.resolveVariableConventionId("pair", "qualified_name", "missing"));
        String name = c.composeNameValue("pair", "qualified_name",
                Map.of("region", new AIcdSingleNameComponentValue("central_europe"),
                        "category", new AIcdSingleNameComponentValue("user-account")),
                Map.of("region", "snake", "category", "kebab"));
        Assert.assertEquals(name, "CentralEurope/UserAccount");
        Assert.assertEquals(c.extractVariableValues("pair", "qualified_name", name),
                Map.of("region", new AIcdSingleNameComponentValue("CentralEurope"),
                        "category", new AIcdSingleNameComponentValue("UserAccount")));
        Assert.assertTrue(c.isNameValueMatchingConvention("pair", "qualified_name", name));
    }
}
