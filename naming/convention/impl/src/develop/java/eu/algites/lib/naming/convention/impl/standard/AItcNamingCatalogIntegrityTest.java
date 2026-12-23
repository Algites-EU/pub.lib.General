package eu.algites.lib.naming.convention.impl.standard;

import java.nio.file.Files;
import java.nio.file.Path;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Tests the real catalog parser and grammar independently of bootstrap helpers. */
public final class AItcNamingCatalogIntegrityTest {
    private static final String HEADER = """
            SourceStructureNameConventions:
              NameConventions:
                NameConvention:
            """;
    private static final String PROFILE = """
                  - name: example_1
                    StructureNaming:
                      Rule:
                        - StructuralRoleId: file_name_stem
                          Value: example-stem
            """;

    @Test
    public void testSharedGrammarConvertsToFlatLowercase() throws Exception {
        Assert.assertEquals(load("StandardConventionsFile: standard-conventions.yml\n")
                .convertVariableValueBetweenConventions("CustomerAddress", "upper_camel_case_1", "all_lower_1"),
                "customeraddress");
    }

    @Test
    public void testNamedRulesAreResolvedWithoutBootstrapHelpers() throws Exception {
        Assert.assertEquals(load(HEADER + PROFILE).compositionReference("example_1", "file_name_stem"), "example-stem");
    }

    @Test
    public void testDuplicateProfileAndStructureRoleAreRejected() {
        var locProfileError = Assert.expectThrows(IllegalArgumentException.class,
                () -> load(HEADER + PROFILE + PROFILE));
        Assert.assertTrue(locProfileError.getMessage().contains("ALG-LIB-NAM-ERR-00004"));
        var locRoleError = Assert.expectThrows(IllegalArgumentException.class,
                () -> load(HEADER + PROFILE + "            - StructuralRoleId: file_name_stem\n              Value: other-stem\n"));
        Assert.assertTrue(locRoleError.getMessage().contains("ALG-LIB-NAM-ERR-00004"));
    }

    @Test
    public void testStandardConventionsUri() throws Exception {
        Path locDirectory = Files.createTempDirectory("naming-uri-test-");
        Path locStandard = locDirectory.resolve("shared grammar.yml");
        Path locSpecific = Files.createDirectory(locDirectory.resolve("specific"));
        Path locCatalog = locSpecific.resolve("catalog.yml");
        try {
            try (var locInput = getClass().getClassLoader().getResourceAsStream(
                    "eu/algites/lib/naming/convention/standard-conventions.yml")) {
                Assert.assertNotNull(locInput);
                Files.copy(locInput, locStandard);
            }
            for (String locReference : new String[]{"../shared%20grammar.yml", locStandard.toUri().toString()}) {
                Files.writeString(locCatalog, "StandardConventionsFile: \"" + locReference + "\"\n");
                Assert.assertEquals(AIcNameConventionCatalog.load(locCatalog)
                        .convertVariableValueBetweenConventions("CustomerAddress", "upper_camel_case_1", "all_lower_1"),
                        "customeraddress");
            }
        } finally {
            Files.deleteIfExists(locCatalog);
            Files.deleteIfExists(locSpecific);
            Files.deleteIfExists(locStandard);
            Files.deleteIfExists(locDirectory);
        }
    }

    private static AIcNameConventionCatalog load(String aYaml) throws Exception {
        Path locDirectory = Files.createTempDirectory("naming-catalog-test-");
        Path locFile = locDirectory.resolve("catalog.yml");
        try {
            Files.writeString(locFile, aYaml);
            return AIcNameConventionCatalog.load(locFile);
        } finally {
            Files.deleteIfExists(locFile);
            Files.deleteIfExists(locDirectory);
        }
    }
}
