package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.object.cloning.AIcDeepCloneContext;
import eu.algites.lib.common.object.cloning.AIiDeepCloneContext;
import eu.algites.lib.common.object.cloning.AIiCloneable;
import eu.algites.lib.common.object.cloning.AIiDeeplyCloneable;
import eu.algites.lib.common.object.cloning.AIsDeepCloneUtils;
import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIcMultiMappedList;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.Test;

/** TestNG regression tests for identity-preserving SDO and collection cloning. */
public final class AItcSdoDeepCloneTest {
    /** Minimal read contract storing an arbitrary mutable graph. */
    public interface Payload extends AIiDataObject {
        /** @return assigned payload */
        @AIaDataObjectField(dataFieldName="payload") Object getPayload();
    }

    /** Test SDO with its own read-only projection. */
    @AIaSmartDataObjectImplementationBinding(readContracts={Payload.class})
    public static final class Node extends AIcTypedSmartDataObject<Node, Node.Proxy> implements Payload {
        private final Proxy proxy = new Proxy(this);
        /** {@inheritDoc} */
        @Override public Proxy getReadOnlyProxy() { return proxy; }
        /** {@inheritDoc} */
        @Override public Object getPayload() { return get_EffectiveField("Payload"); }
        /** @param aValue raw payload */
        public void setPayload(Object aValue) { set_RawField("Payload", aValue); }

        /** Nested read-only live projection. */
        public static final class Proxy extends AIcSmartDataObjectProxy<Node> implements Payload {
            /** @param aOwner owning writable node */
            public Proxy(Node aOwner) { super(aOwner); }
            /** {@inheritDoc} */
            @Override public Object getPayload() { return getReadOnlyEffectiveField("Payload"); }
        }
    }

    /** Hashable identity node in a mixed container cycle. */
    public static final class Box implements AIiDeeplyCloneable<Box> {
        private Object value;
        /** {@inheritDoc} */
        @Override public Box clone() { Box copy = new Box(); copy.value = value; return copy; }
        /** {@inheritDoc} */
        @Override public Box deepCloneWithContext(AIiDeepCloneContext aContext) {
            Object prior = AIsDeepCloneUtils.findClone(this, aContext);
            if (prior != null) return (Box) prior;
            Box copy = new Box();
            AIsDeepCloneUtils.registerClone(this, copy, aContext);
            copy.value = AIsDeepCloneUtils.deepCloneValue(value, aContext);
            return copy;
        }
    }

    /** A custom clone context extension point. */
    public static final class CustomNode extends AIcTypedSmartDataObject<CustomNode, CustomNode.Proxy> implements Payload {
        private final Proxy proxy = new Proxy(this);
        private int contextCreations;
        /** {@inheritDoc} */
        @Override public Proxy getReadOnlyProxy() { return proxy; }
        /** {@inheritDoc} */
        @Override public Object getPayload() { return get_EffectiveField("Payload"); }
        /** @param aValue payload */
        public void setPayload(Object aValue) { set_RawField("Payload", aValue); }
        /** {@inheritDoc} */
        @Override protected AIiDeepCloneContext createDeepCloneContext() {
            contextCreations++;
            return new AIcDeepCloneContext();
        }
        /** Read-only view for the custom node. */
        public static final class Proxy extends AIcSmartDataObjectProxy<CustomNode> implements Payload {
            /** @param aNode source */
            public Proxy(CustomNode aNode) { super(aNode); }
            /** {@inheritDoc} */
            @Override public Object getPayload() { return getReadOnlyEffectiveField("Payload"); }
        }
    }

