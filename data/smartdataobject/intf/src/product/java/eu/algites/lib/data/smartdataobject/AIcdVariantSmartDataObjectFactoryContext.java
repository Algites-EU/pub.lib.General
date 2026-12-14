package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.data.dataobject.AIcdDataObjectSchemaIdentity;

/** Explicit variant creation context. */
public record AIcdVariantSmartDataObjectFactoryContext(
        AIcdDataObjectSchemaIdentity getSchemaIdentity, AIiTypedSmartDataObject getTypedObject)
        implements AIiVariantSmartDataObjectFactoryContext { }
