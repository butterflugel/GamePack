def edit(p,a,b,n=1):
    s=open(p).read(); assert s.count(a)==n,(p,a,s.count(a)); open(p,'w').write(s.replace(a,b))
def between(p,a,b,new):
    s=open(p).read(); i=s.index(a); j=s.index(b,i); open(p,'w').write(s[:i]+new+s[j:])
g='src/Game.java'
edit(g,'"water", "breakout", "nonogram", "tetris", "fill", "tap"};','"water", "breakout", "nonogram", "tetris", "fill", "pointers",\n            "blocks", "memory", "pool", "hangman", "snake", "numbers", "connect", "solitaire", "twenty"};')
edit(g,'"Water Sort", "Breakout", "Nonogram", "Tetris", "Block Fill", "Tap Match"};','"Water Sort", "Breakout", "Nonogram", "Tetris", "Block Fill", "Pointers",\n            "Color Blocks", "Memory", "Pool", "Hangman", "Snake", "Match Ten", "Color Connect", "Solitaire", "2048"};')
edit(g,'    int level;\n    boolean over, won;\n','''    int level, stage = 1;
    boolean over, won;
    transient float t = 1;
    private transient int duration;
    private transient long last;
''')
edit(g,'static Game create(String id, int level) {','static Game create(String id, int level, int stage) {')
edit(g,'            default: g = new Tap();\n','''            case "pointers": g = new Pointers(); break;
            case "blocks": g = new Blocks(); break;
            case "memory": g = new Memory(); break;
            case "pool": g = new Pool(); break;
            case "hangman": g = new Hangman(); break;
            case "snake": g = new Snake(); break;
            case "numbers": g = new Numbers(); break;
            case "connect": g = new Connect(); break;
            case "solitaire": g = new Solitaire(); break;
            default: g = new Twenty();
''')
edit(g,'        g.level = level;\n','        g.level = level;\n        g.stage = stage;\n')
edit(g,'        in.defaultReadObject();\n        reset();\n','        in.defaultReadObject();\n        t = 1;\n        reset();\n')
edit(g,'    void win() {','''    void animate(int ms) {
        duration = ms;
        t = 0;
        last = 0;
    }

    boolean advance(long now) {
        if (t >= 1) return false;
        if (last != 0) t = Math.min(1, t + (now - last) / (float) duration);
        last = now;
        return true;
    }

    float ease() { return 1 - (1 - t) * (1 - t); }

    void release() {}
    void carry(Game previous) {}
    boolean realtime() { return false; }
    boolean enabled(int action) { return true; }
    String[] icons() { return null; }

    void win() {''')

p='src/Sudoku.java'
edit(p,'String status() { return won ?','''boolean enabled(int a) {
        if (a > 8) return true;
        int placed = 0;
        for (int i = 0; i < 81; i++) if (cells[i] == a + 1 && solution[i] == a + 1) placed++;
        return placed < 9;
    }

    String status() { return won ?''')
edit(p,'if (over || selected < 0 || given[selected]) return;','if (over || selected < 0 || given[selected] || !enabled(a)) return;')
edit(p,'p.rect(x, y, s, s, 0, i == selected ? p.line() : p.surface());','''p.rect(x, y, s, s, 0, p.surface());
            if (selected >= 0) {
                boolean peer = i / 9 == selected / 9 || i % 9 == selected % 9
                        || i / 27 == selected / 27 && i % 9 / 3 == selected % 9 / 3;
                boolean same = cells[selected] != 0 && cells[i] == cells[selected];
                if (i == selected) p.rect(x, y, s, s, 0, (p.accent() & 0x00FFFFFF) | 0x80000000);
                else if (same) p.rect(x, y, s, s, 0, (p.accent() & 0x00FFFFFF) | 0x50000000);
                else if (peer) p.rect(x, y, s, s, 0, (p.accent() & 0x00FFFFFF) | 0x20000000);
            }''')
edit(p,'int color = given[i] ? p.text() : cells[i] == solution[i] ? p.accent() : p.danger();','int color = given[i] || cells[i] == solution[i] ? p.text() : p.danger();')

