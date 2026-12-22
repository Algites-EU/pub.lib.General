"""Uncommitted SDO merge failure."""
from .aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException


class AIxSdoMergeDuplicateItemException(AIxSdoMergeConflictException):
    """The merge would produce duplicate set members."""

    def __init__(self, path: str, item: object, message: str) -> None:
        super().__init__(path, message)
        self.item = item
