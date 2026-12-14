package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.data.dataobject.AIcdDataObjectSchemaIdentity;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;

/** Selection-time arguments; either an open identity or a typed delegate. */
public interface AIiVariantSmartDataObjectFactoryContext extends AIiCategoryProviderResolutionContext {
    AIcdDataObjectSchemaIdentity getSchemaIdentity();
    AIiTypedSmartDataObject getTypedObject();
}
