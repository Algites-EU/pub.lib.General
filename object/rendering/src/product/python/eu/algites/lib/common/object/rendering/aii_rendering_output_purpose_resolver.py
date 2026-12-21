from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from eu.algites.lib.common.object.rendering.aii_rendering_output_purpose import AIiRenderingOutputPurpose
class AIiRenderingOutputPurposeResolver(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def resolvePurpose(self) -> AIiRenderingOutputPurpose: ...
