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
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import android.view.Choreographer;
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
    private static final String ENDLESS = " match tetris blocks snake twenty flappy tower echo invaders merge fruit bowling run count ";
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
    private TextView busy;
    private int ticket;
    private boolean loading;
    private long lastFrame, pending;
    private String drawn = "";
    private TextView hintKey;
    private ToneGenerator sound;
    private int homeScroll;
    private ScrollView homeList;

    private final Choreographer.FrameCallback clock = new Choreographer.FrameCallback() {
        public void doFrame(long now) {
            if (game == null || game.tickMillis() == 0) return;
            long step = game.tickMillis() <= 16 ? 16_666_667L : game.tickMillis() * 1_000_000L;
            if (resumed && !paused && !loading && pane == null && !game.over) {
                pending = lastFrame == 0 ? step : Math.min(pending + now - lastFrame, step * 4);
                boolean ticked = false;
                while (pending >= step - 2_000_000L && !game.over) {
                    game.tick();
                    pending -= step;
                    ticked = true;
                }
                if (ticked) {
                    record();
                    refresh();
                    beep();
                }
                lastFrame = now;
            } else lastFrame = 0;
            Choreographer.getInstance().postFrameCallback(this);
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
        homeScroll = state == null ? 0 : state.getInt("scroll");
        int saved = state == null ? -1 : state.getInt("index", -1);
        if (saved >= 0) open(saved);
        else showHome();
        if (state != null && state.getBoolean("pane")) openPane(state.getInt("side"));
    }

    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("index", index);
        out.putInt("scroll", game == null && homeList != null ? homeList.getScrollY() : homeScroll);
        out.putBoolean("pane", pane != null);
        out.putInt("side", paneSide);
    }

    protected void onResume() {
        super.onResume();
        resumed = true;
        ponder();
    }

    private void beep() {
        if (game == null || game.tone < 0) return;
        int[] notes = {ToneGenerator.TONE_DTMF_1, ToneGenerator.TONE_DTMF_3, ToneGenerator.TONE_DTMF_5,
                ToneGenerator.TONE_DTMF_7, ToneGenerator.TONE_DTMF_9, ToneGenerator.TONE_DTMF_D};
        try {
            if (sound == null) sound = new ToneGenerator(AudioManager.STREAM_MUSIC, 60);
            sound.startTone(notes[game.tone], 180);
        } catch (RuntimeException ignored) {}
        game.tone = -1;
    }

    protected void onPause() {
        resumed = false;
        if (game != null && game.waiting()) paused = true;
        save();
        refresh();
        super.onPause();
    }

    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        Choreographer.getInstance().removeFrameCallback(clock);
        worker.shutdown();
        if (sound != null) sound.release();
        super.onDestroy();
    }

    public void onBackPressed() {
        if (loading) {
            cancel();
            if (game != null && game.over) showHome();
        } else if (pane != null) closePane();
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
        cancel();
        save();
        Choreographer.getInstance().removeFrameCallback(clock);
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
            if (i % 3 == 0) {
                row = new LinearLayout(this);
                list.addView(row);
            }
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, dp(132), 1);
            place.setMargins(dp(4), dp(4), dp(4), dp(4));
            row.addView(card(i), place);
        }
        for (int i = Game.IDS.length; i % 3 != 0; i++) {
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, dp(132), 1);
            place.setMargins(dp(4), dp(4), dp(4), dp(4));
            row.addView(new View(this), place);
        }
        homeList = new ScrollView(this);
        homeList.addView(list);
        home.addView(homeList, new LinearLayout.LayoutParams(-1, 0, 1));
        screens.removeAllViews();
        screens.addView(home);
        final ScrollView shown = homeList;
        shown.post(() -> shown.scrollTo(0, homeScroll));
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
        TextView name = plain(Game.NAMES[at], 13, text);
        name.setSingleLine();
        name.setTypeface(null, Typeface.BOLD);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(6), 0, 0);
        card.addView(name);
        TextView stat = plain(stat(Game.IDS[at]), 11, muted);
        stat.setGravity(Gravity.CENTER);
        card.addView(stat);
        card.setOnClickListener(v -> open(at));
        return card;
    }

    private String stat(String id) {
        int level = prefs.getInt("level_" + id, 0);
        String progress = ENDLESS.contains(" " + id + " ") ? "Best " + prefs.getInt("best_" + id + level, 0)
                : "Level " + prefs.getInt("stage_" + id + level, 1);
        return progress + " · " + new String[]{"Easy", "Med", "Hard"}[level];
    }

    private void make(String id, java.util.function.Consumer<Game> ready) {
        final int level = prefs.getInt("level_" + id, 0), stage = prefs.getInt("stage_" + id + level, 1), wanted = ++ticket;
        loading = true;
        handler.postDelayed(() -> {
            if (wanted != ticket || !loading) return;
            busy = plain("Preparing…", 16, text);
            busy.setGravity(Gravity.CENTER);
            busy.setBackgroundColor(bg);
            busy.setClickable(true);
            screens.addView(busy);
        }, 200);
        worker.execute(() -> {
            Game made = Game.create(id, level, stage);
            handler.post(() -> {
                if (wanted != ticket || isDestroyed()) return;
                cancel();
                ready.accept(made);
            });
        });
    }

    private void cancel() {
        ticket++;
        loading = false;
        if (busy != null) screens.removeView(busy);
        busy = null;
    }

    private File file() { return new File(getFilesDir(), "save_" + Game.IDS[index]); }

    private void open(int at) {
        closePane();
        cancel();
        if (homeList != null) homeScroll = homeList.getScrollY();
        Game loaded = null;
        try {
            loaded = Game.unpack(new AtomicFile(new File(getFilesDir(), "save_" + Game.IDS[at])).readFully());
        } catch (Exception ignored) {}
        if (loaded != null && !loaded.over) enter(at, loaded);
        else make(Game.IDS[at], made -> enter(at, made));
    }

    private void enter(int at, Game ready) {
        homeList = null;
        index = at;
        past.clear();
        game = ready;
        counted = false;
        paused = game.waiting();
        buildGame();
        start();
    }

    private void fresh() {
        make(Game.IDS[index], made -> {
            past.clear();
            game = made;
            counted = false;
            paused = game.waiting();
            buildActions();
            start();
            save();
        });
    }

    private void start() {
        Choreographer.getInstance().removeFrameCallback(clock);
        lastFrame = pending = 0;
        drawn = "";
        if (game.tickMillis() > 0) Choreographer.getInstance().postFrameCallback(clock);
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
        hintKey = null;
        if (game.hintable()) {
            hintKey = plain("", 13, accent);
            hintKey.setTypeface(null, Typeface.BOLD);
            hintKey.setGravity(Gravity.CENTER);
            hintKey.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor()), null, new ColorDrawable(Color.WHITE)));
            hintKey.setOnClickListener(v -> {
                if (game.over || game.thinking() || game.hints <= 0) return;
                paused = false;
                byte[] before = game.pack();
                game.useHint();
                after(before);
                save();
            });
            bar.addView(hintKey, new LinearLayout.LayoutParams(dp(64), dp(44)));
        }
        if (game.undoable()) bar.addView(button("undo", "Undo", v -> undo()), square(44));
        bar.addView(button("plus", "New game", v -> askNew()), square(44));
        bar.addView(button("panelRight", "Game options", v -> openPane(Gravity.RIGHT)), square(44));
        page.addView(bar);
        status = plain("", 14, muted);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(12), dp(8), dp(12), dp(8));
        page.setOnClickListener(v -> {
            game.deselect();
            refresh();
        });
        page.addView(status);
        board = new Board(this);
        LinearLayout.LayoutParams area = new LinearLayout.LayoutParams(-1, 0, 1);
        area.setMargins(dp(3), 0, dp(3), dp(3));
        page.addView(board, area);
        actions = column();
        actions.setPadding(dp(4), 0, dp(4), dp(4));
        page.addView(actions);
        screens.removeAllViews();
        screens.addView(page);
        buildActions();
    }

    private void buildActions() {
        actions.removeAllViews();
        drawn = "";
        String[] names = game.actions(), icons = game.icons();
        int per = names.length > 20 ? 7 : names.length > 6 ? 6 : names.length;
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (i % per == 0) {
                row = new LinearLayout(this);
                actions.addView(row);
            }
            final int at = i;
            View key;
            if (icons != null) {
                Icon icon = new Icon(this, icons[i], text);
                icon.setContentDescription(names[i]);
                key = icon;
            } else {
                TextView label = plain(names[i], 15, text);
                label.setGravity(Gravity.CENTER);
                key = label;
            }
            key.setOnClickListener(v -> {
                if (paused) paused = false;
                byte[] before = game.pack();
                game.action(at);
                after(before);
            });
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, dp(names.length > 20 ? 42 : 48), 1);
            place.setMargins(dp(2), dp(2), dp(2), dp(2));
            row.addView(key, place);
        }
        for (int i = names.length; per > 0 && i % per != 0; i++) {
            row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        }
    }

    private void refresh() {
        if (game == null || status == null) return;
        final String line1 = paused && !game.over ? "Touch to play"
                : (game.endless() ? "" : "Level " + game.stage + " · ") + game.status()
                + (game.endless() ? " · Best " + Math.max(game.score(), prefs.getInt("best_" + Game.IDS[index] + game.level, 0)) : "")
                + (game.over ? game.won ? " · Next level…" : " · Restarting…" : "");
        if (!line1.contentEquals(status.getText())) status.setText(line1);
        if (hintKey != null) {
            String label = "Hint " + game.hints;
            if (!label.contentEquals(hintKey.getText())) hintKey.setText(label);
            hintKey.setAlpha(game.hints > 0 ? 1f : .35f);
        }
        String[] names = game.actions();
        StringBuilder state = new StringBuilder().append(game.selectedAction());
        for (int i = 0; i < names.length; i++) state.append(names[i]).append(game.enabled(i));
        board.invalidate();
        if (state.toString().equals(drawn)) return;
        drawn = state.toString();
        int at = 0;
        for (int r = 0; r < actions.getChildCount(); r++) {
            LinearLayout row = (LinearLayout) actions.getChildAt(r);
            for (int i = 0; i < row.getChildCount() && at < names.length; i++, at++) {
                View key = row.getChildAt(i);
                boolean on = at == game.selectedAction(), usable = game.enabled(at);
                GradientDrawable fill = new GradientDrawable();
                fill.setColor(on ? accent : surface);
                fill.setStroke(dp(1), line);
                fill.setCornerRadius(dp(8));
                if (key instanceof TextView) {
                    ((TextView) key).setText(names[at]);
                    ((TextView) key).setTextColor(on ? Color.WHITE : text);
                }
                key.setEnabled(usable);
                key.setAlpha(usable ? 1f : .3f);
                key.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor()), fill, null));
            }
        }
    }

    private void after(byte[] before) {
        if (game.undoable() && !Arrays.equals(before, game.pack())) {
            past.push(before);
            if (past.size() > 60) past.removeLast();
        }
        record();
        refresh();
        beep();
        ponder();
    }

    private void record() {
        if (!game.over || counted) return;
        counted = true;
        final Game finished = game;
        String key = Game.IDS[index] + game.level;
        if (game.won) prefs.edit().putInt("stage_" + key, game.stage + 1).apply();
        if (game.endless() && game.score() > prefs.getInt("best_" + key, 0)) prefs.edit().putInt("best_" + key, game.score()).apply();
        save();
        handler.postDelayed(() -> {
            if (game == finished && !isDestroyed()) advance();
        }, 2200);
    }

    private void advance() {
        final Game finished = game;
        make(Game.IDS[index], made -> {
            past.clear();
            game = made;
            if (finished.won) game.carry(finished);
            counted = false;
            paused = game.waiting();
            buildActions();
            start();
            save();
        });
    }

    private void undo() {
        if (past.isEmpty() || game.over || game.thinking()) return;
        int mode = game.selectedAction();
        Game previous = Game.unpack(past.pop());
        if (previous == null) return;
        previous.hints = Math.min(previous.hints, game.hints);
        game = previous;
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
            section(body, "PROGRESS");
            body.addView(link("Reset all progress", danger, () ->
                    confirm("Reset all progress", "Every game goes back to level 1 and saved boards are erased.", () -> {
                        for (String id : Game.IDS) wipe(id);
                        closePane();
                        showHome();
                    })));
        } else {
            section(body, "GAME");
            choice(body, "Difficulty", new String[]{"Easy", "Medium", "Hard"}, prefs.getInt("level_" + Game.IDS[index], 0), at -> {
                prefs.edit().putInt("level_" + Game.IDS[index], at).apply();
            });
            TextView note = plain("Difficulty applies to the next new game.", 12, muted);
            body.addView(note);
            body.addView(link("Start new game", text, () -> {
                closePane();
                askNew();
            }));
            body.addView(link("Reset this game’s progress", danger, () ->
                    confirm("Reset progress", Game.NAMES[index] + " goes back to level 1 on every difficulty.", () -> {
                        wipe(Game.IDS[index]);
                        closePane();
                        fresh();
                    })));
            section(body, "HOW TO PLAY");
            body.addView(plain(game.help(), 14, text));
        }
        scrim.addView(pane, new FrameLayout.LayoutParams(dp(300), -1, side));
        scrim.setVisibility(View.VISIBLE);
        pane.setTranslationX(side == Gravity.LEFT ? -dp(300) : dp(300));
        pane.animate().translationX(0).setDuration(200).start();
    }

    private TextView link(String label, int color, Runnable action) {
        TextView t = plain(label, 15, color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinimumHeight(dp(48));
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor()), null, new ColorDrawable(Color.WHITE)));
        t.setOnClickListener(v -> action.run());
        return t;
    }

    private void confirm(String title, String message, Runnable action) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Reset", (d, w) -> action.run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void wipe(String id) {
        SharedPreferences.Editor edit = prefs.edit();
        for (int level = 0; level < 3; level++) {
            edit.remove("stage_" + id + level);
            edit.remove("best_" + id + level);
        }
        edit.apply();
        new AtomicFile(new File(getFilesDir(), "save_" + id)).delete();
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
            slop = ViewConfiguration.get(c).getScaledTouchSlop() * 3 / 2;
        }

        protected void onDraw(Canvas canvas) {
            if (game == null) return;
            pen.canvas = canvas;
            boolean moving = game.advance(android.os.SystemClock.uptimeMillis());
            canvas.clipRect(0, 0, getWidth(), getHeight());
            game.draw(pen, getWidth(), getHeight());
            if (moving) postInvalidateOnAnimation();
        }

        public boolean onTouchEvent(MotionEvent e) {
            if (game == null || loading) return false;
            float x = e.getX(), y = e.getY(), w = getWidth(), h = getHeight();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (game.over) {
                        game.deselect();
                        return false;
                    }
                    boolean resuming = paused && game.realtime();
                    paused = false;
                    if (resuming) {
                        refresh();
                        return false;
                    }
                    downX = x;
                    downY = y;
                    dragged = held = false;
                    before = game.pack();
                    game.press(x, y, w, h);
                    if (game.instant()) {
                        held = true;
                        game.tap(x, y, w, h);
                        after(before);
                        break;
                    }
                    if (game.holds()) handler.postDelayed(hold, ViewConfiguration.getLongPressTimeout());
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
                    if (held) {
                        game.release();
                        break;
                    }
                    if (dragged) game.swipe(downX, downY, x, y, w, h);
                    else game.tap(x, y, w, h);
                    game.release();
                    after(before);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(hold);
                    game.release();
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
            Glyphs.draw(pen, Game.IDS[at], getWidth());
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
