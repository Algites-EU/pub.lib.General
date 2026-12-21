package eu.algites.lib.data.smartdataobject.impl.common;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Structural equality and cycle-safe hashing of raw SDO object graphs.
 * Equality preserves aliasing of SDOs and container nodes, including cycles.
 * Map/set entries are matched without relying on their iteration order.
 *
 * <p>Hashing intentionally does not try to encode all reference aliasing. It
 * uses a bounded-depth expansion with identity memoization at each depth;
 * therefore unequal graphs can collide, as permitted by {@code hashCode},
 * while graphs deemed equal by the identity-aware comparator always hash the
 * same. Both operations read raw field storage without invoking getters,
 * resolving defaults or materializing collections.</p>
 */
final class AIsSmartDataObjectGraphValues {
    private static final int HASH_DEPTH = 7;

    /** Utility implementation cannot be instantiated. */
    private AIsSmartDataObjectGraphValues() { }

    /**
     * Compares two objects by their actual SDO class, raw state, and graph shape.
     * Read-only SDO proxies are unwrapped before class comparison.
     * @param aLeft first root
     * @param aRight second root
     * @return true only for alias-preserving rooted graph equality
     */
    static boolean equivalent(Object aLeft, Object aRight) {
        return new GraphEquality().equal(aLeft, aRight);
    }

    /** Compare raw graphs with the same pending field change applied to both sides. */
    static boolean equivalentAfterChange(Object aLeft, Object aRight,
            eu.algites.lib.data.smartdataobject.AIiSdoChangeEvent aEvent) {
        return new GraphEquality(aEvent, AIcSdoChangePlanContext.active()).equal(aLeft, aRight);
    }

    static boolean equivalentProjected(Object aLeft, Object aRight) {
        return new GraphEquality(null, true).equal(aLeft, aRight);
    }

    /**
     * Calculates a cycle-safe hash compatible with graph equality.
     * @param aRoot SDO, read-only proxy, scalar or supported container
     * @return current content hash, potentially different after mutation
     */
    static int hash(Object aRoot) {
        List<IdentityHashMap<Object, Integer>> memo = new ArrayList<>(HASH_DEPTH + 1);
        for (int i = 0; i <= HASH_DEPTH; i++) memo.add(new IdentityHashMap<>());
        return hash(aRoot, HASH_DEPTH, memo);
    }

    /**
     * Normalizes a generated read-only proxy to its concrete writable SDO.
     * @param aValue any graph member
     * @return delegate for a proxy, otherwise the unchanged value
     */
    private static Object normalized(Object aValue) {
        if (aValue instanceof eu.algites.lib.data.dataobject.AIiVariantValue.ObjectValue locValue) return normalized(locValue.value());
        if (aValue instanceof eu.algites.lib.data.dataobject.AIiVariantValue.ListValue locValue) return locValue.value();
        return aValue instanceof AIcSmartDataObjectProxy<?> proxy
                ? proxy.getProxiedObject() : aValue;
    }

    static boolean isGraphNode(Object aValue) {
        Object locValue = normalized(aValue);
        return locValue != null && isNode(locValue);
    }

    /** @return true if the object is a recursively comparable graph node */
    private static boolean isNode(Object aValue) {
        return aValue instanceof AIcSmartDataObject<?, ?>
                || aValue instanceof List<?> || aValue instanceof Map<?, ?>
                || aValue instanceof Set<?> || aValue.getClass().isArray()
                || AIsSmartDataObjectChoice.choiceContract(aValue) != null;
    }

    /**
     * Alias-preserving comparison, with backtracking for unordered containers.
     * The identity maps are copied for each unordered candidate so a failed
     * match cannot poison the successful matching branch.
     */
    private static final class GraphEquality {
        private final IdentityHashMap<Object, Object> leftToRight;
        private final IdentityHashMap<Object, Object> rightToLeft;
        private final eu.algites.lib.data.smartdataobject.AIiSdoChangeEvent pending;
        private final boolean projected;
        private final IdentityHashMap<Object, Map<String,Object>> snapshots;