p='src/Chess.java'
edit(p,'        lastTo = m[1];\n','        lastTo = m[1];\n        animate(260);\n')
edit(p,'            if (board[i] != 0) {\n','''            if (targets.contains(i)) p.circle(x + s / 2, y + s / 2, s * .14f, 0x99108A5A);
        }
        for (int step = 0; step < 65; step++) {
            int i = step < 64 ? step : lastTo;
            if (i < 0 || step < 64 && i == lastTo && t < 1) continue;
            if (step == 64 && t >= 1) continue;
            float x = g.x(i % 8), y = g.y(i / 8);
            if (step == 64) {
                x = g.x(lastFrom % 8) + (x - g.x(lastFrom % 8)) * ease();
                y = g.y(lastFrom / 8) + (y - g.y(lastFrom / 8)) * ease();
            }
            if (board[i] != 0) {
''')
edit(p,'            }\n            if (targets.contains(i)) p.circle(x + s / 2, y + s / 2, s * .14f, 0x99108A5A);\n        }\n    }\n}','            }\n        }\n    }\n}')

p='src/Mahjong.java'
edit(p,'    void remove(int a, int b) {\n','''    transient int popA = -1, popB = -1;

    void remove(int a, int b) {
        popA = a;
        popB = b;
        animate(300);
''')
s=open(p).read(); i=s.index('    void draw(Pen p'); open(p,'w').write(s[:i]+'''    void draw(Pen p, float w, float h) {
        boolean[] gone = gone();
        for (int i = 0; i < tiles.size(); i++) {
            boolean popping = t < 1 && (i == popA || i == popB);
            if (gone[i] && !popping) continue;
            float[] b = box(i, w, h);
            if (popping) {
                float k = ease() / 2;
                b = new float[]{b[0] + b[2] * k, b[1] + b[3] * k, b[2] * (1 - ease()), b[3] * (1 - ease())};
            }
            float depth = b[2] * .11f, radius = b[2] * .14f;
            p.rect(b[0] - depth, b[1] + depth, b[2], b[3], radius, 0xFF1E5B45);
            p.rect(b[0] - depth / 2, b[1] + depth / 2, b[2], b[3], radius, 0xFFD9CBA5);
            int fill = i == selected ? 0xFF99E9F2 : i == hintA || i == hintB ? 0xFFFFE066 : gone[i] || free(i, gone) ? 0xFFFFF9EA : 0xFFCFC8B6;
            p.rect(b[0], b[1], b[2], b[3], radius, fill);
            p.frame(b[0], b[1], b[2], b[3], radius, 1.5f, 0xFF8A7F65);
            face(p, tiles.get(i)[3], b[0] + b[2] * .1f, b[1] + b[3] * .08f, b[2] * .8f, b[3] * .84f);
        }
    }

    private void face(Pen p, int face, float x, float y, float w, float h) {
        String[] numbers = {"一", "二", "三", "四", "五", "六", "七", "八", "九"};
        int red = 0xFFC0262C, green = 0xFF22803A, blue = 0xFF1A5FA8;
        float cx = x + w / 2, cy = y + h / 2;
        if (face < 18) {
            int count = face % 9 + 1;
            int cols = count < 4 ? 1 : count == 4 ? 2 : count < 7 ? 2 : 3;
            int rows = (count + cols - 1) / cols;
            for (int k = 0; k < count; k++) {
                int row = k / cols, inRow = Math.min(cols, count - row * cols);
                float px = cx + (k % cols - (inRow - 1) / 2f) * w / Math.max(2, cols);
                float py = y + (row + .5f) * h / rows;
                int color = k % 3 == 0 ? blue : k % 3 == 1 ? red : green;
                if (face < 9) {
                    float r = Math.min(w / Math.max(2, cols), h / Math.max(2, rows)) * .42f;
                    p.circle(px, py, r, color);
                    p.circle(px, py, r * .55f, 0xFFFFF9EA);
                    p.circle(px, py, r * .25f, color);
                } else {
                    float tall = h / Math.max(2, rows) * .72f, wide = w * .14f;
                    p.rect(px - wide / 2, py - tall / 2, wide, tall, wide / 2, count == 1 ? red : green);
                    p.line(px - wide / 2, py, px + wide / 2, py, wide * .25f, 0xFFFFF9EA);
                }
            }
        } else if (face < 27) {
            p.write(numbers[face - 18], cx, y + h * .28f, w * .62f, 0xFF212529);
            p.write("萬", cx, y + h * .73f, w * .62f, red);
        } else if (face < 31) {
            p.write(new String[]{"東", "南", "西", "北"}[face - 27], cx, cy, w * .85f, 0xFF212529);
        } else if (face < 33) {
            p.write(face == 31 ? "中" : "發", cx, cy, w * .85f, face == 31 ? red : green);
        } else {
            p.frame(x + w * .08f, y + h * .12f, w * .84f, h * .76f, w * .12f, w * .09f, blue);
            p.frame(x + w * .24f, y + h * .24f, w * .52f, h * .52f, w * .06f, w * .04f, blue);
        }
    }
}
''')

