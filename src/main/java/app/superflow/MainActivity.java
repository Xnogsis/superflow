package app.superflow;

import android.animation.ValueAnimator;
import android.annotation.TargetApi;
import android.app.*;
import android.graphics.drawable.Drawable;
import android.os.Build;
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
    private static final int SURFACE = 0xff222831;
    private static final int WHITE = 0xfff0f3f8;
    private static final int MUTED = 0xffaeb8c8;
    // splash_icon has a 120dp brand viewport centered on its 240dp canvas.
    private static final float NATIVE_LOGO_FRACTION = .5f;
    private static final String[] MODES = {"Easy", "Medium", "Hard", "Expert", "Master", "Max"};
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Future<?> pending;
    private PlayRequest activeRequest;
    private boolean pendingMaxRotation;
    private FrameLayout root;
    private SharedPreferences prefs;
    private Game game;
    private Board board;
    private View undo, next;
    private ImageButton hint;
    private int preview = -1;
    private boolean subpage, settingsOpen;
    private int level, difficulty, size, pairs;
    private long seed;
    private String key;
    private StudioStore studioStore;
    private String studioScreen, studioId;
    private StudioEditor studioEditor, studioTestEditor;
    private long studioEpoch;
    private int studioFilter, studioSort;
    private String studioQuery = "";
    // Only the initial home screen participates. Normal navigation never replays it.
    private boolean launchIntro;
    private View introScreen;
    private ImageView introLogo;
    private ImageView launchGear;
    private Drawable introOverlay;
    private ValueAnimator introMotion;
    private final Runnable introFallback = this::finishIntro;

    @Override protected void onCreate(Bundle saved) {
        setTheme(R.style.Theme_Superflow);
        super.onCreate(saved);
        launchIntro = saved == null && ValueAnimator.areAnimatorsEnabled();
        if (launchIntro && Build.VERSION.SDK_INT >= 31) watchNativeSplash();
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
        size = Math.max(5, Math.min(10, prefs.getInt("size", 5)));
        difficulty = PlayRequest.coerceCustomMode(size, prefs.getInt("mode", 0));
        pairs = PlayRequest.coercePairs(size, prefs.getInt("pairs", 5), difficulty);
        seed = prefs.getLong("seed", 1);
        prefs.edit().putInt("campaign", CampaignProgress.highestVisited(prefs.getAll())).apply();
        PlayRequest request = saved == null ? null : PlayRequest.fromState(saved.getLongArray("puzzleRequest"));
        String studio = saved == null ? null : saved.getString("studioScreen");
        if (studio != null) {
            studioFilter = saved.getInt("studioFilter", 0);
            studioSort = saved.getInt("studioSort", 0);
            studioQuery = saved.getString("studioQuery", "");
            String id = saved.getString("studioId");
            if ("play".equals(studio) && id != null) studioPlay(id);
            else if (("editor".equals(studio) || "test".equals(studio)) && id != null) studioEdit(id);
            else if ("setup".equals(studio)) studioSetup();
            else studioLibrary();
        } else if (request != null) play(request, saved.getBoolean("pendingMaxRotation"));
        else if (saved != null && saved.getBoolean("settingsOpen")) settings();
        else menu();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        if (activeRequest != null) state.putLongArray("puzzleRequest", activeRequest.state());
        state.putBoolean("pendingMaxRotation", pendingMaxRotation);
        state.putBoolean("settingsOpen", settingsOpen);
        state.putString("studioScreen", studioScreen);
        state.putString("studioId", studioId);
        state.putInt("studioFilter", studioFilter);
        state.putInt("studioSort", studioSort);
        state.putString("studioQuery", studioQuery);
        super.onSaveInstanceState(state);
    }

    @Override protected void onDestroy() {
        launchIntro = false;
        finishIntro();
        activeRequest = null;
        worker.shutdownNow();
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (studioPlaying()) studioBackFromGame();
        else if ("editor".equals(studioScreen) || "setup".equals(studioScreen)) studioLibrary();
        else if (activeRequest != null || subpage) menu();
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
        style(button, primary);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(48), 1);
        params.setMargins(dp(3), dp(4), dp(3), dp(4));
        row.addView(button, params);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private android.graphics.drawable.Drawable control(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(radius));
        background.setColor(color);
        return new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x337a879c), background, null);
    }

    private void style(Button button, boolean selected) {
        button.setTextColor(selected ? INK : WHITE);
        button.setBackground(control(selected ? MINT : SURFACE, 12));
        button.setSelected(selected);
    }

    private void show(View screen) {
        launchIntro = false;
        finishIntro();
        root.removeAllViews();
        root.addView(screen);
        screen.setAlpha(0);
        screen.setTranslationY(dp(12));
        screen.animate().translationY(0).alpha(1).setDuration(160).start();
    }

    // Home and Settings share a fixed header; only their content fades.
    private void showFixedHeader(LinearLayout screen) {
        launchIntro = false;
        finishIntro();
        root.removeAllViews();
        root.addView(screen);
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        for (int i = 1; i < screen.getChildCount(); i++) {
            View body = screen.getChildAt(i);
            body.setAlpha(0f);
            body.animate().alpha(1f).setDuration(160).start();
        }
    }

    private void menu() {
        studioScreen = null; studioId = null; studioEditor = null; studioTestEditor = null; studioEpoch++;
        if (pending != null) pending.cancel(true);
        pending = null;
        activeRequest = null;
        game = null;
        board = null;
        subpage = false;
        settingsOpen = false;
        LinearLayout home = layout(true);
        home.setPadding(dp(24), dp(12), dp(24), dp(12));
        LinearLayout brand = layout(false);
        home.addView(brand);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.brand_logo);
        brand.addView(logo, dp(64), dp(64));
        TextView name = label(brand, "Superflow", 34, WHITE);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setLetterSpacing(-.04f);
        LinearLayout primary = layout(false);
        home.addView(primary);
        int selected = CampaignProgress.nextLevel(prefs.getAll());
        String playLabel = "Play level " + selected;
        if (selected > PlayRequest.BASE_CAMPAIGN_LEVELS) {
            playLabel += " · " + MODES[PlayRequest.campaign(selected).mode];
        }
        button(primary, playLabel, true, () -> campaign(selected));
        LinearLayout modes = layout(false);
        home.addView(modes);
        styleMenu(button(modes, "Levels", false, this::levels));
        boolean dailySaved = prefs.contains(PlayRequest.daily(LocalDate.now()).key() + "/layout");
        styleMenu(button(modes, dailySaved ? "Continue daily" : "Daily", false,
                () -> play(PlayRequest.daily(LocalDate.now()))));
        LinearLayout create = layout(false);
        home.addView(create);
        styleMenu(button(create, "Generate puzzle", false, this::custom));
        LinearLayout studio = layout(false);
        home.addView(studio);
        styleMenu(button(studio, "My Levels", false, this::studioLibrary));
        if (prefs.contains("custom-seed") || level == 0) {
            LinearLayout existing = layout(false);
            home.addView(existing);
            styleMenu(button(existing, "Continue custom", false, () -> play(savedCustom())));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(home);
        // Reserve footer space instead of overlaying the scrollable menu.
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        FrameLayout actions = new FrameLayout(this);
        ImageView gear = addSettingsGear(actions, true);
        screen.addView(actions, -1, dp(56));
        screen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView version = new TextView(this);
        version.setTextSize(11);
        version.setTextColor(MUTED);
        version.setGravity(Gravity.END);
        version.setPadding(dp(6), 0, dp(6), dp(3));
        try {
            String currentVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (currentVersion != null) {
                version.setText("v" + currentVersion);
                version.setContentDescription("Version " + currentVersion);
                screen.addView(version, new LinearLayout.LayoutParams(-1, -2));
            }
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {
            // Leave the footer out rather than displaying an incorrect version.
        }
        if (launchIntro) {
            launchGear = gear;
            showLaunchMenu(screen, logo);
        } else {
            showFixedHeader(screen);
            animateSettingsGear(gear, 0);
        }
    }

    private void showLaunchMenu(View screen, ImageView logo) {
        launchIntro = false;
        introScreen = screen;
        introLogo = logo;
        root.removeAllViews();
        root.addView(screen);
        if (Build.VERSION.SDK_INT >= 31) {
            // The opaque native splash covers Home. Leave Home visible until
            // its exit callback, so a launch with no splash never waits.
            root.postDelayed(introFallback, 1000);
        } else {
            screen.setAlpha(0f);
            logo.setAlpha(0f);
            root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    root.getViewTreeObserver().removeOnPreDrawListener(this);
                    if (introScreen == screen && introLogo == logo) {
                        if (!startIntro(root.getWidth() / 2f, root.getHeight() / 2f, dp(120))) {
                            finishIntro();
                        }
                    }
                    return true;
                }
            });
        }
    }

    @TargetApi(31)
    private void watchNativeSplash() {
        getSplashScreen().setOnExitAnimationListener(splash -> {
            if (introScreen == null || introLogo == null || isDestroyed()) {
                splash.remove();
                return;
            }
            View icon = splash.getIconView();
            float x = root.getWidth() / 2f, y = root.getHeight() / 2f;
            float size = dp(120);
            if (icon != null && icon.getWidth() > 0 && icon.getHeight() > 0) {
                int[] iconPosition = new int[2], rootPosition = new int[2];
                icon.getLocationOnScreen(iconPosition);
                root.getLocationOnScreen(rootPosition);
                x = iconPosition[0] - rootPosition[0] + icon.getWidth() / 2f;
                y = iconPosition[1] - rootPosition[1] + icon.getHeight() / 2f;
                size = Math.min(icon.getWidth(), icon.getHeight()) * NATIVE_LOGO_FRACTION;
            }
            // Draw a single replacement logo at exactly the native splash position
            // before releasing the system's window, keeping the background unchanged.
            if (!startIntro(x, y, size)) finishIntro();
            splash.remove();
        });
    }

    private boolean startIntro(float startX, float startY, float startSize) {
        if (introLogo == null || introScreen == null || introLogo.getWidth() <= 0
                || introLogo.getHeight() <= 0 || root.getWidth() <= 0
                || !ValueAnimator.areAnimatorsEnabled()) return false;

        root.removeCallbacks(introFallback);
        introScreen.setAlpha(0f);
        introLogo.setAlpha(0f);
        int[] logoPosition = new int[2], rootPosition = new int[2];
        introLogo.getLocationOnScreen(logoPosition);
        root.getLocationOnScreen(rootPosition);
        float endX = logoPosition[0] - rootPosition[0] + introLogo.getWidth() / 2f;
        float endY = logoPosition[1] - rootPosition[1] + introLogo.getHeight() / 2f;
        float endSize = Math.min(introLogo.getWidth(), introLogo.getHeight());
        Drawable drawable = getDrawable(R.drawable.brand_logo).mutate();
        introOverlay = drawable;
        setIntroBounds(drawable, startX, startY, startSize);
        root.getOverlay().add(drawable);

        ValueAnimator motion = ValueAnimator.ofFloat(0f, 1f);
        introMotion = motion;
        motion.setDuration(460);
        if (launchGear != null) {
            animateSettingsGear(launchGear, 110);
            launchGear = null;
        }
        motion.setInterpolator(new android.view.animation.PathInterpolator(.2f, 0f, .1f, 1f));
        motion.addUpdateListener(frame -> {
            if (introMotion != motion) return;
            float progress = (float) frame.getAnimatedValue();
            setIntroBounds(drawable, startX + (endX - startX) * progress,
                    startY + (endY - startY) * progress, startSize + (endSize - startSize) * progress);
            introScreen.setAlpha(Math.max(0f, Math.min(1f, (progress - .12f) / .76f)));
            root.invalidate();
        });
        motion.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                if (introMotion == motion) finishIntro();
            }
        });
        motion.start();
        return true;
    }

    private void setIntroBounds(Drawable drawable, float x, float y, float size) {
        float half = size / 2f;
        drawable.setBounds(Math.round(x - half), Math.round(y - half),
                Math.round(x + half), Math.round(y + half));
    }

    private void finishIntro() {
        if (root == null) return;
        root.removeCallbacks(introFallback);
        ValueAnimator animation = introMotion;
        introMotion = null;
        if (animation != null) animation.cancel();
        if (introOverlay != null) root.getOverlay().remove(introOverlay);
        if (introLogo != null) introLogo.setAlpha(1f);
        if (introScreen != null) introScreen.setAlpha(1f);
        if (launchGear != null) {
            if (launchGear.isAttachedToWindow()) animateSettingsGear(launchGear, 0);
            launchGear = null;
        }
        introOverlay = null;
        introLogo = null;
        introScreen = null;
    }

    // Same dimensions and margins on both screens. Only the glyph rotates;
    // the accessible 48dp touch target never scales or moves.
    private ImageView addSettingsGear(FrameLayout header, boolean clickable) {
        FrameLayout target = new FrameLayout(this);
        FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(dp(48), dp(48),
                Gravity.TOP | Gravity.END);
        position.setMargins(dp(6), dp(4), dp(6), dp(4));
        header.addView(target, position);
        ImageView glyph = new ImageView(this);
        glyph.setImageResource(R.drawable.settings);
        glyph.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        target.addView(glyph, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        if (clickable) {
            target.setContentDescription("Settings");
            target.setTooltipText("Settings");
            target.setFocusable(true);
            target.setOnClickListener(view -> settings());
            target.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host,
                        android.view.accessibility.AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName(Button.class.getName());
                }
            });
        } else target.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return glyph;
    }

    private void animateSettingsGear(View gear, long delay) {
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        gear.setRotation(-70f);
        gear.animate().rotation(0f).setStartDelay(delay).setDuration(380)
                .setInterpolator(new android.view.animation.PathInterpolator(.2f, 0f, .1f, 1f)).start();
    }

    private void settings() {
        LinearLayout content = page("Settings", true);
        content.setGravity(Gravity.TOP);
        TextView hapticsTitle = label(content, "Haptics", 18, WHITE);
        hapticsTitle.setTypeface(Typeface.DEFAULT_BOLD);
        label(content, "Light: connections only. Medium and Strong: movement and connections.", 14, MUTED);
        String[] strengths = {"Off", "Light", "Medium", "Strong"};
        int initial = Math.max(0, Math.min(strengths.length - 1, prefs.getInt("haptics", 0)));
        Button[] choices = new Button[strengths.length];
        for (int row = 0; row < 2; row++) {
            LinearLayout line = layout(false);
            content.addView(line, -1, -2);
            for (int column = 0; column < 2; column++) {
                int index = row * 2 + column;
                choices[index] = button(line, strengths[index], index == initial, () -> {
                    prefs.edit().putInt("haptics", index).apply();
                    for (int i = 0; i < choices.length; i++) style(choices[i], i == index);
                });
            }
        }
        settingSwitch(content, "Endless mode", "Automatically continue after solving campaign or custom puzzles. Daily and the final campaign level stay manual.",
                "endless");
        settingSwitch(content, "Endpoint symbols", "Show a distinct symbol on each color's endpoints.",
                "marks");
        settingSwitch(content, "Pipe glow", "Show a soft colored halo behind each pipe.",
                "glow", true);
    }

    private void settingSwitch(LinearLayout content, String title, String subtitle, String key) {
        settingSwitch(content, title, subtitle, key, false);
    }

    private void settingSwitch(LinearLayout content, String title, String subtitle, String key, boolean fallback) {
        Switch toggle = new Switch(this);
        toggle.setText(title);
        toggle.setTextSize(16);
        toggle.setTextColor(WHITE);
        toggle.setMinHeight(dp(52));
        toggle.setPadding(dp(6), dp(8), dp(6), dp(2));
        int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
        toggle.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{MINT, MUTED}));
        toggle.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{0xff247e70, SURFACE}));
        toggle.setChecked(prefs.getBoolean(key, fallback));
        content.addView(toggle, -1, -2);
        TextView description = label(content, subtitle, 14, MUTED);
        description.setGravity(Gravity.START);
        description.setPadding(dp(6), 0, dp(6), dp(10));
        toggle.setOnCheckedChangeListener((view, enabled) -> prefs.edit().putBoolean(key, enabled).apply());
    }

    private void styleMenu(Button item) {
        item.setBackground(control(0xff1b2028, 12));
        item.setStateListAnimator(null);
    }

    private void play(PlayRequest request) { play(request, false); }

    private void play(PlayRequest request, boolean preferNewMax) {
        final boolean rotateMax = preferNewMax && request.mode == PlayRequest.MAX;
        pendingMaxRotation = rotateMax;
        studioScreen = null; studioId = null; studioEditor = null; studioTestEditor = null; studioEpoch++;
        if (pending != null) pending.cancel(true);
        pending = null;
        activeRequest = request;
        game = null;
        board = null;
        subpage = false;
        settingsOpen = false;
        int width = request.width, colors = request.colors, mode = request.mode;
        long code = request.seed;
        String slot = request.key();
        String layout = prefs.getString(slot + "/layout", null);
        if (layout != null) {
            try {
                open(new Puzzle(width, colors, decode(new JSONArray(layout))), request);
                return;
            } catch (JSONException | IllegalArgumentException invalid) {
                prefs.edit().remove(slot + "/layout").apply();
            }
        }
        subpage = false;
        LinearLayout loading = layout(true);
        ProgressBar indicator = new ProgressBar(this);
        indicator.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(MUTED));
        loading.addView(indicator, dp(28), dp(28));
        show(loading);
        final List<String> recent = rotateMax
                ? RecentMax.decode(prefs.getString(RecentMax.key(request), "")) : Collections.emptyList();
        pending = worker.submit(() -> {
            final Puzzle puzzle;
            final PlayRequest chosen;
            try {
                Puzzle bestPuzzle = null;
                PlayRequest bestRequest = request, candidate = request;
                int bestRank = -1, attempts = rotateMax ? RecentMax.ATTEMPTS : 1;
                Random choices = new Random(code ^ 0xd1b54a32d192ed03L);
                Set<Long> attempted = new HashSet<>();
                for (int i = 0; i < attempts && candidate != null; i++) {
                    if (Thread.currentThread().isInterrupted()) throw new CancellationException();
                    attempted.add(candidate.seed);
                    Puzzle generated = new Puzzle(width, colors, mode, candidate.seed);
                    int rank = rotateMax ? RecentMax.rank(recent,
                            SparseGenerator.geometry(width, generated.solution)) : RecentMax.LIMIT;
                    if (rank > bestRank) {
                        bestRank = rank;
                        bestPuzzle = generated;
                        bestRequest = candidate;
                    }
                    if (rank == RecentMax.LIMIT || i + 1 == attempts) break;
                    candidate = unusedCustom(width, colors, mode, choices, attempted);
                }
                puzzle = bestPuzzle;
                chosen = bestRequest;
            } catch (CancellationException cancelled) {
                return;
            } catch (RuntimeException error) {
                android.util.Log.e("Superflow", "Puzzle generation failed", error);
                runOnUiThread(() -> {
                    if (isDestroyed() || activeRequest != request || loading.getParent() != root) return;
                    pending = null;
                    loading.removeAllViews();
                    label(loading, "Couldn't generate this puzzle.", 17, WHITE);
                    LinearLayout actions = layout(false);
                    loading.addView(actions, -1, -2);
                    button(actions, "Back", false, this::menu);
                    button(actions, "Retry", true, () -> play(request, rotateMax));
                });
                return;
            }
            runOnUiThread(() -> {
                if (isDestroyed() || activeRequest != request || loading.getParent() != root) return;
                // Store the accepted seed, not the first tried seed. Typed seeds and
                // Continue use the exact saved request without anti-repeat selection.
                activeRequest = chosen;
                prefs.edit().putString(chosen.key() + "/layout", new JSONArray(puzzle.solution).toString()).apply();
                open(puzzle, chosen);
            });
        });
    }

    private void open(Puzzle puzzle, PlayRequest request) {
        if (activeRequest != request) return;
        pendingMaxRotation = false;
        int number = request.number, mode = request.mode;
        long code = request.seed;
        pending = null;
        subpage = false;
        level = number;
        difficulty = mode;
        seed = code;
        size = puzzle.size;
        pairs = puzzle.pairs;
        key = request.key();
        game = new Game(puzzle);
        restore();
        SharedPreferences.Editor edit = prefs.edit().putInt("level", number).putInt("size", size)
                .putInt("pairs", pairs).putInt("mode", mode).putLong("seed", code);
        if (number > 0) edit.putInt("campaign", Math.max(CampaignProgress.highestVisited(prefs.getAll()), number));
        if (number == 0) edit.putInt("custom-size", size).putInt("custom-pairs", pairs)
                .putInt("custom-mode", mode).putLong("custom-seed", code);
        if (number == 0 && mode == PlayRequest.MAX) {
            String historyKey = RecentMax.key(request);
            edit.putString(historyKey, RecentMax.remember(prefs.getString(historyKey, ""),
                    SparseGenerator.geometry(size, puzzle.solution)));
        }
        edit.apply();
        displayBoard();
    }

    private ImageButton tool(LinearLayout bar, int drawable, String title, Runnable action) {
        ImageButton icon = new ImageButton(this);
        icon.setImageResource(drawable);
        icon.setBackgroundResource(android.R.color.transparent);
        icon.setContentDescription(title);
        icon.setTooltipText(title);
        icon.setOnClickListener(view -> action.run());
        bar.addView(icon, dp(56), dp(56));
        return icon;
    }

    private void displayBoard() {
        boolean wide = getResources().getConfiguration().screenWidthDp >
                getResources().getConfiguration().screenHeightDp;
        LinearLayout screen = layout(!wide);
        preview = -1;
        Game currentGame = game;
        board = new Board(this, game, prefs.getBoolean("marks", false), () -> {
            if (game == currentGame) refresh();
        });
        screen.addView(board, wide ? new LinearLayout.LayoutParams(0, -1, 1)
                : new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout tools = layout(wide);
        screen.addView(tools, wide ? dp(56) : -1, wide ? -1 : dp(56));
        tool(tools, R.drawable.back, "test".equals(studioScreen) ? "Back to editor"
                : studioPlaying() ? "Back to My Levels" : "Main menu",
                studioPlaying() ? this::studioBackFromGame : this::menu);
        undo = tool(tools, R.drawable.undo, "Undo", () -> {
            game.undo();
            refresh();
        });
        tool(tools, R.drawable.reset, "Restart", this::confirmRestart);
        hint = tool(tools, R.drawable.hint, "Show a nudge", () -> {
            if (preview >= 0) {
                int color = preview;
                game.reveal(color);
                refresh();
                board.pulse(color);
                return;
            }
            preview = game.hintColor();
            if (preview < 0) return;
            board.nudge(preview);
            hint.setImageResource(R.drawable.reveal);
            hint.setContentDescription("Reveal route");
            hint.setTooltipText("Reveal route");
        });
        next = tool(tools, R.drawable.next, "test".equals(studioScreen) ? "Back to editor"
                : studioPlaying() ? "Back to levels" : "Next puzzle", () -> {
            if (currentGame == game && game.won()) advancePuzzle();
        });
        next.setBackground(control(SURFACE, 12));
        next.setVisibility(View.GONE);
        show(screen);
        refresh(false);
    }

    private void advancePuzzle() {
        if (studioPlaying()) { studioBackFromGame(); return; }
        if (level > 0 && level < PlayRequest.MAX_CAMPAIGN_LEVEL) campaign(level + 1);
        else if (level == 0 && difficulty == PlayRequest.MAX) playRandomMax(size, pairs, difficulty);
        else if (level == 0) {
            PlayRequest nextRequest;
            do {
                nextRequest = PlayRequest.custom(size, pairs, difficulty, randomSeed());
            } while (nextRequest.seed == seed || prefs.contains(nextRequest.key() + "/layout"));
            play(nextRequest);
        } else menu();
    }

    private void confirmRestart() {
        LinearLayout content = layout(true);
        content.setPadding(dp(16), dp(12), dp(16), dp(12));
        label(content, "Restart puzzle?", 19, WHITE);
        LinearLayout actions = layout(false);
        content.addView(actions);
        Dialog dialog = new Dialog(this);
        dialog.setContentView(content);
        dialog.getWindow().setBackgroundDrawable(control(INK, 15));
        dialog.getWindow().setLayout(Math.min(dp(330), root.getWidth() - dp(24)), -2);
        button(actions, "Cancel", false, dialog::dismiss);
        button(actions, "Restart", true, () -> {
            dialog.dismiss();
            game = new Game(game.puzzle);
            displayBoard();
        });
        dialog.show();
    }

    private void refresh() { refresh(true); }

    private void refresh(boolean allowAutoAdvance) {
        preview = -1;
        board.clearPreview();
        hint.setImageResource(R.drawable.hint);
        hint.setContentDescription("Show a nudge");
        hint.setTooltipText("Show a nudge");
        boolean done = game.won();
        boolean newlyWon = done && next.getVisibility() != View.VISIBLE;
        if (newlyWon) {
            next.setScaleX(0);
            next.setScaleY(0);
            next.animate().scaleX(1).scaleY(1).setDuration(190).start();
        }
        next.setVisibility(done ? View.VISIBLE : View.GONE);
        hint.setVisibility(done ? View.GONE : View.VISIBLE);
        undo.setEnabled(!game.history.isEmpty());
        undo.setAlpha(undo.isEnabled() ? 1 : .35f);
        if ("test".equals(studioScreen)) return; // Test play never alters saved progress.
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(key, new JSONArray(game.paths).toString()).putInt(key + "/moves", game.moves);
        editor.putString(key + "/undo", new JSONArray(game.history).toString());
        if ("play".equals(studioScreen)) {
            if (done) editor.putBoolean(key + "/solved", true);
            editor.apply();
            return; // Authored levels never advance into random/campaign boards.
        }
        if (done && level > 0) editor.putBoolean("solved" + level, true);
        editor.apply();
        // Post after the touch/reveal event and the completed puzzle's save.
        // A restored solved board is deliberately not auto-advanced.
        if (allowAutoAdvance && newlyWon && prefs.getBoolean("endless", false)
                && (level == 0 || (level > 0 && level < PlayRequest.MAX_CAMPAIGN_LEVEL))) {
            Game completed = game;
            PlayRequest request = activeRequest;
            root.post(() -> {
                if (!isDestroyed() && game == completed && activeRequest == request
                        && completed.won() && prefs.getBoolean("endless", false)) advancePuzzle();
            });
        }
    }

    private List<List<Integer>> decode(JSONArray array) throws JSONException {
        List<List<Integer>> paths = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONArray row = array.getJSONArray(i);
            List<Integer> path = new ArrayList<>();
            for (int j = 0; j < row.length(); j++) path.add(row.getInt(j));
            paths.add(path);
        }
        return paths;
    }

    private void restore() {
        String encoded = prefs.getString(key, null);
        if (encoded == null) return;
        try {
            List<List<Integer>> paths = decode(new JSONArray(encoded));
            for (List<Integer> path : paths) {
                if (path.isEmpty()) continue;
                game.begin(path.get(0));
                for (int j = 1; j < path.size(); j++) game.extend(path.get(j));
                game.finish(false);
            }
            game.history.clear();
            JSONArray history = new JSONArray(prefs.getString(key + "/undo", "[]"));
            for (int i = 0; i < history.length(); i++) {
                List<List<Integer>> entry = decode(history.getJSONArray(i));
                if (entry.size() != game.puzzle.pairs) break;
                game.history.addLast(entry);
            }
            game.moves = prefs.getInt(key + "/moves", 0);
        } catch (JSONException | IndexOutOfBoundsException invalid) {
            game = new Game(game.puzzle);
        }
    }

    private void campaign(int number) {
        play(PlayRequest.campaign(number));
    }

    private LinearLayout page(String title) {
        return page(title, false);
    }

    private LinearLayout page(String title, boolean settingsPage) {
        subpage = true;
        settingsOpen = settingsPage;
        LinearLayout screen = layout(true);
        screen.setGravity(Gravity.TOP);
        LinearLayout heading = layout(false);
        tool(heading, R.drawable.back, "Main menu", this::menu);
        TextView name = new TextView(this);
        name.setText(title);
        name.setTextSize(23);
        name.setTextColor(WHITE);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        heading.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView pageGear = null;
        if (settingsPage) {
            FrameLayout header = new FrameLayout(this);
            FrameLayout.LayoutParams titleSpace = new FrameLayout.LayoutParams(-1, -1);
            titleSpace.setMarginEnd(dp(54));
            header.addView(heading, titleSpace);
            pageGear = addSettingsGear(header, false);
            screen.addView(header, -1, dp(56));
        } else screen.addView(heading);
        LinearLayout content = layout(true);
        content.setPadding(dp(12), dp(12), dp(12), dp(12));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        screen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (pageGear != null) {
            showFixedHeader(screen);
            animateSettingsGear(pageGear, 0);
        } else show(screen);
        return content;
    }

    private void levels() {
        LinearLayout list = page("Levels");
        int current = CampaignProgress.nextLevel(prefs.getAll());
        for (int size = 5; size <= 10; size++) {
            label(list, size + " × " + size, 16, MUTED);
            for (int row = 0; row < 2; row++) {
                LinearLayout line = layout(false);
                list.addView(line);
                for (int col = 1; col <= 5; col++) {
                    int number = (size - 5) * 10 + row * 5 + col;
                    boolean solved = prefs.getBoolean("solved" + number, false);
                    button(line, number + (solved ? " ✓" : ""), number == current, () -> campaign(number));
                }
            }
        }
        for (int mode = PlayRequest.EXPERT; mode <= PlayRequest.MASTER; mode++) {
            label(list, MODES[mode] + " challenges", 20, WHITE);
            for (int boardSize = PlayRequest.ADVANCED_MIN_SIZE; boardSize <= 10; boardSize++) {
                label(list, boardSize + " × " + boardSize + " · pairs", 16, MUTED);
                LinearLayout line = layout(false);
                list.addView(line);
                for (int colors = boardSize - 2; colors <= boardSize; colors++) {
                    int number = PlayRequest.advancedLevel(boardSize, colors, mode);
                    boolean solved = prefs.getBoolean("solved" + number, false);
                    Button challenge = button(line, number + " · " + colors + "p" + (solved ? " ✓" : ""),
                            number == current, () -> campaign(number));
                    challenge.setContentDescription("Level " + number + ", " + MODES[mode] + ", " + colors + " pairs"
                            + (solved ? ", solved" : ""));
                }
            }
        }
    }

    private long randomSeed() {
        return new Random().nextInt(1000000000);
    }

    private PlayRequest unusedCustom(int n, int colors, int mode, Random choices, Set<Long> attempted) {
        for (int i = 0; i < 64; i++) {
            PlayRequest request = PlayRequest.custom(n, colors, mode, choices.nextInt(1000000000));
            if (!attempted.contains(request.seed) && !prefs.contains(request.key() + "/layout")
                    && !prefs.contains(request.key())) return request;
        }
        return null;
    }

    private void playRandomMax(int n, int colors, int mode) {
        PlayRequest request = unusedCustom(n, colors, mode, new Random(), Collections.emptySet());
        if (request != null) play(request, true);
        else Toast.makeText(this, "Could not choose a new seed. Try again.", Toast.LENGTH_SHORT).show();
    }

    private PlayRequest savedCustom() {
        return PlayRequest.custom(prefs.getInt("custom-size", size), prefs.getInt("custom-pairs", pairs),
                prefs.getInt("custom-mode", difficulty), prefs.getLong("custom-seed", seed));
    }

    private void custom() {
        LinearLayout form = page("Generate puzzle");
        PlayRequest saved = savedCustom();
        int initialSize = saved.width;
        int[] selection = {initialSize, saved.colors, saved.mode};
        TextView dimensions = label(form, initialSize + " × " + initialSize, 17, WHITE);
        SeekBar size = new SeekBar(this);
        size.setMin(5);
        size.setMax(10);
        size.setProgress(initialSize);
        size.setContentDescription("Board size");
        form.addView(size, -1, dp(48));
        label(form, "Difficulty", 14, MUTED);
        LinearLayout difficulty = layout(true);
        form.addView(difficulty, -1, -2);
        label(form, "Pairs", 14, MUTED);
        LinearLayout pairs = layout(true);
        form.addView(pairs, -1, -2);
        Runnable updatePairs = () -> {
            selection[1] = PlayRequest.coercePairs(selection[0], selection[1], selection[2]);
            setPairChoices(pairs, selection);
        };
        setDifficultyChoices(difficulty, selection, updatePairs);
        updatePairs.run();
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
            public void onProgressChanged(SeekBar bar, int value, boolean user) {
                int oldSize = selection[0];
                boolean changedModes = PlayRequest.customMaxMode(oldSize) != PlayRequest.customMaxMode(value);
                if (selection[1] >= oldSize - 2) selection[1] += value - oldSize;
                selection[0] = value;
                selection[2] = PlayRequest.coerceCustomMode(value, selection[2]);
                dimensions.setText(value + " × " + value);
                updatePairs.run();
                if (changedModes) setDifficultyChoices(difficulty, selection, updatePairs);
            }
        });
        EditText code = new EditText(this);
        code.setSingleLine(true);
        code.setHint("Seed (optional)");
        code.setHintTextColor(MUTED);
        code.setTextColor(WHITE);
        code.setSelectAllOnFocus(true);
        code.setInputType(InputType.TYPE_CLASS_NUMBER);
        code.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789"));
        code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(9)});
        if (prefs.contains("custom-seed")) code.setText(Long.toString(prefs.getLong("custom-seed", 0)));
        form.setFocusableInTouchMode(true);
        form.requestFocus();
        form.addView(code, -1, dp(56));
        LinearLayout generate = layout(false);
        form.addView(generate);
        button(generate, "Random", false, () -> code.setText(""));
        button(generate, "Generate", true, () -> {
            String input = code.getText().toString();
            ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(code.getWindowToken(), 0);
            if (input.isEmpty() && selection[2] == PlayRequest.MAX)
                playRandomMax(selection[0], selection[1], selection[2]);
            else play(PlayRequest.custom(selection[0], selection[1], selection[2],
                    input.isEmpty() ? randomSeed() : Long.parseLong(input)));
        });
    }

    private void setDifficultyChoices(LinearLayout container, int[] selection, Runnable updatePairs) {
        container.removeAllViews();
        int max = PlayRequest.customMaxMode(selection[0]);
        Button[] buttons = new Button[max + 1];
        LinearLayout row = layout(false);
        container.addView(row, -1, -2);
        for (int mode = 0; mode <= max; mode++) {
            if (mode == PlayRequest.EXPERT) {
                row = layout(false);
                container.addView(row, -1, -2);
            }
            int choice = mode;
            buttons[mode] = button(row, MODES[mode], mode == selection[2], () -> {
                selection[2] = choice;
                for (int i = 0; i < buttons.length; i++) style(buttons[i], i == choice);
                updatePairs.run();
            });
        }
        if (max == PlayRequest.HARD) label(container, "More difficulties at 8 × 8 or larger", 13, MUTED);
    }

    private void setPairChoices(LinearLayout container, int[] selection) {
        container.removeAllViews();
        int n = selection[0], mode = selection[2];
        ArrayList<Integer> sparse = new ArrayList<>();
        for (int p = 3; p <= 5; p++)
            if (PlayRequest.sparseSupported(n, p, mode)) sparse.add(p);
        Map<Integer, Button> buttons = new LinkedHashMap<>();
        if (!sparse.isEmpty()) {
            label(container, mode == PlayRequest.MAX ? "Max · sparse, intricate routes" : "Sparse · long routes", 13, MUTED);
            LinearLayout row = layout(false);
            container.addView(row, -1, -2);
            for (int p : sparse) addPairButton(row, p, selection, buttons);
            if (mode == PlayRequest.MAX) return;
            label(container, "Standard", 13, MUTED);
        }
        LinearLayout standard = layout(false);
        container.addView(standard, -1, -2);
        for (int p = n - 2; p <= n; p++) addPairButton(standard, p, selection, buttons);
    }

    private void addPairButton(LinearLayout row, int pairs, int[] selection, Map<Integer, Button> buttons) {
        Button option = button(row, Integer.toString(pairs), pairs == selection[1], () -> {
            selection[1] = pairs;
            buttons.forEach((count, item) -> style(item, count == pairs));
        });
        option.setContentDescription(pairs + " pairs" + (pairs < selection[0] - 2 ? ", sparse" : ""));
        buttons.put(pairs, option);
    }
    // ── Local level studio ────────────────────────────────────────────────
    private void cancelStudioWork() {
        studioEpoch++;
        if (pending != null) pending.cancel(true);
        pending = null;
    }

    private void studioScreen(String screen, String id) {
        cancelStudioWork();
        studioScreen = screen;
        studioId = id;
        studioEditor = null;
        activeRequest = null;
        game = null;
        board = null;
        subpage = true;
        settingsOpen = false;
    }

    private LinearLayout studioPage(String title, Runnable back) {
        LinearLayout screen = layout(true);
        screen.setGravity(Gravity.TOP);
        LinearLayout heading = layout(false);
        tool(heading, R.drawable.back, "Back", back);
        TextView name = new TextView(this);
        name.setText(title);
        name.setTextSize(23);
        name.setTextColor(WHITE);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        heading.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        screen.addView(heading, -1, dp(56));
        LinearLayout content = layout(true);
        content.setGravity(Gravity.TOP);
        content.setPadding(dp(12), dp(8), dp(12), dp(12));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);
        screen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        show(screen);
        return content;
    }

    private StudioStore studioStore() {
        if (studioStore == null) studioStore = new StudioStore(this);
        return studioStore;
    }

    private void studioError(RuntimeException error) {
        android.util.Log.w("Superflow", "Studio operation failed", error);
        Toast.makeText(this, "Couldn't access the level. Your other puzzles are unchanged.", Toast.LENGTH_LONG).show();
    }

    private String authoredKey(StudioStore.Entry entry) {
        return "authored/" + entry.id + "/" + entry.revision;
    }

    private String studioProgress(StudioStore.Entry entry) {
        if (!entry.playable()) return "Draft";
        String slot = authoredKey(entry);
        if (prefs.getBoolean(slot + "/solved", false)) return "Completed";
        if (prefs.getInt(slot + "/moves", 0) > 0) return "In progress";
        return "Unsolved";
    }

    private String studioValidationLabel(String status) {
        if ("UNIQUE".equals(status)) return "Unique";
        if ("MULTIPLE".equals(status)) return "Multiple solutions";
        if ("UNVERIFIED".equals(status)) return "Unverified";
        if ("IMPOSSIBLE".equals(status)) return "Impossible";
        if ("INCOMPLETE".equals(status)) return "Incomplete";
        return "Not validated";
    }

    private void studioLibrary() {
        studioScreen("library", null);
        LinearLayout content = studioPage("My Levels", this::menu);
        LinearLayout create = layout(false);
        content.addView(create, -1, -2);
        button(create, "+ Create level", true, this::studioSetup);
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(WHITE);
        search.setHintTextColor(MUTED);
        search.setHint("Find a level");
        search.setContentDescription("Search your levels");
        search.setText(studioQuery);
        content.addView(search, -1, dp(48));
        LinearLayout sorts = layout(false);
        content.addView(sorts, -1, -2);
        Spinner filter = studioSpinner(new String[]{"All levels", "Draft", "Unsolved", "In progress", "Completed"});
        Spinner sort = studioSpinner(new String[]{"Recently edited", "Name A–Z"});
        sorts.addView(filter, new LinearLayout.LayoutParams(0, dp(48), 1));
        sorts.addView(sort, new LinearLayout.LayoutParams(0, dp(48), 1));
        filter.setContentDescription("Filter levels");
        sort.setContentDescription("Sort levels");
        filter.setSelection(studioFilter);
        sort.setSelection(studioSort);
        LinearLayout list = layout(true);
        list.setGravity(Gravity.TOP);
        content.addView(list, -1, -2);
        Runnable populate = () -> studioCards(list);
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                studioQuery = s.toString();
                populate.run();
            }
            public void afterTextChanged(android.text.Editable e) {}
        });
        AdapterView.OnItemSelectedListener change = new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (parent == filter) studioFilter = position; else studioSort = position;
                populate.run();
            }
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        filter.setOnItemSelectedListener(change);
        sort.setOnItemSelectedListener(change);
        content.setFocusableInTouchMode(true);
        content.requestFocus();
        populate.run();
    }

    private Spinner studioSpinner(String[] labels) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, labels) {
            @Override public View getView(int p, View v, android.view.ViewGroup parent) {
                TextView t = (TextView) super.getView(p, v, parent);
                t.setTextColor(WHITE);
                t.setPadding(dp(4), 0, dp(4), 0);
                return t;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return spinner;
    }

    private void studioCards(LinearLayout list) {
        list.removeAllViews();
        List<StudioStore.Entry> entries;
        try { entries = new ArrayList<>(studioStore().list()); }
        catch (RuntimeException error) { studioError(error); return; }
        if (studioSort == 1) entries.sort(Comparator.comparing(e -> e.title.toLowerCase(Locale.ROOT)));
        else entries.sort(Comparator.comparingLong((StudioStore.Entry e) -> e.updated).reversed());
        String query = studioQuery.trim().toLowerCase(Locale.ROOT);
        String[] statuses = {"", "Draft", "Unsolved", "In progress", "Completed"};
        // The library has no generator dependency; thumbnails contain only dots.
        for (StudioStore.Entry entry : entries) {
            String progress = studioProgress(entry);
            if (!entry.title.toLowerCase(Locale.ROOT).contains(query) ||
                    (studioFilter != 0 && !progress.equals(statuses[studioFilter]))) continue;
            LinearLayout card = layout(false);
            card.setPadding(dp(8), dp(8), dp(6), dp(8));
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(control(SURFACE, 12));
            LinearLayout.LayoutParams item = new LinearLayout.LayoutParams(-1, -2);
            item.setMargins(0, dp(5), 0, dp(5));
            list.addView(card, item);
            card.addView(new StudioThumbnail(this, entry.draft), dp(82), dp(82));
            LinearLayout details = layout(true);
            details.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            details.setPadding(dp(10), 0, dp(4), 0);
            card.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
            TextView title = label(details, entry.title, 17, WHITE);
            title.setGravity(Gravity.START);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            TextView info = label(details, entry.draft.size + " × " + entry.draft.size + " · " +
                    entry.draft.colorCount() + " pairs · " + progress, 13, MUTED);
            info.setGravity(Gravity.START);
            if (entry.playable()) {
                TextView cert = label(details, studioValidationLabel(entry.validation), 12, "UNIQUE".equals(entry.validation) ? MINT : MUTED);
                cert.setGravity(Gravity.START);
            }
            Button more = new Button(this);
            more.setText("⋮");
            more.setTextSize(22);
            more.setTextColor(WHITE);
            more.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            more.setContentDescription("Actions for " + entry.title);
            card.addView(more, dp(48), dp(48));
            more.setOnClickListener(v -> studioActions(entry.id));
            Runnable open = () -> { if (entry.playable()) studioPlay(entry.id); else studioEdit(entry.id); };
            card.setClickable(true);
            card.setFocusable(true);
            card.setContentDescription(entry.title + ", " + progress + ", " + entry.draft.size + " by " + entry.draft.size);
            card.setOnClickListener(v -> open.run());
            card.setOnLongClickListener(v -> { studioActions(entry.id); return true; });
        }
        if (list.getChildCount() == 0) label(list, entries.isEmpty()
                ? "No levels yet. Create a puzzle of your own!" : "No matching levels.", 16, MUTED);
    }

    private void studioActions(String id) {
        try {
            StudioStore.Entry entry = studioStore().get(id);
            if (entry == null) { studioLibrary(); return; }
            ArrayList<String> choices = new ArrayList<>();
            if (entry.playable()) choices.add("Play / resume");
            choices.addAll(Arrays.asList("Edit", "Rename", "Duplicate", "Delete"));
            new AlertDialog.Builder(this).setTitle(entry.title)
                    .setItems(choices.toArray(new String[0]), (dialog, which) -> {
                        switch (choices.get(which)) {
                            case "Play / resume": studioPlay(id); break;
                            case "Edit": studioChooseEdit(entry); break;
                            case "Rename": studioRename(id); break;
                            case "Duplicate":
                                try {
                                    if (studioStore().duplicate(id) == null) throw new IllegalStateException("Studio level missing");
                                    studioFilter = 0; studioQuery = ""; studioSort = 0; studioLibrary();
                                }
                                catch (RuntimeException error) { studioError(error); }
                                break;
                            case "Delete": studioDelete(id, entry.title); break;
                        }
                    }).show();
        } catch (RuntimeException error) { studioError(error); }
    }

    private void studioChooseEdit(StudioStore.Entry entry) {
        if (!entry.playable()) { studioEdit(entry.id); return; }
        new AlertDialog.Builder(this).setTitle("Edit saved level?")
                .setMessage("Board edits autosave as a draft and replace the playable version. Save again after validation. Duplicate first to keep the original puzzle and its progress.")
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Duplicate & edit", (d,w) -> {
                    try {
                        StudioStore.Entry copy = studioStore().duplicate(entry.id);
                        if (copy == null) throw new IllegalStateException("Studio level missing");
                        studioEdit(copy.id);
                    } catch (RuntimeException error) { studioError(error); }
                }).setPositiveButton("Edit original", (d,w) -> studioEdit(entry.id)).show();
    }

    private void studioRename(String id) {
        try {
            StudioStore.Entry entry = studioStore().get(id);
            if (entry == null) return;
            EditText input = new EditText(this);
            input.setSingleLine(true);
            input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
            input.setText(entry.title);
            input.selectAll();
            new AlertDialog.Builder(this).setTitle("Rename level").setView(input)
                    .setNegativeButton("Cancel", null).setPositiveButton("Rename", (d,w) -> {
                        try { if (studioStore().rename(id, input.getText().toString()) == null) throw new IllegalStateException("Studio level missing"); studioLibrary(); }
                        catch (RuntimeException error) { studioError(error); }
                    }).show();
        } catch (RuntimeException error) { studioError(error); }
    }

    private void studioDelete(String id, String name) {
        new AlertDialog.Builder(this).setTitle("Delete " + name + "?")
                .setMessage("This removes this creation and its play progress from My Levels.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (d,w) -> {
                    try {
                        studioStore().delete(id);
                        SharedPreferences.Editor edit = prefs.edit();
                        for (String k : prefs.getAll().keySet())
                            if (k.startsWith("authored/" + id + "/")) edit.remove(k);
                        edit.apply();
                        studioLibrary();
                    } catch (RuntimeException error) { studioError(error); }
                }).show();
    }

    private void studioSetup() {
        studioScreen("setup", null);
        LinearLayout content = studioPage("Create a level", this::studioLibrary);
        label(content, "Board size", 17, WHITE);
        TextView dimensions = label(content, "6 × 6", 22, MINT);
        SeekBar width = new SeekBar(this);
        width.setMin(5); width.setMax(10); width.setProgress(6);
        width.setContentDescription("Grid size");
        content.addView(width, -1, dp(48));
        label(content, "Color pairs", 17, WHITE);
        TextView colorsLabel = label(content, "4 pairs", 20, MINT);
        SeekBar colors = new SeekBar(this);
        colors.setMin(2); colors.setMax(10); colors.setProgress(4);
        colors.setContentDescription("Number of color pairs");
        content.addView(colors, -1, dp(48));
        width.setOnSeekBarChangeListener(studioSlider(value -> dimensions.setText(value + " × " + value)));
        colors.setOnSeekBarChangeListener(studioSlider(value -> colorsLabel.setText(value + " pairs")));
        label(content, "Draw a complete solution or freely place endpoints. Every level can be validated and test-played.", 14, MUTED);
        LinearLayout draw = layout(false); content.addView(draw, -1, -2);
        button(draw, "Draw paths", true, () -> studioCreate(width.getProgress(), colors.getProgress(), true));
        label(content, "Fill the entire grid with colored paths.", 13, MUTED);
        LinearLayout dots = layout(false); content.addView(dots, -1, -2);
        button(dots, "Place dots", false, () -> studioCreate(width.getProgress(), colors.getProgress(), false));
        label(content, "Design just the endpoints and let the solver check them.", 13, MUTED);
    }

    private SeekBar.OnSeekBarChangeListener studioSlider(java.util.function.IntConsumer action) {
        return new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
            public void onProgressChanged(SeekBar b, int v, boolean user) { action.accept(v); }
        };
    }

    private void studioCreate(int n, int colors, boolean draw) {
        try {
            StudioStore.Entry entry = studioStore().create("Untitled level", new StudioDraft(n, draw, colors));
            studioEdit(entry.id);
        } catch (RuntimeException error) { studioError(error); }
    }

    private void studioEdit(String id) {
        try {
            StudioStore.Entry entry = studioStore().get(id);
            if (entry == null) { studioLibrary(); return; }
            studioScreen("editor", id);
            studioEditor = new StudioEditor(this, entry.title, entry.draft.copy(),
                    entry.playable() ? studioValidationLabel(entry.validation) : "Draft · not validated",
                    new StudioEditor.Host() {
                        public void editingStarted() {
                            if (pending != null) {
                                cancelStudioWork();
                                studioEditor.setValidationText("Check canceled · validate again");
                            }
                        }
                        public void autosave(String name, StudioDraft draft) { studioAutosave(id, name, draft); }
                        public void validate(String name, StudioDraft draft) { studioCheck(id, name, draft, 0); }
                        public void testPlay(String name, StudioDraft draft) { studioCheck(id, name, draft, 1); }
                        public void save(String name, StudioDraft draft) { studioCheck(id, name, draft, 2); }
                        public void back() { studioLibrary(); }
                    });
            show(studioEditor);
        } catch (RuntimeException error) { studioError(error); studioLibrary(); }
    }

    private boolean studioAutosave(String id, String name, StudioDraft draft) {
        if (!"editor".equals(studioScreen) || !Objects.equals(studioId, id)) return false;
        if (pending != null && studioEditor != null) studioEditor.setValidationText("Check canceled · validate again");
        cancelStudioWork();
        try {
            if (studioStore().updateDraft(id, name, draft) == null)
                throw new IllegalStateException("Studio level missing");
            return true;
        } catch (RuntimeException error) { studioError(error); return false; }
    }

    // Explicit validation is cancellable and never blocks the UI. Revision
    // tokens keep stale solver results from overwriting edits or another level.
    private void studioCheck(String id, String name, StudioDraft draft, int action) {
        if (!studioAutosave(id, name, draft)) return;
        StudioEditor editor = studioEditor;
        View focus = getCurrentFocus();
        if (focus != null) {
            ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
        long token = studioEpoch;
        editor.setValidationText("Checking the full board…");
        pending = worker.submit(() -> {
            StudioDraft.Validation result;
            try { result = draft.validate(60_000); }
            catch (CancellationException ignored) { return; }
            catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (studioEditor == editor && studioEpoch == token) {
                        pending = null; editor.setValidationText("Validation failed. Try again.");
                        studioError(error);
                    }
                });
                return;
            }
            runOnUiThread(() -> {
                if (isDestroyed() || studioEditor != editor || studioEpoch != token) return;
                pending = null;
                editor.setValidationText(studioValidationLabel(result.status.name()) + " · " + result.message);
                if (!result.playable() || action == 0) return;
                if (action == 1) {
                    studioTest(id, draft, result.solution);
                } else if (result.status == StudioDraft.Status.UNIQUE) {
                    studioSave(id, name, draft, result);
                } else {
                    new AlertDialog.Builder(this).setTitle("Save playable level?")
                            .setMessage(result.message + " You can still save it to My Levels.")
                            .setNegativeButton("Keep editing", null)
                            .setPositiveButton("Save", (d,w) -> {
                                if (studioEditor == editor && studioEpoch == token)
                                    studioSave(id, name, draft, result);
                            }).show();
                }
            });
        });
    }

    private void studioSave(String id, String name, StudioDraft draft, StudioDraft.Validation result) {
        try {
            if (studioStore().savePlayable(id, name, draft, result.solution, result.status.name()) == null)
                throw new IllegalStateException("Studio level missing");
            studioFilter = 0; studioQuery = "";
            Toast.makeText(this, "Level saved", Toast.LENGTH_SHORT).show();
            studioLibrary();
        } catch (RuntimeException error) { studioError(error); }
    }

    private void studioTest(String id, StudioDraft draft, List<List<Integer>> solution) {
        try {
            Puzzle puzzle = new Puzzle(draft.size, draft.colorCount(), solution);
            // Keep the editor instance and its undo stack during a test play.
            StudioEditor prior = studioEditor;
            studioScreen("test", id);
            studioTestEditor = prior;
            game = new Game(puzzle);
            key = null;
            displayBoard();
        } catch (RuntimeException error) { studioError(error); }
    }

    private void studioPlay(String id) {
        try {
            StudioStore.Entry entry = studioStore().get(id);
            if (entry == null) { studioLibrary(); return; }
            if (!entry.playable()) { studioEdit(id); return; }
            Puzzle puzzle = new Puzzle(entry.draft.size, entry.draft.colorCount(), entry.solution);
            studioScreen("play", id);
            game = new Game(puzzle);
            key = authoredKey(entry);
            restore();
            displayBoard();
        } catch (RuntimeException error) { studioError(error); studioLibrary(); }
    }

    private boolean studioPlaying() {
        return "play".equals(studioScreen) || "test".equals(studioScreen);
    }

    private void studioBackFromGame() {
        if ("test".equals(studioScreen)) {
            String id = studioId;
            StudioEditor previous = studioTestEditor;
            studioTestEditor = null;
            if (previous != null) {
                studioScreen("editor", id);
                studioEditor = previous;
                show(previous);
            } else studioEdit(id);
        } else studioLibrary();
    }

    private static final class StudioThumbnail extends View {
        final StudioDraft draft;
        final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        StudioThumbnail(Context context, StudioDraft draft) {
            super(context);
            this.draft = draft;
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(android.graphics.Canvas canvas) {
            int n = draft.size;
            float unit = Math.min(getWidth(), getHeight()) / (float) n;
            float left = (getWidth() - n * unit) / 2, top = (getHeight() - n * unit) / 2;
            int[] terminals = draft.terminals();
            for (int i = 0; i < terminals.length; i++) {
                float x = left + (i % n + .5f) * unit, y = top + (i / n + .5f) * unit;
                paint.setColor(INK);
                canvas.drawRoundRect(x-unit*.46f, y-unit*.46f, x+unit*.46f, y+unit*.46f,
                        unit*.08f, unit*.08f, paint);
                if (terminals[i] >= 0) {
                    paint.setColor(StudioEditor.COLORS[terminals[i]]);
                    canvas.drawCircle(x,y,unit*.32f,paint);
                }
            }
        }
    }


}
