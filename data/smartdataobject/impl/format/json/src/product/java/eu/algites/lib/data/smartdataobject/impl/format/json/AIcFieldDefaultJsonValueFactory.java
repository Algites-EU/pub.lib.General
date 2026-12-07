package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.AIiFieldDefaultJsonValueFactory;
import eu.algites.lib.data.dataobject.AIiFieldDefaultValueFactoryContext;
import eu.algites.lib.data.smartdataobject.impl.common.AIiFieldDefaultDeserializationBindingRegistryFactory;
import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.text.format.AInTextFormatType;
import java.util.Objects;
import java.util.Optional;

/** Deserializes JSON defaults through the ordinary CPDiscovery-selected SDO unmarshaller. */
@AIaCategoryProviderFactory(providerId = "algites-standard", categories = {"json"})
public final class AIcFieldDefaultJsonValueFactory implements AIiFieldDefaultJsonValueFactory {
    @SuppressWarnings("unchecked")
    @Override public Class<Optional<?>> getImplementationInterfaceType() {
        return (Class<Optional<?>>) (Class<?>) Optional.class;
    }

    @Override public Class<AIiFieldDefaultValueFactoryContext> getContextInterfaceType() {
        return AIiFieldDefaultValueFactoryContext.class;
    }

    @Override public Optional<?> createInstance(String aCategory, AIiFieldDefaultValueFactoryContext aContext) {
        if (!"json".equals(aCategory))
            throw new IllegalArgumentException("Unsupported JSON default category: " + aCategory);
        Objects.requireNonNull(aContext, "context");
        String[] locArguments = aContext.getDefaultArguments();
        if (locArguments == null || locArguments.length != 1 || locArguments[0] == null)
            throw new IllegalArgumentException("JSON default requires one non-null JSON argument");
        if (!(aContext.getExpectedType() instanceof Class<?> locType)
                || !locType.isInterface() || !AIiDataObject.class.isAssignableFrom(locType))
            throw new IllegalArgumentException("JSON default requires an SDO read contract: " + aContext.getExpectedType());
        var locDiscovery = AIsCategoryProviderDiscovery.getRegistry();
        var locBindings = locDiscovery.getInstance(
                AIiFieldDefaultDeserializationBindingRegistryFactory.class, "default", aContext);
        var locProvider = locDiscovery.getInstance(
                AIiSmartDataObjectFormatBindingProviderFactory.class, AInTextFormatType.JSON.code(), null);
        var locValue = locProvider.createUnmarshaller().unmarshal(locArguments[0],
                locType.asSubclass(AIiDataObject.class), locBindings);
        return Optional.of(locType.cast(Objects.requireNonNull(locValue, "JSON unmarshaller returned null")));
    }
}