p='src/Water.java'
edit(p,'    void tap(float x, float y, float w, float h) {\n        if (over) return;','''    transient int source = -1, target = -1, moved;

    void tap(float x, float y, float w, float h) {
        if (over) return;''')
edit(p,'            if (selected >= 0 && pour(tubes, selected, i)) {\n','''            int before = height(tubes[i]);
            if (selected >= 0 && pour(tubes, selected, i)) {
                source = selected;
                target = i;
                moved = height(tubes[i]) - before;
                animate(320);
''')
between(p,'            for (int k = 0; k < height(tubes[i]); k++) {','            p.frame(b[0], y,','''            for (int k = 0; k < height(tubes[i]); k++) {
                float left = b[0] + 4, top = y + b[3] - (k + 1) * unit - 3;
                if (t < 1 && i == target && k >= height(tubes[i]) - moved) {
                    float[] from = box(source, w, h);
                    left += (from[0] + 4 - left) * (1 - ease());
                    top += (from[1] + from[3] - (k + 1) * unit - 3 - top) * (1 - ease())
                            - (float) Math.sin(Math.PI * ease()) * unit * 1.5f;
                }
                if (k == 0) {
                    p.rect(left, top, b[2] - 8, unit, b[2] * .24f, PALETTE[tubes[i][k]]);
                    p.rect(left, top, b[2] - 8, unit / 2, 0, PALETTE[tubes[i][k]]);
                } else p.rect(left, top, b[2] - 8, unit + .5f, 0, PALETTE[tubes[i][k]]);
            }
''')

