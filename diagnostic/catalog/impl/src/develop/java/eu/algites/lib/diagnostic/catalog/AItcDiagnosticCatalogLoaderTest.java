package eu.algites.lib.diagnostic.catalog;

import java.nio.file.Files;
import java.util.Map;
import org.testng.annotations.Test;
import static org.testng.Assert.*;

public final class AItcDiagnosticCatalogLoaderTest {
    @Test public void loadAndRender() throws Exception {
        var locFile = Files.createTempFile("catalog", ".yml");
        try {
            Files.writeString(locFile, "Id: test\nDefinitions:\n  - Id: example\n    Message: 'Value {count}'\n    Parameters:\n      - Id: count\n        Type: INTEGER\n");
            var locCatalog = AIsDiagnosticCatalogLoader.load(locFile.toUri().toURL(), "test");
            assertEquals(locCatalog.create("example", Map.of("count", 10)).message(), "Value 10");
            expectThrows(IllegalArgumentException.class, () -> AIsDiagnosticCatalogLoader.load(locFile.toUri().toURL(), "wrong"));
            Files.writeString(locFile, "Id: test\nId: test\n");
            expectThrows(IllegalArgumentException.class, () -> AIsDiagnosticCatalogLoader.load(locFile.toUri().toURL(), "test"));
        } finally { Files.deleteIfExists(locFile); }
    }
}
