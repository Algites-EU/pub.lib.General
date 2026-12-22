from __future__ import annotations
from typing import Any

from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem


class CONST:
    """Exact schema wire codes."""
    # Replace the entire list reference with the source reference; the old list is not modified. Current [A,B,C]; source [B,D,D]; result [B,D,D] (source reference).
    ENUM_ITEM_CODE___REPLACE_REFERENCE = 'replace_reference'
    # Replace all current items with the source items in their original order, preserving the current list reference. Current [A,B,C]; source [B,D,D]; result [B,D,D].
    ENUM_ITEM_CODE___ASSIGN_ITEMS = 'assign_items'
    # Append every source item in source order, including duplicates, retaining all current items. Current [A,B,C]; source [B,D,D]; result [A,B,C,B,D,D].
    ENUM_ITEM_CODE___APPEND_ALL_ITEMS = 'append_all_items'
    # Append all source items in their original order, rejecting any non-null selected key occurring in both current and source items. The selected key need not be unique; repeated keys within one side are allowed unless prohibited by a declared constraint. All declared key constraints remain enforced.
    ENUM_ITEM_CODE___APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY = 'append_fail_on_items_matching_by_key'
    # Append only items not equal to any item already in the result; retain existing duplicates and source order. Current [A,B,C]; source [B,D,D]; result [A,B,C,D].
    ENUM_ITEM_CODE___APPEND_DISTINCT_ITEMS = 'append_distinct_items'
    # Insert all source items before the current items in source order, including duplicates. Current [A,B,C]; source [B,D,D]; result [B,D,D,A,B,C].
    ENUM_ITEM_CODE___PREPEND_ALL_ITEMS = 'prepend_all_items'
    # Prepend all source items in their original order, rejecting any non-null selected key occurring in both current and source items. The selected key need not be unique; repeated keys within one side are allowed unless prohibited by a declared constraint. All declared key constraints remain enforced.
    ENUM_ITEM_CODE___PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY = 'prepend_fail_on_items_matching_by_key'
    # Insert only source items not equal to an existing or previously accepted item, in source order before the current items. Current [A,B,C]; source [B,D,D]; result [D,A,B,C].
    ENUM_ITEM_CODE___PREPEND_DISTINCT_ITEMS = 'prepend_distinct_items'
    # Match using the selected required unique key; merge matched items using the object policy, retain unmatched current items and append unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [a:old,b:merged,c:new].
    ENUM_ITEM_CODE___MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING = 'merge_items_matching_key_preserve_missing'
    # Match using the selected required unique key; merge matched items, remove unmatched current items and append unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [b:merged,c:new].
    ENUM_ITEM_CODE___MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING = 'merge_items_matching_key_remove_missing'
    # Merge only items matching the selected required unique key; retain unmatched current items and ignore unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [a:old,b:merged].
    ENUM_ITEM_CODE___MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND = 'merge_items_matching_key_only_without_append'
    # Match by item equality, consuming each current position at most once; apply the matched object policy, retaining unmatched current items and ignoring unmatched source items. Current [A,B,C]; source [B,D,D]; result [A,B,C] (B merged).
    ENUM_ITEM_CODE___MERGE_MATCHING_ITEMS_ONLY = 'merge_matching_items_only'
    # Ignore all source items and do not change the current list. Current [A,B,C]; source [B,D,D]; result [A,B,C].
    ENUM_ITEM_CODE___PRESERVE_EXISTING_ITEMS = 'preserve_existing_items'
    # Remove every current item equal to any source item; retain the order of the remaining items. Current [A,B,C]; source [B,D,D]; result [A,C].
    ENUM_ITEM_CODE___REMOVE_MATCHING_ITEMS = 'remove_matching_items'
    # Remove current items whose selected required unique key occurs in the source. Current [a:old,b:old]; source [b:new,c:new]; result [a:old].
    ENUM_ITEM_CODE___REMOVE_MATCHING_ITEMS_BY_KEY = 'remove_matching_items_by_key'
    # Retain only current items equal to a source item, without merging or adding any items. Current [A,B,C]; source [B,D,D]; result [B].
    ENUM_ITEM_CODE___RETAIN_MATCHING_ITEMS = 'retain_matching_items'
    # Retain only current items whose selected required unique key occurs in the source, without merging or adding. Current [a:old,b:old]; source [b:new,c:new]; result [b:old].
    ENUM_ITEM_CODE___RETAIN_MATCHING_ITEMS_BY_KEY = 'retain_matching_items_by_key'
    # Merge items at corresponding zero-based positions using the matched object policy; retain the current tail and append any extra source items. Current [A,B,C]; source [D,E]; result [D,E,C] for scalar items.
    ENUM_ITEM_CODE___MERGE_BY_INDEX = 'merge_by_index'


