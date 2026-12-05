"""Thread-confined projection of all staged fields during beforeChange validation."""
from contextlib import contextmanager
from threading import local
from .aic_smart_data_object import _EMPTY

_THREAD = local()
_NOT_PLANNED = object()

@contextmanager
def activate(changes: dict[int, dict[str, object]]):
    old = getattr(_THREAD, 'projected', _NOT_PLANNED)
    _THREAD.projected = changes
    try:
        yield
    finally:
        if old is _NOT_PLANNED:
            del _THREAD.projected
        else:
            _THREAD.projected = old

def prospective(owner: object, field: str):
    fields = getattr(_THREAD, 'projected', {}).get(id(owner))
    if fields is None or field not in fields:
        return _NOT_PLANNED
    value = fields[field]
    return '' if value is _EMPTY else value

def has_planned_value(value):
    return value is not _NOT_PLANNED
