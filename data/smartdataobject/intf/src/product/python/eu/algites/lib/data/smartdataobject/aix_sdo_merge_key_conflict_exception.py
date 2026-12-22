"""Uncommitted SDO merge failure."""
from .aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException


class AIxSdoMergeKeyConflictException(AIxSdoMergeConflictException):
    """A selected key matches on both sides or a declared unique key would be duplicated."""

    def __init__(self, path: str, key_id: str | None, key_value: object, message: str) -> None:
        super().__init__(path, message)
        self.key_id = key_id
        self.key_value = key_value