    /** Verifies shallow raw copying, cycle preservation and clone-owned proxies. */
    @Test public void testShallowAndMixedCycles() {
        Node root = new Node();
        Box box = new Box();
        Set<Object> set = new HashSet<>();
        set.add(box);
        List<Object> list = new ArrayList<>();
        list.add(set);
        Map<String, Object> map = new HashMap<>();
        map.put("back", root);
        map.put("list", list);
        box.value = map;
        root.setPayload(list);
        Node shallow = (Node) root.clone();
        Assert.assertTrue(shallow != root);
        Assert.assertTrue(shallow.getRawValue("Payload") == list);
        Assert.assertTrue(shallow.getReadOnlyProxy() != root.getReadOnlyProxy());
        Node deep = (Node) root.deepClone();
        List<?> clonedList = (List<?>) deep.getRawValue("Payload");
        Assert.assertTrue(clonedList != list);
        Box clonedBox = (Box) ((Set<?>) clonedList.get(0)).iterator().next();
        Assert.assertTrue(clonedBox != box);
        Assert.assertTrue(((Map<?, ?>) clonedBox.value).get("back") == deep);
        Assert.assertTrue(((Map<?, ?>) clonedBox.value).get("list") == clonedList);
        Assert.assertTrue(deep.getReadOnlyProxy() != root.getReadOnlyProxy());
        Assert.assertTrue(AIsDeepCloneUtils.getCurrentContext() == null);
    }

    /**
     * Verifies that cloning a list stored in an identity-backed Set does not
     * hash the unfinished graph into an invalid HashSet bucket.
     */
    @Test public void testIdentitySetListMapCycleRemainsSearchable() {
        Node original = new Node();
        Set<List<Object>> set = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Object> list = new ArrayList<>();
        Map<String, Object> map = new HashMap<>();
        map.put("back", original);
        list.add(map);
        set.add(list);
        original.setPayload(set);
        Node cloned = (Node) original.deepClone();
        Set<?> clonedSet = (Set<?>) cloned.getRawValue("Payload");
        List<?> clonedList = (List<?>) clonedSet.iterator().next();
        Assert.assertTrue(clonedSet.contains(clonedList));
        Assert.assertTrue(clonedList != list);
        Assert.assertTrue(((Map<?, ?>) clonedList.get(0)).get("back") == cloned);
    }

    /** Verifies collection clone policy and self-reference handling. */
    @Test public void testCollections() {
        AIcBoundedList<Object> bounded = new AIcBoundedList<>(1, 3);
        bounded.add(bounded);
        AIcBoundedList<Object> cloned = bounded.deepClone();
        Assert.assertTrue(cloned != bounded && cloned.get(0) == cloned);
        Assert.assertTrue(bounded.clone().get(0) == bounded);
        AIcMultiMappedList<Box> mapped = new AIcMultiMappedList<>();
        mapped.add(new Box());
        AIcMultiMappedList<Box> copy = mapped.deepClone();
        Assert.assertTrue(copy != mapped && copy.get(0) != mapped.get(0));
    }

    /** Leaf without deep-clone support; its shallow clone is memoized once. */
    public static final class ShallowLeaf implements AIiCloneable<ShallowLeaf> {
        private final Object child;
        /** @param aChild shared scalar child */
        public ShallowLeaf(Object aChild) { child = aChild; }
        /** {@inheritDoc} */
        @Override public ShallowLeaf clone() { return new ShallowLeaf(child); }
    }

    /** Verifies repeated shallow-only clones share one target graph node. */
    @Test public void testRepeatedShallowCloneableLeaves() {
        Node original = new Node();
        ShallowLeaf leaf = new ShallowLeaf(new Object());
        original.setPayload(List.of(leaf, leaf));
        List<?> values = (List<?>) ((Node) original.deepClone()).getRawValue("Payload");
        Assert.assertTrue(values.get(0) == values.get(1));
        Assert.assertTrue(values.get(0) != leaf);
        Assert.assertTrue(((ShallowLeaf) values.get(0)).child == leaf.child);
    }

    /** Verifies that a custom context factory is called only at the root. */
    @Test public void testCustomContext() {
        CustomNode original = new CustomNode();
        original.setPayload(original);
        CustomNode clone = (CustomNode) original.deepClone();
        Assert.assertTrue(clone != original && clone.getRawValue("Payload") == clone);
        Assert.assertTrue(original.contextCreations == 1);
    }

