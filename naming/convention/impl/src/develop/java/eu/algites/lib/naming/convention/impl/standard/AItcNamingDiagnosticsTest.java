package eu.algites.lib.naming.convention.impl.standard;

import eu.algites.lib.naming.convention.*;
import static eu.algites.lib.naming.convention.AIsNamingDiagnosticIds.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class AItcNamingDiagnosticsTest {
    @Test
    public void testPublicValueDiagnostics() {
        var missing = Assert.expectThrows(AIcNamingException.class,
                () -> AIiNameComponentValue.requireSingleValue(Map.of(), "identifier"));
        Assert.assertEquals(missing.getDiagnostic().definitionId(), MISSING_NAMING_VARIABLE);
        Assert.assertEquals(missing.getDiagnostic().parameters().get("variableName"), "identifier");
        Assert.assertNotNull(missing.getDiagnostic().hint());
        var invalid = Assert.expectThrows(AIcNamingException.class,
                () -> AIiNameComponentValue.requireSingleValue(
                    Map.of("identifier", new AIcdMultipleNameComponentValue(List.of("x"))), "identifier"));
        Assert.assertEquals(invalid.getDiagnostic().definitionId(), INVALID_COMPONENT_VALUE_KIND);
        Assert.assertEquals(invalid.getDiagnostic().parameters().get("expectedKind"), "single");
        Assert.assertTrue(invalid.getMessage().contains("Hint:"));
    }

    @Test
    public void testMissingRepeatedReference() throws Exception {
        Path path = Files.createTempFile("naming-diagnostic-", ".yml");
        try {
            Files.writeString(path, """
                NameCompositions:
                  root:
                    Segments:
                      - Ref: missing
                        MultiValueContent: {MinOccurrences: 0, MaxOccurrences: unbounded}
                """);
            var ex = Assert.expectThrows(AIcNamingException.class, () -> AIcNameConventionCatalog.load(path));
            Assert.assertEquals(ex.getDiagnostic().definitionId(), UNRESOLVED_COMPOSITION_REFERENCE);
            Assert.assertEquals(ex.getDiagnostic().parameters().get("reference"), "missing");
            Assert.assertEquals(ex.getDiagnostic().parameters().get("referenceChain"), "root -> missing");
            Assert.assertEquals(ex.getDiagnostic().parameters().get("catalogSource"), path.toAbsolutePath().normalize().toString());
            Assert.assertNotNull(ex.getDiagnostic().hint());
        } finally { Files.deleteIfExists(path); }
    }

    @Test
    public void testMalformedYamlKeepsIOExceptionAndCause() throws Exception {
        Path path = Files.createTempFile("naming-diagnostic-", ".yml");
        try {
            Files.writeString(path, "broken: [");
            var ex = Assert.expectThrows(java.io.IOException.class, () -> AIcNameConventionCatalog.load(path));
            Assert.assertTrue(ex.getCause() instanceof AIcNamingException);
            var diagnostic = ((AIcNamingException) ex.getCause()).getDiagnostic();
            Assert.assertEquals(diagnostic.definitionId(), INVALID_CATALOG_SYNTAX);
            Assert.assertTrue(diagnostic.parameters().get("line") instanceof Integer);
            Assert.assertNotNull(diagnostic.hint());
        } finally { Files.deleteIfExists(path); }
    }
}
