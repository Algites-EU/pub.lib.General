package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIiBoundedList;
import eu.algites.lib.data.dataobject.AIiFieldDefaultCollectionValueFactory;
import eu.algites.lib.data.dataobject.AIiFieldDefaultValueFactoryContext;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.Optional;

/** Standard default for a bounded list of scalar or enum values. */
@AIaCategoryProviderFactory(providerId = "algites-standard", categories = {"default"})
public final class AIcFieldDefaultCollectionValueFactory implements AIiFieldDefaultCollectionValueFactory {
    @SuppressWarnings("unchecked")
    @Override public Class<Optional<?>> getImplementationInterfaceType() {
        return (Class<Optional<?>>) (Class<?>) Optional.class;
    }
    @Override public Class<AIiFieldDefaultValueFactoryContext> getContextInterfaceType() {
        return AIiFieldDefaultValueFactoryContext.class;
    }
    @Override public Optional<?> createInstance(String aCategory, AIiFieldDefaultValueFactoryContext aContext) {
        if (!"default".equals(aCategory))
            throw new IllegalArgumentException("Unsupported collection default category: " + aCategory);
        if (!(aContext.getExpectedType() instanceof ParameterizedType locType)
                || (locType.getRawType() != AIiBoundedList.class && locType.getRawType() != eu.algites.lib.common.set.AIiBoundedSet.class))
            throw new IllegalArgumentException("Expected a typed bounded list: " + aContext.getExpectedType());
        Type locItemType = locType.getActualTypeArguments()[0];
        if (locItemType instanceof WildcardType locWildcard) {
            if (locWildcard.getLowerBounds().length != 0 || locWildcard.getUpperBounds().length != 1)
                throw new IllegalArgumentException("Unsupported list item type: " + locItemType);
            locItemType = locWildcard.getUpperBounds()[0];
        }
        if (!(locItemType instanceof Class<?> locClass)
                || !(locClass.isEnum() || java.util.Set.of(String.class, java.net.URI.class, Boolean.class, boolean.class,
                        Byte.class, byte.class, Short.class, short.class, Integer.class, int.class,
                        Long.class, long.class, Float.class, float.class, Double.class, double.class,
                        Character.class, char.class, java.math.BigInteger.class, java.math.BigDecimal.class).contains(locClass)))
            throw new IllegalArgumentException("Expected a scalar or enum list item: " + locItemType);
        var locScalar = new AIcFieldDefaultScalarValueFactory();
        java.util.Collection<Object> locResult = locType.getRawType() == AIiBoundedList.class
                ? new AIcBoundedList<>() : new eu.algites.lib.common.set.AIcBoundedSet<>();
        for (String locArgument : aContext.getDefaultArguments()) {
            if (!locResult.add(locScalar.createInstance(aCategory,
                    new AIcFieldDefaultValueFactoryContext(locItemType, new String[]{locArgument})).orElseThrow()))
                throw new IllegalArgumentException("Duplicate set default item: " + locArgument);
        }
        return Optional.of(locResult);
    }
}
