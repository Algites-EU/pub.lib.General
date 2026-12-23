package eu.algites.lib.naming.convention.profile.algites;

import eu.algites.lib.naming.convention.impl.standard.AIcNameConventionCatalog;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

/** N7a/N7b: validation and matching of repeated naming regions. */
public final class AItcRepeatedNamingPatternsTest {
    private static AIcNameConventionCatalog load(String aCompositions) throws Exception {
        Path locFile = Files.createTempFile("repeated-naming", ".yml");
        try {
            Files.writeString(locFile, """
                    VariableConventions:
                      VariableConvention:
                        - name: letter
                          Regexp: '[a-z]'
                    NameCompositions:
                    """ + aCompositions + """
                    NameConventions:
                      profile:
                        StructureNaming:
                          type_name: root
                    """);
            return AIcNameConventionCatalog.load(locFile);
        } finally {
            Files.deleteIfExists(locFile);
        }
    }

    @Test
    public void directRepetition() throws Exception {
        for (String locPayload : new String[] {
                "NameRegexp: {Name: letter, Regexp: '[a-z]', MultiValueContent: {MinOccurrences: 1, MaxOccurrences: 3}}",
                "NameConvention: {Name: letter, Convention: letter, MultiValueContent: {MinOccurrences: 1, MaxOccurrences: 3}}"}) {
            var locCatalog = load("""
                      root:
                        Segments:
                          - NameFragmentsSegmentValue:
                              Kind: variable
                              Content:
                    """ + "            " + locPayload + "\n");
            Assert.assertTrue(locCatalog.isNameValueMatchingConvention("profile", "type_name", "a"));
            Assert.assertTrue(locCatalog.isNameValueMatchingConvention("profile", "type_name", "abc"));
            Assert.assertFalse(locCatalog.isNameValueMatchingConvention("profile", "type_name", ""));
            Assert.assertFalse(locCatalog.isNameValueMatchingConvention("profile", "type_name", "abcd"));
            Assert.assertFalse(locCatalog.isNameValueMatchingConvention("profile", "type_name", "A"));
            var values = Map.<String, eu.algites.lib.naming.convention.AIiNameComponentValue>of("letter", new eu.algites.lib.naming.convention.AIcdMultipleNameComponentValue(java.util.List.of("a", "b", "c")));
            Assert.assertEquals(locCatalog.extractVariableValues("profile", "type_name", "abc"), values);
            Assert.assertEquals(locCatalog.composeNameValue("profile", "type_name", values), "abc");
            Assert.expectThrows(IllegalArgumentException.class,
                    () -> locCatalog.composeNameValue("profile", "type_name", Map.of()));
        }
    }

    @Test
    public void repeatedReferenceWithMultipleVariables() throws Exception {
        var locCatalog = load("""
                  pair:
                    Segments:
                      - {Kind: variable, Name: key, Regexp: '[a-z]+'}
                      - {Kind: constant_string, Value: '='}
                      - {Kind: variable, Name: value, Regexp: '[0-9]+'}
                      - {Kind: constant_string, Value: ';'}
                  alias:
                    Segments:
                      - {Ref: pair}
                  root:
                    Segments:
                      - {Kind: constant_string, Value: '['}
                      - NameFragmentsSegmentReference:
                          Ref: alias
                          MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}
                      - {Kind: constant_string, Value: ']'}
                """);
        Assert.assertTrue(locCatalog.isNameValueMatchingConvention("profile", "type_name", "[width=100;height=200;]"));
        Assert.assertTrue(locCatalog.isNameValueMatchingConvention("profile", "type_name", "[]"));
        var values = locCatalog.extractVariableValues("profile", "type_name", "[width=100;height=200;]");
        Assert.assertEquals(values.get("key"), new eu.algites.lib.naming.convention.AIcdMultipleNameComponentValue(java.util.List.of("width", "height")));
        Assert.assertEquals(values.get("value"), new eu.algites.lib.naming.convention.AIcdMultipleNameComponentValue(java.util.List.of("100", "200")));
        Assert.assertEquals(locCatalog.composeNameValue("profile", "type_name", values), "[width=100;height=200;]");
        Assert.assertFalse(locCatalog.isNameValueMatchingConvention("profile", "type_name", "[width=100;height=200]"));
        Assert.assertEquals(locCatalog.expandedSegments("profile", "type_name").get(1).path("Repeat").size(), 4);
    }

    @Test
    public void repeatedPath() throws Exception {
        var locCatalog = load("""
                  path:
                    Segments:
                      - {Kind: variable, Name: schemaPath, Regexp: '[^/]+'}
                      - {Kind: constant_string, Value: '/'}
                  root:
                    Segments:
                      - {Ref: path, MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}}
                """);
        Assert.assertTrue(locCatalog.isNameValueMatchingConvention("profile", "type_name", "eu/algites/example/"));
        Assert.assertFalse(locCatalog.isNameValueMatchingConvention("profile", "type_name", "eu/algites/example"));
        Assert.assertTrue(locCatalog.isNameValueMatchingConvention("profile", "type_name", ""));
    }

    @Test
    public void invalidRepetitionFailsAtLoading() {
        for (String locBody : new String[] {
                "{Kind: constant_string, Value: '/'}",
                "{Kind: variable, Name: x, Regexp: 'a*'}",
                "{Kind: variable, Name: x, Regexp: a, MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}}",
                "{Ref: root}"}) {
            Assert.expectThrows(IllegalArgumentException.class, () -> load("""
                      body:
                        Segments:
                          - """ + " " + locBody + "\n" + """
                      root:
                        Segments:
                          - {Ref: body, MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}}
                    """));
        }
        for (String locBounds : new String[] {
                "{MinOccurrences: -1, MaxOccurrences: unbounded}",
                "{MinOccurrences: 2, MaxOccurrences: 1}",
                "{MinOccurrences: 0, MaxOccurrences: '5'}",
                "{MinOccurrences: true, MaxOccurrences: 1}",
                "{MinOccurrences: 0, MaxOccurrences: 2147483648}",
                "{MinOccurrences: 0}"}) {
            Assert.expectThrows(IllegalArgumentException.class, () -> load("""
                      root:
                        Segments:
                          - {Kind: variable, Name: x, Regexp: a, MultiValueContent: """ + " " + locBounds + "}\n"));
        }
        Assert.expectThrows(IllegalArgumentException.class, () -> load("""
                  root:
                    Segments:
                      - {Ref: missing, MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}}
                """));
    }
}
