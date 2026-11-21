package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProvider;
import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;
import org.testng.annotations.Test;

/** Regression coverage of CPDiscovery format binding factory contracts for JSON. */
public final class AItcJsonFormatBindingProviderFactoryTest {
    /** Verifies one cached provider and strict category/context validation. */
    @Test
    public void testCachingAndCategoryValidation() {
        var factory = new AIcJsonFormatBindingProviderFactory();
        AIiSmartDataObjectFormatBindingProvider provider = factory.createInstance("JSON", null);
        if (provider != factory.createInstance("JSON", null))
            throw new AssertionError("Binding provider was not cached");
        if (!provider.getFormatId().equals("JSON") || !provider.getProviderId().equals("algites-json"))
            throw new AssertionError("Unexpected provider identity");
        try {
            factory.createInstance("UNKNOWN", null);
            throw new AssertionError("Wrong category accepted");
        } catch (IllegalArgumentException expected) { /* expected */ }
        try {
            factory.createInstance("JSON", new AIiCategoryProviderResolutionContext() { });
            throw new AssertionError("Unexpected context accepted");
        } catch (IllegalArgumentException expected) { /* expected */ }
    }
}
