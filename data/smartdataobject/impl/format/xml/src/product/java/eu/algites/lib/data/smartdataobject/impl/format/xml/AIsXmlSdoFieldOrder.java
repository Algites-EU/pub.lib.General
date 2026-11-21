package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFieldMetadata;
import eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectFormatMetadataUtils;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * XML field ordering derived solely from the existing common field annotation.
 * Explicit nonnegative {@code order} values precede fields without an order.
 * The latter retain their original declaration position in the compiled
 * interface, including its inherited interfaces. Reflection's
 * {@code Class.getDeclaredMethods()} iteration order is not specified by Java,
 * so relying on it would silently reorder XSD sequences.
 */
final class AIsXmlSdoFieldOrder {
    private AIsXmlSdoFieldOrder() { }

    static List<AIiSmartDataObjectFieldMetadata> fields(Class<?> implementation,
            Collection<? extends AIiSmartDataObjectFieldMetadata> metadataFields) {
        Map<String, Integer> declaration = new LinkedHashMap<>();
        for (Class<?> owner : AIsSmartDataObjectFormatMetadataUtils.hierarchy(implementation)) {
            for (String semantic : declaredGetters(owner))
                declaration.putIfAbsent(semantic, declaration.size());
        }
        List<AIiSmartDataObjectFieldMetadata> result = new ArrayList<>(metadataFields);
        Map<String, Integer> fallback = new HashMap<>();
        for (int i = 0; i < result.size(); i++)
            fallback.put(result.get(i).getSemanticFieldName(), i);
        result.sort(Comparator
                .comparingInt((AIiSmartDataObjectFieldMetadata field) ->
                        field.getDefinition().order() >= 0 ? 0 : 1)
                .thenComparingInt(field -> field.getDefinition().order() >= 0
                        ? field.getDefinition().order() : 0)
                .thenComparingInt(field -> declaration.getOrDefault(field.getSemanticFieldName(),
                        Integer.MAX_VALUE))
                .thenComparingInt(field -> fallback.get(field.getSemanticFieldName())));
        return List.copyOf(result);
    }

    private static List<String> declaredGetters(Class<?> owner) {
        String resource = "/" + owner.getName().replace('.', '/') + ".class";
        try (InputStream raw = owner.getResourceAsStream(resource)) {
            if (raw == null) return List.of();
            DataInputStream input = new DataInputStream(raw);
            if (input.readInt() != 0xCAFEBABE) return List.of();
            input.readUnsignedShort();
            input.readUnsignedShort();
            int count = input.readUnsignedShort();
            String[] names = new String[count];
            for (int i = 1; i < count; i++) {
                int tag = input.readUnsignedByte();
                switch (tag) {
                    case 1 -> names[i] = input.readUTF();
                    case 3, 4 -> input.skipNBytes(4);
                    case 5, 6 -> { input.skipNBytes(8); i++; }
                    case 7, 8, 16, 19, 20 -> input.skipNBytes(2);
                    case 9, 10, 11, 12, 17, 18 -> input.skipNBytes(4);
                    case 15 -> input.skipNBytes(3);
                    default -> throw new IOException("Unsupported JVM constant-pool tag: " + tag);
                }
            }
            input.skipNBytes(6);
            int interfaces = input.readUnsignedShort();
            input.skipNBytes(interfaces * 2L);
            int fields = input.readUnsignedShort();
            for (int i = 0; i < fields; i++) skipMember(input);
            int methods = input.readUnsignedShort();
            List<String> result = new ArrayList<>();
            for (int i = 0; i < methods; i++) {
                input.readUnsignedShort();
                String method = names[input.readUnsignedShort()];
                String descriptor = names[input.readUnsignedShort()];
                skipAttributes(input);
                if (method != null && descriptor != null && descriptor.startsWith("()")
                        && method.length() > 3 && method.startsWith("get")
                        && Character.isUpperCase(method.charAt(3)))
                    result.add(method.substring(3));
            }
            return result;
        } catch (IOException error) {
            throw new IllegalArgumentException("Unable to read XML field declaration order for "
                    + owner.getName(), error);
        }
    }

    private static void skipMember(DataInputStream input) throws IOException {
        input.skipNBytes(6);
        skipAttributes(input);
    }

    private static void skipAttributes(DataInputStream input) throws IOException {
        int attributes = input.readUnsignedShort();
        for (int i = 0; i < attributes; i++) {
            input.readUnsignedShort();
            input.skipNBytes(Integer.toUnsignedLong(input.readInt()));
        }
    }
}
