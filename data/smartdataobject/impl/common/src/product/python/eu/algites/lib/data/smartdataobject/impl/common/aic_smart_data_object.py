"""Format-independent mutable SmartDataObject runtime, separate from deprecated runtime."""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from eu.algites.lib.common.list.aix_duplicate_unique_key_exception import AIxDuplicateUniqueKeyException
from eu.algites.lib.common.list.aix_missing_required_key_exception import AIxMissingRequiredKeyException
from eu.algites.lib.common.set.aix_duplicate_set_item_exception import AIxDuplicateSetItemException
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from collections.abc import Mapping
from abc import abstractmethod
from decimal import Decimal
from typing import Any, Self
from eu.algites.lib.data.smartdataobject.aiid_virtual_field_value import AIidVirtualFieldValue
from eu.algites.lib.text.format.aii_text_format_profile import AIiTextFormatProfile
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode
import re

from eu.algites.lib.common.object.change.aic_change_listeners_manager import AIcChangeListenersManager
from eu.algites.lib.common.object.change.aic_prepared_change import AIcPreparedChange
from eu.algites.lib.common.object.change.aii_change_listener import AIiChangeListener
from .aic_sdo_change_event import AIcSdoChangeEvent
from eu.algites.lib.common.object.cloning.aii_deep_clone_context import AIiDeepCloneContext
from eu.algites.lib.common.object.cloning.aii_deeply_cloneable import AIiDeeplyCloneable
from eu.algites.lib.common.object.assignment.aii_assignable import AIiAssignable
from eu.algites.lib.common.object.assignment.aii_deeply_assignable import AIiDeeplyAssignable
from eu.algites.lib.common.object.merging.aii_mergeable import AIiMergeable
from eu.algites.lib.common.object.merging.aii_deeply_mergeable import AIiDeeplyMergeable
from eu.algites.lib.data.smartdataobject.aii_sdo_change_event import AIiSdoChangeEvent
from eu.algites.lib.common.list.aicd_list_change_event import AIcdListChangeEvent
from eu.algites.lib.data.smartdataobject.aii_sdo_value_source import AIiSdoValueSource
from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import AIiSdoMergePolicy
from eu.algites.lib.common.object.cloning.ais_deep_clone_utils import AIsDeepCloneUtils
from eu.algites.lib.common.object.cloning.aic_deep_clone_context import AIcDeepCloneContext
from eu.algites.lib.data.smartdataobject.aii_smart_data_object import AIiSmartDataObject
from eu.algites.lib.data.smartdataobject.aicd_smart_data_validation_issue import AIcdSmartDataValidationIssue
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode
from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
from eu.algites.lib.data.dataobject.ain_data_object_field_default_kind import AInDataObjectFieldDefaultKind

_EMPTY = object()

