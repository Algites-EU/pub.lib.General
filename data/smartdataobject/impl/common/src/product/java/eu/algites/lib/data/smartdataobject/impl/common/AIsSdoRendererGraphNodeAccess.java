package eu.algites.lib.data.smartdataobject.impl.common;

/**
 * Rendering-only bridge for normalizing a generated read-only SDO proxy.
 *
 * <p>The proxy itself continues to publish no writable methods. External
 * format renderers use this bridge to preserve object identity while walking
 * the same underlying data graph. Renderers must never modify the returned
 * object or materialize effective defaults in raw-values mode.</p>
 */
public final class AIsSdoRendererGraphNodeAccess {
    private AIsSdoRendererGraphNodeAccess() { throw new AssertionError("Utility class"); }

    /**
     * Normalizes a read-only proxy into its underlying graph-identity node.
     * This method is reserved for graph-aware format implementations; callers
     * must not use the delegate to perform mutations through a read-only view.
     * @param aNode an SDO, proxy, collection or scalar
     * @return the canonical graph node, or the unchanged original value
     */
    public static Object normalize(Object aNode) {
        return aNode instanceof AIcSmartDataObjectProxy<?> proxy
                ? proxy.getProxiedObject() : aNode;
    }
}
