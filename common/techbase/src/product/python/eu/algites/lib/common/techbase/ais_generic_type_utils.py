"""Resolve nominal generic inheritance and substitute annotation type variables."""
import sys
from .ais_pending_contracts import AIsPendingContracts
from collections import abc
from typing import Annotated, ForwardRef, Generic, Self, TypeVar, Union, get_args, get_origin, get_type_hints
from types import UnionType


class AIsGenericTypeUtils:
    @staticmethod
    def resolve_annotation(aAnnotation, aOwner, *, aGlobals=None, aLocalNamespace=None):
        """Resolve one annotation in its declaration scope, not the override scope."""
        if aGlobals is None:
            locModule = sys.modules.get(aOwner.__module__) if aOwner is not None else None
            aGlobals = vars(locModule) if locModule is not None else {}
        locLocals = dict(aLocalNamespace or {})
        for locBase in reversed(aOwner.__mro__) if aOwner is not None else ():
            locLocals.update(vars(locBase))
            locLocals[locBase.__name__] = locBase
            for locParameter in getattr(locBase, '__parameters__', ()):
                if isinstance(locParameter, TypeVar):
                    locLocals[locParameter.__name__] = locParameter

        def locHolder():
            pass

        locHolder.__annotations__ = {'return': aAnnotation}
        try:
            return get_type_hints(locHolder, globalns=aGlobals, localns=locLocals,
                                  include_extras=True)['return']
        except NameError as locError:
            AIsPendingContracts.missing(locError.name, aGlobals, aOwner)
            # Imports and class declarations may not yet have completed.
            return aAnnotation

    @staticmethod
    def substitute(aAnnotation, aBindings, aTarget=None):
        if isinstance(aAnnotation, list):
            return [AIsGenericTypeUtils.substitute(locItem, aBindings, aTarget)
                    for locItem in aAnnotation]
        if aAnnotation is Self:
            return aTarget if aTarget is not None else Self
        if isinstance(aAnnotation, TypeVar):
            # Bindings on each inheritance edge have already been composed.
            return aBindings.get(aAnnotation, aAnnotation)
        locOrigin = get_origin(aAnnotation)
        locArgs = get_args(aAnnotation)
        if locOrigin is Annotated:
            return AIsGenericTypeUtils.substitute(locArgs[0], aBindings, aTarget)
        if not locArgs or not locOrigin:
            return aAnnotation
        locResolved = tuple(AIsGenericTypeUtils.substitute(locItem, aBindings, aTarget)
                            for locItem in locArgs)
        if locResolved == locArgs:
            return aAnnotation
        if locOrigin in (Union, UnionType):
            return Union[locResolved]
        if locOrigin is abc.Callable:
            return locOrigin[locResolved[0], locResolved[1]]
        if hasattr(aAnnotation, 'copy_with'):
            return aAnnotation.copy_with(locResolved)
        return locOrigin[locResolved]

    @staticmethod
    def bindings(aClass, *, aResolveTypes=True, aLocalNamespace=None, aPending=None, aProjections=None):
        """Map each nominal ancestor to its type parameter bindings.

        Resolve every inheritance path, including non-contract generic mixins.
        Reject inconsistent specializations in a generic diamond.
        """
        locRoot = get_origin(aClass) or aClass
        locParameters = getattr(locRoot, '__parameters__', ())
        locArguments = get_args(aClass) or locParameters
        locResult = {}
        locProjections = aProjections if aProjections is not None else {}

        def locVisit(aOwner, aBindings, aArgs):
            if aOwner in locResult:
                locOldArgs = locProjections[aOwner]
                if locOldArgs != aArgs and locOldArgs and aArgs:
                    locMessage = f'{locRoot.__qualname__}: conflicting generic bindings for {aOwner.__qualname__}'
                    if aPending is not None and any(AIsGenericTypeUtils.is_unresolved(locArg)
                                                    for locArg in (*locOldArgs, *aArgs)):
                        aPending.append(locMessage + ' (unresolved annotation)')
                    else:
                        raise TypeError(locMessage)
                # Collection ABCs may also be reached over an erased native
                # inheritance edge; do not overwrite a richer projection.
                if not locOldArgs and aArgs:
                    locProjections[aOwner] = aArgs
                    locResult[aOwner] = aBindings
                return
            locResult[aOwner] = aBindings
            locProjections[aOwner] = aArgs
            # __orig_bases__ is inherited as a normal class attribute. Only
            # declarations in this class describe its own inheritance edges.
            locAliases = vars(aOwner).get('__orig_bases__', aOwner.__bases__)
            for locBase in aOwner.__bases__:
                if locBase in (object, Generic):
                    continue
                locAlias = next((locItem for locItem in locAliases
                                 if (get_origin(locItem) or locItem) is locBase), locBase)
                locParams = getattr(locBase, '__parameters__', ())
                locArgs = get_args(locAlias) or locParams
                if aResolveTypes:
                    locArgs = tuple(AIsGenericTypeUtils.resolve_annotation(
                        locArg, aOwner, aLocalNamespace=aLocalNamespace) for locArg in locArgs)
                locArgs = tuple(AIsGenericTypeUtils.substitute(locArg, aBindings, locRoot)
                                for locArg in locArgs)
                locVisit(locBase, dict(zip(locParams, locArgs)), locArgs)

        locVisit(locRoot, dict(zip(locParameters, locArguments)), locArguments)
        return locResult

    @staticmethod
    def is_unresolved(aAnnotation):
        if isinstance(aAnnotation, list):
            return any(AIsGenericTypeUtils.is_unresolved(locItem) for locItem in aAnnotation)
        if isinstance(aAnnotation, (str, ForwardRef)) or aAnnotation is Self:
            return True
        return any(AIsGenericTypeUtils.is_unresolved(locArg) for locArg in get_args(aAnnotation))
