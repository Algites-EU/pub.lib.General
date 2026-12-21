"""Closed naming component value contract."""
from __future__ import annotations

from .ais_naming_diagnostic_ids import AIsNamingDiagnosticIds as D
from .ais_naming_diagnostics import error
from abc import ABC
from typing import Mapping
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta


class AIiNameComponentValue(ABC, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """One string or an ordered sequence of strings; no other variants."""

    def __init_subclass__(cls, **kwargs):
        super().__init_subclass__(**kwargs)
        allowed = {
            (__package__ + '.aicd_single_name_component_value', 'AIcdSingleNameComponentValue'),
            (__package__ + '.aicd_multiple_name_component_value', 'AIcdMultipleNameComponentValue'),
        }
        if (cls.__module__, cls.__name__) not in allowed or cls.__bases__ != (AIiNameComponentValue,):
            raise TypeError('AIiNameComponentValue has only two permitted variants')

    @staticmethod
    def single_values(values: Mapping[str, str]) -> dict[str, AIiNameComponentValue]:
        """Explicitly wrap scalar strings for the typed naming API."""
        from .aicd_single_name_component_value import AIcdSingleNameComponentValue
        return {key: AIcdSingleNameComponentValue(value) for key, value in values.items()}

    @staticmethod
    def single_value_or_none(values: Mapping[str, AIiNameComponentValue], name: str) -> str | None:
        """Return the scalar value or None if absent; never flatten a sequence."""
        from .aicd_single_name_component_value import AIcdSingleNameComponentValue
        if name not in values:
            return None
        value = values[name]
        if isinstance(value, AIcdSingleNameComponentValue):
            return value.getValue()
        raise error(D.INVALID_COMPONENT_VALUE_KIND, variableName=name, expectedKind='single', actualKind='null' if value is None else 'multiple')

    @staticmethod
    def require_single_value(values: Mapping[str, AIiNameComponentValue], name: str) -> str:
        """Return a required scalar value, rejecting missing or multiple values."""
        value = AIiNameComponentValue.single_value_or_none(values, name)
        if value is None:
            raise error(D.MISSING_NAMING_VARIABLE, variableName=name)
        return value
