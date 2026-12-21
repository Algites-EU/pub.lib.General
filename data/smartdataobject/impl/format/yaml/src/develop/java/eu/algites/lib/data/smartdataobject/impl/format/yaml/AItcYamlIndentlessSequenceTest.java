package eu.algites.lib.data.smartdataobject.impl.format.yaml;

import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class AItcYamlIndentlessSequenceTest {
    @Test public void indentlessSequenceAndFollowingMapping() {
        var locExpected = Map.of("Tags", List.of("alpha", "beta"), "Name", "example");
        Assert.assertEquals(AIsYamlSyntax.parse("Tags:\n- alpha\n- beta\nName: example\n"), locExpected);
        Assert.assertEquals(AIsYamlSyntax.parse("Tags:\n  - alpha\n  - beta\nName: example\n"), locExpected);
        Assert.assertEquals(AIsYamlSyntax.parse(AIsYamlSyntax.write(locExpected)), locExpected);
    }
    @Test public void nestedIndentlessSequence() {
        var locExpected = Map.of("Outer", Map.of("Tags", List.of("alpha"), "Name", "example"));
        Assert.assertEquals(AIsYamlSyntax.parse("Outer:\n  Tags:\n  - alpha\n  Name: example\n"), locExpected);
    }
    @Test public void compactAndExpandedSequenceMappings() {
        var locExpected = List.of(Map.of("Key", "timeout", "Value", "fast"),
                Map.of("Key", "options", "Value", Map.of("flags", List.of(true, false))),
                "https://example.org", "a: b", Map.of("Key", "last"));
        Assert.assertEquals(AIsYamlSyntax.parse("- Key: timeout\n  Value: fast\n-\n  Key: options\n  Value:\n    flags:\n    - true\n    - false\n- https://example.org\n- 'a: b'\n- Key: last\n"), locExpected);
        Assert.assertEquals(AIsYamlSyntax.parse(AIsYamlSyntax.write(locExpected)), locExpected);
    }
    @Test public void nestedCompactMappings() {
        var locExpected = List.of(Map.of("Outer", List.of(Map.of("Key", "value")), "Name", "example"));
        Assert.assertEquals(AIsYamlSyntax.parse("- Outer:\n  - Key: value\n  Name: example\n"), locExpected);
    }
    @Test public void cataloguedSyntaxErrors() {
        var locError = Assert.expectThrows(IllegalArgumentException.class,
                () -> AIsYamlSyntax.parse("Name: example\n- alpha\n"));
        Assert.assertTrue(locError.getMessage().contains("Invalid YAML document syntax at line 2, column 1"));
        var locUnsupported = Assert.expectThrows(IllegalArgumentException.class,
                () -> AIsYamlSyntax.parse("? key\n: value\n"));
        Assert.assertTrue(locUnsupported.getMessage().contains("Unsupported YAML syntax construction at line 1, column 1"));
    }
    @Test public void unexpectedSequenceAfterScalarIsRejected() {
        Assert.expectThrows(IllegalArgumentException.class,
                () -> AIsYamlSyntax.parse("Name: example\n- alpha\n"));
    }
}