    /** Mutable application leaf without standard clone marker interfaces. */
    public static final class PlainLeaf {
        private Object back;
        /** @param aBack back-reference into the owning graph */
        public PlainLeaf(Object aBack) { back = aBack; }
    }

    /** Test SDO that extends deep cloning for application-specific nested values. */
    public static final class ExtensibleNode extends AIcTypedSmartDataObject<ExtensibleNode, ExtensibleNode.Proxy> implements Payload {
        private final Proxy proxy = new Proxy(this);
        /** {@inheritDoc} */
        @Override public Proxy getReadOnlyProxy() { return proxy; }
        /** {@inheritDoc} */
        @Override public Object getPayload() { return get_EffectiveField("Payload"); }
        /** @param aValue source payload */
        public void setPayload(Object aValue) { set_RawField("Payload", aValue); }
        /** {@inheritDoc} */
        @Override protected Object deepCloneValue(Object aValue, AIiDeepCloneContext aContext) {
            if (aValue instanceof PlainLeaf source) {
                Object prior = AIsDeepCloneUtils.findClone(source, aContext);
                if (prior != null) return prior;
                PlainLeaf clone = new PlainLeaf(null);
                AIsDeepCloneUtils.registerClone(source, clone, aContext);
                clone.back = deepCloneValue(source.back, aContext);
                return clone;
            }
            return super.deepCloneValue(aValue, aContext);
        }
        /** Owned read-only view for the test SDO. */
        public static final class Proxy extends AIcSmartDataObjectProxy<ExtensibleNode> implements Payload {
            /** @param aNode owning object */
            public Proxy(ExtensibleNode aNode) { super(aNode); }
            /** {@inheritDoc} */
            @Override public Object getPayload() { return getReadOnlyEffectiveField("Payload"); }
        }
    }

    /** Ensures a custom hook also runs for leaves in nested standard containers. */
    @Test public void testCustomValueHookInsideContainers() {
        ExtensibleNode root = new ExtensibleNode();
        PlainLeaf leaf = new PlainLeaf(root);
        root.setPayload(Map.of("items", List.of(leaf, leaf)));
        ExtensibleNode cloned = (ExtensibleNode) root.deepClone();
        List<?> items = (List<?>) ((Map<?, ?>) cloned.getRawValue("Payload")).get("items");
        Assert.assertTrue(items.get(0) == items.get(1));
        Assert.assertTrue(items.get(0) != leaf);
        Assert.assertTrue(((PlainLeaf) items.get(0)).back == cloned);
    }

    /** Verifies informative mismatch errors and exception-safe context cleanup. */
    @Test public void testInvalidCloneClassAndCleanup() {
        AIiDeeplyCloneable<Object> incorrect = new AIiDeeplyCloneable<>() {
            /** {@inheritDoc} */
            @Override public Object clone() { return new Object(); }
            /** {@inheritDoc} */
            @Override public Object deepCloneWithContext(AIiDeepCloneContext aContext) { return new Object(); }
        };
        try {
            incorrect.deepClone();
            throw new AssertionError("Expected class mismatch");
        } catch (IllegalStateException expected) {
            Assert.assertTrue(expected.getMessage().contains("Expected: "));
            Assert.assertTrue(expected.getMessage().contains(", actual: java.lang.Object"));
        }
        Assert.assertTrue(AIsDeepCloneUtils.getCurrentContext() == null);
        AIiDeeplyCloneable<Object> failing = new AIiDeeplyCloneable<>() {
            /** {@inheritDoc} */
            @Override public Object clone() { return this; }
            /** {@inheritDoc} */
            @Override public Object deepCloneWithContext(AIiDeepCloneContext aContext) {
                throw new IllegalArgumentException("clone failure");
            }
        };
        try {
            failing.deepClone();
            throw new AssertionError("Expected clone failure");
        } catch (IllegalArgumentException expected) {
            Assert.assertTrue(expected.getMessage().equals("clone failure"));
        }
        Assert.assertTrue(AIsDeepCloneUtils.getCurrentContext() == null);
    }
}
