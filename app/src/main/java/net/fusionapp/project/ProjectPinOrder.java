package net.fusionapp.project;

import java.util.List;

/**
 * Pure ordering rule for pinned projects: pinned paths come first in the order of
 * the pinned list (newest pin first), everything else keeps its relative order.
 * Kept free of Android imports so it can be unit-tested on the host.
 */
public final class ProjectPinOrder {

    public interface PathProvider<T> {
        String pathOf(T item);
    }

    private ProjectPinOrder() {
    }

    public static <T> void sortInPlace(List<T> items, List<String> pinned,
                                       PathProvider<T> provider) {
        if (items == null || items.size() < 2 || pinned == null || pinned.isEmpty()
                || provider == null) {
            return;
        }
        // Collections.sort is stable, so items with the same pin index (in practice:
        // all unpinned items at Integer.MAX_VALUE) keep their original relative order.
        java.util.Collections.sort(items, new java.util.Comparator<T>() {
            @Override
            public int compare(T left, T right) {
                int a = rank(pinned, provider.pathOf(left));
                int b = rank(pinned, provider.pathOf(right));
                if (a == b) {
                    return 0;
                }
                return a < b ? -1 : 1;
            }
        });
    }

    private static int rank(List<String> pinned, String path) {
        if (path == null || path.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        int index = pinned.indexOf(path);
        return index < 0 ? Integer.MAX_VALUE : index;
    }
}
