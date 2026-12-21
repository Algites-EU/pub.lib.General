"""Combine native enum construction and nominal interface validation."""
from enum import EnumType
from .aic_abstract_interface_meta import AIcAbstractInterfaceMeta


class AIcAbstractEnumMeta(EnumType, AIcAbstractInterfaceMeta):
    def __new__(aMetaClass, aName, aBases, aNamespace, *, abstract=False, **aKwargs):
        locClass = super().__new__(aMetaClass, aName, aBases, aNamespace, abstract=abstract, **aKwargs)
        if abstract and vars(locClass).get('_member_map_'):
            raise TypeError(f'{aName}: abstract enum cannot declare members')
        return locClass

    def __getattribute__(aClass, aName):
        # Native enum members already exist before the first EnumType.__call__.
        # Guard named access as well, but never interfere with class construction.
        locNamespace = type.__getattribute__(aClass, '__dict__')
        locState = locNamespace.get('_algites_contract_state')
        if locState in ('PENDING', 'VALIDATING', 'FAILED') and (
                aName == '__members__' or aName in locNamespace.get('_member_map_', {})):
            AIcAbstractInterfaceMeta._require_validated(aClass)
        return super().__getattribute__(aName)

    def __call__(aClass, *aArgs, **aKwargs):
        if '_algites_contract_state' in vars(aClass):
            if aClass._algites_explicitly_abstract:
                raise TypeError(f'{aClass.__name__}: explicitly abstract enum')
            AIcAbstractInterfaceMeta._require_validated(aClass)
        return super().__call__(*aArgs, **aKwargs)

    def __getitem__(aClass, aName):
        AIcAbstractInterfaceMeta._require_validated(aClass)
        return super().__getitem__(aName)

    def __iter__(aClass):
        AIcAbstractInterfaceMeta._require_validated(aClass)
        return super().__iter__()

    def __reversed__(aClass):
        AIcAbstractInterfaceMeta._require_validated(aClass)
        return super().__reversed__()
