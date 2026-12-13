package org.jootnet.m2client.util;

import java.io.File;
import java.io.IOException;

/** Case-insensitive path resolution for legacy Mir2 asset packs. */
public final class ResourceFiles {
    private ResourceFiles() {}

    /**
     * Resolves every path segment case-insensitively. This matters on Android/Linux,
     * where a configured "data" path must still find a real "Data" directory.
     */
    public static File resolve(File file) {
        if (file == null || file.exists()) return file;

        File absolute = file.getAbsoluteFile();
        File parent = absolute.getParentFile();
        if (parent == null) return file;

        File resolvedParent = resolve(parent);
        if (!resolvedParent.isDirectory()) return file;

        File[] children = resolvedParent.listFiles();
        if (children != null) {
            String wanted = absolute.getName();
            for (File child : children) {
                if (child.getName().equalsIgnoreCase(wanted)) return child;
            }
        }
        return new File(resolvedParent, absolute.getName());
    }

    public static File resolve(String path) {
        return resolve(new File(path));
    }

    public static File withExtension(File base, String extension) {
        String name = base.getName();
        int dot = name.lastIndexOf('.');
        if (dot >= 0) name = name.substring(0, dot);
        return resolve(new File(base.getParentFile(),
                name + (extension.startsWith(".") ? extension : "." + extension)));
    }

    public static File requireFile(File file) throws IOException {
        File resolved = resolve(file);
        if (!resolved.isFile() || !resolved.canRead()) {
            throw new IOException("Missing or unreadable resource file: " + file.getAbsolutePath());
        }
        return resolved;
    }
}
