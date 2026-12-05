package eu.algites.lib.factory.cpdiscovery.impl.standard;

import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderRegistry;
import java.util.ServiceLoader;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Tests the actual product service registration, using the normal test classpath. */
public class AItcCategoryProviderRegistryDiscoveryTest {
    @Test
    public void testStandardRegistryIsDiscoverable() {
        var locProviders = ServiceLoader.load(AIiCategoryProviderRegistry.class).stream()
                .filter(aProvider -> aProvider.type() == AIcCategoryProviderRegistry.class).toList();
        Assert.assertEquals(locProviders.size(), 1);
        Assert.assertEquals(locProviders.get(0).get().getClass(), AIcCategoryProviderRegistry.class);
    }
}
