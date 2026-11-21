package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProvider;
import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;
import org.testng.annotations.Test;

/** Regression coverage of CPDiscovery format binding factory contracts for XML. */
public final class AItcXmlFormatBindingProviderFactoryTest {
    /** Verifies one cached provider and strict category/context validation. */
    @Test
    public void testCachingAndCategoryValidation() {
        var factory = new AIcXmlFormatBindingProviderFactory();
        AIiSmartDataObjectFormatBindingProvider provider = factory.createInstance("XML", null);
        if (provider != factory.createInstance("XML", null))
            throw new AssertionError("Binding provider was not cached");
        if (!provider.getFormatId().equals("XML") || !provider.getProviderId().equals("algites-xml"))
            throw new AssertionError("Unexpected provider identity");
        try {
            factory.createInstance("UNKNOWN", null);
            throw new AssertionError("Wrong category accepted");
        } catch (IllegalArgumentException expected) { /* expected */ }
        try {
            factory.createInstance("XML", new AIiCategoryProviderResolutionContext() { });
            throw new AssertionError("Unexpected context accepted");
        } catch (IllegalArgumentException expected) { /* expected */ }
    }
}
