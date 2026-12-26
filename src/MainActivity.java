package com.butterflugel.gamepack;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ArrayDeque<byte[]> past = new ArrayDeque<>();
    private SharedPreferences prefs;
    private int bg, surface, line, text, muted, accent, danger, themeMode, index = -1, paneSide;
    private boolean dark, paused, resumed, counted;
    private Game game, pondering;
    private FrameLayout screens, scrim;
    private ScrollView pane;
    private TextView status;
    private LinearLayout actions;
    private Board board;

    private final Runnable clock = new Runnable() {
        public void run() {
            if (game == null || game.tickMillis() == 0) return;
            if (resumed && !paused && pane == null && !game.over) {
                game.tick();
                refresh();
            }
            handler.postDelayed(this, game.tickMillis());
        }
    };

    protected void onCreate(Bundle state) {
        prefs = getSharedPreferences("games", MODE_PRIVATE);
        themeMode = prefs.getInt("themeMode", 0);
        dark = resolveDark(getResources().getConfiguration());
        setTheme(dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);
        bg = dark ? 0xFF0F1116 : 0xFFF4F6F9;
        surface = dark ? 0xFF161922 : 0xFFFFFFFF;
        line = dark ? 0xFF272C38 : 0xFFD7DCE6;
        text = dark ? 0xFFE7E9F0 : 0xFF171A21;
        muted = dark ? 0xFF8F97AB : 0xFF667085;
        accent = dark ? 0xFF1098AD : 0xFF0B7285;
        danger = dark ? 0xFFF47067 : 0xFFD92D20;
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(surface);
        if (!dark) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        buildFrame();
        int saved = state == null ? -1 : state.getInt("index", -1);
        if (saved >= 0) open(saved);
        else showHome();
        if (state != null && state.getBoolean("pane")) openPane(state.getInt("side"));
    }

    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("index", index);
        out.putBoolean("pane", pane != null);
        out.putInt("side", paneSide);
    }

    protected void onResume() {
        super.onResume();
        resumed = true;
        ponder();
    }

    protected void onPause() {
        resumed = false;
        if (game != null && game.tickMillis() > 0) paused = true;
        save();
        refresh();
        super.onPause();
    }

    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        worker.shutdown();
        super.onDestroy();
    }

    public void onBackPressed() {
        if (pane != null) closePane();
        else if (game != null) showHome();
        else super.onBackPressed();
    }

    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (resolveDark(c) != dark) recreate();
    }

    private boolean resolveDark(Configuration c) {
        if (themeMode != 0) return themeMode == 2;
        return (c.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private void buildFrame() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(bg);
        LinearLayout main = column();
        LinearLayout title = new LinearLayout(this);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setBackgroundColor(Color.BLACK);
        title.setPadding(dp(16), 0, dp(16), 0);
        TextView brand = plain("Game Pack", 15, Color.WHITE);
        brand.setTypeface(null, Typeface.BOLD);
        title.addView(brand, weighted());
        title.addView(plain("v" + Version.NAME, 12, 0xFF9AA3B2));
        main.addView(title, new LinearLayout.LayoutParams(-1, dp(42)));
        screens = new FrameLayout(this);
        main.addView(screens, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(main);
        scrim = new FrameLayout(this);
        scrim.setBackgroundColor(0x66000000);
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(v -> closePane());
        root.addView(scrim);
        setContentView(root);
    }

    private LinearLayout toolbar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(surface);
        bar.setPadding(dp(4), dp(4), dp(4), dp(4));
        return bar;
    }

    private int[] colors() { return new int[]{text, muted, line, accent, surface, bg, danger}; }

    private void showHome() {
        closePane();
        save();
        handler.removeCallbacks(clock);
        game = null;
        index = -1;
        LinearLayout home = column();
        LinearLayout bar = toolbar();
        bar.addView(button("panelLeft", "Settings", v -> openPane(Gravity.LEFT)), square(44));
        TextView label = plain("Games", 15, text);
        label.setPadding(dp(8), 0, 0, 0);
        bar.addView(label, weighted());
        home.addView(bar);
        LinearLayout list = column();
        list.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout row = null;
        for (int i = 0; i < Game.IDS.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                list.addView(row);
            }
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, dp(128), 1);
            place.setMargins(dp(4), dp(4), dp(4), dp(4));
            row.addView(card(i), place);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        home.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        screens.removeAllViews();
        screens.addView(home);
    }

    private View card(final int at) {
        LinearLayout card = column();
        card.setGravity(Gravity.CENTER);
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(surface);
        fill.setStroke(dp(1), line);
        fill.setCornerRadius(dp(12));
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor()), fill, null));
        card.addView(new Glyph(this, at), square(52));
        TextView name = plain(Game.NAMES[at], 15, text);
        name.setTypeface(null, Typeface.BOLD);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(6), 0, 0);
        card.addView(name);
        TextView stat = plain(stat(Game.IDS[at]), 12, muted);
        stat.setGravity(Gravity.CENTER);
        card.addView(stat);
        card.setOnClickListener(v -> open(at));
        return card;
    }

    private String stat(String id) {
        int level = prefs.getInt("level_" + id, 0);
        String best = id.equals("tetris") || id.equals("breakout") || id.equals("match") ? "Best " + prefs.getInt("best_" + id + level, 0)
                : "Wins " + prefs.getInt("wins_" + id + level, 0);
        return new String[]{"Easy", "Medium", "Hard"}[level] + " · " + best;
    }

    private File file() { return new File(getFilesDir(), "save_" + Game.IDS[index]); }

    private void open(int at) {
        closePane();
        index = at;
        Game loaded = null;
        try {
            loaded = Game.unpack(new AtomicFile(file()).readFully());
        } catch (Exception ignored) {}
        past.clear();
        game = loaded != null ? loaded : Game.create(Game.IDS[at], prefs.getInt("level_" + Game.IDS[at], 0));
        counted = game.over;
        paused = loaded != null && game.tickMillis() > 0;
        buildGame();
        start();
    }

    private void fresh() {
        past.clear();
        game = Game.create(Game.IDS[index], prefs.getInt("level_" + Game.IDS[index], 0));
        counted = false;
        paused = false;
        buildActions();
        start();
        save();
    }

    private void start() {
        handler.removeCallbacks(clock);
        if (game.tickMillis() > 0) handler.postDelayed(clock, game.tickMillis());
        refresh();
        ponder();
    }

    private void buildGame() {
        LinearLayout page = column();
        LinearLayout bar = toolbar();
        bar.addView(button("back", "Back to games", v -> showHome()), square(44));
        TextView name = plain(Game.NAMES[index], 15, text);
        name.setPadding(dp(8), 0, 0, 0);
        bar.addView(name, weighted());
        if (game.undoable()) bar.addView(button("undo", "Undo", v -> undo()), square(44));
        bar.addView(button("plus", "New game", v -> askNew()), square(44));
        bar.addView(button("panelRight", "Game options", v -> openPane(Gravity.RIGHT)), square(44));
        page.addView(bar);
        status = plain("", 14, muted);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(12), dp(10), dp(12), dp(10));
        page.addView(status);
        board = new Board(this);
        LinearLayout.LayoutParams area = new LinearLayout.LayoutParams(-1, 0, 1);
        area.setMargins(dp(8), 0, dp(8), dp(8));
        page.addView(board, area);
        actions = column();
        actions.setPadding(dp(8), 0, dp(8), dp(8));
        page.addView(actions);
        screens.removeAllViews();
        screens.addView(page);
        buildActions();
    }

    private void buildActions() {
        actions.removeAllViews();
        String[] names = game.actions();
        int per = names.length > 6 ? 6 : names.length;
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (i % per == 0) {
                row = new LinearLayout(this);
                actions.addView(row);
            }
            final int at = i;
            TextView key = plain(names[i], 15, text);
            key.setGravity(Gravity.CENTER);
            key.setOnClickListener(v -> {
                if (paused) paused = false;
                byte[] before = game.pack();
                game.action(at);
                after(before);
            });
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, dp(48), 1);
            place.setMargins(dp(3), dp(3), dp(3), dp(3));
            row.addView(key, place);
        }
    }

    private void refresh() {
        if (game == null || status == null) return;
        status.setText(paused && !game.over ? "Paused · touch to resume" : game.status());
        int at = 0;
        for (int r = 0; r < actions.getChildCount(); r++) {
            LinearLayout row = (LinearLayout) actions.getChildAt(r);
            for (int i = 0; i < row.getChildCount(); i++, at++) {
                TextView key = (TextView) row.getChildAt(i);
                boolean on = at == game.selectedAction();
                GradientDrawable fill = new GradientDrawable();
                fill.setColor(on ? accent : surface);
                fill.setStroke(dp(1), line);
                fill.setCornerRadius(dp(8));
                key.setTextColor(on ? Color.WHITE : text);
                key.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor()), fill, null));
            }
        }
        board.invalidate();
    }

    private void after(byte[] before) {
        if (game.undoable() && !Arrays.equals(before, game.pack())) {
            past.push(before);
            if (past.size() > 60) past.removeLast();
        }
        record();
        refresh();
        ponder();
    }

    private void record() {
        if (!game.over || counted) return;
        counted = true;
        String key = Game.IDS[index] + game.level;
        SharedPreferences.Editor edit = prefs.edit();
        if (game.won) edit.putInt("wins_" + key, prefs.getInt("wins_" + key, 0) + 1);
        if (game.score() > prefs.getInt("best_" + key, 0)) edit.putInt("best_" + key, game.score());
        edit.apply();
        save();
    }

    private void undo() {
        if (past.isEmpty() || game.won || game.thinking()) return;
        int mode = game.selectedAction();
        Game previous = Game.unpack(past.pop());
        if (previous == null) return;
        game = previous;
        counted = game.over;
        if (mode >= 0) game.action(mode);
        refresh();
    }

    private void ponder() {
        if (game == null || !game.thinking() || pondering == game || worker.isShutdown()) return;
        final Game asked = game;
        final Game copy = Game.unpack(asked.pack());
        if (copy == null) return;
        pondering = asked;
        worker.execute(() -> {
            copy.think();
            handler.post(() -> {
                pondering = null;
                if (isDestroyed()) return;
                if (game == asked) {
                    game = copy;
                    record();
                    save();
                    refresh();
                } else ponder();
            });
        });
    }

    private void save() {
        if (game == null || index < 0) return;
        AtomicFile target = new AtomicFile(file());
        FileOutputStream out = null;
        try {
            out = target.startWrite();
            out.write(game.pack());
            target.finishWrite(out);
        } catch (Exception e) {
            if (out != null) target.failWrite(out);
        }
    }

    private void askNew() {
        if (game.over) {
            fresh();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("New game")
                .setMessage("Leave this game and start a new one?")
                .setPositiveButton("Start", (d, w) -> fresh())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openPane(int side) {
        scrim.removeAllViews();
        paneSide = side;
        pane = new ScrollView(this);
        pane.setBackgroundColor(surface);
        pane.setClickable(true);
        LinearLayout body = column();
        body.setPadding(dp(20), dp(16), dp(20), dp(24));
        pane.addView(body);
        TextView head = plain(side == Gravity.LEFT ? "Game Pack" : Game.NAMES[index], 16, text);
        head.setTypeface(null, Typeface.BOLD);
        body.addView(head);
        if (side == Gravity.LEFT) {
            section(body, "SETTINGS");
            choice(body, "Theme", new String[]{"System", "Day", "Night"}, themeMode, at -> {
                themeMode = at;
                prefs.edit().putInt("themeMode", at).apply();
                if (resolveDark(getResources().getConfiguration()) != dark) recreate();
            });
        } else {
            section(body, "GAME");
            choice(body, "Difficulty", new String[]{"Easy", "Medium", "Hard"}, prefs.getInt("level_" + Game.IDS[index], 0), at -> {
                prefs.edit().putInt("level_" + Game.IDS[index], at).apply();
            });
            TextView note = plain("Difficulty applies to the next new game.", 12, muted);
            body.addView(note);
            TextView go = plain("Start new game", 15, text);
            go.setGravity(Gravity.CENTER_VERTICAL);
            go.setMinimumHeight(dp(48));
            go.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor()), null, new ColorDrawable(Color.WHITE)));
            go.setOnClickListener(v -> {
                closePane();
                askNew();
            });
            body.addView(go);
            section(body, "HOW TO PLAY");
            body.addView(plain(game.help(), 14, text));
        }
        scrim.addView(pane, new FrameLayout.LayoutParams(dp(300), -1, side));
        scrim.setVisibility(View.VISIBLE);
        pane.setTranslationX(side == Gravity.LEFT ? -dp(300) : dp(300));
        pane.animate().translationX(0).setDuration(200).start();
    }

    private void closePane() {
        if (pane == null) return;
        final ScrollView closing = pane;
        pane = null;
        closing.animate().translationX(paneSide == Gravity.LEFT ? -dp(300) : dp(300)).setDuration(180)
                .withEndAction(() -> {
                    scrim.removeView(closing);
                    if (pane == null) scrim.setVisibility(View.GONE);
                }).start();
    }

    private void section(LinearLayout body, String name) {
        TextView t = plain(name, 11, muted);
        t.setTypeface(null, Typeface.BOLD);
        t.setLetterSpacing(0.08f);
        t.setPadding(0, dp(22), 0, dp(6));
        body.addView(t);
    }

    private void choice(LinearLayout body, String name, String[] names, int selected, java.util.function.IntConsumer picked) {
        TextView heading = plain(name, 15, text);
        heading.setPadding(0, dp(16), 0, dp(4));
        body.addView(heading);
        body.addView(new Steps(this, names, selected, accent, line, text, muted, picked), new LinearLayout.LayoutParams(-1, dp(58)));
    }

    private final class Board extends View {
        private final CanvasPen pen = new CanvasPen(colors());
        private final int slop;
        private float downX, downY;
        private boolean dragged, held;
        private byte[] before;
        private final Runnable hold = () -> {
            held = true;
            game.hold(downX, downY, getWidth(), getHeight());
            after(before);
        };

        Board(Context c) {
            super(c);
            slop = ViewConfiguration.get(c).getScaledTouchSlop() * 2;
        }

        protected void onDraw(Canvas canvas) {
            if (game == null) return;
            pen.canvas = canvas;
            game.draw(pen, getWidth(), getHeight());
        }

        public boolean onTouchEvent(MotionEvent e) {
            if (game == null) return false;
            float x = e.getX(), y = e.getY(), w = getWidth(), h = getHeight();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    paused = false;
                    downX = x;
                    downY = y;
                    dragged = held = false;
                    before = game.pack();
                    handler.postDelayed(hold, ViewConfiguration.getLongPressTimeout());
                    refresh();
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (!dragged && Math.hypot(x - downX, y - downY) > slop) {
                        dragged = true;
                        handler.removeCallbacks(hold);
                        game.move(downX, downY, w, h);
                    }
                    if (dragged) {
                        game.move(x, y, w, h);
                        refresh();
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    handler.removeCallbacks(hold);
                    if (held) break;
                    if (dragged) game.swipe(downX, downY, x, y, w, h);
                    else game.tap(x, y, w, h);
                    after(before);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(hold);
                    break;
                default:
                    break;
            }
            return true;
        }
    }

    private final class Glyph extends View {
        private final int at;
        private final CanvasPen pen = new CanvasPen(colors());

        Glyph(Context c, int at) {
            super(c);
            this.at = at;
        }

        protected void onDraw(Canvas canvas) {
            pen.canvas = canvas;
            float s = getWidth() / 10f;
            String[] marks = {"9", "✱", "♞\uFE0E", "", "中", "♠\uFE0E", "", "", "", "", "", ""};
            if (!marks[at].isEmpty()) {
                pen.rect(0, 0, s * 10, s * 10, s * 2, line);
                pen.write(marks[at], s * 5, s * 5, s * 6.5f, text);
            } else if (at == 3 || at == 11) {
                for (int i = 0; i < 4; i++) Shapes.draw(pen, at == 3 ? i : i / 3 + 2, s * (2.5f + i % 2 * 5), s * (2.5f + i / 2 * 5), s * 2);
            } else if (at == 6) {
                for (int i = 0; i < 3; i++) {
                    pen.rect(s * (.8f + i * 3.2f), s, s * 2, s * 8, s, line);
                    pen.rect(s * (1.1f + i * 3.2f), s * (3 + i), s * 1.4f, s * (5.7f - i), s * .7f, Game.PALETTE[i]);
                }
            } else if (at == 7) {
                for (int i = 0; i < 6; i++) pen.rect(s * (.5f + i % 3 * 3.1f), s * (1 + i / 3 * 1.8f), s * 2.8f, s * 1.4f, s * .3f, Game.PALETTE[i / 3]);
                pen.circle(s * 5, s * 6.3f, s * .8f, text);
                pen.rect(s * 2.5f, s * 8.3f, s * 5, s, s * .5f, accent);
            } else if (at == 10) {
                pen.line(s * 2, s * 2, s * 8, s * 2, s * 1.4f, accent);
                pen.line(s * 8, s * 2, s * 8, s * 5, s * 1.4f, accent);
                pen.line(s * 8, s * 5, s * 2, s * 5, s * 1.4f, accent);
                pen.line(s * 2, s * 5, s * 2, s * 8, s * 1.4f, accent);
                pen.line(s * 2, s * 8, s * 7, s * 8, s * 1.4f, accent);
            } else {
                int[] cells = at == 8 ? new int[]{0, 2, 4, 6, 8} : new int[]{3, 4, 5, 7};
                for (int i = 0; i < 9; i++) pen.rect(s * (.5f + i % 3 * 3), s * (.5f + i / 3 * 3), s * 2.8f, s * 2.8f, s * .4f, line);
                for (int i : cells) pen.rect(s * (.5f + i % 3 * 3), s * (.5f + i / 3 * 3), s * 2.8f, s * 2.8f, s * .4f, at == 8 ? accent : Game.PALETTE[4]);
            }
        }
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private int rippleColor() { return (text & 0x00FFFFFF) | 0x1E000000; }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams weighted() { return new LinearLayout.LayoutParams(0, -2, 1); }

    private LinearLayout.LayoutParams square(int size) { return new LinearLayout.LayoutParams(dp(size), dp(size)); }

    private TextView plain(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private Icon button(String name, String description, View.OnClickListener click) {
        Icon i = new Icon(this, name, text);
        i.setContentDescription(description);
        Drawable mask = new ColorDrawable(Color.WHITE);
        i.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor()), null, mask));
        i.setOnClickListener(click);
        return i;
    }
}
