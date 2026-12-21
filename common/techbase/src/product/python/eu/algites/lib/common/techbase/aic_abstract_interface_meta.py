"""Nominal interface contracts with explicit abstract class declarations."""
from abc import ABCMeta
import inspect
from typing import ClassVar, Final, get_origin, get_args
from dataclasses import Field
from .ais_contract_validation_metadata import AIsContractValidationMetadata
from threading import RLock
from .ais_pending_contracts import AIsPendingContracts
from weakref import WeakSet
from .ais_generic_type_utils import AIsGenericTypeUtils
from .ais_method_signature_utils import AIsMethodSignatureUtils
from .ais_type_compatibility_utils import AIsTypeCompatibilityUtils


class _AttributePlaceholder:
    """Mask an inherited property without intercepting initialized attributes."""
    def __get__(self, aInstance, aOwner=None):
        raise AttributeError('uninitialized attribute')


class AIcAbstractInterfaceMeta(ABCMeta):
    _validation_lock = RLock()
    _pending_classes = WeakSet()

    def __delattr__(aClass, aName):
        # dataclass removes field() declarations without defaults.
        if aName in vars(aClass).get('_algites_attribute_contracts', ()) and isinstance(vars(aClass).get(aName), Field):
            setattr(aClass, aName, _AttributePlaceholder())
        else:
            super().__delattr__(aName)

    def __new__(aMetaClass, aName, aBases, aNamespace, *, abstract=False, **aKwargs):
        locAnnotations = aNamespace.get('__annotations__', {})
        locAttributes = set()
        for locName in locAnnotations:
            if isinstance(aNamespace.get(locName), property):
                raise TypeError(f'{aName}.{locName}: duplicate attribute and property declaration')
            if any(isinstance(vars(locOwner).get(locName), property)
                   for locBase in aBases for locOwner in locBase.__mro__):
                locAttributes.add(locName)
                if locName not in aNamespace and locName not in aNamespace.get('__slots__', ()):
                    aNamespace[locName] = _AttributePlaceholder()
        locClass = super().__new__(aMetaClass, aName, aBases, aNamespace, **aKwargs)
        abstract = abstract or aNamespace.get('_algites_explicitly_abstract', False)
        locClass._algites_explicitly_abstract = abstract
        locClass._algites_attribute_contracts = frozenset(locAttributes)
        if not abstract and locClass.__abstractmethods__:
            raise TypeError(f'{aName}: unimplemented abstract methods: {sorted(locClass.__abstractmethods__)}')
        locClass._algites_contract_state = 'PENDING'
        locClass._algites_contract_failure = None
        locClass._algites_contract_pending = ()
        if locAttributes or AIsContractValidationMetadata.contains(locClass):
            AIcAbstractInterfaceMeta._pending_classes.add(locClass)
        else:
            locClass.validate_interface_contracts(aRequireComplete=False)
        return locClass

    def __call__(aClass, *aArgs, **aKwargs):
        if aClass._algites_explicitly_abstract:
            raise TypeError(f'{aClass.__name__}: explicitly abstract class')
        AIcAbstractInterfaceMeta._require_validated(aClass)
        return super().__call__(*aArgs, **aKwargs)

    @staticmethod
    def _require_validated(aClass):
        # Direct dictionary lookup: neither inherit another class's state nor
        # run enum member lookup while EnumType is constructing the class.
        if vars(aClass).get('_algites_contract_state') == 'VALIDATED':
            return
        if '_algites_contract_state' in vars(aClass):
            with AIcAbstractInterfaceMeta._validation_lock:
                if (vars(aClass).get('_algites_contract_state') == 'PENDING'
                        and not AIsPendingContracts.changed(aClass)):
                    return
                AIcAbstractInterfaceMeta._validate(aClass, True, False, None,
                    AIsPendingContracts.members.get(aClass))

    @staticmethod
    def notify_contract_name_available(aModule, aName):
        """Call after binding a module name. Imports without notification use lazy lookup."""
        with AIcAbstractInterfaceMeta._validation_lock:
            locErrors = []
            for locClass in list(AIsPendingContracts.by_name.get((aModule, aName), ())):
                try:
                    AIcAbstractInterfaceMeta._require_validated(locClass)
                except TypeError as locError:
                    locErrors.append(str(locError))
            if locErrors:
                raise TypeError('\n'.join(locErrors))

    def validate_interface_contracts(aClass, *, aResolveTypes=True,
                                     aRequireComplete=True, aLocalNamespace=None):
        """Validate all inherited contracts, failing closed at a strict checkpoint.

        Use aRequireComplete=False during import to obtain pending diagnostics.
        aLocalNamespace may supply names from an enclosing, non-module scope.
        An unresolved reference can be retried; a definitive mismatch cannot.
        """
        return AIcAbstractInterfaceMeta._validate(
            aClass, aResolveTypes, aRequireComplete, aLocalNamespace, None)

    @staticmethod
    def _validate(aClass, aResolveTypes, aRequireComplete, aLocalNamespace, aRetry):
        with AIcAbstractInterfaceMeta._validation_lock:
            locState = aClass._algites_contract_state
            if locState == 'FAILED':
                raise TypeError(aClass._algites_contract_failure)
            if locState == 'VALIDATING':
                raise TypeError(f'{aClass.__qualname__}: recursive interface validation')
            # The non-resolving inspection mode remains useful for diagnostics,
            # but must not downgrade a previously validated class.
            if locState == 'VALIDATED' and aResolveTypes:
                return []
            locMissing = set()
            locMembers = set()
            locToken = AIsPendingContracts.collecting.set(locMissing)
            aClass._algites_contract_state = 'VALIDATING'
            try:
                if AIsContractValidationMetadata.contains(aClass, aRequireFinal=True):
                    locPending = []
                else:
                    locPending = AIcAbstractInterfaceMeta._collect_checks(
                        aClass, aResolveTypes, aLocalNamespace, locMembers, aRetry)
            except Exception as locError:
                AIsPendingContracts.forget(aClass)
                aClass._algites_contract_state = 'FAILED'
                aClass._algites_contract_failure = str(locError)
                # A deferred class that has failed remains visible to later
                # checkpoints until it is garbage-collected. A class rejected
                # during creation was never registered in the first place.
                raise
            finally:
                AIsPendingContracts.collecting.reset(locToken)
            if locState == 'VALIDATED':
                aClass._algites_contract_state = 'VALIDATED'
            elif locPending:
                AIsPendingContracts.replace(aClass, locMissing if aResolveTypes and aLocalNamespace is None else set())
                if aClass in AIsPendingContracts.waiting and locMembers and None not in locMembers:
                    AIsPendingContracts.members[aClass] = frozenset(locMembers)
                aClass._algites_contract_state = 'PENDING'
                aClass._algites_contract_pending = tuple(locPending)
                AIcAbstractInterfaceMeta._pending_classes.add(aClass)
            else:
                AIsPendingContracts.forget(aClass)
                aClass._algites_contract_state = 'VALIDATED'
                aClass._algites_contract_pending = ()
                AIcAbstractInterfaceMeta._pending_classes.discard(aClass)
            if locPending and aResolveTypes and aRequireComplete:
                raise TypeError(f'{aClass.__qualname__}: pending interface contracts: ' + '; '.join(locPending))
            return locPending

    @staticmethod
    def validate_pending_interface_contracts(*, aModule=None):
        """Strict post-import checkpoint for loaded classes, optionally by module prefix.

        This does not discover or import modules (the caller owns that lifecycle).
        Report every pending failure rather than stopping at the first one.
        """
        with AIcAbstractInterfaceMeta._validation_lock:
            locClasses = sorted(AIcAbstractInterfaceMeta._pending_classes,
                                key=lambda aItem: (aItem.__module__, aItem.__qualname__))
            locErrors = []
            for locClass in locClasses:
                if aModule is not None and not (locClass.__module__ == aModule
                                                or locClass.__module__.startswith(aModule + '.')):
                    continue
                try:
                    locClass.validate_interface_contracts()
                except TypeError as locError:
                    locErrors.append(str(locError))
            if locErrors:
                raise TypeError('Interface contract validation failed:\n' + '\n'.join(locErrors))

    @staticmethod
    def _collect_checks(aClass, aResolveTypes, aLocalNamespace, aMembers, aRetry):
        locPending = []
        locBindings = AIsGenericTypeUtils.bindings(aClass, aResolveTypes=aResolveTypes,
                                                  aLocalNamespace=aLocalNamespace, aPending=locPending)
        for locOwner, locMap in locBindings.items():
            for locParameter, locArgument in locMap.items():
                locResult = AIsTypeCompatibilityUtils.validate_binding(
                    locParameter, locArgument, aOwner=locOwner, aLocalNamespace=aLocalNamespace)
                locLabel = f'{aClass.__qualname__}: generic binding {locOwner.__qualname__}.{locParameter} = {locArgument!r}'
                if locResult is False:
                    raise TypeError(f'{locLabel}: violates TypeVar bound or constraints')
                if locResult is None:
                    locPending.append(f'{locLabel}: unresolved or unsupported generic binding')
        # A deferred generic binding can affect every member. Otherwise lazy
        # retries need only the pending overrides. Strict checkpoints still
        # inspect the entire class. Keys contain no references to functions.
        if locPending or AIsPendingContracts.collecting.get():
            aMembers.add(None)
            aRetry = None
        for locIndex, locBase in enumerate(aClass.__mro__[1:], 1):
            if not isinstance(locBase, AIcAbstractInterfaceMeta):
                continue
            for locName, locContract in vars(locBase).items():
                if aRetry is not None and (locIndex, locName) not in aRetry:
                    continue
                if locName in ("__init__", "__new__"):
                    continue
                if locName.startswith('_') and not getattr(locContract, '__isabstractmethod__', False):
                    continue
                if not (inspect.isfunction(locContract) or isinstance(locContract, (staticmethod, classmethod, property))):
                    continue
                locActualOwner = next(locOwner for locOwner in aClass.__mro__ if locName in vars(locOwner))
                locActual = vars(locActualOwner)[locName]
                if locActual is locContract:
                    continue
                locLabel = f'{aClass.__qualname__}.{locName} ({locBase.__qualname__})'
                locOptions = dict(aResolveTypes=aResolveTypes, aContractOwner=locBase,
                                  aImplementationOwner=locActualOwner, aTarget=aClass,
                                  aBindings=locBindings, aLocalNamespace=aLocalNamespace)
                locBefore = len(locPending)
                if isinstance(locContract, property):
                    if not isinstance(locActual, property):
                        locPending.extend(AIcAbstractInterfaceMeta._check_attribute(
                            aClass, locName, locContract, locLabel, locOptions))
                        if len(locPending) != locBefore:
                            aMembers.add((locIndex, locName))
                        continue
                    for locAccessor in ('fget', 'fset', 'fdel'):
                        locExpected = getattr(locContract, locAccessor)
                        if locExpected is not None:
                            locPending.extend(AIsMethodSignatureUtils.validate(
                                locExpected, getattr(locActual, locAccessor), locLabel, **locOptions))
                else:
                    locPending.extend(AIsMethodSignatureUtils.validate(locContract, locActual, locLabel, **locOptions))
                if len(locPending) != locBefore:
                    aMembers.add((locIndex, locName))
        return locPending

    @staticmethod
    def _check_attribute(aClass, aName, aContract, aLabel, aOptions):
        locOwner = aOptions['aImplementationOwner']
        locAnnotation = vars(locOwner).get('__annotations__', {}).get(aName, inspect.Parameter.empty)
        if locAnnotation is inspect.Parameter.empty or aContract.fdel is not None:
            raise TypeError(f'{aLabel}: expected property or declared attribute')
        def locResolve(aType, aOwner):
            if aOptions['aResolveTypes']:
                aType = AIsGenericTypeUtils.resolve_annotation(aType, aOwner,
                    aLocalNamespace=aOptions['aLocalNamespace'])
            return AIsGenericTypeUtils.substitute(aType, aOptions['aBindings'].get(aOwner, {}), aClass)
        locType = locResolve(locAnnotation, locOwner)
        locOrigin = get_origin(locType)
        if locOrigin is ClassVar or locType is ClassVar:
            raise TypeError(f'{aLabel}: ClassVar cannot implement an instance property')
        locFrozen = getattr(getattr(aClass, '__dataclass_params__', None), 'frozen', False)
        if aContract.fset is not None and (locFrozen or locOrigin is Final or locType is Final):
            raise TypeError(f'{aLabel}: mutable property requires writable attribute')
        if locOrigin is Final:
            locType = get_args(locType)[0]
        locChecks = []
        if aContract.fget is not None:
            locExpected = inspect.signature(aContract.fget).return_annotation
            if locExpected is not inspect.Parameter.empty:
                locChecks.append((locType, locResolve(locExpected, aOptions['aContractOwner'])))
        if aContract.fset is not None:
            locExpected = list(inspect.signature(aContract.fset).parameters.values())[1].annotation
            if locExpected is not inspect.Parameter.empty:
                locChecks.append((locResolve(locExpected, aOptions['aContractOwner']), locType))
        locPending = []
        for locActual, locExpected in locChecks:
            locResult = AIsTypeCompatibilityUtils.is_subtype(locActual, locExpected)
            if locResult is False:
                raise TypeError(f'{aLabel}: incompatible attribute annotation {locActual!r} vs {locExpected!r}')
            if locResult is None:
                locPending.append(f'{aLabel}: unresolved attribute annotation')
        return locPending
