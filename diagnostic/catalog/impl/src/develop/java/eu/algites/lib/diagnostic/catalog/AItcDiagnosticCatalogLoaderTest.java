package eu.algites.lib.diagnostic.catalog;

import java.nio.file.Files;
import java.util.Map;
import org.testng.annotations.Test;
import static org.testng.Assert.*;

public final class AItcDiagnosticCatalogLoaderTest {
    @Test public void loadAndRender() throws Exception {
        var locFile = Files.createTempFile("catalog", ".yml");
        try {
            Files.writeString(locFile, "Id: test\nDefinitions:\n  - Id: example\n    LifecycleStatus: ACTIVE\n    Notice: Historical context\n    ReplacedByDefinitionIds: [test-000002]\n    Message: 'Value {count}'\n    Parameters:\n      - Id: count\n        Type: INTEGER\n");
            var locCatalog = AIsDiagnosticCatalogLoader.load(locFile.toUri().toURL(), "test");
            assertEquals(locCatalog.create("example", Map.of("count", 10)).message(), "Value 10");
            assertMissing(AIsDiagnosticCatalogLoader.load(locFile.toUri().toURL(), "wrong"), "wrong");
            Files.writeString(locFile, "Id: test\nId: test\n");
            assertMissing(AIsDiagnosticCatalogLoader.load(locFile.toUri().toURL(), "test"), "test");
        } finally { Files.deleteIfExists(locFile); }
    }
    @Test public void lifecycleStatusRequiredAndPrefixWarningNonFatal() throws Exception {
        var locFile = Files.createTempFile("catalog-lifecycle", ".yml");
        try {
            for (var locStatus : AIngLifecycleStatus_1.values()) {
                Files.writeString(locFile, "Id: test\nDefinitions:\n  - Id: other-000001\n    Message: Hello\n    LifecycleStatus: " + locStatus.code() + "\n    IntroducedInVersion: '1'\n    DeprecatedInVersion: '2'\n    RetiredInVersion: '3'\n    Notice: Historical context\n    ReplacedByDefinitionIds: [test-000002]\n");
                var locCatalog = AIsDiagnosticCatalogLoader.load(locFile.toUri().toURL(), "test");
                assertEquals(locCatalog.create("other-000001", Map.of()).message(), "Hello");
            }
            for (var locStatus : new String[] {"", "    LifecycleStatus: UNKNOWN\n"}) {
                Files.writeString(locFile, "Id: test\nDefinitions:\n  - Id: test-000001\n    Message: Hello\n" + locStatus);
                assertMissing(AIsDiagnosticCatalogLoader.load(locFile.toUri().toURL(), "test"), "test");
            }
        } finally { Files.deleteIfExists(locFile); }
    }

    private static void assertMissing(AIiDiagnosticCatalog aCatalog, String aCategory) {
        assertTrue(aCatalog.getDefinitions().isEmpty());
        var locInfo = aCatalog.create("missing", Map.of("count", 10));
        assertEquals(locInfo.message(), "*** catalog " + aCategory + " does not contain the diagnostic item definition for code missing ***");
        assertEquals(locInfo.parameters(), Map.of("count", 10));
    }
    @Test public void missingResource() {
        assertMissing(AIsDiagnosticCatalogLoader.load(null, "test"), "test");
    }

    @Test public void modelLifecycleMetadata() {
        var locModel = new eu.algites.lib.diagnostic.catalog.impl.AIcgdDiagnosticInformationDefinition_1();
        locModel.setLifecycleStatus(AIngLifecycleStatus_1.DEPRECATED);
        locModel.setIntroducedInVersion("1");
        locModel.setDeprecatedInVersion("2");
        locModel.setRetiredInVersion("3");
        locModel.setNotice("Historical context");
        locModel.getReplacedByDefinitionIdsList().add("test-000002");
        var locRead = locModel.getReadOnlyProxy();
        assertEquals(locRead.getLifecycleStatus(), AIngLifecycleStatus_1.DEPRECATED);
        assertEquals(locRead.getIntroducedInVersion(), "1");
        assertEquals(locRead.getDeprecatedInVersion(), "2");
        assertEquals(locRead.getRetiredInVersion(), "3");
        assertEquals(locRead.getNotice(), "Historical context");
        assertEquals(locRead.getReplacedByDefinitionIdsList().get(0), "test-000002");
        locModel._unset_LifecycleStatus();
        assertFalse(locModel._isPresent_LifecycleStatus());
    }
}
