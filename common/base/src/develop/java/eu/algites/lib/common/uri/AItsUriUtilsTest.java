package eu.algites.lib.common.uri;

import java.util.List;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class AItsUriUtilsTest {
    @DataProvider
    public Object[][] identityComponents() {
        return new Object[][] {
            {"https://provider-a.org/a/b/c", List.of("provider-a.org", "a", "b", "c")},
            {"https://example.org/a/config_2.xsd", List.of("example.org", "a", "config_2.xsd")},
            {"urn:example:a.b.c", List.of("example", "a", "b", "c")},
            {"URN:example:a..b:c", List.of("example", "a", "b", "c")},
            {"configuration", List.of("configuration")},
            {"a.b.c", List.of("a.b.c")},
            {"https://example.org:8443/a//b/?q=1#x", List.of("example.org:8443", "a", "b")},
            {"https://[::1]:8080/a%2Fb/%2E", List.of("[::1]:8080", "a%2Fb", "%2E")},
            {"file:///a/b", List.of("a", "b")},
            {"https://example.org/", List.of("example.org")},
            {"urn:example:a.b?+r?=q#f", List.of("example", "a", "b")},
            {"mailto:a@example.org", List.of("mailto:a@example.org")},
            {"file:///", List.of("file:///")},
            {"urn:", List.of("urn:")},
            {"https://example.org/a.b", List.of("example.org", "a.b")},
        };
    }

    @Test(dataProvider = "identityComponents")
    public void testExtractIdentityPathComponents(String aIdentifier, List<String> aExpected) {
        Assert.assertEquals(AIsUriUtils.extractIdentityPathComponents(aIdentifier), aExpected);
    }

    @Test
    public void testEmptyIdentifier() {
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsUriUtils.extractIdentityPathComponents(null));
        Assert.expectThrows(IllegalArgumentException.class, () -> AIsUriUtils.extractIdentityPathComponents(""));
    }
}
