package com.itmecasey.modjs.recipe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the recipe of a script recipe type that fits some items. Every ingredient must be covered by the offered items (an
 * item or a tag, with enough count, and one item is never counted for two ingredients); extra items do not matter. Among the
 * recipes that fit, the first by recipe id wins.
 */
public final class MachineMatcher {
    private MachineMatcher() {
    }

    /** A stack offered to a machine: an item id and how many. */
    public record Stack(String id, int count) {
    }

    /** A recipe with the id it was loaded under, such as {@code modjs:crushing/gravel}. */
    public record Entry(String id, MachineRecipe recipe) {
    }

    /** Answers whether an item is in a tag; tags are given as plain data in tests and read from the game's tags in a running game. */
    public interface TagResolver {
        boolean contains(String tag, String itemId);

        static TagResolver of(Map<String, ? extends Collection<String>> tags) {
            return (tag, item) -> {
                Collection<String> members = tags.get(tag);
                return members != null && members.contains(item);
            };
        }

        TagResolver NONE = (tag, item) -> false;
    }

    /** The offered stacks with the same item added together and empty ones dropped. */
    public static List<Stack> merge(List<Stack> offered) {
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (Stack stack : offered) {
            if (stack.count() > 0 && !stack.id().equals("minecraft:air")) {
                totals.merge(stack.id(), stack.count(), Integer::sum);
            }
        }
        List<Stack> out = new ArrayList<>();
        totals.forEach((id, count) -> out.add(new Stack(id, count)));
        return out;
    }

    /** The first entry, ordered by id, whose recipe fits the offered items; null when none does. */
    public static Entry find(Collection<Entry> entries, List<Stack> offered, TagResolver tags) {
        List<Stack> items = merge(offered);
        if (items.isEmpty()) {
            return null;
        }
        List<Entry> ordered = new ArrayList<>(entries);
        ordered.sort(Comparator.comparing(Entry::id));
        for (Entry entry : ordered) {
            if (matches(entry.recipe(), items, tags)) {
                return entry;
            }
        }
        return null;
    }

    public static boolean matches(MachineRecipe recipe, List<Stack> offered, TagResolver tags) {
        List<Stack> items = merge(offered);
        List<MachineRecipe.Input> inputs = recipe.ingredients();
        int n = inputs.size();
        int m = items.size();
        // flow network: source 0, ingredients 1..n, stacks n+1..n+m, sink n+m+1; an ingredient takes its count from the stacks it accepts
        int sink = n + m + 1;
        long[][] capacity = new long[sink + 1][sink + 1];
        long needed = 0;
        for (int i = 0; i < n; i++) {
            MachineRecipe.Input input = inputs.get(i);
            capacity[0][1 + i] = input.count();
            needed += input.count();
            boolean any = false;
            for (int j = 0; j < m; j++) {
                String id = items.get(j).id();
                boolean fits = input.isTag() ? tags.contains(input.tag(), id) : input.item().equals(id);
                if (fits) {
                    capacity[1 + i][n + 1 + j] = Long.MAX_VALUE / 4;
                    any = true;
                }
            }
            if (!any) {
                return false;
            }
        }
        for (int j = 0; j < m; j++) {
            capacity[n + 1 + j][sink] = items.get(j).count();
        }
        return maxFlow(capacity, 0, sink) >= needed;
    }

    private static long maxFlow(long[][] capacity, int source, int sink) {
        int size = capacity.length;
        long total = 0;
        while (true) {
            int[] parent = new int[size];
            java.util.Arrays.fill(parent, -1);
            parent[source] = source;
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(source);
            while (!queue.isEmpty() && parent[sink] < 0) {
                int node = queue.poll();
                for (int next = 0; next < size; next++) {
                    if (parent[next] < 0 && capacity[node][next] > 0) {
                        parent[next] = node;
                        queue.add(next);
                    }
                }
            }
            if (parent[sink] < 0) {
                return total;
            }
            long push = Long.MAX_VALUE;
            for (int node = sink; node != source; node = parent[node]) {
                push = Math.min(push, capacity[parent[node]][node]);
            }
            for (int node = sink; node != source; node = parent[node]) {
                capacity[parent[node]][node] -= push;
                capacity[node][parent[node]] += push;
            }
            total += push;
        }
    }

    /** Parses stack shorthand such as {@code "minecraft:cobblestone*4"}, {@code "4x cobblestone"} or {@code "minecraft:gravel"}; null for an empty entry. */
    public static Stack parseStack(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        int count = 1;
        int star = trimmed.lastIndexOf('*');
        int x = trimmed.indexOf("x ");
        if (star > 0) {
            count = parseCount(trimmed.substring(star + 1), text);
            trimmed = trimmed.substring(0, star).trim();
        } else if (x > 0 && trimmed.substring(0, x).chars().allMatch(Character::isDigit)) {
            count = parseCount(trimmed.substring(0, x), text);
            trimmed = trimmed.substring(x + 2).trim();
        }
        if (trimmed.isEmpty()) {
            return null;
        }
        return new Stack(MachineRecipe.normalizeId(trimmed, "item id"), count);
    }

    private static int parseCount(String raw, String whole) {
        try {
            int count = Integer.parseInt(raw.trim());
            if (count >= 0) {
                return count;
            }
        } catch (NumberFormatException ignored) {
            // falls through to the message below
        }
        throw new IllegalArgumentException("Bad count in '" + whole + "'");
    }
}
