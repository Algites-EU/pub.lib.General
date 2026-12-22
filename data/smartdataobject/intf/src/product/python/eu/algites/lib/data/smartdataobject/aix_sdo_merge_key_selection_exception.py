"""Uncommitted SDO merge failure."""
from .aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException


class AIxSdoMergeKeySelectionException(AIxSdoMergeConflictException):
    """The requested merge key is missing, ambiguous or unsuitable."""

    def __init__(self, path: str, key_id: str | None, message: str) -> None:
        super().__init__(path, message)
        self.key_id = key_id
