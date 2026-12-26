def edit(p,a,b,n=1):
    s=open(p).read(); assert s.count(a)==n,(p,a,s.count(a)); open(p,'w').write(s.replace(a,b))
def between(p,a,b,new):
    s=open(p).read(); i=s.index(a); j=s.index(b,i); open(p,'w').write(s[:i]+new+s[j:])
g='src/Game.java'
edit(g,'"numbers", "connect", "solitaire", "twenty"};','"numbers", "connect", "twenty", "sokoban", "hanoi", "slide", "words"};')
edit(g,'"Match Ten", "Color Connect", "Solitaire", "2048"};','"Match Ten", "Color Connect", "2048", "Sokoban", "Tower of Hanoi", "Sliding Puzzle", "Word Search"};')
edit(g,'            case "solitaire": g = new Solitaire(); break;\n            default: g = new Twenty();','''            case "twenty": g = new Twenty(); break;
            case "sokoban": g = new Sokoban(); break;
            case "hanoi": g = new Hanoi(); break;
            case "slide": g = new Slide(); break;
            default: g = new WordSearch();''')
edit(g,'    void release() {}\n','    void release() {}\n    boolean holds() { return false; }\n')
edit('src/Mines.java','    void hold(float','    boolean holds() { return true; }\n\n    void hold(float')
p='src/Mines.java'
edit(p,'    transient boolean flagging;\n','''    transient boolean flagging;
    private transient int[] depth;
    private transient int deepest;
''')
between(p,'    private void reveal(int i) {','    private void press(','''    private void reveal(int start) {
        depth = new int[mine.length];
        deepest = 1;
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        open[start] = true;
        opened++;
        depth[start] = 1;
        queue.add(start);
        while (!queue.isEmpty()) {
            int i = queue.poll();
            if (mine[i] || around(i) != 0) continue;
            for (int j = 0; j < mine.length; j++) {
                if (!near(i, j) || open[j] || flag[j]) continue;
                open[j] = true;
                opened++;
                depth[j] = depth[i] + 1;
                deepest = Math.max(deepest, depth[j]);
                queue.add(j);
            }
        }
        if (mine[start]) over = true;
        animate(160 + deepest * 55);
    }

''')
edit(p,'            else if (open[i] && around(i) > 0) p.write("" + around(i), x + s / 2, y + s / 2, s * .55f, PALETTE[(around(i)) % 8]);\n','''            else if (open[i] && around(i) > 0) p.write("" + around(i), x + s / 2, y + s / 2, s * .55f, PALETTE[(around(i)) % 8]);
            if (t < 1 && depth != null && depth[i] > 0) {
                float gone = Math.max(0, Math.min(1, t * (deepest + 3) - depth[i] + 1) / 1f);
                float side = (s - 2) * (1 - gone);
                if (side > 0) p.rect(x + (s - side) / 2, y + (s - side) / 2, side, side, side * .15f, p.line());
            }
''')

p='src/Nonogram.java'
edit(p,'n = new int[]{5, 10, 12}[level];','n = Math.min(10, new int[]{5, 7, 10}[level] + (stage - 1) / 2);')
edit(p,'private int margin() { return n == 5 ? 2 : 4; }','',0) if 'int margin()' in open(p).read() else None

p='src/Tetris.java'
edit(p,'    int kind, next, px, py, points, lines;\n','''    int kind, next, px, py, points, lines;
    private transient int[] before;
''')
edit(p,'        int cleared = 0;\n','        int[] filled = board.clone();\n        int cleared = 0;\n')
edit(p,'        lines += cleared;\n','''        lines += cleared;
        if (cleared > 0) {
            before = filled;
            animate(280);
        }
''')
between(p,'        for (int i = 0; i < 200; i++) if (board[i] != 0)','    private void block(','''        boolean clearing = t < 1 && before != null;
        int[] shownBoard = clearing ? before : board;
        for (int r = 0; r < 20; r++) {
            boolean full = clearing;
            for (int c = 0; c < 10; c++) full &= shownBoard[r * 10 + c] != 0;
            for (int c = 0; c < 10; c++) {
                int v = shownBoard[r * 10 + c];
                if (v == 0) continue;
                float side = full ? s * (1 - ease()) : s;
                if (side > 2) block(p, g.x(c) + (s - side) / 2, g.y(r) + (s - side) / 2, side, v - 1);
                if (full && t < .35f) p.rect(g.x(c), g.y(r), s, s, 0, 0x99FFFFFF);
            }
        }
        if (!over && !clearing) {
            for (int v : piece) if (py + v / 4 >= 0) block(p, g.x(px + v % 4), g.y(py + v / 4), s, kind);
        }
    }

''')
edit(p,'Grid g = new Grid(w * .78f, h, 10, 20);','Grid g = new Grid(w, h, 10, 20);')

p='src/Blocks.java'
edit(p,'    transient int chosen = -1, ghost = -1;\n','    transient int chosen = -1, ghost = -1;\n    private transient int[] burst;\n')
edit(p,'        for (int i = 0; i < 64; i++) if (gone[i]) board[i] = 0;\n','''        int[] cleared = new int[64];
        boolean any = false;
        for (int i = 0; i < 64; i++) {
            if (!gone[i]) continue;
            cleared[i] = board[i];
            board[i] = 0;
            any = true;
        }
        if (any) {
            burst = cleared;
            animate(320);
        }
''')
edit(p,'        if (chosen >= 0 && ghost >= 0','''        if (t < 1 && burst != null) {
            for (int i = 0; i < 64; i++) {
                if (burst[i] == 0) continue;
                float side = (s - 2) * (1 - ease());
                p.rect(g.x(i % 8) + (s - side) / 2, g.y(i / 8) + (s - side) / 2, side, side, side * .3f, PALETTE[burst[i] - 1]);
            }
        }
        if (chosen >= 0 && ghost >= 0''')

