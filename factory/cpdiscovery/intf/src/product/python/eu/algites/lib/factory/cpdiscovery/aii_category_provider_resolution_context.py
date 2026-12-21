"""Optional specialized resolver factory context marker."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiCategoryProviderResolutionContext(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Marker for provider contexts; absent resolution context is represented by None."""
