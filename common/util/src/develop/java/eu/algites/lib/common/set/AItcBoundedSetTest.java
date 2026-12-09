package eu.algites.lib.common.set;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
public class AItcBoundedSetTest {
    @Test public void orderedUniqueValues() {
        var locSet = new AIcBoundedSet<String>(1, 2);
        Assert.assertFalse(locSet.isValid());
        Assert.assertTrue(locSet.addAll(List.of("b", "a", "b")));
        Assert.assertEquals(new ArrayList<>(locSet), List.of("b", "a"));
        Assert.assertFalse(locSet.add("b"));
        Assert.assertEquals(locSet, Set.of("a", "b"));
        Assert.assertEquals(locSet.hashCode(), Set.of("a", "b").hashCode());
        Assert.expectThrows(IllegalStateException.class, () -> locSet.add("c"));
        Assert.assertEquals(locSet.clone(), locSet);
    }
    @Test public void atomicUpdate() {
        var locSet = new AIcMultiMappedSet<Integer>(1, 2);
        locSet.addAll(List.of(1, 2, 1));
        locSet.modifyAtomically(aItems -> { aItems.clear(); aItems.add(3); });
        Assert.assertEquals(new ArrayList<>(locSet), List.of(3));
    }

    @Test public void strictReplacementAndReadOnlyProjection() {
        var locSet = new AIcBoundedSet<Integer>();
        locSet.addAll(List.of(2, 1));
        Assert.expectThrows(IllegalArgumentException.class,
                () -> locSet.prepareAtomicReplacement(List.of(3, 3)));
        var locView = new AIcReadOnlyBoundedSet<>(locSet);
        Assert.assertEquals(new ArrayList<>(locView), List.of(2, 1));
        Assert.expectThrows(UnsupportedOperationException.class, locView::clear);
        locSet.add(3);
        Assert.assertEquals(new ArrayList<>(locView), List.of(2, 1, 3));
    }
}
