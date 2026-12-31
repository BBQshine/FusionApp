import net.fusionapp.project.ProjectPinOrder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Host test for pinned-project ordering (no Android dependencies). */
public final class ProjectPinOrderTest {

    private static int checks;

    public static void main(String[] args) {
        List<String> items = new ArrayList<>(Arrays.asList("c", "b", "a", "d"));
        ProjectPinOrder.sortInPlace(items, Arrays.asList("b", "d"), new ProjectPinOrder.PathProvider<String>() {
            @Override
            public String pathOf(String item) {
                return item;
            }
        });
        expect(Arrays.asList("b", "d", "c", "a"), items, "pinned in pin order, rest stable");

        List<String> untouched = new ArrayList<>(Arrays.asList("c", "b", "a"));
        ProjectPinOrder.sortInPlace(untouched, new ArrayList<String>(), new ProjectPinOrder.PathProvider<String>() {
            @Override
            public String pathOf(String item) {
                return item;
            }
        });
        expect(Arrays.asList("c", "b", "a"), untouched, "no pinned entries keeps order");

        List<String> missing = new ArrayList<>(Arrays.asList("a", "b", "c"));
        ProjectPinOrder.sortInPlace(missing, Arrays.asList("z", "b"), new ProjectPinOrder.PathProvider<String>() {
            @Override
            public String pathOf(String item) {
                return item;
            }
        });
        expect(Arrays.asList("b", "a", "c"), missing, "unknown pinned path ignored");

        List<String> weird = new ArrayList<>(Arrays.asList("x", "", "b", "c"));
        ProjectPinOrder.sortInPlace(weird, Arrays.asList("zzz", "c"), new ProjectPinOrder.PathProvider<String>() {
            @Override
            public String pathOf(String item) {
                return item;
            }
        });
        expect(Arrays.asList("c", "x", "", "b"), weird, "empty path stays unpinned");

        List<String> one = new ArrayList<>(Arrays.asList("a"));
        ProjectPinOrder.sortInPlace(one, Arrays.asList("a"), new ProjectPinOrder.PathProvider<String>() {
            @Override
            public String pathOf(String item) {
                return item;
            }
        });
        expect(Arrays.asList("a"), one, "single item");

        System.out.println("RESULT: PASS (" + checks + " checks)");
    }

    private static void expect(List<String> wanted, List<String> actual, String name) {
        checks++;
        if (!wanted.equals(actual)) {
            throw new AssertionError(name + ": expected " + wanted + " but was " + actual);
        }
        System.out.println("ok  " + name);
    }
}
