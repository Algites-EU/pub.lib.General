package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;

/**
 * Stateless selection-time context for an SDO renderer. The CPDiscovery category
 * alone identifies the text profile, and the selected renderer exposes the
 * corresponding immutable descriptor through {@link AIiSdoStringRenderer#getTextFormatProfile()}.
 */
public interface AIiSdoStringRendererFactoryContext extends AIiCategoryProviderResolutionContext { }
