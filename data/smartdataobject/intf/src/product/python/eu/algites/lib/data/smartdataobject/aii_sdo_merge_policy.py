"""SDO list / object merge strategies; decisions use semantic target paths."""
from enum import Enum

class AInSdoMergeObjectStrategy(Enum):
    REPLACE = 'REPLACE'
    RECURSIVE = 'RECURSIVE'

class AInSdoMergeListStrategy(Enum):
    REPLACE = 'REPLACE'
    APPEND = 'APPEND'
    APPEND_DISTINCT = 'APPEND_DISTINCT'
    MERGE_BY_KEY = 'MERGE_BY_KEY'

class AInSdoMergeMatchedItemStrategy(Enum):
    REPLACE = 'REPLACE'
    RECURSIVE = 'RECURSIVE'

class AIiSdoMergePolicy:
    def objectStrategy(self, path: str) -> AInSdoMergeObjectStrategy:
        return AInSdoMergeObjectStrategy.RECURSIVE
    def listStrategy(self, path: str, mapped: bool) -> AInSdoMergeListStrategy:
        return AInSdoMergeListStrategy.MERGE_BY_KEY if mapped else AInSdoMergeListStrategy.APPEND_DISTINCT
    def mergeKeyId(self, path: str) -> str | None:
        return None
    def matchedItemStrategy(self, path: str) -> AInSdoMergeMatchedItemStrategy:
        return AInSdoMergeMatchedItemStrategy.RECURSIVE
    @staticmethod
    def standard() -> 'AIiSdoMergePolicy':
        return AIiSdoMergePolicy()