class AIcSmartDataObject(AIiSmartDataObject, AIiDeeplyCloneable["AIcSmartDataObject"],
                           AIiAssignable[AIiSdoValueSource], AIiDeeplyAssignable[AIiSdoValueSource],
                           AIiMergeable[AIiSdoValueSource, AIiSdoMergePolicy | None],
                           AIiDeeplyMergeable[AIiSdoValueSource, AIiSdoMergePolicy | None], abstract=True):
    """Common SDO with semantic storage, presence and schema-neutral validation.

    Neither this implementation nor the metadata registry consults legacy SDO
    metadata. Instances hold no binding registry or format binding provider.
    """

    def __init__(self, aMapping: Mapping[str, Any] | None = None) -> None:
        self._sdo_values: dict[str, Any] = {}
        self._sdo_collection_views: dict[str, Any] = {}
        self._sdo_change_listeners_manager = AIcChangeListenersManager()
        self._sdo_child_subscriptions: dict[str, _SdoChildSubscription] = {}
        self._sdo_list_subscriptions: dict[str, _SdoListSubscription] = {}
        self._sdo_writing = False
        if aMapping is not None:
            for key, value in aMapping.items():
                self.set_RawField(key, value.getValueRepresentation()
                                  if hasattr(value, 'getValueRepresentation') else value)

    def addChangeListener(self, aListener: AIiChangeListener[AIiSdoChangeEvent]) -> None:
        self._sdo_change_listeners_manager.addChangeListener(aListener)

    def removeChangeListener(self, aListener: AIiChangeListener[AIiSdoChangeEvent]) -> None:
        self._sdo_change_listeners_manager.removeChangeListener(aListener)

    def _updateChildSubscription(self, name: str, value: Any) -> None:
        previous = self._sdo_child_subscriptions.pop(name, None)
        if previous is not None:
            previous.detach()
        old_list = self._sdo_list_subscriptions.pop(name, None)
        if old_list is not None:
            old_list.detach()
        if isinstance(value, AIcSmartDataObject):
            self._sdo_child_subscriptions[name] = _SdoChildSubscription(self, name, value)
        from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
        from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
        from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
        if isinstance(value, (AIcBoundedList, AIcMultiMappedList, AIcBoundedSet)):
            self._sdo_list_subscriptions[name] = _SdoListSubscription(self, name, value)

    def _restoreChildSubscriptions(self) -> None:
        for name, value in self._sdo_values.items():
            self._updateChildSubscription(name, value)

    def _prepareFieldChange(self, name: str, present: bool, value: Any) -> AIcPreparedChange:
        AIcChangeListenersManager.requireMutationAllowed()
        old_present = name in self._sdo_values
        old_value = self._sdo_values.get(name)
        event = AIcSdoChangeEvent.forField(
            self, name, old_present, '' if old_value is _EMPTY else old_value,
            present, '' if value is _EMPTY else value)
        def commit() -> None:
            if present:
                self._sdo_values[name] = value
            else:
                self._sdo_values.pop(name, None)
        def after() -> None:
            try:
                self._sdo_change_listeners_manager.afterChange(event)
            finally:
                self._updateChildSubscription(name, value if present else None)
        return AIcPreparedChange(lambda: self._sdo_change_listeners_manager.beforeChange(event),
                                 commit, after)

    def _prepareRawAssignment(self, name: str, value: Any) -> AIcPreparedChange:
        if value is _EMPTY:
            field = self._field(name)
            definition = field.getDefinition()
            if not definition.is_empty_allowed:
                raise ValueError('EMPTY forbidden: ' + name)
            default = field.getDefault()
            if default is not None and default.getKind() is AInDataObjectFieldDefaultKind.CONSTRAINT_DEFAULT:
                raise ValueError('FIXED constraint violated: ' + name)
        else:
            self._validateRawAssignment(name, value)
        return self._prepareFieldChange(name, True, value)

    def _applyFieldChange(self, name: str, present: bool, value: Any) -> None:
        AIcChangeListenersManager.requireMutationAllowed()
        if self._sdo_writing:
            raise RuntimeError('Reentrant SDO field mutation during change notification')
        self._sdo_writing = True
        try:
            change = self._prepareFieldChange(name, present, value)
            change.beforeChange()
            change.commitWithoutValidation()
            change.afterChange()
        finally:
            self._sdo_writing = False

    def createDeepCloneContext(self):
        """Override to select an operation context when this SDO starts cloning."""
        return AIcDeepCloneContext()

    def deepCloneValue(self, aValue, aContext):
        """Override to clone additional application-defined field value types."""
        from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
        if isinstance(aValue, AIiVariantValue.ObjectValue): return AIiVariantValue.ObjectValue(self.deepCloneValue(aValue.value, aContext))
        if isinstance(aValue, AIiVariantValue.ListValue): return AIiVariantValue.ListValue(tuple(self.deepCloneValue(item, aContext) for item in aValue.value))
        return AIsDeepCloneUtils.deepCloneValue(aValue, aContext, self.deepCloneValue)

    @abstractmethod
    def createEmptyClone(self) -> Self:
        """Allocate an independent empty instance of the concrete representation."""
        raise NotImplementedError

    def copyAdditionalCloneStateTo(self, aClone, aContext):
        """Copy non-field instance state, excluding SDO caches and owned proxy."""
        excluded = {'_sdo_values', '_sdo_collection_views', '_sdo_read_only_proxy',
                    '_sdo_change_listeners_manager', '_sdo_child_subscriptions',
                    '_sdo_list_subscriptions', '_sdo_writing'}
        for name, value in vars(self).items():
            if name not in excluded:
                setattr(aClone, name, value if aContext is None else self.deepCloneValue(value, aContext))

    def clone(self) -> Self:
        """Copy raw storage and a new read-only proxy, sharing contained values."""
        clone = self.createEmptyClone()
        clone._sdo_values.update(self._sdo_values)
        clone._restoreChildSubscriptions()
        self.copyAdditionalCloneStateTo(clone, None)
        return clone

    def deepCloneWithContext(self, aContext: AIiDeepCloneContext) -> Self:
        """Clone raw field graphs, registering the new SDO before recursion."""
        existing = AIsDeepCloneUtils.findClone(self, aContext)
        if existing is not None:
            return existing
        clone = self.createEmptyClone()
        AIsDeepCloneUtils.registerClone(self, clone, aContext)
        for name, value in self._sdo_values.items():
            clone._sdo_values[name] = (_EMPTY if value is _EMPTY
                                       else self.deepCloneValue(value, aContext))
        clone._restoreChildSubscriptions()
        self.copyAdditionalCloneStateTo(clone, aContext)
        return clone

    def deepClone(self) -> Self:
        """Start or join a deep clone with a customizable context factory."""
        return AIsDeepCloneUtils.executeDeepCloningWithContext(self, self.createDeepCloneContext)

    def __eq__(self, aOther: object) -> bool:
        """Compare raw fields and the entire alias-preserving object graph.

        The implementation never calls generated getters, so absent fields,
        explicit null and EMPTY stay distinct. Generated read-only proxies
        compare equal to their underlying writable object.
        """
        from .ais_smart_data_object_graph_values import equivalent
        return equivalent(self, aOther)

    def __hash__(self) -> int:
        """Return a cycle-safe mutable structural hash compatible with equality.

        An SDO should not be used as a dictionary/set key while its raw graph
        may change; this hash intentionally is not cached.
        """
        from .ais_smart_data_object_graph_values import graph_hash
        return graph_hash(self)

    def getReadOnlyProxy(self):
        """Return the single proxy owned by a generated SDO instance.

        Generated concrete SDO constructors install the final proxy after
        completing initialization of their writable superclass.
        """
        try:
            return self._sdo_read_only_proxy
        except AttributeError as exc:
            raise NotImplementedError('SDO implementation has no generated read-only proxy') from exc

    def assignReferencesFrom(self, source: AIiSdoValueSource) -> None:
        from .aic_sdo_assignment_and_merge import assign
        assign(self, source)

    def assignFromDeepCloneOf(self, source: AIiSdoValueSource) -> None:
        from .aic_sdo_assignment_and_merge import clone_source
        self.assignReferencesFrom(clone_source(source))

    def mergeReferencesFrom(self, source: AIiSdoValueSource,
                            policy: AIiSdoMergePolicy | None = None) -> None:
        """Merge explicitly present source fields after validating the full projected change.

        Unexpected commit and post-commit notification failures propagate separately;
        no rollback of committed writes is promised.

        Args:
            source: Source of explicitly present field values.
            policy: Value, collection and key selection policy; None uses the standard policy.

        Raises:
            AIxSdoMergeKeyConflictException: Selected keys overlap or a declared unique key would be duplicated.
            AIxSdoMergeMissingKeyValueException: A required key is absent.
            AIxSdoMergeKeySelectionException: No unambiguous suitable merge key was selected.
            AIxSdoMergeDuplicateItemException: The result would contain duplicate set members.
            AIxSdoMergeSharedTargetConflictException: A shared target has different incoming nodes.
            AIxSdoMergeIncompatibleStrategyException: The policy provides an inapplicable strategy.
            AIxSdoMergeUnsupportedCollectionException: The collection cannot support the chosen policy.
            AIxSdoMergeExecutionException: Unexpected preparation or validation failure before commit.
        """
        from .aic_sdo_assignment_and_merge import merge
        merge(self, source, policy or AIiSdoMergePolicy.standard())

    def mergeFromDeepCloneOf(self, source: AIiSdoValueSource,
                             policy: AIiSdoMergePolicy | None = None) -> None:
        """Deeply clone the source once, then merge its explicit fields.

        Args:
            source: Source of explicitly present field values.
            policy: Value, collection and key selection policy; None uses the standard policy.

        Raises:
            AIxSdoMergeKeyConflictException: Selected keys overlap or a declared unique key would be duplicated.
            AIxSdoMergeMissingKeyValueException: A required key is absent.
            AIxSdoMergeKeySelectionException: No unambiguous suitable merge key was selected.
            AIxSdoMergeDuplicateItemException: The result would contain duplicate set members.
            AIxSdoMergeSharedTargetConflictException: A shared target has different incoming nodes.
            AIxSdoMergeIncompatibleStrategyException: The policy provides an inapplicable strategy.
            AIxSdoMergeUnsupportedCollectionException: The collection cannot support the chosen policy.
            AIxSdoMergeExecutionException: Unexpected preparation or validation failure before commit.
        """
        from .aic_sdo_assignment_and_merge import clone_merge_source
        self.mergeReferencesFrom(clone_merge_source(source), policy)

    def getRawValues(self) -> dict[str, Any]:
        """Copy raw, explicitly present semantic field values."""
        return {name: '' if value is _EMPTY else value
                for name, value in self._sdo_values.items()}

    def isRawFieldPresent(self, aSemanticFieldName: str) -> bool:
        """Check explicit presence, which is distinct from an explicit null."""
        self._field(aSemanticFieldName)
        return aSemanticFieldName in self._sdo_values

    def getRawValue(self, aSemanticFieldName: str) -> Any:
        """Read an explicitly assigned raw field or return None."""
        return self.get_RawField(aSemanticFieldName)

    @abstractmethod
    def _metadata(self):
        """Resolve metadata through the concrete object representation."""
        raise NotImplementedError

    def _field(self, name: str):
        result = self._metadata().getField(name)
        if result is None:
            raise ValueError('Unknown semantic SDO field: ' + str(name))
        return result

    def _validateRawAssignment(self, name: str, value: Any) -> None:
        """Set one validated field without changing other raw presence bits."""
        field = self._field(name)
        definition = field.getDefinition()
        if definition.presence is AInFieldPresenceKind.FORBIDDEN:
            raise ValueError('Forbidden field: ' + name)
        if value is None and not definition.allows_null:
            raise ValueError('Null forbidden for ' + name)
        from typing import get_origin
        required = getattr(definition, 'expected_type', None) or field.getEffectiveReturnType()
        expected_class = get_origin(required) or required
        from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
        # Transitional *.extgen ABI may still annotate collections as list[T].
        # Keep that generated seed compatible with the new public bounded-list API.
        is_compatible_list = expected_class is list and isinstance(value, AIiBoundedList)
        if (value is not None and isinstance(expected_class, type) and
                not is_compatible_list and
                (not isinstance(value, expected_class) or
                 (expected_class is int and isinstance(value, bool)))):
            raise TypeError(f'Incompatible field value for {name}: {type(value)}; expected {expected_class}')
        self._validate(field, value)

    def set_RawField(self, name: str, value: Any) -> None:
        from eu.algites.lib.common.scalar.aii_variant_scalar import NullValue
        if isinstance(value, NullValue): value = None
        self._validateRawAssignment(name, value)
        self._applyFieldChange(name, True, value)

    def get_RawField(self, name: str) -> Any:
        """Return the raw value without materializing defaults."""
        self._field(name)
        value = self._sdo_values.get(name)
        return '' if value is _EMPTY else value

    def get_EffectiveField(self, name: str) -> Any:
        """Return the value after applying schema default policy."""
        field = self._field(name)
        definition = field.getDefinition()
        present = name in self._sdo_values
        raw = self._sdo_values.get(name)
        if present and raw is not _EMPTY:
            return raw
        default = field.getDefault()
        if default is not None and (not present and default.getKind() is AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT or
                                present and raw is _EMPTY and default.getKind() is AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_EMPTY):
            return field.getDefault().getValue()
        return '' if present and raw is _EMPTY else None

    @staticmethod
    def _validate(field, value):
        definition = field.getDefinition()
        default = field.getDefault()
        if default is not None and default.getKind() is AInDataObjectFieldDefaultKind.CONSTRAINT_DEFAULT:
            if value != field.getDefault().getValue():
                raise ValueError('FIXED constraint violated: ' + field.getSemanticFieldName())
        AIcSmartDataObject._validate_constraints(field, value)

    @staticmethod
    def _validate_constraints(field, value, default_validation=False):
        definition = field.getDefinition()
        if value is None: return
        from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
        if isinstance(value, (list, tuple, AIiBoundedList, AIiBoundedSet)) and (default_validation or not isinstance(value, (AIiBoundedList, AIiBoundedSet))):
            if definition.min_item_count >= 0 and len(value) < definition.min_item_count or (
                    definition.max_item_count >= 0 and len(value) > definition.max_item_count):
                raise ValueError('Collection cardinality constraint violated: ' + field.getSemanticFieldName())
        string = field.getStringConstraints()
        if isinstance(value, (str, AIcUri)) and string is not None:
            if isinstance(value, AIcUri) and string.format == "uri" and not value.isAbsolute():
                raise ValueError("Absolute URI required: " + field.getSemanticFieldName())
            value = str(value)
            if (string.min_length >= 0 and len(value) < string.min_length or
                    string.max_length >= 0 and len(value) > string.max_length):
                raise ValueError('String length constraint violated: ' + field.getSemanticFieldName())
            if string.pattern and re.fullmatch(string.pattern, value) is None:
                raise ValueError('String pattern constraint violated: ' + field.getSemanticFieldName())
        numeric = field.getNumericConstraints()
        if isinstance(value, (int, float, Decimal)) and not isinstance(value, bool) and numeric is not None:
            number = Decimal(str(value))
            if not number.is_finite():
                raise ValueError('Non-finite numeric value')
            if (numeric.minimum and (number < Decimal(numeric.minimum) or
                    numeric.exclusive_minimum and number == Decimal(numeric.minimum))):
                raise ValueError('Numeric minimum constraint violated: ' + field.getSemanticFieldName())
            if (numeric.maximum and (number > Decimal(numeric.maximum) or
                    numeric.exclusive_maximum and number == Decimal(numeric.maximum))):
                raise ValueError('Numeric maximum constraint violated: ' + field.getSemanticFieldName())
            if numeric.multiple_of and number % Decimal(numeric.multiple_of) != 0:
                raise ValueError('Numeric multipleOf constraint violated: ' + field.getSemanticFieldName())
        lst = field.getListConstraints()
        if isinstance(value, (list, tuple, AIiBoundedList, AIiBoundedSet)) and lst is not None:
            if (lst.min_items >= 0 and len(value) < lst.min_items or
                    lst.max_items >= 0 and len(value) > lst.max_items):
                raise ValueError('List cardinality constraint violated: ' + field.getSemanticFieldName())
            items = list(value)
            if lst.unique_items and any(item in items[:i] for i, item in enumerate(items)):
                raise ValueError('List uniqueness constraint violated: ' + field.getSemanticFieldName())
        obj = field.getObjectConstraints()
        if isinstance(value, Mapping) and obj is not None:
            if (obj.min_properties >= 0 and len(value) < obj.min_properties or
                    obj.max_properties >= 0 and len(value) > obj.max_properties):
                raise ValueError('Object cardinality constraint violated: ' + field.getSemanticFieldName())

    def set_EmptyField(self, name: str) -> None:
        """Assign the explicit empty sentinel if the schema permits it."""
        field = self._field(name)
        if not field.getDefinition().is_empty_allowed:
            raise ValueError('EMPTY not permitted: ' + name)
        default = field.getDefault()
        if default is not None and default.getKind() is AInDataObjectFieldDefaultKind.CONSTRAINT_DEFAULT:
            raise ValueError('FIXED constraint violated: ' + name)
        self._applyFieldChange(name, True, _EMPTY)

    def isEmpty_Field(self, name: str) -> bool:
        """Check explicit empty sentinel."""
        self._field(name)
        return self._sdo_values.get(name) is _EMPTY

    def isPresent_Field(self, name: str) -> bool:
        """Check explicit raw presence."""
        return self.isRawFieldPresent(name)

    def unset_Field(self, name: str) -> None:
        """Unset a field without mutating external retained collection instances."""
        self._field(name)
        self._applyFieldChange(name, False, None)

    def get_OrCreateCollectionField(self, name: str, mapped: bool) -> Any:
        """Return a field-bound writable collection with lazy first-write attachment.

        Args:
            name: Semantic identifier of an existing collection field.
            mapped: Whether the generated getter requires AIiMultiMappedList.

        Returns:
            The present field value, or a field-bound writable view when an
            indexed or ordinary bounded list is absent. Explicit None remains None.
            An explicitly assigned None remains None, not an empty collection.

        Raises:
            ValueError: When the field is unknown or forbidden by its definition.
            TypeError: When the new collection violates the declared field type.
        """
        if self._isSetField(name):
            return self._setView(name, mapped, False)
        self._field(name)
        if name in self._sdo_values and (
                self._sdo_values[name] is None or self._sdo_values[name] is _EMPTY):
            return self.get_RawField(name)
        if name in self._sdo_collection_views:
            view = self._sdo_collection_views[name]
            from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
            if bool(mapped) != isinstance(view, AIiMultiMappedList):
                raise ValueError('Inconsistent indexed collection getter: ' + name)
            return view
        if name in self._sdo_values:
            return self.get_RawField(name)
        if mapped:
            from .aic_sdo_lazy_multi_mapped_list import AIcSdoLazyMultiMappedList
            view = AIcSdoLazyMultiMappedList(self, name)
        else:
            from .aic_sdo_lazy_bounded_list import AIcSdoLazyBoundedList
            view = AIcSdoLazyBoundedList(self, name)
        self._sdo_collection_views[name] = view
        return view

    def _isSetField(self, name):
        from typing import get_origin, get_args
        from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
        field = self._field(name)
        typ = field.getEffectiveReturnType()
        # Generated getters may retain postponed generic annotations. The
        # explicit field metadata carries the actual collection origin.
        expected = getattr(field.getDefinition(), 'expected_type', None)
        candidates = (typ, expected) + get_args(typ)
        return any(isinstance(get_origin(t) or t, type) and
                   issubclass(get_origin(t) or t, AIiBoundedSet) for t in candidates)

    def _setView(self, name, mapped, read_only):
        from .aic_sdo_set_view import AIcSdoSetView, AIcSdoMultiMappedSetView
        if name in self._sdo_values and (self._sdo_values[name] is None or self._sdo_values[name] is _EMPTY):
            return self.get_RawField(name)
        if not read_only and name in self._sdo_collection_views:
            return self._sdo_collection_views[name]
        view = (AIcSdoMultiMappedSetView if mapped else AIcSdoSetView)(self, name, mapped, read_only)
        if not read_only: self._sdo_collection_views[name] = view
        return view

    def _newCollectionField(self, name: str, mapped: bool):
        """Create an unattached empty collection with schema-derived bounds/indexes."""
        field = self._field(name)
        from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
        definition = field.getDefinition()
        constraints = field.getListConstraints()
        minimum = (constraints.min_items if constraints is not None and constraints.min_items >= 0
                   else definition.min_item_count)
        maximum = (constraints.max_items if constraints is not None and constraints.max_items >= 0
                   else definition.max_item_count)
        bounds = dict(min_size=minimum if minimum >= 0 else None,
                      max_size=maximum if maximum >= 0 else None)
        if self._isSetField(name):
            from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
            from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
            if mapped:
                definitions = self._indexDefinitions(name)
                return AIcMultiMappedSet(definitions, dynamic_key_defs=not bool(definitions), **bounds)
            return AIcBoundedSet(bounds['min_size'], bounds['max_size'])
        if mapped:
            from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
            from eu.algites.lib.common.list.aic_key_definition import AIcKeyDefinition
            definitions = self._indexDefinitions(name)
            value = AIcMultiMappedList(definitions, dynamic_key_defs=not bool(definitions), **bounds)
        else:
            value = AIcBoundedList(bounds['min_size'], bounds['max_size'])
        return value

    @abstractmethod
    def _indexDefinitions(self, aFieldName: str):
        """Resolve direct index definitions for the given collection field."""
        raise NotImplementedError

    def get_ReadOnlyCollectionField(self, name: str, mapped: bool):
        """Return a protected list without changing raw presence or null state."""
        if self._isSetField(name):
            return self._setView(name, mapped, True)
        self._field(name)
        if name in self._sdo_values and self._sdo_values[name] is None:
            return None
        virtual_empty = self._newCollectionField(name, mapped)

        def resolve():
            """Never attach the prototype or silently replace explicit null/EMPTY."""
            if name not in self._sdo_values:
                return virtual_empty
            value = self._sdo_values[name]
            if value is None or value is _EMPTY:
                raise RuntimeError('Collection field no longer contains a list: ' + name)
            return value

        if mapped:
            from .aic_sdo_read_only_multi_mapped_list import AIcSdoReadOnlyMultiMappedList
            return AIcSdoReadOnlyMultiMappedList(resolve)
        from .aic_sdo_read_only_bounded_list import AIcSdoReadOnlyBoundedList
        return AIcSdoReadOnlyBoundedList(resolve)

    @staticmethod
    def _read_only_value(value, memo=None):
        """Deeply project supported SDO, list and mapping values without writes."""
        from types import MappingProxyType
        from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
        from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
        from .aic_sdo_read_only_bounded_list import AIcSdoReadOnlyBoundedList
        from .aic_sdo_read_only_multi_mapped_list import AIcSdoReadOnlyMultiMappedList
        if value is None:
            return None
        from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
        if isinstance(value, AIiVariantValue.ObjectValue): return AIiVariantValue.ObjectValue(AIcSmartDataObject._read_only_value(value.value, memo))
        if isinstance(value, AIiVariantValue.ListValue): return AIiVariantValue.ListValue(tuple(AIcSmartDataObject._read_only_value(item, memo) for item in value.value))
        if isinstance(value, AIcSmartDataObject):
            return value.getReadOnlyProxy()
        if isinstance(value, (AIcSdoReadOnlyMultiMappedList, AIcSdoReadOnlyBoundedList)):
            return value
        if isinstance(value, AIiMultiMappedList):
            return AIcSdoReadOnlyMultiMappedList(value)
        if isinstance(value, AIiBoundedList):
            return AIcSdoReadOnlyBoundedList(value)
        from eu.algites.lib.common.set.aii_multi_mapped_set import AIiMultiMappedSet
        if isinstance(value, AIiMultiMappedSet):
            from eu.algites.lib.common.set.aic_read_only_multi_mapped_set import AIcReadOnlyMultiMappedSet
            return AIcReadOnlyMultiMappedSet(value, AIcSmartDataObject._read_only_value)
        if isinstance(value, AIiBoundedSet):
            from eu.algites.lib.common.set.aic_read_only_bounded_set import AIcReadOnlyBoundedSet
            return AIcReadOnlyBoundedSet(value, AIcSmartDataObject._read_only_value)
        if memo is None:
            memo = {}
        oid = id(value)
        if oid in memo:
            return memo[oid]
        if isinstance(value, dict):
            copied = {}
            view = MappingProxyType(copied)
            memo[oid] = view
            for key, child in value.items():
                copied[AIcSmartDataObject._read_only_value(key, memo)] = AIcSmartDataObject._read_only_value(child, memo)
            return view
        if isinstance(value, (list, tuple)):
            class ReadOnlySequence:
                """Live read-only iterable over a regular Python sequence."""
                def __init__(self, source, existing_memo):
                    """Capture a source and its identity-preserving conversion context."""
                    self._source = source
                    self._memo = existing_memo
                def __len__(self):
                    """Read the original sequence length."""
                    return len(self._source)
                def __getitem__(self, index):
                    """Project an indexed element or range without mutating source."""
                    if isinstance(index, slice):
                        return tuple(AIcSmartDataObject._read_only_value(v, self._memo)
                                     for v in self._source[index])
                    return AIcSmartDataObject._read_only_value(self._source[index], self._memo)
                def __iter__(self):
                    """Yield read-only projections of all sequence elements."""
                    for index in range(len(self)):
                        yield self[index]
            view = ReadOnlySequence(value, memo)
            memo[oid] = view
            return view
        return value

    def _snapshot(self, effective: bool) -> dict[str, Any]:
        result: dict[str, Any] = {}
        for field in self._metadata().getFields():
            name = field.getSemanticFieldName()
            default = field.getDefault()
            if name in self._sdo_values or (effective and default is not None and
                    default.getKind() is AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT):
                result[name] = self.get_EffectiveField(name) if effective else self.get_RawField(name)
        return result

    def _missing(self, effective: bool) -> set[str]:
        result = set()
        for field in self._metadata().getFields():
            name = field.getSemanticFieldName()
            definition = field.getDefinition()
            default = field.getDefault()
            if (definition.presence is AInFieldPresenceKind.REQUIRED and name not in self._sdo_values and
                    not (effective and default is not None and
                         default.getKind() is AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT)):
                result.add(name)
        return result

    def get_RawNotPresentRequiredFields(self) -> set[str]: return self._missing(False)
    def get_EffectiveNotPresentRequiredFields(self) -> set[str]: return self._missing(True)

    def _getValidationIssues(self, aMode: AInSdoFieldValueLoadingMode) -> list[AIcdSmartDataValidationIssue]:
        """Validate local fields using raw or effective semantics."""
        if aMode is None:
            raise TypeError("aMode must not be None")
        effective = aMode is AInSdoFieldValueLoadingMode.EFFECTIVE_VALUES
        issues = [AIcdSmartDataValidationIssue(name, 'REQUIRED_ABSENT', 'Required field not present')
                  for name in sorted(self._missing(effective))]
        for field in self._metadata().getFields():
            name = field.getSemanticFieldName()
            if name not in self._sdo_values: continue
            value = self.get_EffectiveField(name) if effective else self.get_RawField(name)
            try:
                if value is None and not field.getDefinition().allows_null:
                    raise ValueError('Null forbidden')
                self._validate(field, value)
                from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
                if isinstance(value, (AIiBoundedList, AIiBoundedSet)) and not value.isValid():
                    raise ValueError(value.getInvalidStateMessage(None))
            except (ValueError, TypeError) as error:
                issues.append(AIcdSmartDataValidationIssue(name, 'FIELD_CONSTRAINT', str(error)))
        return issues

    def _deep_issues(self, effective: bool) -> list[AIcdSmartDataValidationIssue]:
        issues: list[AIcdSmartDataValidationIssue] = []
        seen: set[int] = set()
        def visit(value: Any, path: str) -> None:
            if value is None or id(value) in seen: return
            seen.add(id(value))
            from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
            if isinstance(value, AIiVariantValue): visit(value.value, path); return
            if isinstance(value, AIcSmartDataObject):
                for issue in value._getValidationIssues(AInSdoFieldValueLoadingMode.EFFECTIVE_VALUES if effective
                                                       else AInSdoFieldValueLoadingMode.RAW_VALUES):
                    issues.append(AIcdSmartDataValidationIssue(path + issue.path, issue.code, issue.message))
                for field, child in value._snapshot(effective).items():
                    visit(child, path + field + '.')
            elif isinstance(value, Mapping):
                for key, child in value.items(): visit(child, path + str(key) + '.')
            elif isinstance(value, (list, tuple, AIiBoundedList, AIiBoundedSet)):
                for index, child in enumerate(value): visit(child, path + f'[{index}].')
        visit(self, '')
        return issues

    def get_DeeplyRawValuesValidationIssues(self) -> list[AIcdSmartDataValidationIssue]: return self._deep_issues(False)
    def get_DeeplyEffectiveValuesValidationIssues(self) -> list[AIcdSmartDataValidationIssue]: return self._deep_issues(True)
    def is_ByRawValuesValid(self) -> bool: return not self._getValidationIssues(AInSdoFieldValueLoadingMode.RAW_VALUES)
    def is_ByEffectiveValuesValid(self) -> bool: return not self._getValidationIssues(AInSdoFieldValueLoadingMode.EFFECTIVE_VALUES)
    def is_DeeplyByRawValuesValid(self) -> bool: return not self.get_DeeplyRawValuesValidationIssues()
    def is_DeeplyByEffectiveValuesValid(self) -> bool: return not self.get_DeeplyEffectiveValuesValidationIssues()
    def get_DeeplyRawNotPresentRequiredFields(self) -> set[str]:
        return {i.path for i in self.get_DeeplyRawValuesValidationIssues() if i.code == 'REQUIRED_ABSENT'}
    def get_DeeplyEffectiveNotPresentRequiredFields(self) -> set[str]:
        return {i.path for i in self.get_DeeplyEffectiveValuesValidationIssues() if i.code == 'REQUIRED_ABSENT'}

    def _toMapping(self, aMode: AInSdoFieldValueLoadingMode, aReadOnly: bool = False) -> Mapping[str, AIidVirtualFieldValue]:
        """Snapshot raw/effective virtual values, optionally using safe nested views."""
        from dataclasses import dataclass
        from types import MappingProxyType
        if aMode is None:
            raise TypeError('aMode must not be None')
        @dataclass(frozen=True)
        class VirtualValue:
            """One typed virtual field, retaining its original runtime value type."""
            value: Any
            original_class: type
            def getValueRepresentation(self):
                """Return the writable value or protected projection as selected."""
                return self.value
            def getValueClass(self):
                """Return the unprojected runtime value type for metadata consumers."""
                return self.original_class
        return MappingProxyType({name: VirtualValue(
            self._read_only_value(value) if aReadOnly else value, type(value))
            for name, value in self._snapshot(
                aMode is AInSdoFieldValueLoadingMode.EFFECTIVE_VALUES).items()})

    def _render(self, aProfile, aMode, effective: bool) -> str:
        """Select the profile-ID renderer through CPDiscovery, never a wire codec."""
        from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode
        from .ais_sdo_string_renderer_discovery import AIsSdoStringRendererDiscovery
        if aProfile is None:
            raise TypeError('Text formatting profile is required')
        if aMode is None:
            from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref
            aMode = (Ref.REPEATED_OBJECTS if not hasattr(aProfile, 'isReferenceModeSupported') or
                     aProfile.isReferenceModeSupported(Ref.REPEATED_OBJECTS) else Ref.NO_REFERENCES)
        selection = (AInSdoFieldValueLoadingMode.EFFECTIVE_VALUES if effective
                     else AInSdoFieldValueLoadingMode.RAW_VALUES)
        return AIsSdoStringRendererDiscovery.createRenderer(aProfile).render(self, selection, aMode)

    def toString_RawValues(self, aProfile: AIiTextFormatProfile, aMode: AInTextOutputObjectReferenceMode | None = None) -> str:
        """Render explicitly present values through the requested text profile."""
        return self._render(aProfile, aMode, False)

    def toString_EffectiveValues(self, aProfile: AIiTextFormatProfile, aMode: AInTextOutputObjectReferenceMode | None = None) -> str:
        """Render effective values, including virtual defaults, without writes."""
        return self._render(aProfile, aMode, True)

    def __str__(self) -> str:
        """Render raw fields using the default profile and cycle-safe references."""
        from .ais_sdo_string_rendering_defaults import AIsSdoStringRenderingDefaults
        return self.toString_RawValues(AIsSdoStringRenderingDefaults.getDefaultProfile())


