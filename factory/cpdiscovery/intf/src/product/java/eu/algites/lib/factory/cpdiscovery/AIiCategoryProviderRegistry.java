package eu.algites.lib.factory.cpdiscovery;

import java.util.List;
import java.util.Set;

/**
 * Atomic catalog of factory implementations discovered from explicitly registered scopes.
 * Factory-type queries use assignability: a requested specialized interface accepts
 * factories implementing that interface or any of its subinterfaces. Requesting
 * {@link AIiCategoryProviderFactory} matches every registered factory specialization.
 * Inspection methods do not instantiate the provided service implementations.
 */
public interface AIiCategoryProviderRegistry {
    /**
     * Returns the instance.
     * @param aFactoryType queried factory interface; registered factory specializations
     *        must be assignable to it, with a unique matching selection
     * @param aCategory category of the required provider
     * @param aContext context used to create or select an implementation
     * @return the instance
     */
    <I, C> I getInstance(Class<? extends AIiCategoryProviderFactory<I, C>> aFactoryType,
                         String aCategory, C aContext);

    /**
     * Returns the instance.
     * @param aFactoryType queried factory interface; registered factory specializations
     *        must be assignable to it, with a unique matching selection
     * @param aCategory category of the required provider
     * @param aProviderId explicit identifier of the required provider
     * @param aContext context used to create or select an implementation
     * @return the instance
     */
    <I, C> I getInstance(Class<? extends AIiCategoryProviderFactory<I, C>> aFactoryType,
                         String aCategory, String aProviderId, C aContext);

    /**
     * Finds a registered factory without creating an implementation instance. The ordered
     * provider IDs are attempted in priority order, enabling a caller-defined fallback.
     * If the list is null or empty, the configured default is used, or the sole provider
     * if unambiguous. A missing category, provider, or factory interface returns null.
     * Multiple providers without an explicit preference/default remain an error.
     *
     * @param aFactoryType queried factory interface; matching registered factories
     *        implement this interface or one of its subinterfaces (assignable)
     * @param aCategory requested category
     * @param aProviderIds ordered provider preferences, or null for default selection
     * @param <I> implementation contract
     * @param <C> context contract
     * @return matching factory, or null if none can be selected
     * @throws AIxCategoryProviderConflictException if multiple providers are eligible without a default
     */
    <I, C> AIiCategoryProviderFactory<I, C> findFactory(
            Class<? extends AIiCategoryProviderFactory<I, C>> aFactoryType,
            String aCategory, List<String> aProviderIds);

    /**
     * Lists all categories advertised by a specialized factory interface.
     *
     * @param aFactoryType queried factory interface; matching registered factories
     *        implement this interface or one of its subinterfaces (assignable)
     * @return immutable category set, empty if no factories are registered
     */
    Set<String> getAvailableCategories(Class<? extends AIiCategoryProviderFactory<?, ?>> aFactoryType);

    /**
     * Lists categories advertised by a particular provider under the requested
     * factory contract. The query uses interface assignability; passing the base
     * {@link AIiCategoryProviderFactory} includes all its registered subinterfaces.
     * No renderer/provider implementation is created by this inspection.
     *
     * @param aFactoryType factory interface used to filter registrations
     * @param aProviderId exact, nonblank provider identifier
     * @return immutable category set; empty when the provider is absent
     */
    Set<String> getAvailableCategories(
            Class<? extends AIiCategoryProviderFactory<?, ?>> aFactoryType, String aProviderId);

    /**
     * Lists registered provider identities for one specialized interface and category.
     *
     * @param aFactoryType queried factory interface; matching registered factories
     *        implement this interface or one of its subinterfaces (assignable)
     * @param aCategory category identifier
     * @return immutable provider set, empty when absent
     */
    Set<String> getAvailableProviderIds(
            Class<? extends AIiCategoryProviderFactory<?, ?>> aFactoryType, String aCategory);

    /**
     * Retrieves metadata for every registered category/provider pair of a factory SPI.
     * The data comes from one immutable registry snapshot and does not instantiate
     * implementation objects.
     *
     * @param aFactoryType queried factory interface; matching registered factories
     *        implement this interface or one of its subinterfaces (assignable)
     * @return immutable, deterministically ordered metadata list
     */
    List<AIiCategoryProviderFactoryMetadata> getAvailableFactoryMetadata(
            Class<? extends AIiCategoryProviderFactory<?, ?>> aFactoryType);

    /**
     * Tests category presence for a specialized factory interface.
     *
     * @param aFactoryType queried factory interface; matching registered factories
     *        implement this interface or one of its subinterfaces (assignable)
     * @param aCategory category identifier
     * @return true if a provider registered this category
     */
    default boolean hasCategory(Class<? extends AIiCategoryProviderFactory<?, ?>> aFactoryType, String aCategory) {
        return !getAvailableProviderIds(aFactoryType, aCategory).isEmpty();
    }

    /**
     * Tests a specific registered category/provider combination.
     *
     * @param aFactoryType queried factory interface; matching registered factories
     *        implement this interface or one of its subinterfaces (assignable)
     * @param aCategory category identifier
     * @param aProviderId provider identifier
     * @return true if the provider implements the requested category
     */
    default boolean hasProvider(Class<? extends AIiCategoryProviderFactory<?, ?>> aFactoryType,
                                String aCategory, String aProviderId) {
        return getAvailableProviderIds(aFactoryType, aCategory).contains(aProviderId);
    }

    /**
     * Registers class loader factories in the corresponding registry.
     * @param aClassLoader class loader whose discovered providers are affected
     */
    void registerClassLoaderFactories(ClassLoader aClassLoader);
    /**
     * Removes factories registered through the specified class loader.
     * @param aClassLoader class loader whose discovered providers are affected
     */
    void unregisterClassLoaderFactories(ClassLoader aClassLoader);
    /**
     * Registers module layer factories in the corresponding registry.
     * @param aLayer module layer whose discovered providers are affected
     */
    void registerModuleLayerFactories(ModuleLayer aLayer);
    /**
     * Removes factories registered through the specified module layer.
     * @param aLayer module layer whose discovered providers are affected
     */
    void unregisterModuleLayerFactories(ModuleLayer aLayer);
}
