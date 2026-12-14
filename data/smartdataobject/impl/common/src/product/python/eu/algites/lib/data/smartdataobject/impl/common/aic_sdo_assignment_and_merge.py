"""Graph-aware merge of explicit SDO state, with indexed list candidate transactions."""
from __future__ import annotations
from typing import Any
from eu.algites.lib.common.object.change.aix_change_notification_exception import AIxChangeNotificationException
from eu.algites.lib.common.object.change.aix_change_rejected_exception import AIxChangeRejectedException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException
from eu.algites.lib.data.smartdataobject.aix_sdo_incompatible_source_exception import AIxSdoIncompatibleSourceException
from .aic_smart_data_object import AIcSmartDataObject, _EMPTY
from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import (
    AIiSdoMergePolicy, AIngListMergeStrategy_1, AIngValueMergeStrategy_1)


def backing(source: Any) -> AIcSmartDataObject:
    if isinstance(source, AIcSmartDataObject):
        return getattr(source, "_delegate", None) if getattr(source, "_delegate", None) is not None else source
    if isinstance(source, AIcSmartDataObjectProxy):
        original = source._proxied_object
        if isinstance(original, AIcSmartDataObject):
            return backing(original)
    raise AIxSdoIncompatibleSourceException('Source must be a supported SDO or generated read-only proxy')


def clone_source(source: Any) -> AIcSmartDataObject:
    return backing(source).deepClone()


def compatible(target: AIcSmartDataObject, source: AIcSmartDataObject, fields: dict[str, Any]) -> None:
    source_binding = getattr(type(source), '__sdo_implementation_binding__', None)
    target_binding = getattr(type(target), '__sdo_implementation_binding__', None)
    if source_binding is not None and target_binding is not None:
        common = any(issubclass(left, right) or issubclass(right, left)
                     for left in target_binding.readContracts for right in source_binding.readContracts)
        if not common:
            raise AIxSdoIncompatibleSourceException('Incompatible SDO read contracts')
    elif hasattr(source, "getSchemaIdentity") and hasattr(target, "getSchemaIdentity"):
        def key(o):
            i = o.getSchemaIdentity()
            return None if i is None else (i.schema_id, i.schema_version)
        if key(source) != key(target):
            raise AIxSdoIncompatibleSourceException("Different variant schema identities")
    elif type(source) is not type(target):
        raise AIxSdoIncompatibleSourceException('Different SDO types without common read-contract bindings')
    smeta = source._metadata()
    tmeta = target._metadata()
    for name in fields:
        src = smeta.getField(name)
        dst = tmeta.getField(name)
        if src is None or dst is None or src.getDataFieldName() != dst.getDataFieldName():
            raise AIxSdoIncompatibleSourceException(f'Incompatible SDO field: {name}')


def _execute(changes, projected=None) -> None:
    # Full preflight against the staged field projection: no live mutation yet.
    from .aic_sdo_change_plan_context import activate
    with activate(projected or {}):
        for change in changes:
            change.beforeChange()
    committed = []
    commit_error = None
    try:
        for change in changes:
            committed.append(change)  # notify even if commit partially fails
            change.commitWithoutValidation()
    except BaseException as error:
        commit_error = error
    failures = []
    for change in committed:
        try:
            change.afterChange()
        except Exception as error:
            failures.append(error)
    if commit_error is not None:
        if failures:
            commit_error.add_note(f'{len(failures)} afterChange notification(s) also failed')
        raise commit_error
    if failures:
        raise AIxChangeNotificationException(
            'AfterChange failure; all planned data mutations have already been committed', failures)


def assign(target: AIcSmartDataObject, source: Any) -> None:
    target = backing(target)
    src = backing(source)
    fields = dict(src._sdo_values)
    compatible(target, src, fields)
    if target is src:
        return
    changes = []
    for name, value in fields.items():
        try:
            changes.append(target._prepareRawAssignment(name, value))
        except AIxChangeRejectedException:
            raise
        except (ValueError, RuntimeError, TypeError) as error:
            raise AIxChangeRejectedException(f'SDO assignment rejected at {name}: {error}') from error
    _execute(changes, {id(target): fields})


def merge(target: AIcSmartDataObject, source: Any, policy: AIiSdoMergePolicy) -> None:
    target = backing(target)
    src = backing(source)
    operation = _Operation(policy)
    operation.merge_node(target, src, '')
    _execute(operation.changes, operation.projected)