class _SdoChildSubscription(AIiChangeListener[AIiSdoChangeEvent]):
    """Strongly retained by the parent; held only weakly by the child."""
    def __init__(self, parent: AIcSmartDataObject, field_name: str,
                 child: AIcSmartDataObject):
        self.parent, self.field_name, self.child = parent, field_name, child
        child.addChangeListener(self)

    def detach(self):
        self.child.removeChangeListener(self)

    def beforeChange(self, aEvent: AIiSdoChangeEvent) -> None:
        event = aEvent
        propagated = event.prepend(self.parent, self.field_name)
        if propagated is not None:
            self.parent._sdo_change_listeners_manager.beforeChange(propagated)

    def afterChange(self, aEvent: AIiSdoChangeEvent) -> None:
        event = aEvent
        propagated = event.prepend(self.parent, self.field_name)
        if propagated is not None:
            self.parent._sdo_change_listeners_manager.afterChange(propagated)


class _SdoListSubscription(AIiChangeListener[AIcdListChangeEvent]):
    """Observes list structure and all distinct SDO items by object identity."""
    def __init__(self, parent: AIcSmartDataObject, field_name: str, storage):
        self.parent, self.field_name, self.storage = parent, field_name, storage
        self._items: dict[int, _SdoItemSubscription] = {}
        storage.addChangeListener(self)
        self._synchronize()

    def _synchronize(self):
        present = {id(item): item for item in self.storage if isinstance(item, AIcSmartDataObject)}
        for key in list(self._items):
            if key not in present:
                self._items.pop(key).detach()
        for key, item in present.items():
            if key not in self._items:
                self._items[key] = _SdoItemSubscription(self, item)

    def detach(self):
        self.storage.removeChangeListener(self)
        for sub in self._items.values(): sub.detach()
        self._items.clear()

    def _event(self, event):
        return AIcSdoChangeEvent.forField(
            self.parent, self.field_name, True, event.getOldValues(),
            True, event.getNewValues())

    def beforeChange(self, aEvent: AIcdListChangeEvent) -> None:
        event = aEvent
        self.parent._sdo_change_listeners_manager.beforeChange(self._event(event))

    def afterChange(self, aEvent: AIcdListChangeEvent) -> None:
        event = aEvent
        self._synchronize()
        self.parent._sdo_change_listeners_manager.afterChange(self._event(event))


