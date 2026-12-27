package com.butterflugel.gamepack;

import java.util.*;

final class FreeSolver {
    private static final class State {
        final byte[][] piles;
        final byte[] cells;
        final byte[] home;
        int score, depth;

        State(byte[][] piles, byte[] cells, byte[] home) {
            this.piles = piles;
            this.cells = cells;
            this.home = home;
        }

        State copy() {
            State next = new State(piles.clone(), cells.clone(), home.clone());
            next.depth = depth + 1;
            return next;
        }

        String key() {
            String[] parts = new String[piles.length];
            for (int i = 0; i < piles.length; i++) parts[i] = new String(piles[i], java.nio.charset.StandardCharsets.ISO_8859_1);
            Arrays.sort(parts);
            byte[] held = cells.clone();
            Arrays.sort(held);
            return String.join("|", parts) + Arrays.toString(held);
        }
    }

    private static boolean stacks(int card, int onto) {
        return FreeCell.red(card) != FreeCell.red(onto) && card % 13 == onto % 13 - 1;
    }

    private static void collect(State s) {
        boolean moved = true;
        while (moved) {
            moved = false;
            for (int i = 0; i < s.piles.length; i++) {
                byte[] pile = s.piles[i];
                if (pile.length == 0) continue;
                int card = pile[pile.length - 1];
                if (card % 13 != s.home[card / 13]) continue;
                s.home[card / 13]++;
                s.piles[i] = Arrays.copyOf(pile, pile.length - 1);
                moved = true;
            }
            for (int i = 0; i < s.cells.length; i++) {
                int card = s.cells[i];
                if (card < 0 || card % 13 != s.home[card / 13]) continue;
                s.home[card / 13]++;
                s.cells[i] = -1;
                moved = true;
            }
        }
    }

    private static int score(State s) {
        int total = 0;
        for (byte h : s.home) total += (13 - h) * 6;
        for (byte[] pile : s.piles) {
            for (int i = 1; i < pile.length; i++) if (!stacks(pile[i], pile[i - 1])) total += 4;
            if (pile.length == 0) total -= 8;
        }
        for (byte c : s.cells) if (c >= 0) total += 7;
        return total;
    }

    private static byte[] join(byte[] pile, byte[] moving, int from) {
        byte[] out = Arrays.copyOf(pile, pile.length + moving.length - from);
        System.arraycopy(moving, from, out, pile.length, moving.length - from);
        return out;
    }

    static boolean wins(List<? extends List<Integer>> start, int slots, int budget) {
        byte[][] piles = new byte[start.size()][];
        for (int i = 0; i < piles.length; i++) {
            piles[i] = new byte[start.get(i).size()];
            for (int k = 0; k < piles[i].length; k++) piles[i][k] = (byte) (int) start.get(i).get(k);
        }
        byte[] cells = new byte[slots];
        Arrays.fill(cells, (byte) -1);
        State first = new State(piles, cells, new byte[4]);
        PriorityQueue<State> queue = new PriorityQueue<>((a, b) -> a.score - b.score);
        Set<String> seen = new HashSet<>();
        queue.add(first);
        while (!queue.isEmpty() && seen.size() < budget) {
            State s = queue.poll();
            if (s.home[0] + s.home[1] + s.home[2] + s.home[3] == 52) return true;
            List<State> found = new ArrayList<>();
            int free = -1;
            for (int i = 0; i < s.cells.length; i++) if (s.cells[i] < 0) free = i;
            for (int i = 0; i < s.piles.length; i++) {
                byte[] pile = s.piles[i];
                if (pile.length == 0) continue;
                for (int from = pile.length - 1; from >= 0; from--) {
                    if (from < pile.length - 1 && !stacks(pile[from + 1], pile[from])) break;
                    boolean emptied = false;
                    for (int to = 0; to < s.piles.length; to++) {
                        byte[] other = s.piles[to];
                        if (to == i) continue;
                        if (other.length == 0 ? from == 0 || emptied : !stacks(pile[from], other[other.length - 1])) continue;
                        emptied |= other.length == 0;
                        State next = s.copy();
                        next.piles[to] = join(other, pile, from);
                        next.piles[i] = Arrays.copyOf(pile, from);
                        found.add(next);
                    }
                }
                if (free >= 0) {
                    State next = s.copy();
                    next.cells[free] = pile[pile.length - 1];
                    next.piles[i] = Arrays.copyOf(pile, pile.length - 1);
                    found.add(next);
                }
            }
            for (int c = 0; c < s.cells.length; c++) {
                if (s.cells[c] < 0) continue;
                for (int to = 0; to < s.piles.length; to++) {
                    byte[] other = s.piles[to];
                    if (other.length > 0 && !stacks(s.cells[c], other[other.length - 1])) continue;
                    State next = s.copy();
                    next.piles[to] = join(other, new byte[]{s.cells[c]}, 0);
                    next.cells[c] = -1;
                    found.add(next);
                }
            }
            for (State next : found) {
                collect(next);
                if (!seen.add(next.key())) continue;
                next.score = score(next) * 4 + next.depth;
                queue.add(next);
            }
        }
        return false;
    }
}
