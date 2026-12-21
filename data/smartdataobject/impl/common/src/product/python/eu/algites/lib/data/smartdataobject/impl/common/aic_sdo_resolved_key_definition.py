"""SDO list index paths parsed once and reused for extraction and proposed writes."""
from __future__ import annotations

class AIcSdoResolvedKeyDefinition:
    def __init__(self, identifier: str, paths: tuple[str, ...], required: bool):
        if not identifier or not paths:
            raise ValueError('SDO key needs an identifier and fields')
        self.id = identifier
        self.paths = tuple(tuple(path.split('.')) for path in paths)
        if any(not part for path in self.paths for part in path):
            raise ValueError('Empty SDO key path component')
        self.required = required
        self.unique = True

    def extract_key(self, value):
        return self._evaluate(value, None)

    def prospective_key(self, value, event):
        return self._evaluate(value, event)

    def _evaluate(self, value, event):
        from .aic_sdo_change_plan_context import prospective, has_planned_value
        result = []
        event_path = event.path.getSegments() if event is not None else ()
        for path in self.paths:
            obj = value
            prefix_match = True
            for depth, name in enumerate(path):
                if depth < len(event_path) and event_path[depth] != name:
                    prefix_match = False
                if prefix_match and event is not None and depth == len(event_path)-1:
                    obj = event.new_value if event.new_present else None
                else:
                    planned = prospective(obj, name) if obj is not None else None
                    if has_planned_value(planned):
                        obj = planned
                    else:
                        getter = getattr(obj, 'get'+name, None) if obj is not None else None
                        if not callable(getter) and name == 'Key' and obj is not None:
                            from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
                            owner = obj._getProxiedObject() if isinstance(obj, AIcSmartDataObjectProxy) else obj
                            accessor = getattr(type(owner), '__sdo_synthetic_key_accessor__', None)
                            getter = getattr(owner, accessor, None) if accessor else None
                        obj = getter() if callable(getter) else None
                if obj is None:
                    return None
            result.append(obj)
        return result[0] if len(result) == 1 else tuple(result)
