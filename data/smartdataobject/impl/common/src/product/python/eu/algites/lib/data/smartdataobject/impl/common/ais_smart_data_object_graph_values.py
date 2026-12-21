"""Identity-aware equality and terminating structural hashes for raw SDO graphs.

Equality preserves repeated-object aliases and cycles. Maps and sets are
matched independently of iteration order, backtracking when two values are
structurally interchangeable. Hashes use depth-bounded structural expansion;
different graphs can collide, but equivalent graphs always produce equal hashes.
Neither operation loads effective getters or writes any SDO field.
"""
from __future__ import annotations

from collections.abc import Mapping, Sequence, Set
from typing import Any


def _normalize(value: Any) -> Any:
    """Unwrap an SDO read-only proxy without invoking field getters."""
    from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
    from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
    if isinstance(value, AIiVariantValue.ObjectValue): return _normalize(value.value)
    if isinstance(value, AIiVariantValue.ListValue): return value.value
    return value._proxied_object if isinstance(value, AIcSmartDataObjectProxy) else value


def _sdo_type_key(value):
    from .aic_variant_smart_data_object import AIcVariantSmartDataObject
    if not isinstance(value, AIcVariantSmartDataObject): return (type(value),)
    identity = value.getSchemaIdentity()
    key = None if identity is None else (identity.schema_id, identity.schema_version)
    return (type(value), key, type(value.getTypedObject()))


def _kind(value: Any) -> str | None:
    """Classify supported structural nodes; keep immutable scalar leaves separate."""
    from .aic_smart_data_object import AIcSmartDataObject
    if isinstance(value, AIcSmartDataObject):
        return 'sdo'
    from .ais_smart_data_object_choice import choice_contract
    if choice_contract(value) is not None:
        return 'choice'
    if isinstance(value, Mapping):
        return 'map'
    if isinstance(value, Set):
        return 'set'
    if isinstance(value, Sequence) and not isinstance(value, (str, bytes)):
        return 'sequence'
    return None


class _GraphEquality:
    """Bijection between graph-node identities with unordered backtracking."""

    def __init__(self, left_to_right: dict[int, int] | None = None,
                 right_to_left: dict[int, int] | None = None, pending=None, snapshots=None, projected=False):
        """Start a new comparison or clone an existing candidate assignment."""
        self.left_to_right = dict(left_to_right or ())
        self.right_to_left = dict(right_to_left or ())
        self.pending = pending
        self.projected = projected
        self.snapshots = {} if snapshots is None else snapshots

    def _accept(self, candidate: _GraphEquality) -> None:
        """Install the successful unordered-match pairing into this comparison."""
        self.left_to_right = candidate.left_to_right
        self.right_to_left = candidate.right_to_left

    def _match_unordered(self, left: list, right: list, position: int,
                         used: set[int], mapping: bool) -> bool:
        """Find a complete alias-consistent pairing for map entries or set members."""
        if position == len(left):
            return True
        for index, candidate_value in enumerate(right):
            if index in used:
                continue
            trial = _GraphEquality(self.left_to_right, self.right_to_left, self.pending, self.snapshots, self.projected)
            if mapping:
                key, value = left[position]
                other_key, other_value = candidate_value
                matched = trial.equal(key, other_key) and trial.equal(value, other_value)
            else:
                matched = trial.equal(left[position], candidate_value)
            if matched and trial._match_unordered(left, right, position + 1,
                                                   used | {index}, mapping):
                self._accept(trial)
                return True
        return False

    def _fields(self, value):
        if id(value) not in self.snapshots:
            fields = dict(value._sdo_values)
            if self.projected:
                from .aic_sdo_change_plan_context import projected_fields
                fields.update(projected_fields(value))
            event = None if self.projected else self.pending
            if event is not None and event.getOrigin() is value:
                name = event.getFieldName()
                if not event.willBePresent():
                    fields.pop(name, None)
                else:
                    new = event.getNewValue()
                    if isinstance(fields.get(name), Set) and isinstance(new, (tuple, list)):
                        new = _SetSnapshot(new)
                    fields[name] = new
            self.snapshots[id(value)] = fields
        return self.snapshots[id(value)]

    def equal(self, left: Any, right: Any) -> bool:
        """Compare graph members, enforcing the existing identity bijection."""
        from .aic_smart_data_object import _EMPTY
        left = _normalize(left)
        right = _normalize(right)
        if left is _EMPTY or right is _EMPTY:
            return left is right
        left_kind, right_kind = _kind(left), _kind(right)
        if left_kind is None or right_kind is None:
            return left == right if left_kind is None and right_kind is None else False
        if left_kind != right_kind:
            return False
        if left_kind == 'choice' and type(left) is not type(right):
            return False
        if left_kind == 'sdo' and _sdo_type_key(left) != _sdo_type_key(right):
            return False
        left_id, right_id = id(left), id(right)
        if left_id in self.left_to_right or right_id in self.right_to_left:
            return (self.left_to_right.get(left_id) == right_id and
                    self.right_to_left.get(right_id) == left_id)
        self.left_to_right[left_id] = right_id
        self.right_to_left[right_id] = left_id
        if left_kind == 'sdo':
            return self.equal(self._fields(left), self._fields(right))
        if left_kind == 'choice':
            from .ais_smart_data_object_choice import variant_fields
            return all(self.equal(getter(left), getter(right))
                       for _, getter in variant_fields(type(left)))
        if self.projected and left_kind in ('sequence', 'set'):
            from .aic_sdo_change_plan_context import members
            left, right = members(left), members(right)
        if len(left) != len(right):
            return False
        if left_kind == 'map':
            return self._match_unordered(list(left.items()), list(right.items()), 0, set(), True)
        if left_kind == 'set':
            return self._match_unordered(list(left), list(right), 0, set(), False)
        return all(self.equal(a, b) for a, b in zip(left, right))


