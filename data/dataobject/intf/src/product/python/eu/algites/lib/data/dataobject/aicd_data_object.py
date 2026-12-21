"""Metadata for a normalized data object contract."""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from dataclasses import dataclass
from .ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy

@dataclass(frozen=True, slots=True)
class AIcdDataObject:
    """Describes a source-independent contract and optional instance metadata mapping."""
    title: str = ''
    description: str = ''
    setter_inheritance_policy: AInFieldSetterInheritancePolicy = AInFieldSetterInheritancePolicy.DEFAULT

    # Optional canonical identity prefix; not part of the generated package.
    schema_path_prefix: str = ''

    def __call__(self, target):
        """Attach this declaration to the decorated contract."""
        AIsAnnotationRegistry.registerAnnotation(target, self)

        return target
