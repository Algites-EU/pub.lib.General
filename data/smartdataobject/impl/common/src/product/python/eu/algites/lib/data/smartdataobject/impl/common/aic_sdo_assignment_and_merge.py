"""Graph-aware merge of explicit SDO state, with indexed list candidate transactions."""
from __future__ import annotations
from typing import Any, NoReturn
from collections import deque
from collections.abc import Set
from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
from .ais_smart_data_object_choice import choice_contract, variant_fields
from .ais_smart_data_object_graph_values import equivalent
from eu.algites.lib.common.object.change.aix_change_notification_exception import AIxChangeNotificationException
from eu.algites.lib.common.object.change.aix_change_rejected_exception import AIxChangeRejectedException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_key_conflict_exception import AIxSdoMergeKeyConflictException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_missing_key_value_exception import AIxSdoMergeMissingKeyValueException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_key_selection_exception import AIxSdoMergeKeySelectionException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_duplicate_item_exception import AIxSdoMergeDuplicateItemException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_shared_target_conflict_exception import AIxSdoMergeSharedTargetConflictException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_incompatible_strategy_exception import AIxSdoMergeIncompatibleStrategyException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_unsupported_collection_exception import AIxSdoMergeUnsupportedCollectionException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_execution_exception import AIxSdoMergeExecutionException
from eu.algites.lib.common.list.aix_duplicate_unique_key_exception import AIxDuplicateUniqueKeyException
from eu.algites.lib.common.list.aix_missing_required_key_exception import AIxMissingRequiredKeyException
from eu.algites.lib.common.set.aix_duplicate_set_item_exception import AIxDuplicateSetItemException
from eu.algites.lib.data.smartdataobject.aix_sdo_incompatible_source_exception import AIxSdoIncompatibleSourceException
from .aic_smart_data_object import AIcSmartDataObject, _EMPTY
from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import (
    AIiSdoMergePolicy, AIngListMergeStrategy_1, AIngValueMergeStrategy_1)


def _preflight_failure(path: str, error: Exception) -> Exception:
    """Map typed collection failures, including those wrapped by a listener."""
    if isinstance(error, (AIxSdoMergeConflictException, AIxSdoIncompatibleSourceException)):
        return error
    cause = error.__cause__ if isinstance(error, AIxChangeRejectedException) and error.__cause__ is not None else error
    if isinstance(cause, AIxDuplicateUniqueKeyException):
        return AIxSdoMergeKeyConflictException(path, cause.key_id, cause.key_value, str(cause))
    if isinstance(cause, AIxMissingRequiredKeyException):
        return AIxSdoMergeMissingKeyValueException(path, cause.key_id, str(cause))
    if isinstance(cause, AIxDuplicateSetItemException):
        return AIxSdoMergeDuplicateItemException(path, cause.item, str(cause))
    if isinstance(error, AIxChangeRejectedException):
        return error
    return AIxSdoMergeExecutionException(path, str(error))


def _raise_preflight(path: str, error: Exception) -> NoReturn:
    failure = _preflight_failure(path, error)
    if failure is error:
        raise error
    raise failure from error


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


def clone_merge_source(source: Any) -> AIcSmartDataObject:
    try:
        return clone_source(source)
    except Exception as error:
        _raise_preflight('', error)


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


def _execute(changes, projected=None, collections=None, paths=None) -> None:
    # Full preflight against the staged field projection: no live mutation yet.
    from .aic_sdo_change_plan_context import activate
    refresh = {}
    with activate(projected or {}, collections, refresh):
        for change in changes:
            try:
                change.beforeChange()
            except Exception as error:
                if paths is None:
                    raise
                _raise_preflight(paths.get(id(change), ''), error)
    committed = []
    commit_error = None
    try:
        for change in changes:
            committed.append(change)  # notify even if commit partially fails
            change.commitWithoutValidation()
    except BaseException as error:
        commit_error = error
    # Make every affected live index stale before any afterChange observer
    # can read it, even when its collection had no structural change.
    for invalidate in refresh.values():
        invalidate()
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
    try:
        operation.merge_node(target, src, '')
    except Exception as error:
        _raise_preflight('', error)
    operation.finish()


