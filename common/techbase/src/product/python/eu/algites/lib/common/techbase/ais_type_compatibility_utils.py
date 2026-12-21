"""Conservative nominal annotation comparison; not a static type checker."""
from collections import abc
import sys
from typing import Annotated, Any, ForwardRef, TypeVar, Self, Union, get_origin, get_args
from types import UnionType
from .ais_generic_type_utils import AIsGenericTypeUtils


class AIsTypeCompatibilityUtils:
    # +1 covariance, 0 invariance, -1 contravariance. Mapping keys are
    # invariant even though Mapping values are covariant.
    _VARIANCES = {
        type: (1,), list: (0,), set: (0,), frozenset: (1,), dict: (0, 0),
        abc.Iterable: (1,), abc.Iterator: (1,), abc.Collection: (1,),
        abc.Sequence: (1,), abc.MutableSequence: (0,),
        abc.Set: (1,), abc.MutableSet: (0,),
        abc.Mapping: (0, 1), abc.MutableMapping: (0, 0),
    }
    _SINGLE_ITEM_ORIGINS = {
        list, set, frozenset, abc.Iterable, abc.Iterator, abc.Collection,
        abc.Sequence, abc.MutableSequence, abc.Set, abc.MutableSet,
    }
    _MAPPING_ORIGINS = {dict, abc.Mapping, abc.MutableMapping}

    @staticmethod
    def _all(aResults):
        locResults = list(aResults)
        return False if False in locResults else None if None in locResults else True

    @staticmethod
    def _any(aResults):
        locResults = list(aResults)
        return True if True in locResults else None if None in locResults else False

    @staticmethod
    def _variances(aOrigin):
        if aOrigin in AIsTypeCompatibilityUtils._VARIANCES:
            return AIsTypeCompatibilityUtils._VARIANCES[aOrigin]
        locParameters = getattr(aOrigin, '__parameters__', ())
        # PEP 695 inferred variance cannot generally be recovered at runtime.
        if not locParameters or any(not isinstance(locItem, TypeVar)
                                    or getattr(locItem, '__infer_variance__', False)
                                    for locItem in locParameters):
            return None
        return tuple(1 if locItem.__covariant__ else -1 if locItem.__contravariant__ else 0
                     for locItem in locParameters)

    @staticmethod
    def _nominal_subclass(aActual, aExpected):
        if getattr(aActual, '_is_protocol', False) or getattr(aExpected, '_is_protocol', False):
            return None
        try:
            # Standard collection ABCs intentionally recognize builtin
            # implementations. For application contracts use nominal ancestry,
            # not Protocol matching or arbitrary ABC.register registrations.
            if aExpected.__module__ == 'collections.abc':
                return issubclass(aActual, aExpected)
            return aExpected in aActual.__mro__
        except TypeError:
            return None

    @classmethod
    def _project(aClass, aActual, aExpectedOrigin):
        """Project supported builtin/ABC or nominal generic ancestry."""
        locOrigin = get_origin(aActual)
        locArgs = get_args(aActual)
        if locOrigin is aExpectedOrigin:
            return locArgs
        if locOrigin is None:
            # A non-generic subclass can specialize a generic base.
            locOrigin = aActual
        if locOrigin in aClass._SINGLE_ITEM_ORIGINS and aExpectedOrigin in aClass._SINGLE_ITEM_ORIGINS:
            return locArgs if len(locArgs) == 1 else None
        if locOrigin in aClass._MAPPING_ORIGINS:
            if aExpectedOrigin in aClass._MAPPING_ORIGINS:
                return locArgs if len(locArgs) == 2 else None
            if aExpectedOrigin in (abc.Iterable, abc.Collection):
                return locArgs[:1] if len(locArgs) == 2 else None
        if locOrigin is tuple and aExpectedOrigin in (abc.Iterable, abc.Collection, abc.Sequence):
            if len(locArgs) == 2 and locArgs[1] is Ellipsis:
                return locArgs[:1]
            return (Union[locArgs],) if locArgs else None
        if isinstance(locOrigin, type) and isinstance(aExpectedOrigin, type):
            locProjections = {}
            locPending = []
            AIsGenericTypeUtils.bindings(aActual, aPending=locPending, aProjections=locProjections)
            if locPending:
                return None
            if locProjections.get(aExpectedOrigin):
                return locProjections[aExpectedOrigin]
            # A user-defined subclass may specialize a builtin or ABC whose
            # runtime __parameters__ are erased (e.g. class Dogs(list[Dog])).
            for locBase, locBaseArgs in locProjections.items():
                if not locBaseArgs or locBase is locOrigin:
                    continue
                if locBase in aClass._VARIANCES or locBase is tuple:
                    if aClass._nominal_subclass(locBase, aExpectedOrigin) is True:
                        return aClass._project(locBase[locBaseArgs], aExpectedOrigin)
        return None

    @classmethod
    def is_subtype(aClass, aActual, aExpected, *, aCovariantReturn=False) -> bool | None:
        """Return None for unresolved or unsupported comparisons, never success."""
        # Return contracts deliberately allow covariant generic arguments.
        # Other callers retain the declared variance and binding rules.
        def locSubtype(aSub, aSuper):
            return aClass.is_subtype(aSub, aSuper, aCovariantReturn=aCovariantReturn)

        if aActual is None:
            aActual = type(None)
        if aExpected is None:
            aExpected = type(None)
        if aActual is Any or aExpected is Any:
            return True if aActual is aExpected else None
        if isinstance(aActual, (str, ForwardRef)) or isinstance(aExpected, (str, ForwardRef)):
            return None
        if aActual is Self or aExpected is Self:
            return None
        locAOrigin, locEOrigin = get_origin(aActual), get_origin(aExpected)
        if locAOrigin is Annotated or locEOrigin is Annotated:
            return locSubtype(get_args(aActual)[0] if locAOrigin is Annotated else aActual,
                                     get_args(aExpected)[0] if locEOrigin is Annotated else aExpected)
        if locAOrigin in (Union, UnionType):
            return aClass._all(locSubtype(locItem, aExpected) for locItem in get_args(aActual))
        if isinstance(aActual, TypeVar):
            if aActual is aExpected:
                return True  # same symbolic variable in a generic declaration
            if locEOrigin in (Union, UnionType) and any(aActual is locItem for locItem in get_args(aExpected)):
                return True
            if aActual.__constraints__:
                return aClass._all(locSubtype(locItem, aExpected) for locItem in aActual.__constraints__)
            return locSubtype(aActual.__bound__ or object, aExpected)
        if locEOrigin in (Union, UnionType):
            return aClass._any(locSubtype(aActual, locItem) for locItem in get_args(aExpected))
        if isinstance(aExpected, TypeVar):
            return None  # a bound is not a concrete substitution
        if locAOrigin is abc.Callable or locEOrigin is abc.Callable:
            if locAOrigin is not abc.Callable or locEOrigin is not abc.Callable:
                return None
            locAParams, locAReturn = get_args(aActual)
            locEParams, locEReturn = get_args(aExpected)
            if locAParams is Ellipsis and locEParams is Ellipsis:
                return locSubtype(locAReturn, locEReturn)
            if not isinstance(locAParams, list) or not isinstance(locEParams, list):
                return None  # ParamSpec, Concatenate or unspecified parameter list
            if len(locAParams) != len(locEParams):
                return False
            return aClass._all([
                locSubtype(locAReturn, locEReturn),
                *(aClass.is_subtype(locE, locA) for locA, locE in zip(locAParams, locEParams)),
            ])
        locAType, locEType = locAOrigin or aActual, locEOrigin or aExpected
        if not isinstance(locAType, type) or not isinstance(locEType, type):
            return None
        if locAOrigin is not None and locAType is not tuple and aClass._variances(locAType) is None:
            return None
        if locEOrigin is not None and locEType is not tuple and aClass._variances(locEType) is None:
            return None
        locNominal = aClass._nominal_subclass(locAType, locEType)
        if locNominal is not True:
            return locNominal
        if locEOrigin is None:
            return True
        locEArgs = get_args(aExpected)
        locAArgs = aClass._project(aActual, locEType)
        if locAArgs is None:
            return None
        if locEType is tuple:
            if not locAArgs or not locEArgs:
                return None
            locAVariable = len(locAArgs) == 2 and locAArgs[1] is Ellipsis
            locEVariable = len(locEArgs) == 2 and locEArgs[1] is Ellipsis
            if locEVariable:
                return aClass._all(locSubtype(locItem, locEArgs[0])
                                   for locItem in (locAArgs[:1] if locAVariable else locAArgs))
            if locAVariable or len(locAArgs) != len(locEArgs):
                return False
            return aClass._all(locSubtype(locA, locE) for locA, locE in zip(locAArgs, locEArgs))
        locVariances = aClass._variances(locEType)
        if locVariances is None or len(locAArgs) != len(locEArgs) or len(locEArgs) != len(locVariances):
            return None
        if aCovariantReturn:
            return aClass._all(locSubtype(locA, locE) for locA, locE in zip(locAArgs, locEArgs))
        locResults = []
        for locA, locE, locVariance in zip(locAArgs, locEArgs, locVariances):
            if locVariance >= 0:
                locResults.append(locSubtype(locA, locE))
            if locVariance <= 0:
                locResults.append(locSubtype(locE, locA))
        return aClass._all(locResults)

    @classmethod
    def validate_binding(aClass, aParameter, aArgument, *, aOwner=None, aLocalNamespace=None):
        """Check a concrete or symbolic specialization against TypeVar bounds."""
        if not isinstance(aParameter, TypeVar):
            return None
        if aArgument is aParameter:
            return True
        if AIsGenericTypeUtils.is_unresolved(aArgument):
            return None
        locModule = sys.modules.get(aParameter.__module__)
        locGlobals = vars(locModule) if locModule is not None else None
        def locResolve(aType):
            return AIsGenericTypeUtils.resolve_annotation(
                aType, aOwner, aGlobals=locGlobals, aLocalNamespace=aLocalNamespace)

        if aParameter.__constraints__:
            locActuals = (aArgument.__constraints__
                          if isinstance(aArgument, TypeVar) and aArgument.__constraints__ else (aArgument,))
            locExpected = tuple(locResolve(locItem) for locItem in aParameter.__constraints__)
            return aClass._all(aClass._any(aClass.is_subtype(locActual, locAllowed)
                                           for locAllowed in locExpected)
                               for locActual in locActuals)
        if aParameter.__bound__ is not None:
            return aClass.is_subtype(aArgument, locResolve(aParameter.__bound__))
        return True
