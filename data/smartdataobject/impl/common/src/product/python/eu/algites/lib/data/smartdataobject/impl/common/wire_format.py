"""Operation-local wire projection for recursive SDO conversion."""
from contextvars import ContextVar
from contextlib import contextmanager

current_format = ContextVar('sdo_wire_format', default='json')


@contextmanager
def wire_format(aFormat):
    token = current_format.set(aFormat)
    try:
        yield
    finally:
        current_format.reset(token)
