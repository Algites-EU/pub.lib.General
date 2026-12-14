package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import org.testng.annotations.Test;

/** Verifies that the SDO metadata snapshot is stable with CPDiscovery providers. */
public final class AItcSmartDataObjectLazyProviderDiscoveryTest {
    /** Neutral SDO without format annotations. */
    private static final class NeutralSDO extends AIcTypedSmartDataObject { }
    /** Separate SDO to test the shared discovery environment. */
    private static final class SecondNeutralSDO extends AIcTypedSmartDataObject { }

    /**
     * Metadata are resolved once per class, without a duplicate provider registry.
     * CPDiscovery inspection of factories does not instantiate bindings.
     */
    @Test
    public void testMetadataSnapshot() {
        var catalog = AIsCategoryProviderDiscovery.getRegistry();
        var registrations = catalog.getAvailableFactoryMetadata(
                AIiSmartDataObjectFormatBindingProviderFactory.class);
        var metadata = AIsSmartDataObjectMetadataRegistry.forType(NeutralSDO.class);
        for (int i = 0; i < 100; i++) {
            if (AIsSmartDataObjectMetadataRegistry.forType(NeutralSDO.class) != metadata)
                throw new AssertionError("SDO metadata lost its class-identity cache");
            if (!metadata.getFields().isEmpty())
                throw new AssertionError("Neutral SDO has unexpected fields");
            if (!registrations.equals(catalog.getAvailableFactoryMetadata(
                    AIiSmartDataObjectFormatBindingProviderFactory.class)))
                throw new AssertionError("CPDiscovery catalog changed without registration");
        }
        AIsSmartDataObjectMetadataRegistry.forType(SecondNeutralSDO.class);
    }
}