p='src/Nonogram.java'
edit(p,'    transient boolean marking;\n','    transient boolean marking;\n    transient int paint = -1;\n')
edit(p,'void start() {','void reset() { paint = -1; }\n\n    void start() {')
between(p,'    private Grid grid(float w, float h)','    String[] actions()','''    private int longest(int[][] clues) {
        int most = 1;
        for (int[] c : clues) most = Math.max(most, c.length);
        return most;
    }

    private float[] layout(float w, float h) {
        float wide = longest(rowClues) * .62f + .2f, tall = longest(colClues) * .68f + .2f;
        float s = Math.min(w / (n + wide), h / (n + tall));
        return new float[]{s, (w - s * (n + wide)) / 2 + s * wide, (h - s * (n + tall)) / 2 + s * tall};
    }

    private void put(float x, float y, float w, float h) {
        float[] l = layout(w, h);
        int c = (int) Math.floor((x - l[1]) / l[0]), r = (int) Math.floor((y - l[2]) / l[0]);
        if (over || c < 0 || r < 0 || c >= n || r >= n) return;
        int i = r * n + c, value = marking ? 2 : 1;
        if (paint < 0) paint = cells[i] == value ? 0 : value;
        cells[i] = paint;
        for (int k = 0; k < n * 2; k++) if (!matches(k)) return;
        win();
    }

    void tap(float x, float y, float w, float h) {
        paint = -1;
        put(x, y, w, h);
        paint = -1;
    }

    void move(float x, float y, float w, float h) { put(x, y, w, h); }

    void release() { paint = -1; }

''')
edit(p,'"Mark ✕"','"Mark"'); edit(p,'Use Mark ✕ for cells','Use Mark for cells'); edit(p,'at least one gap between runs.','at least one gap between runs. Drag to fill or mark several cells.')
s=open(p).read(); i=s.index('    void draw(Pen p'); open(p,'w').write(s[:i]+'''    void draw(Pen p, float w, float h) {
        float[] l = layout(w, h);
        float s = l[0], left = l[1], top = l[2];
        for (int k = 0; k < n; k++) {
            int[] row = rowClues[k].length == 0 ? new int[]{0} : rowClues[k];
            int[] col = colClues[k].length == 0 ? new int[]{0} : colClues[k];
            for (int i = 0; i < row.length; i++) {
                p.write("" + row[i], left - (row.length - i - .5f) * s * .62f - s * .1f, top + (k + .5f) * s, s * .5f,
                        matches(k) ? p.muted() : p.text());
            }
            for (int i = 0; i < col.length; i++) {
                p.write("" + col[i], left + (k + .5f) * s, top - (col.length - i - .5f) * s * .68f - s * .1f, s * .5f,
                        matches(n + k) ? p.muted() : p.text());
            }
        }
        for (int i = 0; i < n * n; i++) {
            float x = left + i % n * s, y = top + i / n * s;
            p.rect(x, y, s, s, 0, cells[i] == 1 ? p.accent() : p.surface());
            p.frame(x, y, s, s, 0, 1, p.line());
            if (cells[i] == 2) {
                p.line(x + s * .3f, y + s * .3f, x + s * .7f, y + s * .7f, s * .08f, p.muted());
                p.line(x + s * .7f, y + s * .3f, x + s * .3f, y + s * .7f, s * .08f, p.muted());
            }
        }
        for (int k = 0; k <= n; k++) {
            if (k % 5 != 0 && k != n) continue;
            p.line(left + k * s, top, left + k * s, top + n * s, 3, p.muted());
            p.line(left, top + k * s, left + n * s, top + k * s, 3, p.muted());
        }
    }
}
''')

p='src/Tetris.java'
edit(p,'return new String[]{"◀", "⟳", "▶", "▼", "Drop"};','return new String[]{"Left", "Rotate", "Right", "Drop"};')
edit(p,'    void action(int a) {','    String[] icons() { return new String[]{"left", "rotateRight", "right", "drop"}; }\n\n    boolean realtime() { return true; }\n\n    void action(int a) {')
edit(p,'        if (a == 3) tick();\n        if (a == 4) {','        if (a == 3) {')
edit(p,'else if (dy > 0) action(4);','else if (dy > 0) action(3);')
edit(p,'int tickMillis() { return Math.max(100,','int tickMillis() { return Math.max(100, -(stage - 1) * 20 +')

p='src/Breakout.java'
edit(p,'int tickMillis() { return 16; }','''int tickMillis() { return 16; }

    boolean realtime() { return true; }

    void carry(Game previous) {
        points = ((Breakout) previous).points;
        lives = ((Breakout) previous).lives;
    }''')
edit(p,'float speed = new float[]{.85f, 1.1f, 1.35f}[level];','float speed = new float[]{.85f, 1.1f, 1.35f}[level] * (1 + Math.min(stage - 1, 10) * .04f);')

