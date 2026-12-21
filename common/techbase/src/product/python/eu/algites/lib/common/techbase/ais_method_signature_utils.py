"""Validation of explicitly inherited method contracts."""
import inspect
from .ais_generic_type_utils import AIsGenericTypeUtils
from .ais_type_compatibility_utils import AIsTypeCompatibilityUtils


class AIsMethodSignatureUtils:
    @staticmethod
    def validate(aContract, aImplementation, aLabel: str, *, aResolveTypes: bool = False,
                 aContractOwner=None, aImplementationOwner=None, aTarget=None,
                 aBindings=None, aLocalNamespace=None) -> list[str]:
        """Check strict parameter shape and covariant return annotations.

        Return unresolved type checks for explicit post-import validation.
        """
        def locUnwrap(aMember):
            if isinstance(aMember, (staticmethod, classmethod)):
                return type(aMember), aMember.__func__
            return None, aMember

        locExpectedKind, locExpected = locUnwrap(aContract)
        locActualKind, locActual = locUnwrap(aImplementation)
        if locExpectedKind != locActualKind or not callable(locActual):
            raise TypeError(f'{aLabel}: incompatible method kind')
        locE = inspect.signature(locExpected)
        locA = inspect.signature(locActual)
        locEP = list(locE.parameters.values())
        locAP = list(locA.parameters.values())
        if len(locEP) != len(locAP):
            raise TypeError(f'{aLabel}: incompatible parameter count')
        locBindings = aBindings or {}

        def locAnnotation(aAnnotation, aOwner, aFunction):
            if aAnnotation is inspect.Parameter.empty:
                return aAnnotation
            if aResolveTypes:
                aAnnotation = AIsGenericTypeUtils.resolve_annotation(
                    aAnnotation, aOwner, aGlobals=getattr(aFunction, '__globals__', {}),
                    aLocalNamespace=aLocalNamespace)
            return AIsGenericTypeUtils.substitute(aAnnotation, locBindings.get(aOwner, {}), aTarget)

        locPending = []

        def locCheck(aActual, aExpected, aPart, aInvariant=False):
            if aExpected is inspect.Parameter.empty:
                return
            if aActual is inspect.Parameter.empty:
                raise TypeError(f'{aLabel}: missing annotation for {aPart}')
            locResult = AIsTypeCompatibilityUtils.is_subtype(
                aActual, aExpected, aCovariantReturn=not aInvariant)
            if aInvariant:
                locResult = AIsTypeCompatibilityUtils._all(
                    (locResult, AIsTypeCompatibilityUtils.is_subtype(aExpected, aActual)))
            if locResult is False:
                raise TypeError(f'{aLabel}: incompatible annotation for {aPart}: {aActual!r} vs {aExpected!r}')
            if locResult is None:
                locPending.append(f'{aLabel}: unresolved or unsupported annotation for {aPart}: {aActual!r} vs {aExpected!r}')

        for locIndex, (locP, locQ) in enumerate(zip(locEP, locAP)):
            locReceiver = locIndex == 0 and locExpectedKind is not staticmethod
            if locP.kind != locQ.kind or (not locReceiver and locP.kind != inspect.Parameter.POSITIONAL_ONLY and locP.name != locQ.name):
                raise TypeError(f'{aLabel}: incompatible parameter {locP.name}')
            if locP.default is not inspect.Parameter.empty and locQ.default is inspect.Parameter.empty:
                raise TypeError(f'{aLabel}: optional parameter {locP.name} became required')
            if not locReceiver:
                locCheck(locAnnotation(locQ.annotation, aImplementationOwner, locActual),
                         locAnnotation(locP.annotation, aContractOwner, locExpected), locP.name, True)
        locCheck(locAnnotation(locA.return_annotation, aImplementationOwner, locActual),
                 locAnnotation(locE.return_annotation, aContractOwner, locExpected), 'return')
        return locPending
