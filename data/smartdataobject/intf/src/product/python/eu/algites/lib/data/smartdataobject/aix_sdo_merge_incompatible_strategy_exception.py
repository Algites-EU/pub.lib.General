"""Uncommitted SDO merge failure."""
from .aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException


class AIxSdoMergeIncompatibleStrategyException(AIxSdoMergeConflictException):
    """The selected strategy cannot be applied to the supplied values."""

    def __init__(self, path: str, message: str) -> None:
        super().__init__(path, message)
