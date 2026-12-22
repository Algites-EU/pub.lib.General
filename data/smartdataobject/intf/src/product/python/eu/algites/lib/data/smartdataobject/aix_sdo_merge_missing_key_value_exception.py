"""Uncommitted SDO merge failure."""
from .aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException


class AIxSdoMergeMissingKeyValueException(AIxSdoMergeConflictException):
    """A required key value is absent."""

    def __init__(self, path: str, key_id: str | None, message: str) -> None:
        super().__init__(path, message)
        self.key_id = key_id
