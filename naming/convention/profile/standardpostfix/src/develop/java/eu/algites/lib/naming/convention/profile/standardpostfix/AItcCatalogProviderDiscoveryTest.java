package eu.algites.lib.naming.convention.profile.standardpostfix;

import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.naming.convention.AIiNameConventionCatalog;
import eu.algites.lib.naming.convention.AIiNameConventionCatalogProviderFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class AItcCatalogProviderDiscoveryTest {
    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void testDiscoveredCatalog() {
        var locRegistry = AIsCategoryProviderDiscovery.getRegistry();
        for (String locCategory : java.util.List.of("java", "python", "xmldefs", "jsondefs", "yamldefs")) {
            var locCatalog = (AIiNameConventionCatalog) locRegistry.getInstance(
                    (Class) AIiNameConventionCatalogProviderFactory.class, locCategory, "standardpostfix", null);
            Assert.assertSame(locCatalog, locRegistry.getInstance(
                    (Class) AIiNameConventionCatalogProviderFactory.class, locCategory, "standardpostfix", null));
            Assert.assertEquals(locCatalog.convertVariableValueBetweenConventions(
                    "CustomerAddress", "upper_camel_case_1", "all_lower_1"), "customeraddress");
        }
    }
}
