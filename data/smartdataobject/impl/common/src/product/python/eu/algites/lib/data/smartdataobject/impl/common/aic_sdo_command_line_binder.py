"""Session-scoped routing of --PREFIX:semantic.path=value arguments."""
from types import MappingProxyType
import re
from .aic_smart_data_object import AIcSmartDataObject
from .aic_sdo_property_path_assignment import AIcSdoPropertyPathAssignment
from .aic_sdo_property_path_value_assigner import AIcSdoPropertyPathValueAssigner


class AIcSdoCommandLineBinder:
    def __init__(self, aTypes, aRegistry):
        self._types = dict(aTypes)
        self._registry = aRegistry.snapshot()
        self._assigner = AIcSdoPropertyPathValueAssigner(self._registry)
        self._objects = {}
        for prefix, typ in self._types.items():
            if (not re.fullmatch(r'[A-Za-z0-9_-]+', prefix)
                    or not isinstance(typ, type) or not issubclass(typ, AIcSmartDataObject)
                    or self._registry.getBinding(typ) is None):
                raise ValueError('Invalid or unregistered CLI prefix: ' + prefix)

    def _require_type(self, prefix):
        if prefix not in self._types:
            raise ValueError('Unknown SDO CLI prefix: ' + prefix)
        return self._types[prefix]

    def bind(self, aPrefix, aObject):
        if (not isinstance(aObject, self._require_type(aPrefix))
                or self._registry.getBinding(type(aObject)) is None):
            raise ValueError('Incompatible SDO for prefix: ' + aPrefix)
        if aPrefix in self._objects:
            raise ValueError('Prefix already bound: ' + aPrefix)
        self._objects[aPrefix] = aObject

    def accept(self, aArgument):
        colon = aArgument.find(':', 2)
        equals = aArgument.find('=')
        if not aArgument.startswith('--') or colon <= 2 or equals <= colon + 1:
            raise ValueError('Expected --PREFIX:path=value')
        prefix = aArgument[2:colon]
        typ = self._require_type(prefix)
        obj = self._objects[prefix] if prefix in self._objects else typ()
        self._assigner.assign(aArgument[colon + 1:equals],
                              AIcSdoPropertyPathAssignment(obj, aArgument[equals + 1:]))
        self._objects.setdefault(prefix, obj)

    def acceptAll(self, aArguments):
        for argument in aArguments:
            self.accept(argument)

    def get(self, aPrefix):
        self._require_type(aPrefix)
        return self._objects.get(aPrefix)

    def getObjects(self):
        return MappingProxyType(dict(self._objects))
