package eu.algites.lib.naming.convention.impl.standard;

import eu.algites.lib.naming.convention.AIiNameConventionCatalog;
import eu.algites.lib.naming.convention.AIiNameConventionCatalogProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class AItcStandardCatalogProviderTest {
    private static final class Catalog extends AIcAbstractStandardNameConventionCatalog {
        private final List<URL> sources;
        Catalog(List<URL> aSources) { sources = aSources; }
        @Override protected List<URL> getCatalogSourceUrls() { return sources; }
    }

    @Test
    public void testFactoryLoadsMultipleSources() throws IOException {
        Path locFirst = Files.createTempFile("naming-first-", ".yml");
        Path locSecond = Files.createTempFile("naming-second-", ".yml");
        try {
            String locTemplate = """
                    SourceStructureNameConventions:
                      NameConventions:
                        NameConvention:
                          - name: %s
                            StructureNaming:
                              Rule:
                                - StructuralRoleId: example
                                  Value: example-stem
                    """;
            Files.writeString(locFirst, locTemplate.formatted("first_1"));
            Files.writeString(locSecond, locTemplate.formatted("second_1"));
            List<URL> locSources = List.of(locFirst.toUri().toURL(), locSecond.toUri().toURL());
            AIiNameConventionCatalogProviderFactory<AIiNameConventionCatalog, AIiCategoryProviderResolutionContext> locFactory =
                    new AIiNameConventionCatalogProviderFactory<>() {
                public Class<AIiNameConventionCatalog> getImplementationInterfaceType() { return AIiNameConventionCatalog.class; }
                public Class<AIiCategoryProviderResolutionContext> getContextInterfaceType() { return AIiCategoryProviderResolutionContext.class; }
                public AIiNameConventionCatalog createInstance(String aCategory, AIiCategoryProviderResolutionContext aContext) {
                    Catalog locCatalog = new Catalog(locSources);
                    try { locCatalog.initializeCatalog(); }
                    catch (IOException locException) { throw new UncheckedIOException(locException); }
                    return locCatalog;
                }
            };
            AIiNameConventionCatalog locCatalog = locFactory.createInstance("example", null);
            Assert.assertEquals(locCatalog.getNameConventionIds(Set.of("example")), Set.of("first_1", "second_1"));
            Assert.expectThrows(IllegalStateException.class, () -> ((Catalog) locCatalog).initializeCatalog());
        } finally {
            Files.deleteIfExists(locFirst);
            Files.deleteIfExists(locSecond);
        }
    }
    @Test
    public void testCustomCatalogApplication() throws IOException {
        Path locBase = Files.createTempFile("naming-base-", ".yml");
        Path locCustom = Files.createTempFile("naming-custom-", ".yml");
        try {
            Files.writeString(locBase, """
                    NameCompositions:
                      original: {Segments: [{Kind: constant_string, Value: old}]}
                      shared: {Segments: [{Kind: constant_string, Value: shared}]}
                    NameConventions:
                      example: {StructureNaming: {type_name: original}}
                    """);
            Files.writeString(locCustom, """
                    NameCompositions:
                      original: {Segments: [{Kind: constant_string, Value: new}]}
                      additional: {Segments: [{Ref: shared}]}
                    NameConventions:
                      extra: {StructureNaming: {type_name: additional}}
                    """);
            Catalog locStandard = new Catalog(List.of(locBase.toUri().toURL()));
            locStandard.initializeCatalog();
            var locOverlay = new AIcCustomNameConventionCatalog(List.of(locCustom.toUri().toURL()));
            var locEffective = locStandard.createNewCatalogByApplyOf(locOverlay);
            Assert.assertEquals(locEffective.composeNameValue("example", "type_name", java.util.Map.of()), "new");
            Assert.assertEquals(locEffective.composeNameValue("extra", "type_name", java.util.Map.of()), "shared");
            Assert.assertEquals(locStandard.composeNameValue("example", "type_name", java.util.Map.of()), "old");
            Assert.assertEquals(locStandard.getNameConventionIds(), Set.of("example"));
            Assert.assertNotSame(locEffective, locStandard.createNewCatalogByApplyOf(locOverlay));
            Files.writeString(locCustom, "NameCompositions: {original: {Segments: [{Ref: missing}]}}\n");
            var locInvalid = new AIcCustomNameConventionCatalog(List.of(locCustom.toUri().toURL()));
            Assert.expectThrows(RuntimeException.class, () -> locStandard.createNewCatalogByApplyOf(locInvalid));
            Assert.assertEquals(locStandard.composeNameValue("example", "type_name", java.util.Map.of()), "old");
        } finally {
            Files.deleteIfExists(locBase);
            Files.deleteIfExists(locCustom);
        }
    }
}
