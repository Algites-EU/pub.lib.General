"""Immutable per-path SDO notifications, shared across validation and commit phases."""
from __future__ import annotations
from dataclasses import dataclass
from typing import Any
from eu.algites.lib.data.smartdataobject.aii_sdo_change_event import AIiSdoChangeEvent
from eu.algites.lib.data.smartdataobject.aicd_sdo_change_path import AIcdSdoChangePath

@dataclass(frozen=True, eq=False)
class AIcSdoChangeEvent(AIiSdoChangeEvent):
    origin: Any
    field_name: str
    old_present: bool
    old_value: Any
    new_present: bool
    new_value: Any
    path: AIcdSdoChangePath

    @classmethod
    def forField(cls, origin, name, old_present, old_value, new_present, new_value):
        return cls(origin, name, old_present, old_value, new_present, new_value,
                   AIcdSdoChangePath(origin, name))

    def prepend(self, owner, segment):
        path = self.path.prepend(owner, segment)
        if path is None:
            return None
        return AIcSdoChangeEvent(self.origin, self.field_name, self.old_present,
                                 self.old_value, self.new_present, self.new_value, path)

    def getOrigin(self): return self.origin
    def getFieldName(self): return self.field_name
    def getPath(self): return self.path
    def wasPresent(self): return self.old_present
    def willBePresent(self): return self.new_present
    def getOldValue(self): return self.old_value
    def getNewValue(self): return self.new_value