        private Map<String,Object> fields(AIcSmartDataObject<?,?> aObject) {
            return snapshots.computeIfAbsent(aObject, aKey -> {
                Map<String,Object> locFields = new java.util.LinkedHashMap<>(aObject.rawGraphFields());
                if (projected) locFields.putAll(AIcSdoChangePlanContext.projectedFields(aObject));
                if (!projected && pending != null && pending.getOrigin() == aObject) {
                    if (!pending.willBePresent()) locFields.remove(pending.getFieldName());
                    else {
                        Object locValue = pending.getNewValue();
                        if (locFields.get(pending.getFieldName()) instanceof Set<?> && locValue instanceof List<?> locItems) {
                            locValue = new java.util.AbstractSet<Object>() {
                                public int size() { return locItems.size(); }
                                public java.util.Iterator<Object> iterator() {
                                    return new ArrayList<Object>(locItems).iterator();
                                }
                            };
                        }
                        locFields.put(pending.getFieldName(), locValue);
                    }
                }
                return locFields;
            });
        }

        /** Starts a fresh comparison with no assigned graph-node identities. */
        private GraphEquality() {
            this(null, false);
        }
        private GraphEquality(eu.algites.lib.data.smartdataobject.AIiSdoChangeEvent aPending, boolean aProjected) {
            projected = aProjected;
            pending = aPending;
            snapshots = new IdentityHashMap<>();
            leftToRight = new IdentityHashMap<>();
            rightToLeft = new IdentityHashMap<>();
        }

        /**
         * Copies pairing state for an unordered-map or set candidate.
         * @param aOriginal state to copy
         */
        private GraphEquality(GraphEquality aOriginal) {
            pending = aOriginal.pending;
            projected = aOriginal.projected;
            snapshots = aOriginal.snapshots;
            leftToRight = new IdentityHashMap<>(aOriginal.leftToRight);
            rightToLeft = new IdentityHashMap<>(aOriginal.rightToLeft);
        }

        /**
         * Adopts a successfully matched alternative without changing identities.
         * @param aMatched successful candidate's paired graph state
         */
        private void accept(GraphEquality aMatched) {
            leftToRight.clear();
            leftToRight.putAll(aMatched.leftToRight);
            rightToLeft.clear();
            rightToLeft.putAll(aMatched.rightToLeft);
        }

