package eu.algites.lib.data.smartdataobject.impl.format.yaml;

import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProvider;
import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;
import org.testng.annotations.Test;

/** Regression coverage of CPDiscovery format binding factory contracts for YAML. */
public final class AItcYamlFormatBindingProviderFactoryTest {
    /** Verifies one cached provider and strict category/context validation. */
    @Test
    public void testCachingAndCategoryValidation() {
        var factory = new AIcYamlFormatBindingProviderFactory();
        AIiSmartDataObjectFormatBindingProvider provider = factory.createInstance("YAML", null);
        if (provider != factory.createInstance("YAML", null))
            throw new AssertionError("Binding provider was not cached");
        if (!provider.getFormatId().equals("YAML") || !provider.getProviderId().equals("algites-yaml"))
            throw new AssertionError("Unexpected provider identity");
        try {
            factory.createInstance("UNKNOWN", null);
            throw new AssertionError("Wrong category accepted");
        } catch (IllegalArgumentException expected) { /* expected */ }
        try {
            factory.createInstance("YAML", new AIiCategoryProviderResolutionContext() { });
            throw new AssertionError("Unexpected context accepted");
        } catch (IllegalArgumentException expected) { /* expected */ }
    }
}
