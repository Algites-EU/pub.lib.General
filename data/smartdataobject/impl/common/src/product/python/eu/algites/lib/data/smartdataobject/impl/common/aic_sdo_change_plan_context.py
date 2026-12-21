"""Thread-confined projection of all staged fields during beforeChange validation."""
from contextlib import contextmanager
from threading import local
from .aic_smart_data_object import _EMPTY

_THREAD = local()
_NOT_PLANNED = object()

@contextmanager
def activate(changes: dict[int, dict[str, object]], collections=None, refresh=None):
    old = getattr(_THREAD, 'projected', _NOT_PLANNED)
    old_collections = getattr(_THREAD, 'collections', _NOT_PLANNED)
    old_refresh = getattr(_THREAD, 'refresh', _NOT_PLANNED)
    _THREAD.projected = changes
    _THREAD.collections = collections or {}
    _THREAD.refresh = refresh
    try:
        yield
    finally:
        if old is _NOT_PLANNED:
            del _THREAD.projected
        else:
            _THREAD.projected = old
        if old_collections is _NOT_PLANNED:
            del _THREAD.collections
        else:
            _THREAD.collections = old_collections
        if old_refresh is _NOT_PLANNED:
            del _THREAD.refresh
        else:
            _THREAD.refresh = old_refresh

def prospective(owner: object, field: str):
    fields = projected_fields(owner)
    if field not in fields:
        return _NOT_PLANNED
    value = fields[field]
    return '' if value is _EMPTY else value

def has_planned_value(value):
    return value is not _NOT_PLANNED

def active():
    return hasattr(_THREAD, 'projected')

def projected_fields(owner):
    delegate = getattr(owner, '_delegate', None)
    if delegate is not None:
        owner = delegate
    return getattr(_THREAD, 'projected', {}).get(id(owner), {})

def members(owner):
    return getattr(_THREAD, 'collections', {}).get(id(owner), owner)

def defer_index_refresh(owner):
    refresh = getattr(_THREAD, 'refresh', None)
    if refresh is not None:
        refresh[id(owner)] = owner.invalidateIndexes