class _SdoItemSubscription(AIiChangeListener[AIiSdoChangeEvent]):
    def __init__(self, list_subscription: _SdoListSubscription, item: AIcSmartDataObject):
        self.list_subscription = list_subscription
        self.item = item
        item.addChangeListener(self)

    def detach(self):
        self.item.removeChangeListener(self)

    def _validate_indexes(self, event):
        from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
        sub = self.list_subscription
        from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
        if not isinstance(sub.storage, (AIcMultiMappedList, AIcMultiMappedSet)):
            return
        definitions = sub.storage._delegate._definitions if isinstance(sub.storage, AIcMultiMappedSet) else sub.storage._definitions
        for definition in definitions:
            if not hasattr(definition, 'prospective_key'):
                # Non-schema index extractors cannot be evaluated against proposed
                # state without invoking arbitrary user code on mutated values.
                raise ValueError('Untrackable indexed SDO key definition: ' + definition.id)
            from .aic_sdo_change_plan_context import active, members
            final_members = members(sub.storage)
            if not any(other is self.item for other in final_members):
                continue
            prospective = definition.extract_key(self.item) if active() else definition.prospective_key(self.item, event)
            if prospective is None and definition.required:
                raise AIxMissingRequiredKeyException(definition.id)
            if prospective is None or not definition.unique:
                continue
            seen_self = False
            for other in final_members:
                if other is self.item and not seen_self:
                    seen_self = True
                    continue
                if definition.extract_key(other) == prospective:
                    raise AIxDuplicateUniqueKeyException(definition.id, prospective)

    def _propagate(self, event, before):
        sub = self.list_subscription
        for index, value in enumerate(sub.storage):
            if value is not self.item:
                continue
            via_list = event.prepend(sub.storage, index)
            if via_list is None:
                continue
            via_parent = via_list.prepend(sub.parent, sub.field_name)
            if via_parent is not None:
                if before:
                    sub.parent._sdo_change_listeners_manager.beforeChange(via_parent)
                else:
                    sub.parent._sdo_change_listeners_manager.afterChange(via_parent)

    def beforeChange(self, aEvent: AIiSdoChangeEvent) -> None:
        event = aEvent
        from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
        if isinstance(self.list_subscription.storage, AIcBoundedSet):
            from .ais_smart_data_object_graph_values import equivalent_after_change
            from .aic_sdo_change_plan_context import members
            items = list(members(self.list_subscription.storage))
            for i, item in enumerate(items):
                if any(equivalent_after_change(item, other, event) for other in items[:i]):
                    raise AIxDuplicateSetItemException(item, "SDO member change would create duplicate set items")
        self._validate_indexes(event)
        from .aic_sdo_change_plan_context import defer_index_refresh
        from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
        from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
        if isinstance(self.list_subscription.storage, (AIcMultiMappedList, AIcMultiMappedSet)):
            defer_index_refresh(self.list_subscription.storage)
        self._propagate(event, True)

    def afterChange(self, aEvent: AIiSdoChangeEvent) -> None:
        event = aEvent
        from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
        storage = self.list_subscription.storage
        from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
        if isinstance(storage, (AIcMultiMappedList, AIcMultiMappedSet)):
            storage.invalidateIndexes()
        self._propagate(event, False)