class AIngListMergeStrategy_1(AIiEnumItem, str, Enum, metaclass=AIcAbstractEnumMeta):
    """Controls membership of a list when merging incoming items. Every resulting managed collection must satisfy its declared required and unique key constraints.

    Canonical identity: eu.algites.lib.common.object.merging.list-merge-strategy; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/common/object/merging/list-merge-strategy_1.jsondef.schema.json; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/common/object/merging/list-merge-strategy_1.yamldef.schema.json; version: 1.
    Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/common/object/merging/list-merge-strategy_1.xsd}ListMergeStrategy; version: 1."""

    # Replace the entire list reference with the source reference; the old list is not modified. Current [A,B,C]; source [B,D,D]; result [B,D,D] (source reference).
    REPLACE_REFERENCE = CONST.ENUM_ITEM_CODE___REPLACE_REFERENCE
    # Replace all current items with the source items in their original order, preserving the current list reference. Current [A,B,C]; source [B,D,D]; result [B,D,D].
    ASSIGN_ITEMS = CONST.ENUM_ITEM_CODE___ASSIGN_ITEMS
    # Append every source item in source order, including duplicates, retaining all current items. Current [A,B,C]; source [B,D,D]; result [A,B,C,B,D,D].
    APPEND_ALL_ITEMS = CONST.ENUM_ITEM_CODE___APPEND_ALL_ITEMS
    # Append all source items in their original order, rejecting any non-null selected key occurring in both current and source items. The selected key need not be unique; repeated keys within one side are allowed unless prohibited by a declared constraint. All declared key constraints remain enforced.
    APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY = CONST.ENUM_ITEM_CODE___APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY
    # Append only items not equal to any item already in the result; retain existing duplicates and source order. Current [A,B,C]; source [B,D,D]; result [A,B,C,D].
    APPEND_DISTINCT_ITEMS = CONST.ENUM_ITEM_CODE___APPEND_DISTINCT_ITEMS
    # Insert all source items before the current items in source order, including duplicates. Current [A,B,C]; source [B,D,D]; result [B,D,D,A,B,C].
    PREPEND_ALL_ITEMS = CONST.ENUM_ITEM_CODE___PREPEND_ALL_ITEMS
    # Prepend all source items in their original order, rejecting any non-null selected key occurring in both current and source items. The selected key need not be unique; repeated keys within one side are allowed unless prohibited by a declared constraint. All declared key constraints remain enforced.
    PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY = CONST.ENUM_ITEM_CODE___PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY
    # Insert only source items not equal to an existing or previously accepted item, in source order before the current items. Current [A,B,C]; source [B,D,D]; result [D,A,B,C].
    PREPEND_DISTINCT_ITEMS = CONST.ENUM_ITEM_CODE___PREPEND_DISTINCT_ITEMS
    # Match using the selected required unique key; merge matched items using the object policy, retain unmatched current items and append unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [a:old,b:merged,c:new].
    MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING = CONST.ENUM_ITEM_CODE___MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING
    # Match using the selected required unique key; merge matched items, remove unmatched current items and append unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [b:merged,c:new].
    MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING = CONST.ENUM_ITEM_CODE___MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING
    # Merge only items matching the selected required unique key; retain unmatched current items and ignore unmatched source items. Current [a:old,b:old]; source [b:new,c:new]; result [a:old,b:merged].
    MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND = CONST.ENUM_ITEM_CODE___MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND
    # Match by item equality, consuming each current position at most once; apply the matched object policy, retaining unmatched current items and ignoring unmatched source items. Current [A,B,C]; source [B,D,D]; result [A,B,C] (B merged).
    MERGE_MATCHING_ITEMS_ONLY = CONST.ENUM_ITEM_CODE___MERGE_MATCHING_ITEMS_ONLY
    # Ignore all source items and do not change the current list. Current [A,B,C]; source [B,D,D]; result [A,B,C].
    PRESERVE_EXISTING_ITEMS = CONST.ENUM_ITEM_CODE___PRESERVE_EXISTING_ITEMS
    # Remove every current item equal to any source item; retain the order of the remaining items. Current [A,B,C]; source [B,D,D]; result [A,C].
    REMOVE_MATCHING_ITEMS = CONST.ENUM_ITEM_CODE___REMOVE_MATCHING_ITEMS
    # Remove current items whose selected required unique key occurs in the source. Current [a:old,b:old]; source [b:new,c:new]; result [a:old].
    REMOVE_MATCHING_ITEMS_BY_KEY = CONST.ENUM_ITEM_CODE___REMOVE_MATCHING_ITEMS_BY_KEY
    # Retain only current items equal to a source item, without merging or adding any items. Current [A,B,C]; source [B,D,D]; result [B].
    RETAIN_MATCHING_ITEMS = CONST.ENUM_ITEM_CODE___RETAIN_MATCHING_ITEMS
    # Retain only current items whose selected required unique key occurs in the source, without merging or adding. Current [a:old,b:old]; source [b:new,c:new]; result [b:old].
    RETAIN_MATCHING_ITEMS_BY_KEY = CONST.ENUM_ITEM_CODE___RETAIN_MATCHING_ITEMS_BY_KEY
    # Merge items at corresponding zero-based positions using the matched object policy; retain the current tail and append any extra source items. Current [A,B,C]; source [D,E]; result [D,E,C] for scalar items.
    MERGE_BY_INDEX = CONST.ENUM_ITEM_CODE___MERGE_BY_INDEX

    def code(self) -> str:
        """Return the exact typed wire code."""
        return self.value


AIngListMergeStrategy_1.CONST = CONST