class _Operation:
    def __init__(self, policy: AIiSdoMergePolicy):
        self.policy = policy
        self.changes = []
        self.paths: dict[int, str] = {}
        self.projected: dict[int, dict[str, Any]] = {}
        self.visited: dict[int, Any] = {}
        self.collections = {}
        self.candidates = []
        self.pending = deque()
        self.immutable_results = {}

    def _mark(self, target: Any, source: Any, path: str) -> bool:
        previous = self.visited.get(id(target))
        if previous is source:
            return False
        if previous is not None:
            raise AIxSdoMergeSharedTargetConflictException(path, 'Shared target has different incoming nodes')
        self.visited[id(target)] = source
        return True

    def finish(self):
        try:
            while self.pending:
                self.pending.popleft()()
        except Exception as error:
            _raise_preflight('', error)
        from .aic_sdo_change_plan_context import activate
        from .ais_smart_data_object_graph_values import equivalent_projected
        with activate(self.projected, self.collections):
            for target, work, path in self.candidates:
                try:
                    if isinstance(target, AIcBoundedSet):
                        change = target.prepareAtomicReplacement(work, equivalent_projected)
                    else:
                        change = target.prepareAtomicReplacement(work)
                    if len(target) != len(work) or any(a is not b for a, b in zip(target, work)):
                        self.changes.append(change)
                        self.paths[id(change)] = path
                except Exception as error:
                    _raise_preflight(path, error)
        _execute(self.changes, self.projected, self.collections, self.paths)


    def _stage_field(self, target: AIcSmartDataObject, name: str, incoming: Any, path: str) -> None:
        try:
            change = target._prepareRawAssignment(name, incoming)
            self.changes.append(change)
            self.paths[id(change)] = path
            self.projected.setdefault(id(target), {})[name] = incoming
        except Exception as error:
            _raise_preflight(path, error)

    def merge_node(self, target: AIcSmartDataObject, source: AIcSmartDataObject, prefix: str) -> None:
        target, source = backing(target), backing(source)
        if target is source or not self._mark(target, source, prefix):
            return
        raw = dict(source._sdo_values)
        compatible(target, source, raw)
        for name, incoming in raw.items():
            path = prefix + '.' + name if prefix else name
            if name not in target._sdo_values:
                self._stage_field(target, name, incoming, path)
                continue
            old = target._sdo_values[name]
            result = self._merge_value(old, incoming, path, self.policy.valueStrategy(path))
            if result is not old:
                self._stage_field(target, name, result, path)

    def _merge_value(self, old, incoming, path, strategy, immutable_component=False):
        if strategy not in (AIngValueMergeStrategy_1.REPLACE_VALUE, AIngValueMergeStrategy_1.MERGE_VALUE):
            raise AIxSdoMergeIncompatibleStrategyException(path, 'Unknown value strategy')
        if old is incoming:
            return old
        if strategy is AIngValueMergeStrategy_1.REPLACE_VALUE or incoming is None or incoming is _EMPTY:
            return incoming
        if isinstance(old, AIcSmartDataObject) and isinstance(incoming, (AIcSmartDataObject, AIcSmartDataObjectProxy)):
            self.pending.append(lambda: self.merge_node(old, incoming, path))
            return old
        if (isinstance(old, AIcBoundedSet) and isinstance(incoming, Set)
                or isinstance(old, (AIcBoundedList, AIcMultiMappedList))
                and isinstance(incoming, (list, tuple, AIcBoundedList, AIcMultiMappedList))):
            mode = self.policy.listStrategy(path, isinstance(old, (AIcMultiMappedList, AIcMultiMappedSet)))
            if not isinstance(mode, AIngListMergeStrategy_1):
                raise AIxSdoMergeIncompatibleStrategyException(path, 'Unknown list strategy')
            if mode is AIngListMergeStrategy_1.REPLACE_REFERENCE:
                return incoming
            self.pending.append(lambda: self.merge_list(old, incoming, path, mode))
            return old
        if isinstance(old, AIiVariantValue.ObjectValue) and isinstance(incoming, AIiVariantValue.ObjectValue):
            return self._immutable(old, incoming, path, lambda: self._merge_variant_object(old, incoming, path))
        if isinstance(old, AIiVariantValue.ListValue) and isinstance(incoming, AIiVariantValue.ListValue):
            return self._immutable(old, incoming, path, lambda: self._merge_variant_list(old, incoming, path))
        if type(old) is type(incoming) and choice_contract(old) is not None:
            return self._immutable(old, incoming, path, lambda: self._merge_choice(old, incoming, path))
        if immutable_component and ((isinstance(old, (list, tuple)) and isinstance(incoming, (list, tuple)))
                                    or isinstance(old, Set) and isinstance(incoming, Set)):
            return self._immutable(old, incoming, path,
                lambda: self._merge_immutable_collection(old, incoming, path))
        return incoming

    def _immutable(self, old, incoming, path, build):
        previous = self.immutable_results.get(id(old))
        if previous is not None:
            if previous[0] is not incoming:
                raise AIxSdoMergeSharedTargetConflictException(path, 'Shared target CHOICE has different incoming nodes')
            return previous[1]
        # Mutable descendants are queued, so a back reference cannot re-enter
        # an immutable alternative before its replacement has been memoized.
        try:
            result = build()
        except Exception as error:
            _raise_preflight(path, error)
        self.immutable_results[id(old)] = (incoming, result)
        return result

    def _merge_variant_object(self, old, incoming, path):
        value = self._merge_value(old.value, incoming.value, path, AIngValueMergeStrategy_1.MERGE_VALUE)
        return old if value is old.value else AIiVariantValue.ObjectValue(value)

    def _merge_variant_list(self, old, incoming, path):
        mode = self.policy.listStrategy(path, False)
        if mode is AIngListMergeStrategy_1.REPLACE_REFERENCE:
            return incoming
        values = self._update(list(old.value), list(incoming.value), path, mode, None)
        return old if self._same_items(old.value, values) else AIiVariantValue.ListValue(tuple(values))

    def _merge_choice(self, old, incoming, path):
        components = []
        changed = False
        for definition, getter in variant_fields(type(old)):
            previous = getter(old)
            name = getter.__name__[3:] if getter.__name__.startswith('get') else definition.dataFieldName
            component_path = path + '.' + name
            result = self._merge_value(previous, getter(incoming), component_path,
                                       self.policy.valueStrategy(component_path), True)
            components.append(result)
            changed |= result is not previous
        return type(old)(*components) if changed else old

    @staticmethod
    def _same_items(old, work):
        return len(old) == len(work) and all(a is b for a, b in zip(old, work))

    def _merge_immutable_collection(self, old, incoming, path):
        mode = self.policy.listStrategy(path, False)
        if mode is AIngListMergeStrategy_1.REPLACE_REFERENCE:
            return incoming
        if mode is AIngListMergeStrategy_1.PRESERVE_EXISTING_ITEMS:
            return old
        work = self._update(list(old), list(incoming), path, mode, None)
        if isinstance(old, Set):
            from .ais_smart_data_object_graph_values import _kind, _normalize
            # A normal hash set cannot retain a member whose structural hash is
            # changed by a graph merge. Require managed sets for graph members.
            if any(_kind(_normalize(item)) is not None for item in (*old, *incoming)):
                raise AIxSdoMergeUnsupportedCollectionException(path, 'Graph members require a managed set')
            if mode in (AIngListMergeStrategy_1.APPEND_ALL_ITEMS, AIngListMergeStrategy_1.PREPEND_ALL_ITEMS):
                work = self._distinct(work)
            else:
                for i, item in enumerate(work):
                    if self._contains(work[:i], item):
                        raise AIxSdoMergeDuplicateItemException(path, item, 'Duplicate set item')
        return old if self._same_items(old, work) else type(old)(work)

    def _merge_item(self, aCurrent, aIncoming, aPath):
        return self._merge_value(aCurrent, aIncoming, aPath + '[]',
                                 self.policy.matchedItemValueStrategy(aPath), True)

    @staticmethod
    def _contains(values, item):
        return any(equivalent(item, other) for other in values)

    def _distinct(self, values):
        result = []
        for value in values:
            if not self._contains(result, value):
                result.append(value)
        return result

    def merge_list(self, aTarget, aSource, aPath: str, aMode: AIngListMergeStrategy_1):
        if aTarget is aSource or not self._mark(aTarget, aSource, aPath):
            return
        S = AIngListMergeStrategy_1
        if aMode is S.PRESERVE_EXISTING_ITEMS:
            return
        definition = None
        if aMode in (S.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING, S.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING,
                     S.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND, S.REMOVE_MATCHING_ITEMS_BY_KEY,
                     S.RETAIN_MATCHING_ITEMS_BY_KEY, S.APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY,
                     S.PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY):
            if not isinstance(aTarget, (AIcMultiMappedList, AIcMultiMappedSet)):
                raise AIxSdoMergeUnsupportedCollectionException(aPath, 'Key strategy requires a multi-mapped collection')
            requested = self.policy.mergeKeyId(aPath)
            definitions = [d for d in (aTarget.getKeyDefinitions() if isinstance(aTarget, AIcMultiMappedSet) else aTarget._definitions) if (self._rejects_key_overlap(aMode) or (d.unique and d.required)) and (requested is None or d.id == requested)]
            if len(definitions) != 1:
                raise AIxSdoMergeKeySelectionException(aPath, requested, 'Ambiguous or missing suitable merge key')
            definition = definitions[0]
        try:
            work = self._update(list(aTarget), list(aSource), aPath, aMode, definition)
            if isinstance(aTarget, AIcBoundedSet) and aMode in (S.APPEND_ALL_ITEMS, S.PREPEND_ALL_ITEMS):
                work = self._distinct(work)
            self.collections[id(aTarget)] = work
            self.candidates.append((aTarget, work, aPath))
        except Exception as error:
            _raise_preflight(aPath, error)

    @staticmethod
    def _rejects_key_overlap(mode):
        S = AIngListMergeStrategy_1
        return mode in (S.APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY, S.PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY)

    @staticmethod
    def _extract_merge_key(definition, item, path):
        key = definition.extract_key(item)
        if key is None and definition.required:
            raise AIxSdoMergeMissingKeyValueException(path, definition.id,
                                                      'Required merge key missing for ' + definition.id)
        return key

    def _reject_key_overlap(self, work, source, definition, path):
        current_keys = {self._extract_merge_key(definition, item, path) for item in work}
        for item in source:
            key = self._extract_merge_key(definition, item, path)
            if key is not None and key in current_keys:
                raise AIxSdoMergeKeyConflictException(path, definition.id, key,
                                                      'Merge key occurs in both current and source items: ' + str(key))

    def _update(self, work, source, aPath, aMode, definition):
        S = AIngListMergeStrategy_1
        if aMode is S.PRESERVE_EXISTING_ITEMS:
            return work
        if aMode is S.ASSIGN_ITEMS:
            work = source
        elif aMode is S.APPEND_ALL_ITEMS:
            work.extend(source)
        elif aMode is S.PREPEND_ALL_ITEMS:
            work = source + work
        elif aMode in (S.APPEND_DISTINCT_ITEMS, S.PREPEND_DISTINCT_ITEMS):
            accepted = []
            for item in source:
                if not self._contains(work, item) and not self._contains(accepted, item):
                    accepted.append(item)
            work = accepted + work if aMode is S.PREPEND_DISTINCT_ITEMS else work + accepted
        elif aMode is S.REMOVE_MATCHING_ITEMS:
            work = [item for item in work if not self._contains(source, item)]
        elif aMode is S.RETAIN_MATCHING_ITEMS:
            work = [item for item in work if self._contains(source, item)]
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
                    if i not in used and equivalent(item, current):
                        used.add(i)
                        work[i] = self._merge_item(work[i], item, aPath)
                        break
        elif self._rejects_key_overlap(aMode):
            if definition is None:
                raise AIxSdoMergeUnsupportedCollectionException(aPath, 'Key strategy requires a multi-mapped collection')
            self._reject_key_overlap(work, source, definition, aPath)
            work = source + work if aMode is S.PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY else work + source
        elif definition is not None:
            keys = [self._extract_merge_key(definition, item, aPath) for item in source]
            for i, key in enumerate(keys):
                if key in keys[:i]:
                    raise AIxSdoMergeKeyConflictException(aPath, definition.id, key, 'Duplicate incoming merge key: ' + str(key))
            if aMode is S.REMOVE_MATCHING_ITEMS_BY_KEY:
                work = [item for item in work if definition.extract_key(item) not in keys]
            else:
                if aMode in (S.RETAIN_MATCHING_ITEMS_BY_KEY, S.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING):
                    work = [item for item in work if definition.extract_key(item) in keys]
                if aMode is not S.RETAIN_MATCHING_ITEMS_BY_KEY:
                    for item, key in zip(source, keys):
                        matches = [i for i, current in enumerate(work) if definition.extract_key(current) == key]
                        if len(matches) > 1:
                            raise AIxSdoMergeKeyConflictException(aPath, definition.id, key, 'Ambiguous merge key: ' + str(key))
                        if matches:
                            i = matches[0]
                            work[i] = self._merge_item(work[i], item, aPath)
                        elif aMode is not S.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND:
                            work.append(item)
        else:
            if aMode in (S.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING, S.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING,
                         S.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND, S.REMOVE_MATCHING_ITEMS_BY_KEY,
                         S.RETAIN_MATCHING_ITEMS_BY_KEY):
                raise AIxSdoMergeUnsupportedCollectionException(aPath, 'Key strategy requires a multi-mapped collection')
            raise AIxSdoMergeIncompatibleStrategyException(aPath, 'Unsupported list strategy: ' + str(aMode))
        return work
