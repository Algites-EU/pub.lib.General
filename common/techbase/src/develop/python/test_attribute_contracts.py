from abc import abstractmethod
from dataclasses import dataclass, field, FrozenInstanceError
from typing import ClassVar
import pytest
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from eu.algites.lib.common.techbase.ais_contract_validation_metadata import AIsContractValidationMetadata


class AIiName(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @property
    @abstractmethod
    def name(self) -> str: ...


class AIiMutableName(AIiName, abstract=True):
    @AIiName.name.setter
    @abstractmethod
    def name(self, aValue: str): ...


@pytest.mark.parametrize('aFrozen', [False, True])
@pytest.mark.parametrize('aSlots', [False, True])
@pytest.mark.parametrize('aField', [False, True])
def test_dataclass(aFrozen, aSlots, aField):
    if aField:
        @dataclass(frozen=aFrozen, slots=aSlots)
        class AIcName(AIiName):
            name: str = field()
    else:
        @dataclass(frozen=aFrozen, slots=aSlots)
        class AIcName(AIiName):
            name: str
    with pytest.raises(TypeError):
        AIcName()
    locItem = AIcName('a')
    assert locItem.name == 'a'
    if aFrozen:
        with pytest.raises(FrozenInstanceError):
            locItem.name = 'b'
    else:
        locItem.name = 'b'
        assert locItem.name == 'b'


def test_plain():
    class AIcName(AIiName):
        name: str
    locItem = AIcName()
    with pytest.raises(AttributeError):
        _ = locItem.name
    locItem.name = 'a'
    assert locItem.name == 'a'


def test_duplicate():
    with pytest.raises(TypeError, match='duplicate'):
        class AIcName(AIiName):
            name: str
            @property
            def name(self) -> str: return 'a'


@pytest.mark.parametrize('aType', [int, ClassVar[str]])
def test_invalid(aType):
    class AIcName(AIiName):
        name: aType
    with pytest.raises(TypeError):
        AIcName()


@pytest.mark.parametrize('aSlots', [False, True])
def test_frozen_mutable(aSlots):
    @dataclass(frozen=True, slots=aSlots)
    class AIcName(AIiMutableName):
        name: str
    with pytest.raises(TypeError, match='writable'):
        AIcName('a')


def test_cache(monkeypatch):
    class AIcName(AIiName):
        name: str = 'a'
    assert AIcName().name == 'a'
    def locFail(*aArgs):
        pytest.fail('repeated validation')
    monkeypatch.setattr(AIcAbstractInterfaceMeta, '_collect_checks', staticmethod(locFail))
    assert AIcName().name == 'a'


def test_metadata(monkeypatch):
    import sys
    from pathlib import Path
    locName = AIiName.__module__ + ':' + AIiName.__qualname__
    monkeypatch.setattr(AIsContractValidationMetadata, '_index', {Path(__file__).resolve(): {locName}})
    monkeypatch.delenv('ALGITES_PYTHON_FORCE_CONTRACT_VALIDATION', raising=False)
    assert AIsContractValidationMetadata.contains(AIiName, aRequireFinal=True)
    monkeypatch.setenv('ALGITES_PYTHON_FORCE_CONTRACT_VALIDATION', '1')
    assert not AIsContractValidationMetadata.contains(AIiName)
    locExport = AIsContractValidationMetadata.export([AIiName])
    assert locName in locExport['contractValidations'][0]['validatedClasses']


def test_distribution_profiles(monkeypatch, tmp_path):
    import json
    import importlib.metadata
    locInfo = tmp_path / 'example-1.dist-info'
    locInfo.mkdir()
    (tmp_path / 'example.py').write_text('')
    (locInfo / 'METADATA').write_text('Name: example\nVersion: 1\n')
    (locInfo / 'RECORD').write_text('example.py,,\n')
    locProfile = AIsContractValidationMetadata._profile()
    (locInfo / 'algites-python-module.json').write_text(json.dumps({
        'formatVersion': 1, 'contractValidations': [
            dict(locProfile, pythonVersion='0.0.0', validatedClasses=['example:Wrong']),
            dict(locProfile, validatedClasses=['example:Right'])]}))
    monkeypatch.setattr(importlib.metadata, 'distributions', lambda: [importlib.metadata.PathDistribution(locInfo)])
    assert AIsContractValidationMetadata._load() == {tmp_path / 'example.py': {'example:Right'}}
