"""Uncommitted SDO merge failure."""
from .aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException


class AIxSdoMergeUnsupportedCollectionException(AIxSdoMergeConflictException):
    """The collection cannot support the selected graph merge."""

    def __init__(self, path: str, message: str) -> None:
        super().__init__(path, message)
