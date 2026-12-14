package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.smartdataobject.*;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;

/** Default provider of open and typed-backed variant objects. */
@AIaCategoryProviderFactory(providerId = "algites-default", categories = {AIiVariantSmartDataObjectFactory.CATEGORY})
public final class AIcStandardVariantSmartDataObjectFactory implements AIiVariantSmartDataObjectFactory {
    @Override public Class<AIiVariantSmartDataObject> getImplementationInterfaceType() { return AIiVariantSmartDataObject.class; }
    @Override public Class<AIiVariantSmartDataObjectFactoryContext> getContextInterfaceType() { return AIiVariantSmartDataObjectFactoryContext.class; }
    @Override public AIiVariantSmartDataObject createInstance(String aCategory, AIiVariantSmartDataObjectFactoryContext aContext) {
        if (!CATEGORY.equals(aCategory)) throw new IllegalArgumentException("Unsupported variant factory category: " + aCategory);
        if (aContext.getTypedObject() == null) return new AIcVariantSmartDataObject(aContext.getSchemaIdentity());
        return new AIcVariantSmartDataObject(aContext.getSchemaIdentity(), aContext.getTypedObject());
    }
}