        /**
         * Compares a pair of graph values, recording a bijection of containers.
         * @param aLeft left value
         * @param aRight right value
         * @return whether the pair extends the existing compatible bijection
         */
        private boolean equal(Object aLeft, Object aRight) {
            Object left = normalized(aLeft);
            Object right = normalized(aRight);
            if (left == null || right == null) return left == right;
            if (AIcSmartDataObject.isRawEmptySentinel(left)
                    || AIcSmartDataObject.isRawEmptySentinel(right)) return left == right;
            boolean locLeftNode = isNode(left), locRightNode = isNode(right);
            if (!locLeftNode || !locRightNode) return !locLeftNode && !locRightNode && Objects.equals(left, right);
            if (left instanceof AIcSmartDataObject<?, ?> ls) {
                if (!(right instanceof AIcSmartDataObject<?, ?> rs) || ls.getClass() != rs.getClass())
                    return false;
                if (ls instanceof AIcVariantSmartDataObject locLeft && rs instanceof AIcVariantSmartDataObject locRight) {
                    if (!AIsSmartDataObjectSchemaBindings.sameIdentity(locLeft.getSchemaIdentity(), locRight.getSchemaIdentity())
                            || locLeft.storageOwner().getClass() != locRight.storageOwner().getClass()) return false;
                }
            } else if (AIsSmartDataObjectChoice.choiceContract(left) != null) {
                if (left.getClass() != right.getClass()) return false;
            } else if (left instanceof List<?>) {
                if (!(right instanceof List<?>)) return false;
            } else if (left instanceof Map<?, ?>) {
                if (!(right instanceof Map<?, ?>)) return false;
            } else if (left instanceof Set<?>) {
                if (!(right instanceof Set<?>)) return false;
            } else if (!right.getClass().isArray()
                    || left.getClass().getComponentType() != right.getClass().getComponentType()) {
                return false;
            }
            if (leftToRight.containsKey(left) || rightToLeft.containsKey(right))
                return leftToRight.get(left) == right && rightToLeft.get(right) == left;
            leftToRight.put(left, right);
            rightToLeft.put(right, left);
            if (left instanceof AIcSmartDataObject<?, ?> ls)
                return equal(fields(ls), fields((AIcSmartDataObject<?, ?>) right));
            if (AIsSmartDataObjectChoice.choiceContract(left) != null) {
                for (var locField : AIsSmartDataObjectChoice.fields(left.getClass()))
                    if (!equal(AIsSmartDataObjectChoice.read(locField, left), AIsSmartDataObjectChoice.read(locField, right))) return false;
                return true;
            }
            if (left instanceof List<?> ll) {
                List<?> rl = (List<?>) right;
                if (projected) { ll = AIcSdoChangePlanContext.members(ll); rl = AIcSdoChangePlanContext.members(rl); }
                if (ll.size() != rl.size()) return false;
                for (int i = 0; i < ll.size(); i++)
                    if (!equal(ll.get(i), rl.get(i))) return false;
                return true;
            }
            if (left instanceof Map<?, ?> lm) {
                Map<?, ?> rm = (Map<?, ?>) right;
                if (lm.size() != rm.size()) return false;
                return matchMap(new ArrayList<>(lm.entrySet()), new ArrayList<>(rm.entrySet()),
                        0, new boolean[rm.size()]);
            }
            if (left instanceof Set<?> ls) {
                Set<?> rs = (Set<?>) right;
                if (ls.size() != rs.size()) return false;
                return matchSet(new ArrayList<>(ls), new ArrayList<>(rs),
                        0, new boolean[rs.size()]);
            }
            int size = Array.getLength(left);
            if (size != Array.getLength(right)) return false;
            for (int i = 0; i < size; i++)
                if (!equal(Array.get(left, i), Array.get(right, i))) return false;
            return true;
        }

        /**
         * Matches unordered key/value pairs using transactional graph pairings.
         * @param aLeft ordered working list of left entries
         * @param aRight candidate right entries
         * @param aPosition next left entry to match
         * @param aMatched currently used right entry indices
         * @return whether all remaining entries can be bijectively paired
         */
        private boolean matchMap(List<? extends Map.Entry<?, ?>> aLeft,
                List<? extends Map.Entry<?, ?>> aRight, int aPosition, boolean[] aMatched) {
            if (aPosition == aLeft.size()) return true;
            Map.Entry<?, ?> entry = aLeft.get(aPosition);
            for (int i = 0; i < aRight.size(); i++) {
                if (aMatched[i]) continue;
                GraphEquality candidate = new GraphEquality(this);
                Map.Entry<?, ?> other = aRight.get(i);
                if (!candidate.equal(entry.getKey(), other.getKey())
                        || !candidate.equal(entry.getValue(), other.getValue())) continue;
                aMatched[i] = true;
                if (candidate.matchMap(aLeft, aRight, aPosition + 1, aMatched)) {
                    accept(candidate);
                    return true;
                }
                aMatched[i] = false;
            }
            return false;
        }

