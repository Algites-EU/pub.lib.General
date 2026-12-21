"""Method-bound Python counterpart of Java ``@AIaDataObjectField``."""
from __future__ import annotations
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry

from typing import TypeVar

_T = TypeVar("_T")

from dataclasses import dataclass
from typing import Any, Callable

from .ain_field_presence_kind import AInFieldPresenceKind
from .ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy


@dataclass(frozen=True, slots=True)
class AIaDataObjectField:
    """Bind field metadata to a read-only getter without a repeated getter name.

    ``field_name`` is an opaque external data property. Internal semantic field
    identity is resolved from the decorated method's name by the selected input
    convention, not from the contents of ``field_name``. A method-bound field
    cannot override its effective data name inherited from a parent contract.
    """
    field_name: str = ''  # Deprecated; kept only for existing runtime.
    dataFieldName: str = ''  # New canonical dataFieldName.
    presence: AInFieldPresenceKind = AInFieldPresenceKind.ALLOWED
    allows_null: bool = True
    default_value_resolver: Callable[[], Any] | None = None
    expected_type: type | None = None
    order: int = -1
    min_item_count: int = -1
    max_item_count: int = -1
    is_empty_allowed: bool = False
    setter_inheritance_policy: AInFieldSetterInheritancePolicy = AInFieldSetterInheritancePolicy.DEFAULT

    variant_schema_id_field: str = ''
    variant_schema_version_field: str = ''

    def __call__(self, getter: _T) -> _T:
        """Attach a runtime descriptor to the getter without wrapping its behavior."""
        if not callable(getter):
            raise TypeError('AIaDataObjectField requires a callable getter')
        AIsAnnotationRegistry.registerAnnotation(getter, self)
        return getter