p='src/Match.java'
s=open(p).read(); i=s.index('    private void fill()'); open(p,'w').write(s[:s.index('final class Match')]+'''final class Match extends Game {
    final int[] cells = new int[64];
    transient int selected = -1;
    transient java.util.ArrayList<int[][]> frames;
    int moves = 22, points;

    void reset() { selected = -1; }

    void start() { fill(); }

    private int kinds() { return level == 0 ? 6 : 7; }

    private void fill() {
        do {
            for (int i = 0; i < 64; i++) cells[i] = -1;
            for (int i = 0; i < 64; i++) {
                do cells[i] = random.nextInt(kinds());
                while (matches()[i]);
            }
        } while (!possible());
    }

    boolean[] matches() {
        boolean[] hit = new boolean[64];
        for (int i = 0; i < 64; i++) {
            if (cells[i] < 0) continue;
            if (i % 8 < 6 && cells[i + 1] == cells[i] && cells[i + 2] == cells[i]) hit[i] = hit[i + 1] = hit[i + 2] = true;
            if (i < 48 && cells[i + 8] == cells[i] && cells[i + 16] == cells[i]) hit[i] = hit[i + 8] = hit[i + 16] = true;
            if (i % 8 < 7 && i < 56 && cells[i + 1] == cells[i] && cells[i + 8] == cells[i] && cells[i + 9] == cells[i]) {
                hit[i] = hit[i + 1] = hit[i + 8] = hit[i + 9] = true;
            }
        }
        return hit;
    }

    private boolean any(boolean[] a) {
        for (boolean b : a) if (b) return true;
        return false;
    }

    private void exchange(int a, int b) {
        int c = cells[a];
        cells[a] = cells[b];
        cells[b] = c;
    }

    private boolean works(int a, int b) {
        exchange(a, b);
        boolean ok = any(matches());
        exchange(a, b);
        return ok;
    }

    boolean possible() {
        for (int i = 0; i < 64; i++) {
            if (i % 8 < 7 && works(i, i + 1)) return true;
            if (i < 56 && works(i, i + 8)) return true;
        }
        return false;
    }

    private void trade(int a, int b) {
        if (over || Math.abs(a / 8 - b / 8) + Math.abs(a % 8 - b % 8) != 1) return;
        frames = new java.util.ArrayList<>();
        boolean good = works(a, b);
        exchange(a, b);
        int[][] swap = new int[4][64];
        swap[0] = cells.clone();
        swap[1][a] = b % 8 - a % 8;
        swap[2][a] = b / 8 - a / 8;
        swap[1][b] = -swap[1][a];
        swap[2][b] = -swap[2][a];
        frames.add(swap);
        if (!good) {
            exchange(a, b);
            int[][] back = {cells.clone(), swap[1], swap[2], new int[64]};
            frames.add(back);
            animate(300);
            return;
        }
        moves--;
        int chain = 1;
        for (boolean[] hit = matches(); any(hit); hit = matches(), chain++) {
            int[][] pop = new int[4][64], fall = new int[4][64];
            pop[0] = cells.clone();
            for (int i = 0; i < 64; i++) {
                if (hit[i]) {
                    pop[3][i] = 1;
                    cells[i] = -1;
                    points += 10 * chain;
                }
            }
            for (int c = 0; c < 8; c++) {
                int to = 7;
                for (int r = 7; r >= 0; r--) {
                    if (cells[r * 8 + c] < 0) continue;
                    cells[to * 8 + c] = cells[r * 8 + c];
                    fall[2][to * 8 + c] = r - to;
                    to--;
                }
                for (int gap = to + 1; to >= 0; to--) {
                    cells[to * 8 + c] = random.nextInt(kinds());
                    fall[2][to * 8 + c] = -gap;
                }
            }
            fall[0] = cells.clone();
            frames.add(pop);
            frames.add(fall);
        }
        animate(170 * frames.size());
        if (points >= target()) win();
        else if (moves == 0) over = true;
        else if (!possible()) fill();
    }

    private int target() { return new int[]{1500, 2000, 2800}[level] + Math.min(stage - 1, 20) * 100; }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, 8, 8).at(x, y);
        if (at < 0 || t < 1) return;
        if (selected >= 0 && Math.abs(selected / 8 - at / 8) + Math.abs(selected % 8 - at % 8) == 1) {
            trade(selected, at);
            selected = -1;
        } else selected = at;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        int a = new Grid(w, h, 8, 8).at(x1, y1);
        if (a < 0 || t < 1) return;
        float dx = x2 - x1, dy = y2 - y1;
        int c = a % 8, r = a / 8;
        if (Math.abs(dx) > Math.abs(dy)) c += dx > 0 ? 1 : -1;
        else r += dy > 0 ? 1 : -1;
        if (c >= 0 && c < 8 && r >= 0 && r < 8) trade(a, r * 8 + c);
        selected = -1;
    }

    int score() { return points; }

    String status() { return (won ? "You win! " : over ? "Out of moves. " : "") + "Score " + points + " / " + target() + " · Moves " + moves; }

    String help() { return "Swap two neighbors to make a line of three or a 2×2 square. Reach the target score before the moves run out. Chains score more."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, 8, 8);
        float s = g.cell, u = 0;
        int[][] frame = null;
        if (t < 1 && frames != null) {
            float at = t * frames.size();
            frame = frames.get(Math.min(frames.size() - 1, (int) at));
            u = at - (int) at;
        }
        for (int i = 0; i < 64; i++) {
            p.rect(g.x(i % 8) + 1, g.y(i / 8) + 1, s - 2, s - 2, s * .12f, i == selected ? p.line() : p.surface());
        }
        for (int i = 0; i < 64; i++) {
            float x = g.x(i % 8) + s / 2, y = g.y(i / 8) + s / 2, r = s * .34f;
            int kind = cells[i];
            if (frame != null) {
                kind = frame[0][i];
                x += frame[1][i] * s * (1 - u);
                y += frame[2][i] * s * (1 - u);
                if (frame[3][i] == 1) r *= 1 - u;
            }
            if (y > g.y(0)) Shapes.draw(p, kind, x, y, r);
        }
    }
}
''')

