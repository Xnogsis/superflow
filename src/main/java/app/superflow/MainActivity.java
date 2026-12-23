package app.superflow;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class MainActivity extends Activity {
    private static final int MINT = 0xff4ae2bf;
    private static final int INK = 0xff101319;
    private static final String[] MODES = {"Easy", "Medium", "Hard"};
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Future<?> pending;
    private FrameLayout root;
    private SharedPreferences prefs;
    private Game game;
    private Board board;
    private View undo, next, hint;
    private int level, difficulty, size, pairs;
    private long seed;
    private String key;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("superflow", MODE_PRIVATE);
        root = new FrameLayout(this);
        root.setBackgroundColor(INK);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(dp(10) + insets.getSystemWindowInsetLeft(), dp(8) + insets.getSystemWindowInsetTop(),
                    dp(10) + insets.getSystemWindowInsetRight(), dp(8) + insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);
        level = prefs.getInt("level", 1);
        size = prefs.getInt("size", 5);
        pairs = Math.min(size, Math.max(size - 2, prefs.getInt("pairs", 5)));
        difficulty = prefs.getInt("mode", 0);
        seed = prefs.getLong("seed", 1);
        if (saved != null && saved.getBoolean("playing")) resume();
        else menu();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("playing", game != null);
        super.onSaveInstanceState(state);
    }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (game != null || pending != null) menu();
        else super.onBackPressed();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout layout(boolean vertical) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER);
        return box;
    }

    private TextView label(LinearLayout parent, String value, int size, int color) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, dp(4), 0, dp(4));
        parent.addView(text);
        return text;
    }

    private Button button(LinearLayout row, String title, boolean primary, Runnable action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(title);
        button.setTextSize(16);
        button.setPadding(dp(2), 0, dp(2), 0);
        button.setTextColor(primary ? INK : 0xffe7ebff);
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(15));
        background.setColor(primary ? MINT : 0xff262d38);
        button.setBackground(background);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(48), 1);
        params.setMargins(dp(3), dp(4), dp(3), dp(4));
        row.addView(button, params);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private void show(View screen) {
        root.removeAllViews();
        root.addView(screen);
        screen.setAlpha(0);
        screen.setTranslationY(dp(12));
        screen.animate().translationY(0).alpha(1).setDuration(230).start();
    }

    private void menu() {
        if (pending != null) pending.cancel(true);
        pending = null;
        game = null;
        board = null;
        LinearLayout home = layout(true);
        home.setPadding(dp(22), dp(16), dp(22), dp(16));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.icon);
        home.addView(logo, dp(136), dp(136));
        logo.setRotation(-18);
        logo.animate().rotation(0).setDuration(450).start();
        TextView name = label(home, "Superflow", 44, 0xfff0f3f8);
        name.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
        name.setLetterSpacing(-.045f);
        name.setPadding(0, 0, 0, dp(34));
        LinearLayout primary = layout(false);
        home.addView(primary);
        boolean advance = prefs.getBoolean("complete", false) && level > 0 && level < 60;
        String title = level > 0 ? "Play   ·   " + (advance ? level + 1 : level) : "Continue";
        button(primary, title, true, () -> {
            if (advance) campaign(level + 1);
            else resume();
        });
        LinearLayout modes = layout(false);
        home.addView(modes);
        button(modes, "Levels", false, this::levels);
        button(modes, "Daily", false, () -> play(-1, 8, 6, 2, LocalDate.now().toEpochDay()));
        LinearLayout create = layout(false);
        home.addView(create);
        button(create, "Create puzzle", false, this::custom);
        if (level == 0) label(home, size + " × " + size + "   ·   " + MODES[difficulty] + "   ·   " + seed, 13, 0xff9eacbe);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(home);
        show(scroll);
    }

    private void resume() {
        if (level > 0) campaign(level);
        else play(level, size, pairs, difficulty, seed);
    }

    private void play(int number, int width, int colors, int mode, long code) {
        LinearLayout loading = layout(true);
        loading.addView(new ProgressBar(this), dp(42), dp(42));
        show(loading);
        pending = worker.submit(() -> {
            Puzzle puzzle = new Puzzle(width, colors, mode, code);
            runOnUiThread(() -> {
                if (isDestroyed() || loading.getParent() != root) return;
                pending = null;
                level = number;
                difficulty = mode;
                seed = code;
                size = width;
                pairs = colors;
                key = "v2/" + number + "/" + width + "/" + colors + "/" + mode + "/" + code;
                game = new Game(puzzle);
                restore();
                prefs.edit().putInt("level", number).putInt("size", width).putInt("pairs", colors)
                        .putInt("mode", mode).putLong("seed", code).apply();
                displayBoard();
            });
        });
    }

    private ImageButton tool(LinearLayout bar, int drawable, String title, Runnable action) {
        ImageButton icon = new ImageButton(this);
        icon.setImageResource(drawable);
        icon.setBackgroundResource(android.R.color.transparent);
        icon.setContentDescription(title);
        icon.setOnClickListener(view -> action.run());
        bar.addView(icon, dp(56), dp(56));
        return icon;
    }

    private void displayBoard() {
        boolean wide = getResources().getConfiguration().screenWidthDp >
                getResources().getConfiguration().screenHeightDp;
        LinearLayout screen = layout(!wide);
        board = new Board(this, game, this::refresh);
        screen.addView(board, wide ? new LinearLayout.LayoutParams(0, -1, 1)
                : new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout tools = layout(wide);
        screen.addView(tools, wide ? dp(56) : -1, wide ? -1 : dp(56));
        tool(tools, R.drawable.back, "Main menu", this::menu);
        undo = tool(tools, R.drawable.undo, "Undo", () -> {
            game.undo();
            refresh();
        });
        tool(tools, R.drawable.reset, "Restart", () -> new AlertDialog.Builder(this)
                .setMessage("Restart puzzle?").setNegativeButton("Cancel", null)
                .setPositiveButton("Restart", (dialog, which) -> {
                    game = new Game(game.puzzle);
                    displayBoard();
                }).show());
        hint = tool(tools, R.drawable.hint, "Hint", () -> {
            game.hint();
            board.pulse(-1);
            refresh();
        });
        next = tool(tools, R.drawable.next, "Next puzzle", () -> {
            if (level > 0 && level < 60) campaign(level + 1);
            else if (level == 0) play(0, size, pairs, difficulty, randomSeed());
            else menu();
        });
        next.setBackgroundColor(MINT);
        next.setVisibility(View.GONE);
        show(screen);
        refresh();
    }

    private void refresh() {
        board.invalidate();
        boolean done = game.won();
        if (done && next.getVisibility() != View.VISIBLE) {
            next.setScaleX(0);
            next.setScaleY(0);
            next.animate().scaleX(1).scaleY(1).setDuration(300).start();
        }
        next.setVisibility(done ? View.VISIBLE : View.GONE);
        hint.setVisibility(done ? View.GONE : View.VISIBLE);
        undo.setEnabled(!game.history.isEmpty());
        undo.setAlpha(undo.isEnabled() ? 1 : .35f);
        SharedPreferences.Editor editor = prefs.edit().putBoolean("complete", done);
        editor.putString(key, new JSONArray(game.paths).toString()).putInt(key + "/moves", game.moves);
        if (done && level > 0) editor.putBoolean("solved" + level, true);
        editor.apply();
    }

    private void restore() {
        String encoded = prefs.getString(key, null);
        if (encoded == null) return;
        try {
            JSONArray paths = new JSONArray(encoded);
            for (int i = 0; i < game.puzzle.pairs; i++) {
                JSONArray path = paths.getJSONArray(i);
                if (path.length() == 0) continue;
                game.begin(path.getInt(0));
                for (int j = 1; j < path.length(); j++) game.extend(path.getInt(j));
                game.finish(false);
            }
            game.history.clear();
            game.moves = prefs.getInt(key + "/moves", 0);
        } catch (JSONException | IndexOutOfBoundsException invalid) {
            game = new Game(game.puzzle);
        }
    }

    private void campaign(int number) {
        int size = 5 + (number - 1) / 10;
        int mode = (number - 1) % 10 / 4;
        play(number, size, size - mode, mode, number);
    }

    private void levels() {
        LinearLayout list = layout(true);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Levels").setView(scroll).create();
        for (int size = 5; size <= 10; size++) {
            label(list, size + " × " + size, 16, MINT);
            for (int row = 0; row < 2; row++) {
                LinearLayout line = layout(false);
                list.addView(line);
                for (int col = 1; col <= 5; col++) {
                    int number = (size - 5) * 10 + row * 5 + col;
                    boolean solved = prefs.getBoolean("solved" + number, false);
                    button(line, number + (solved ? " ✓" : ""), number == level, () -> {
                        dialog.dismiss();
                        campaign(number);
                    });
                }
            }
        }
        dialog.show();
    }

    private long randomSeed() {
        return new Random().nextInt(1000000000);
    }

    private SeekBar slider(LinearLayout form, int min, int max, int value) {
        SeekBar slider = new SeekBar(this);
        slider.setMin(min);
        slider.setMax(max);
        slider.setProgress(value);
        form.addView(slider, -1, dp(48));
        return slider;
    }

    private void custom() {
        LinearLayout form = layout(true);
        form.setPadding(dp(16), 0, dp(16), dp(8));
        TextView boardSize = label(form, "", 16, MINT);
        SeekBar size = slider(form, 5, 10, this.size);
        TextView count = label(form, "", 16, MINT);
        SeekBar pairs = slider(form, this.size - 2, this.size, this.pairs);
        TextView challenge = label(form, "", 16, MINT);
        SeekBar mode = slider(form, 0, 2, difficulty);
        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
            public void onProgressChanged(SeekBar bar, int progress, boolean user) {
                int n = size.getProgress();
                if (bar == size) {
                    pairs.setMax(n);
                    pairs.setMin(n - 2);
                    pairs.setMax(n);
                }
                boardSize.setText(n + " × " + n);
                count.setText(pairs.getProgress() + " pairs");
                challenge.setText(MODES[mode.getProgress()]);
            }
        };
        size.setOnSeekBarChangeListener(listener);
        pairs.setOnSeekBarChangeListener(listener);
        mode.setOnSeekBarChangeListener(listener);
        listener.onProgressChanged(size, size.getProgress(), false);
        EditText code = new EditText(this);
        code.setHint("Seed (blank for random)");
        code.setInputType(InputType.TYPE_CLASS_NUMBER);
        code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(9)});
        form.addView(code, -1, dp(56));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        new AlertDialog.Builder(this).setTitle("Create puzzle").setView(scroll)
                .setNegativeButton("Cancel", null).setPositiveButton("Generate", (dialog, which) -> {
                    String input = code.getText().toString();
                    play(0, size.getProgress(), pairs.getProgress(), mode.getProgress(),
                            input.isEmpty() ? randomSeed() : Long.parseLong(input));
                }).show();
    }
}