class _SetSnapshot(Set):
    def __init__(self, values): self.values = tuple(values)
    def __iter__(self): return iter(self.values)
    def __len__(self): return len(self.values)
    def __contains__(self, value): return value in self.values


def equivalent_after_change(left, right, event):
    from .aic_sdo_change_plan_context import active
    return _GraphEquality(pending=event, projected=active()).equal(left, right)

def equivalent_projected(left, right):
    return _GraphEquality(projected=True).equal(left, right)


def equivalent(left: Any, right: Any) -> bool:
    """Compare two rooted graphs while preserving shared-reference topology.

    Args:
        left: First graph root, SDO, read-only proxy or supported value.
        right: Second graph root.

    Returns:
        True if all raw field states and cyclic/shared relationships match.
    """
    return _GraphEquality().equal(left, right)


def graph_hash(root: Any, depth: int = 7) -> int:
    """Compute a cycle-safe, map-order-independent bounded structural hash.

    Args:
        root: Any SDO, proxy, container or scalar value.
        depth: Finite nonnegative number of nested graph levels to expand;
            intentionally limited so aliases and cyclic references terminate.

    Returns:
        Hash consistent with graph equality. Distinct graphs may collide.
    """
    from .aic_smart_data_object import _EMPTY
    if depth < 0:
        raise ValueError('Hash expansion depth must not be negative')
    memo: list[dict[int, int]] = [{} for _ in range(depth + 1)]

    def visit(value: Any, remaining: int) -> int:
        """Hash one value with identity memoization at the current depth."""
        value = _normalize(value)
        if value is _EMPTY:
            return 0x49d3
        if value is None:
            return 0x26a3
        kind = _kind(value)
        if kind is None:
            return hash(value)
        token = id(value)
        if token in memo[remaining]:
            return memo[remaining][token]
        if kind == 'sdo':
            result = hash(('SDO', _sdo_type_key(value)))
            if remaining:
                result = result * 31 + visit(value._sdo_values, remaining - 1)
        elif kind == 'choice':
            from .ais_smart_data_object_choice import variant_fields
            result = hash(('choice', type(value)))
            if remaining:
                for _, getter in variant_fields(type(value)):
                    result = result * 31 + visit(getter(value), remaining - 1)
        elif kind == 'map':
            result = hash(('map', len(value)))
            if remaining:
                result = result * 31 + sum(31 * visit(k, remaining - 1)
                                           + visit(v, remaining - 1)
                                           for k, v in value.items())
        elif kind == 'set':
            result = hash(('set', len(value)))
            if remaining:
                result = result * 31 + sum(visit(item, remaining - 1) for item in value)
        else:
            result = hash(('sequence', len(value)))
            if remaining:
                for item in value:
                    result = result * 31 + visit(item, remaining - 1)
        memo[remaining][token] = result
        return result

    return visit(root, depth)