        /**
         * Matches unordered set elements with identical backtracking semantics.
         * @param aLeft left element snapshots
         * @param aRight right element snapshots
         * @param aPosition next left element
         * @param aMatched currently paired right element indices
         * @return whether a complete alias-compatible matching exists
         */
        private boolean matchSet(List<?> aLeft, List<?> aRight,
                int aPosition, boolean[] aMatched) {
            if (aPosition == aLeft.size()) return true;
            for (int i = 0; i < aRight.size(); i++) {
                if (aMatched[i]) continue;
                GraphEquality candidate = new GraphEquality(this);
                if (!candidate.equal(aLeft.get(aPosition), aRight.get(i))) continue;
                aMatched[i] = true;
                if (candidate.matchSet(aLeft, aRight, aPosition + 1, aMatched)) {
                    accept(candidate);
                    return true;
                }
                aMatched[i] = false;
            }
            return false;
        }
    }

    /**
     * Computes a finite-depth structural hash, memoized by identity and depth.
     * The unordered aggregations for maps and sets are independent of iteration
     * order. Deliberate collisions for non-isomorphic graphs are allowed.
     * @param aValue graph value
     * @param aDepth remaining expansion depth
     * @param aMemo depth-indexed caches of already calculated node hashes
     * @return hash of a bounded expansion of this node
     */
    private static int hash(Object aValue, int aDepth,
            List<IdentityHashMap<Object, Integer>> aMemo) {
        Object value = normalized(aValue);
        if (value == null) return 0x26a3;
        if (AIcSmartDataObject.isRawEmptySentinel(value)) return 0x49d3;
        if (!isNode(value)) return Objects.hashCode(value);
        Integer previous = aMemo.get(aDepth).get(value);
        if (previous != null) return previous;
        int code;
        if (value instanceof AIcSmartDataObject<?, ?> sdo) {
            code = 0x11b17 ^ sdo.getClass().getName().hashCode();
            if (sdo instanceof AIcVariantSmartDataObject locVariant) {
                var locIdentity = locVariant.getSchemaIdentity();
                code = combine(code, locIdentity == null ? 0 : java.util.Objects.hash(locIdentity.schemaId(), locIdentity.schemaVersion()));
                code = combine(code, locVariant.storageOwner().getClass().getName().hashCode());
            }
            if (aDepth > 0) code = combine(code, hash(sdo.rawGraphFields(), aDepth - 1, aMemo));
        } else if (AIsSmartDataObjectChoice.choiceContract(value) != null) {
            code = combine(0x671a, value.getClass().getName().hashCode());
            if (aDepth > 0) for (var locField : AIsSmartDataObjectChoice.fields(value.getClass()))
                code = combine(code, hash(AIsSmartDataObjectChoice.read(locField, value), aDepth - 1, aMemo));
        } else if (value instanceof List<?> list) {
            code = combine(0x6a73, list.size());
            if (aDepth > 0)
                for (Object item : list) code = combine(code, hash(item, aDepth - 1, aMemo));
        } else if (value instanceof Map<?, ?> map) {
            code = combine(0x41c1, map.size());
            if (aDepth > 0) {
                int sum = 0;
                for (Map.Entry<?, ?> entry : map.entrySet())
                    sum += combine(hash(entry.getKey(), aDepth - 1, aMemo),
                            hash(entry.getValue(), aDepth - 1, aMemo));
                code = combine(code, sum);
            }
        } else if (value instanceof Set<?> set) {
            code = combine(0x5e71, set.size());
            if (aDepth > 0) {
                int sum = 0;
                for (Object item : set) sum += hash(item, aDepth - 1, aMemo);
                code = combine(code, sum);
            }
        } else {
            int length = Array.getLength(value);
            code = combine(0x77ae ^ value.getClass().getComponentType().getName().hashCode(), length);
            if (aDepth > 0)
                for (int i = 0; i < length; i++)
                    code = combine(code, hash(Array.get(value, i), aDepth - 1, aMemo));
        }
        aMemo.get(aDepth).put(value, code);
        return code;
    }

    /**
     * Combines two hash contributions while preserving the operand order.
     * @param aAccumulated previous hash
     * @param aContribution next component hash
     * @return updated hash
     */
    private static int combine(int aAccumulated, int aContribution) {
        return 31 * aAccumulated + aContribution;
    }
}
