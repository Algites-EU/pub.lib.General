package eu.algites.lib.data.dataobject;

import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory;
import java.util.Optional;

/** CPDiscovery SPI for constructing field defaults (including explicit null).
 * The metadata registry evaluates a declaration once per resolved field.
 * A returned mutable value is owned by metadata; the factory must not retain
 * a writable alias or subsequently modify it. */
public interface AIiFieldDefaultValueFactory
        extends AIiCategoryProviderFactory<Optional<?>, AIiFieldDefaultValueFactoryContext> {
}
