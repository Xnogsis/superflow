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
import org.json.*;

public class MainActivity extends Activity {
    private static final int MINT = 0xff52efc3;
    private static final int INK = 0xff101528;
    private static final String[] MODES = {"Easy", "Medium", "Hard"};
    private SharedPreferences prefs;
    private Game game;
    private Board board;
    private TextView stats, instruction;
    private Button undo, next, hint;
    private int level, difficulty;
    private long seed;
    private boolean relays;
    private String key;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("superflow", MODE_PRIVATE);
        play(prefs.getInt("level", 1), prefs.getInt("size", 5), prefs.getInt("pairs", 5),
                prefs.getInt("mode", 0), prefs.getBoolean("relay", true), prefs.getLong("seed", 1));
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
        button.setTextSize(14);
        button.setPadding(dp(2), 0, dp(2), 0);
        button.setTextColor(primary ? INK : 0xffe7ebff);
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(15));
        background.setColor(primary ? MINT : 0xff27324d);
        button.setBackground(background);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(48), 1);
        params.setMargins(dp(3), dp(4), dp(3), dp(4));
        row.addView(button, params);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private void play(int number, int size, int pairs, int mode, boolean checkpoints, long code) {
        level = number;
        difficulty = mode;
        seed = code;
        relays = checkpoints;
        key = number + "/" + size + "/" + pairs + "/" + mode + "/" + checkpoints + "/" + code;
        game = new Game(new Puzzle(size, pairs, mode, checkpoints, code));
        restore();
        prefs.edit().putInt("level", number).putInt("size", size).putInt("pairs", pairs)
                .putInt("mode", mode).putBoolean("relay", checkpoints).putLong("seed", code).apply();

        boolean wide = getResources().getConfiguration().screenWidthDp >
                getResources().getConfiguration().screenHeightDp;
        LinearLayout root = layout(!wide);
        root.setBackgroundColor(INK);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(dp(12) + insets.getSystemWindowInsetLeft(), dp(8) + insets.getSystemWindowInsetTop(),
                    dp(12) + insets.getSystemWindowInsetRight(), dp(8) + insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout header = layout(true);
        TextView brand = label(header, "SUPERFLOW", 14, MINT);
        brand.setLetterSpacing(.24f);
        String title = number > 0 ? "Level " + number : number == 0 ? "Custom" : "Daily";
        label(header, title, 30, 0xfff0f4ff).setTypeface(Typeface.DEFAULT_BOLD);
        String detail = size + " × " + size + "   /   " + MODES[mode];
        if (number == 0) detail += "   /   " + seed;
        if (number < 0) detail += "   /   " + LocalDate.ofEpochDay(seed);
        label(header, detail, 14, 0xffaab7d6);
        stats = label(header, "", 16, MINT);
        board = new Board(this, game, this::refresh);
        LinearLayout controls = layout(true);
        instruction = label(controls, "", 14, 0xffc5cfec);
        LinearLayout actions = layout(false);
        controls.addView(actions);
        undo = button(actions, "Undo", false, () -> {
            game.undo();
            refresh();
        });
        button(actions, "Restart", false, () -> new AlertDialog.Builder(this)
                .setMessage("Clear this board?").setNegativeButton("Cancel", null)
                .setPositiveButton("Restart", (dialog, which) -> {
                    prefs.edit().remove(key).apply();
                    play(level, size, pairs, difficulty, relays, seed);
                }).show());
        hint = button(actions, "Hint", false, () -> {
            game.hint();
            refresh();
        });
        LinearLayout navigation = layout(false);
        controls.addView(navigation);
        button(navigation, "Levels", false, this::levels);
        button(navigation, "Daily", false, () -> play(-1, 7, 7, 1, true, LocalDate.now().toEpochDay()));
        button(navigation, "Create", true, this::custom);
        LinearLayout advance = layout(false);
        controls.addView(advance);
        next = button(advance, level > 0 && level < 60 ? "Next level" : "New puzzle", true, () -> {
            if (level > 0 && level < 60) campaign(level + 1);
            else play(0, size, pairs, difficulty, relays, randomSeed());
        });
        if (wide) {
            root.addView(board, new LinearLayout.LayoutParams(0, -1, 1));
            LinearLayout sidebar = layout(true);
            sidebar.addView(header);
            sidebar.addView(controls);
            ScrollView scroll = new ScrollView(this);
            scroll.addView(sidebar);
            root.addView(scroll, new LinearLayout.LayoutParams(0, -2, .85f));
        } else {
            root.addView(header);
            root.addView(board, new LinearLayout.LayoutParams(-1, 0, 1));
            root.addView(controls);
        }
        setContentView(root);
        root.requestApplyInsets();
        refresh();
    }

    private void refresh() {
        board.invalidate();
        boolean done = game.won();
        int percent = game.filled() * 100 / game.puzzle.terminal.length;
        stats.setText(game.links() + "/" + game.puzzle.pairs + " links    ·    " + percent
                + "% filled    ·    " + game.moves + " moves");
        String guide = relays ? "Drag between matching letters via their diamond. Fill every tile."
                : "Drag between matching letters. Fill every tile.";
        if (game.links() == game.puzzle.pairs) guide = "Reroute a track to fill the empty tiles.";
        instruction.setText(done ? "Board complete" : guide);
        next.setVisibility(done ? View.VISIBLE : View.GONE);
        undo.setEnabled(!game.history.isEmpty());
        undo.setAlpha(undo.isEnabled() ? 1 : .45f);
        hint.setEnabled(!done);
        hint.setAlpha(done ? .45f : 1);
        SharedPreferences.Editor editor = prefs.edit();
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
        play(number, size, size, (number - 1) % 10 / 4, number % 2 == 1, number);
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
        SeekBar size = slider(form, 5, 10, game.puzzle.size);
        TextView count = label(form, "", 16, MINT);
        SeekBar pairs = slider(form, 3, 10, game.puzzle.pairs);
        TextView challenge = label(form, "", 16, MINT);
        SeekBar mode = slider(form, 0, 2, difficulty);
        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
            public void onProgressChanged(SeekBar bar, int progress, boolean user) {
                int n = size.getProgress();
                pairs.setMax(Math.min(10, n * n / 3));
                boardSize.setText(n + " × " + n);
                count.setText(pairs.getProgress() + " pairs");
                challenge.setText(MODES[mode.getProgress()]);
            }
        };
        size.setOnSeekBarChangeListener(listener);
        pairs.setOnSeekBarChangeListener(listener);
        mode.setOnSeekBarChangeListener(listener);
        listener.onProgressChanged(size, size.getProgress(), false);
        CheckBox diamonds = new CheckBox(this);
        diamonds.setText("Require relay diamonds");
        diamonds.setChecked(relays);
        form.addView(diamonds);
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
                            diamonds.isChecked(), input.isEmpty() ? randomSeed() : Long.parseLong(input));
                }).show();
    }
}
