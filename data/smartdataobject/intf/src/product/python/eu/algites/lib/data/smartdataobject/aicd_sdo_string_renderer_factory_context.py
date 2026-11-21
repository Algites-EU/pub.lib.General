"""Immutable empty factory context; the category is the requested profile ID."""
from dataclasses import dataclass
from .aii_sdo_string_renderer_factory_context import AIiSdoStringRendererFactoryContext

@dataclass(frozen=True)
class AIcdSdoStringRendererFactoryContext(AIiSdoStringRendererFactoryContext):
    """Typed no-data selection context."""
