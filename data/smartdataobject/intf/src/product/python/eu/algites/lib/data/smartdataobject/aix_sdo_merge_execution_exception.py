"""Uncommitted SDO merge failure."""
from .aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException


class AIxSdoMergeExecutionException(AIxSdoMergeConflictException):
    """An unexpected exception occurred during merge preparation or validation, before commit."""

    def __init__(self, path: str, message: str) -> None:
        super().__init__(path, message)
