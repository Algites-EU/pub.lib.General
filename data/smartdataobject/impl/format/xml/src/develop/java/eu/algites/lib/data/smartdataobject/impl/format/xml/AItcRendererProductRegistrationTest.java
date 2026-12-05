package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory;
import java.util.ServiceLoader;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Exercises real ServiceLoader registration and the public provider contract. */
public class AItcRendererProductRegistrationTest {
    @Test
    public void testInstalledRendererFactories() {
        assertProvider(AIcXmlSdoStringRendererFactory.class, "algites-xml-diagnostic", Set.of("xml-diagnostic-1"));
        assertProvider(AIcXmlXsdSdoStringRendererFactory.class, "algites-xml-xsd", Set.of("xml-xsd-1"));
    }

    private void assertProvider(Class<?> aFactory, String aProviderId, Set<String> aCategories) {
        var locProviders = ServiceLoader.load(AIiCategoryProviderFactory.class).stream()
                .filter(aProvider -> aProvider.type() == aFactory).toList();
        Assert.assertEquals(locProviders.size(), 1, aFactory.getName());
        Assert.assertEquals(locProviders.get(0).get().getClass(), aFactory);
        var locMetadata = aFactory.getAnnotation(AIaCategoryProviderFactory.class);
        Assert.assertNotNull(locMetadata);
        Assert.assertEquals(locMetadata.providerId(), aProviderId);
        Assert.assertEquals(Set.of(locMetadata.categories()), aCategories);
    }
}
