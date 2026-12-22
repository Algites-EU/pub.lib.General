"""Uncommitted SDO merge failure."""
from .aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException


class AIxSdoMergeSharedTargetConflictException(AIxSdoMergeConflictException):
    """One target node has different incoming nodes in the same graph merge."""

    def __init__(self, path: str, message: str) -> None:
        super().__init__(path, message)