p='src/Match.java'
edit(p,'    int moves = 22, points;\n','    int timeLeft, points;\n')
edit(p,'    void start() { fill(); }\n','''    void start() {
        timeLeft = new int[]{75000, 60000, 50000}[level];
        fill();
    }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return 100; }

    void tick() {
        if (over) return;
        timeLeft = Math.max(0, timeLeft - 100);
        if (timeLeft == 0) over = true;
    }
''')
edit(p,'        moves--;\n','')
edit(p,'                    points += 10 * chain;\n','''                    points += 10 * chain;
                    timeLeft = Math.min(90000, timeLeft + Math.max(80, 320 - points / 15));
''')
edit(p,'        else if (moves == 0) over = true;\n        else if','        else if')
edit(p,'return (won ? "You win! " : over ? "Out of moves. " : "") + "Score " + points + " / " + target() + " · Moves " + moves;','return (won ? "You win! " : over ? "Time is up. " : "") + "Score " + points + " / " + target() + " · " + (timeLeft + 999) / 1000 + "s";')
edit(p,'Reach the target score before the moves run out. Chains score more.','Reach the target score before time runs out. Matches add time, but less as your score climbs. Chains score more.')
edit(p,'        for (int i = 0; i < 64; i++) {\n            float x = g.x(i % 8) + s / 2','''        p.rect(g.x(0), g.y(8) + 4, s * 8 * Math.min(1, timeLeft / 90000f), 10, 5, timeLeft < 10000 ? p.danger() : p.accent());
        for (int i = 0; i < 64; i++) {
            float x = g.x(i % 8) + s / 2''')
edit(p,'Grid g = new Grid(w, h, 8, 8);\n        float s = g.cell, u = 0;','Grid g = new Grid(w, h - 20, 8, 8);\n        float s = g.cell, u = 0;')
edit(p,'int at = new Grid(w, h, 8, 8).at(x, y);','int at = new Grid(w, h - 20, 8, 8).at(x, y);')
edit(p,'int a = new Grid(w, h, 8, 8).at(x1, y1);','int a = new Grid(w, h - 20, 8, 8).at(x1, y1);')

p='src/Fill.java'
edit(p,'new ArrayList<>(route(n, random));','new ArrayList<>(route(n, random, n * n * 40));')
edit(p,'static ArrayList<Integer> route(int n, Random random) {','static ArrayList<Integer> route(int n, Random random, int shuffles) {')
edit(p,'i < n * n * 40; i++','i < shuffles; i++')

p='src/Connect.java'
between(p,'    void start() {','    private int endpoint(','''    void start() {
        n = new int[]{5, 6, 7}[level];
        List<List<Integer>> parts;
        do parts = split(Fill.route(n, random, n * 4));
        while (parts == null);
        for (List<Integer> part : parts) {
            answer.add(new ArrayList<>(part));
            paths.add(new ArrayList<>());
        }
    }

    private boolean beside(int a, int b) { return Math.abs(a / n - b / n) + Math.abs(a % n - b % n) == 1; }

    private List<List<Integer>> split(List<Integer> route) {
        List<List<Integer>> parts = new ArrayList<>();
        List<Integer> part = new ArrayList<>();
        int limit = 3 + random.nextInt(n);
        for (int cell : route) {
            boolean touches = false;
            for (int i = 0; i < part.size() - 1; i++) touches |= beside(part.get(i), cell);
            if (touches || part.size() >= limit && part.size() >= 3) {
                if (part.size() < 3) return null;
                parts.add(part);
                part = new ArrayList<>();
                limit = 3 + random.nextInt(n);
            }
            part.add(cell);
        }
        if (part.size() < 3) return null;
        parts.add(part);
        return parts.size() <= PALETTE.length ? parts : null;
    }

''')

p='src/Pointers.java'
edit(p,'cols = new int[]{7, 9, 11}[level];\n        rows = new int[]{9, 12, 15}[level];','cols = new int[]{9, 11, 13}[level];\n        rows = new int[]{12, 15, 18}[level];')
edit(p,'attempt < cols * rows * 60','attempt < cols * rows * 90')
edit(p,'            int want = 2 + random.nextInt(5);\n','            int want = 4 + random.nextInt(7 + level * 4);\n            int heading = (dir + 2) % 4;\n')
edit(p,'                int cell = next(body.get(body.size() - 1), random.nextInt(4));\n                if (cell < 0 || used[cell] || ray.contains(cell) || body.contains(cell)) break;\n                body.add(cell);','''                int tip = body.get(body.size() - 1), cell = -1;
                int first = random.nextInt(100) < 55 ? heading : random.nextInt(4);
                for (int k = 0; k < 5 && cell < 0; k++) {
                    int way = k == 0 ? first : k - 1;
                    int option = next(tip, way);
                    if (option < 0 || used[option] || ray.contains(option) || body.contains(option)) continue;
                    cell = option;
                    heading = way;
                }
                if (cell < 0) break;
                body.add(cell);''')