p='src/FreeCell.java'
edit(p,'    void reset() { clear(); }\n','''    transient java.util.HashMap<Integer, float[]> shown, from;

    void reset() { clear(); }
''')
edit(p,'        if (y < s[1]) top(column);','        from = shown == null ? null : new java.util.HashMap<>(shown);\n        animate(220);\n        if (y < s[1]) top(column);')
between(p,'    private void card(Pen p','    void draw(Pen p','''    private void card(Pen p, int card, float x, float y, float cw, float ch, boolean chosen) {
        if (shown == null) shown = new java.util.HashMap<>();
        shown.put(card, new float[]{x, y});
        float[] was = from == null ? null : from.get(card);
        if (t < 1 && was != null) {
            x = was[0] + (x - was[0]) * ease();
            y = was[1] + (y - was[1]) * ease();
        }
        Cards.draw(p, card, x, y, cw, ch, chosen);
    }

''')
p='src/Fill.java'
edit(p,'void start() {\n        n = new int[]{5, 6, 7}[level];\n        ArrayList<Integer> route = new ArrayList<>();\n','''void start() {
        n = new int[]{5, 6, 7}[level];
        ArrayList<Integer> route = new ArrayList<>(route(n, random));
''')
s=open(p).read(); i=s.index('        for (int r = 0; r < n; r++) for'); j=s.index('        int cut = 1 + level'); s=s[:i]+s[j:]
s=s.replace('    private boolean near(int a, int b) {','''    static ArrayList<Integer> route(int n, Random random) {
        ArrayList<Integer> route = new ArrayList<>();
        for (int r = 0; r < n; r++) for (int c = 0; c < n; c++) route.add(r * n + (r % 2 == 0 ? c : n - 1 - c));
        for (int i = 0; i < n * n * 40; i++) {
            if (random.nextBoolean()) Collections.reverse(route);
            int end = route.get(route.size() - 1);
            List<Integer> near = new ArrayList<>();
            for (int k = 0; k < n * n; k++) {
                if (Math.abs(end / n - k / n) + Math.abs(end % n - k % n) == 1 && k != route.get(route.size() - 2)) near.add(k);
            }
            if (near.isEmpty()) continue;
            int at = route.indexOf(near.get(random.nextInt(near.size())));
            Collections.reverse(route.subList(at + 1, route.size()));
        }
        return route;
    }

    private boolean near(int a, int b) {''',1)
open(p,'w').write(s)

edit('src/Icon.java','            case "plus":\n','''            case "left":
                p.moveTo(19, 12); p.lineTo(5, 12); p.moveTo(11, 6); p.lineTo(5, 12); p.lineTo(11, 18);
                break;
            case "right":
                p.moveTo(5, 12); p.lineTo(19, 12); p.moveTo(13, 6); p.lineTo(19, 12); p.lineTo(13, 18);
                break;
            case "drop":
                p.moveTo(12, 3); p.lineTo(12, 16); p.moveTo(6, 10); p.lineTo(12, 16); p.lineTo(18, 10);
                p.moveTo(5, 21); p.lineTo(19, 21);
                break;
            case "plus":
''')
