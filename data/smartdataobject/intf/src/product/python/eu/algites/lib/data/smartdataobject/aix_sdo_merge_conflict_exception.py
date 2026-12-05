"""Preflight conflict of an SDO merge; no live writes committed."""
from eu.algites.lib.common.object.change.aix_change_rejected_exception import AIxChangeRejectedException
class AIxSdoMergeConflictException(AIxChangeRejectedException):
    def __init__(self, path: str, message: str) -> None:
        super().__init__(f'SDO merge conflict at {path}: {message}')
        self.path = path
