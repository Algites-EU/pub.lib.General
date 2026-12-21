package eu.algites.lib.data.smartdataobject.impl.common;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Reads compiled method table order; reflection does not guarantee declaration order. */
final class AIsSdoFieldDeclarationOrder {
    private AIsSdoFieldDeclarationOrder() { }

    static List<String> declaredGetters(Class<?> owner) {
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
            throw new IllegalArgumentException("Unable to read field declaration order for "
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