class _Operation:
    def __init__(self, policy: AIiSdoMergePolicy):
        self.policy = policy
        self.changes = []
        self.projected: dict[int, dict[str, Any]] = {}
        self.visited: set[tuple[int, int]] = set()

    def _mark(self, target: Any, source: Any) -> bool:
        pair = id(target), id(source)
        if pair in self.visited:
            return False
        self.visited.add(pair)
        return True

    def _stage_field(self, target: AIcSmartDataObject, name: str, incoming: Any, path: str) -> None:
        try:
            self.changes.append(target._prepareRawAssignment(name, incoming))
            self.projected.setdefault(id(target), {})[name] = incoming
        except AIxChangeRejectedException:
            raise
        except (ValueError, RuntimeError, TypeError) as error:
            raise AIxSdoMergeConflictException(path, str(error)) from error

    def merge_node(self, target: AIcSmartDataObject, source: AIcSmartDataObject, prefix: str) -> None:
        if target is source or not self._mark(target, source):
            return
        raw = dict(source._sdo_values)
        compatible(target, source, raw)
        for name, incoming in raw.items():
            path = prefix + '.' + name if prefix else name
            old = target._sdo_values.get(name)
            if name not in target._sdo_values or incoming is None or incoming is _EMPTY:
                self._stage_field(target, name, incoming, path)
            elif (isinstance(old, AIcSmartDataObject) and isinstance(incoming, AIcSmartDataObject)
                  and self.policy.valueStrategy(path) is AIngValueMergeStrategy_1.MERGE_VALUE):
                self.merge_node(old, incoming, path)
            elif isinstance(old, (AIcBoundedList, AIcMultiMappedList, AIcBoundedSet)) and isinstance(incoming, (list, AIcBoundedList, AIcMultiMappedList, AIcBoundedSet)):
                mapped = isinstance(old, (AIcMultiMappedList, AIcMultiMappedSet))
                mode = self.policy.listStrategy(path, mapped)
                if mode is AIngListMergeStrategy_1.REPLACE_REFERENCE:
                    self._stage_field(target, name, incoming, path)
                else:
                    self.merge_list(old, incoming, path, mode)
            else:
                self._stage_field(target, name, incoming, path)

    def _merge_item(self, aCurrent, aIncoming, aPath):
        if aCurrent is aIncoming:
            return aCurrent
        if (self.policy.matchedItemValueStrategy(aPath) is AIngValueMergeStrategy_1.MERGE_VALUE
                and isinstance(aCurrent, AIcSmartDataObject) and isinstance(aIncoming, AIcSmartDataObject)):
            staged = aCurrent.deepClone()
            detached = _Operation(self.policy)
            detached.merge_node(staged, aIncoming, aPath + '[]')
            _execute(detached.changes, detached.projected)
            return staged
        return aIncoming

    def merge_list(self, aTarget, aSource, aPath: str, aMode: AIngListMergeStrategy_1):
        if aTarget is aSource or not self._mark(aTarget, aSource):
            return
        S = AIngListMergeStrategy_1
        if aMode is S.PRESERVE_EXISTING_ITEMS:
            return
        definition = None
        if aMode in (S.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING, S.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING,
                     S.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND, S.REMOVE_MATCHING_ITEMS_BY_KEY,
                     S.RETAIN_MATCHING_ITEMS_BY_KEY):
            if not isinstance(aTarget, (AIcMultiMappedList, AIcMultiMappedSet)):
                raise AIxSdoMergeConflictException(aPath, 'Key strategy requires a MultiMappedList')
            requested = self.policy.mergeKeyId(aPath)
            definitions = [d for d in (aTarget.getKeyDefinitions() if isinstance(aTarget, AIcMultiMappedSet) else aTarget._definitions) if d.unique and d.required and (requested is None or d.id == requested)]
            if len(definitions) != 1:
                raise AIxSdoMergeConflictException(aPath, 'Ambiguous or missing unique merge key')
            definition = definitions[0]
        try:
            work = list(aTarget)
            source = list(aSource)
            if aMode is S.ASSIGN_ITEMS:
                work = source
            elif aMode is S.APPEND_ALL_ITEMS:
                work.extend(source)
            elif aMode is S.PREPEND_ALL_ITEMS:
                work = source + work
            elif aMode in (S.APPEND_DISTINCT_ITEMS, S.PREPEND_DISTINCT_ITEMS):
                accepted = []
                for item in source:
                    if item not in work and item not in accepted:
                        accepted.append(item)
                work = accepted + work if aMode is S.PREPEND_DISTINCT_ITEMS else work + accepted
            elif aMode is S.REMOVE_MATCHING_ITEMS:
                work = [item for item in work if item not in source]
            elif aMode is S.RETAIN_MATCHING_ITEMS:
                work = [item for item in work if item in source]
            elif aMode is S.MERGE_BY_INDEX:
                for i, item in enumerate(source):
                    if i < len(work):
                        work[i] = self._merge_item(work[i], item, aPath)
                    else:
                        work.append(item)
            elif aMode is S.MERGE_MATCHING_ITEMS_ONLY:
                original = list(work)
                used = set()
                for item in source:
                    for i, current in enumerate(original):
                        if i not in used and item == current:
                            used.add(i)
                            work[i] = self._merge_item(work[i], item, aPath)
                            break
            elif definition is not None:
                keys = [definition.extract_key(item) for item in source]
                if None in keys:
                    raise ValueError('Required merge key missing for ' + aPath)
                if aMode is S.REMOVE_MATCHING_ITEMS_BY_KEY:
                    work = [item for item in work if definition.extract_key(item) not in keys]
                else:
                    if aMode in (S.RETAIN_MATCHING_ITEMS_BY_KEY, S.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING):
                        work = [item for item in work if definition.extract_key(item) in keys]
                    if aMode is not S.RETAIN_MATCHING_ITEMS_BY_KEY:
                        for item, key in zip(source, keys):
                            matches = [i for i, current in enumerate(work) if definition.extract_key(current) == key]
                            if len(matches) > 1:
                                raise ValueError('Ambiguous merge key: ' + str(key))
                            if matches:
                                i = matches[0]
                                work[i] = self._merge_item(work[i], item, aPath)
                            elif aMode is not S.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND:
                                work.append(item)
            else:
                raise ValueError('Unsupported list strategy: ' + str(aMode))
            if isinstance(aTarget, AIcBoundedSet) and aMode in (S.APPEND_ALL_ITEMS, S.PREPEND_ALL_ITEMS):
                work = [value for i, value in enumerate(work) if value not in work[:i]]
            self.changes.append(aTarget.prepareAtomicReplacement(work))
        except AIxChangeRejectedException:
            raise
        except (ValueError, RuntimeError, TypeError) as error:
            raise AIxSdoMergeConflictException(aPath, str(error)) from error
