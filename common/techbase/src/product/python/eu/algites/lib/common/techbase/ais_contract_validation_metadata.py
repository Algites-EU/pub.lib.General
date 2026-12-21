"""Optional build validation profiles for installed distributions."""
import importlib.metadata
import json
import os
from pathlib import Path
import sys
from threading import RLock


class AIsContractValidationMetadata:
    FORMAT_VERSION = 1
    VALIDATOR_VERSION = '1'
    _lock = RLock()
    _index = None

    @staticmethod
    def _forced():
        return os.environ.get('ALGITES_PYTHON_FORCE_CONTRACT_VALIDATION') == '1'

    @staticmethod
    def _profile():
        return dict(pythonImplementation=sys.implementation.name,
                    pythonVersion='.'.join(map(str, sys.version_info[:3])),
                    validatorVersion=AIsContractValidationMetadata.VALIDATOR_VERSION)

    @classmethod
    def _load(aClass):
        locIndex = {}
        for locDistribution in importlib.metadata.distributions():
            try:
                locText = locDistribution.read_text('algites-python-module.json')
                if not locText:
                    continue
                locData = json.loads(locText)
                if locData['formatVersion'] != aClass.FORMAT_VERSION:
                    continue
                locNames = set()
                for locProfile in locData['contractValidations']:
                    if all(locProfile.get(locKey) == locValue for locKey, locValue in aClass._profile().items()):
                        locNames.update(locName for locName in locProfile['validatedClasses'] if isinstance(locName, str))
                for locFile in locDistribution.files or ():
                    if str(locFile).endswith('.py'):
                        locPath = Path(locDistribution.locate_file(locFile)).resolve()
                        locIndex.setdefault(locPath, set()).update(locNames)
            except (OSError, ValueError, TypeError, KeyError, AttributeError):
                continue
        return locIndex

    @staticmethod
    def _is_final(aTarget):
        locObject = sys.modules.get(aTarget.__module__)
        for locPart in aTarget.__qualname__.split('.'):
            locObject = vars(locObject).get(locPart) if hasattr(locObject, '__dict__') else None
        return locObject is aTarget

    @classmethod
    def contains(aClass, aTarget, *, aRequireFinal=False):
        if aClass._forced() or '<locals>' in aTarget.__qualname__:
            return False
        locModule = sys.modules.get(aTarget.__module__)
        locFile = getattr(locModule, '__file__', None)
        if not locFile:
            return False
        if aRequireFinal and not aClass._is_final(aTarget):
            return False
        with aClass._lock:
            if aClass._index is None:
                aClass._index = aClass._load()
            return (aTarget.__module__ + ':' + aTarget.__qualname__ in
                    aClass._index.get(Path(locFile).resolve(), ()))

    @classmethod
    def export(aClass, aClasses):
        """Export final classes after strict validation, with cache bypass required."""
        if not aClass._forced():
            raise RuntimeError('Export requires a fresh process with forced contract validation')
        locNames = set()
        for locTarget in aClasses:
            if not aClass._is_final(locTarget):
                raise TypeError(f'{locTarget.__qualname__}: export requires final module-bound class')
            locTarget.validate_interface_contracts()
            locNames.add(locTarget.__module__ + ':' + locTarget.__qualname__)
        return dict(formatVersion=aClass.FORMAT_VERSION,
                    contractValidations=[dict(aClass._profile(), validatedClasses=sorted(locNames))])
