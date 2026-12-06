package app.prathxm.chess.extension.stockfish;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import app.prathxm.chess.extension.Features;
import app.prathxm.chess.extension.Utils;
import app.prathxm.chess.extension.arrows.Arrows;
import app.prathxm.chess.extension.board.Speech;
import app.prathxm.chess.extension.gamereview.GameReview;

/**
 * Stockfish on the phone, offline: best-move arrows, and an eval bar where chess.com has none, on
 * the boards of the screens below. Live and daily games, puzzles and anything else played against
 * a person never get it.
 */
public final class Analysis {
    /**
     * Screens with no engine of chess.com's own, which get the arrows and the eval bar: the
     * self-analysis board, the game explorer and finished games. Not a bot or coach game being played.
     */
    private static final Set<String> SCREENS = new HashSet<>(Arrays.asList(
        "com.chess.features.analysis.selfengineless.AnalysisSelfEnginelessActivity",
        "com.chess.features.explorer.GameExplorerActivity",
        "com.chess.features.live.archive.ArchivedLiveGameActivity",
        "com.chess.features.versusbots.archive.ArchivedBotGameActivityV2",
        "com.chess.features.versusbots.game.BotGameActivityV2"
    ));
    private static final String REVIEW_SCREEN = "com.chess.gamereview.v2.GameReviewActivity";
    /**
     * The analysis boards and Game Review draw chess.com's own eval bar, so they only get the arrows;
     * in a review by Lichess's servers, only on the moves Lichess did not mark.
     */
    private static final Set<String> ARROW_SCREENS = new HashSet<>(Arrays.asList(
        "com.chess.features.analysis.standalone.StandaloneAnalysisActivity",
        "com.chess.features.analysis.standalonev2.StandaloneAnalysisActivityV2",
        REVIEW_SCREEN
    ));

    public static final int[] DEPTHS = {14, 18, 22};
    public static final String[] DEPTH_NAMES = {"Quick", "Normal", "Deep"};
    private static final String DEPTH = "stockfish_depth";
    private static final String SF_ELO = "stockfish_elo";
    public static final int SF_ELO_MAX = 3200;
    public static final int[] SF_ELO_PRESETS = {1400, 1800, 2200, 2600, SF_ELO_MAX};
    private static final String LINES = "stockfish_lines";
    private static final String ARROWS = "stockfish_arrows";
    private static final String HIDE_OPPONENT_ARROWS = "stockfish_hide_opponent_arrows";
    private static final String THREAT_ARROW = "stockfish_threat_arrow";
    private static final String MATE_ANNOUNCEMENT = "stockfish_mate_announcement";
    private static final String BAR = "stockfish_bar";
    private static final String RECENT_GAMES_KEY = "stockfish_recent_games_v1";
    private static final String PRESET_KEY_PREFIX = "stockfish_pub_preset_v1_";
    private static final String ACTIVE_PRESET_KEY = "stockfish_pub_active_preset";
    public static final int MAX_RECENT_GAMES = 3;
    public static final int PRESET_COUNT = 3;
    /** The engine holds its network in memory, so it stops when nothing has asked for a while. */
    private static final long IDLE_MS = 120_000;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "MorpheStockfish");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    private static final Engine ENGINE = new Engine();
    private static final Runnable IDLE = () -> WORKER.execute(ENGINE::quit);

    /** The position the board shows now; older searches stop and their results are dropped. */
    private static volatile String wanted;
    private static volatile Object lastPosition;
    private static WeakReference<View> wantedScreen = new WeakReference<>(null);
    private static volatile boolean searching;
    private static boolean failed;
    private static Method fenGetter;
    private static volatile float lastEvalScore = 0f;
    private static volatile int lastMate = 0;
    private static volatile int lastDepth = 0;
    private static volatile String lastBestMove = "";
    private static volatile String lastTrackedFen = "";
    private static volatile String lastTrackedScreen = "";
    private static volatile boolean lastPlayerIsWhite = true;
    private static volatile boolean gameArchived = false;
    private static volatile float lastBlunderLoss = 0f;
    private static volatile boolean lastBlunderByPlayer = false;
    private static volatile long lastBlunderAtMs = 0L;
    private static final java.util.List<Float> EVAL_HISTORY = new java.util.ArrayList<>();
    private static final java.util.List<Integer> EVAL_PLIES = new java.util.ArrayList<>();
    private static java.util.List<GameRecord> RECENT_GAMES;

    public static final class GameRecord {
        public final float[] evals;
        public final String fen;
        public final String bestMove;
        public final float lastEval;
        public final int lastMate;
        public final boolean playerIsWhite;
        public final long timestamp;

        GameRecord(float[] evals, String fen, String bestMove, float lastEval, int lastMate,
                   boolean playerIsWhite, long timestamp) {
            this.evals = evals;
            this.fen = fen;
            this.bestMove = bestMove;
            this.lastEval = lastEval;
            this.lastMate = lastMate;
            this.playerIsWhite = playerIsWhite;
            this.timestamp = timestamp;
        }
    }

    private Analysis() {}

    /** The position's FEN getter (an obfuscated interface method); set by the patch. */
    private static String fenMethod() {
        return "";
    }

    public static boolean enabled() {
        return Features.stockfishPatched() && Features.isEnabled(Features.STOCKFISH);
    }

    /** Toggles Stockfish arrows & eval bar on/off (double-tap top bar shortcut). */
    public static void toggleEverything(Activity activity) {
        if (!Features.stockfishPatched()) return;
        boolean next = !Features.isEnabled(Features.STOCKFISH);
        Features.setEnabled(Features.STOCKFISH, next);
        if (!next) {
            wanted = null;
            if (searching) ENGINE.stopSearch();
            if (activity != null && activity.getWindow() != null) {
                Arrows.clearEngine(activity.getWindow().getDecorView());
            }
        } else {
            Object pos = lastPosition;
            if (pos != null) onPosition(pos);
        }
    }

    /** The board's view state got a new position. */
    public static void onPosition(Object position) {
        if (position == null) return;
        if (Speech.speakNotation() || Speech.speakCoordinates()) {
            String spokenFen = fen(position);
            if (spokenFen != null) Speech.onFen(spokenFen);
        }
        if (!enabled()) return;
        // The first position is set while the screen is still being created.
        Activity activity = Utils.topActivity();
        if (activity == null) return;
        String name = activity.getClass().getName();
        boolean withBar = SCREENS.contains(name);
        if (!withBar && !ARROW_SCREENS.contains(name)) {
            lastPosition = null;
            wanted = null;
            lastBestMove = "";
            lastDepth = 0;
            return;
        }
        lastPosition = position;
        String fen = fen(position);
        if (fen == null) return;
        View decor = activity.getWindow().getDecorView();
        // In a review by Lichess's servers chess.com shows Lichess's better move on each move Lichess
        // marked; Stockfish looks at the other positions live.
        if (name.equals(REVIEW_SCREEN) && GameReview.lichessReview() && GameReview.lichessArrow(fen)) {
            wanted = null;
            if (searching) ENGINE.stopSearch();
            MAIN.post(() -> Arrows.clearEngine(decor));
            return;
        }
        if (fen.equals(wanted) && wantedScreen.get() == decor) return;
        WeakReference<View> screen = new WeakReference<>(decor);
        lastPlayerIsWhite = !Arrows.isBoardFlipped(decor);
        wanted = fen;
        wantedScreen = screen;
        if (searching) ENGINE.stopSearch();
        MAIN.removeCallbacks(IDLE);
        MAIN.post(() -> {
            View view = screen.get();
            if (view != null) Arrows.clearEngine(view);
        });
        WORKER.execute(() -> analyse(fen, screen, withBar));
    }

    private static void analyse(String fen, WeakReference<View> screen, boolean withBar) {
        if (!fen.equals(wanted)) return;
        Context context = Utils.context();
        if (context == null) return;
        if (!ENGINE.ready()) {
            if (failed || !ENGINE.start(context)) {
                if (!failed) MAIN.post(() -> Utils.toast("Stockfish could not start on this phone"));
                failed = true;
                return;
            }
        }
        searching = true;
        Engine.Result result;
        try {
            int sfElo = stockfishElo();
            ENGINE.setStrength(sfElo < SF_ELO_MAX, sfElo);
            result = ENGINE.analyse(fen, depth(), lines(), partial -> publish(fen, partial, screen, withBar));
        } finally {
            searching = false;
        }
        publish(fen, result, screen, withBar);
        MAIN.removeCallbacks(IDLE);
        MAIN.postDelayed(IDLE, IDLE_MS);
    }

    private static void publish(String fen, Engine.Result result, WeakReference<View> screen, boolean withBar) {
        if (!fen.equals(wanted) || !result.valid()) return;
        recordEval(fen, result);
        int[][] moves = arrows() ? squares(result.moves) : new int[0][];
        float score = withBar && bar() ? result.score : Float.NaN;
        boolean whiteTurn = fen.indexOf(" b ") < 0;
        MAIN.post(() -> {
            View view = screen.get();
            if (view != null && fen.equals(wanted)) Arrows.showEngine(view, moves, score, result.mate, result.over, whiteTurn);
        });
    }

    /** UCI moves ("e2e4", "e7e8q") as from and to squares (a1 = 0). */
    private static int[][] squares(List<String> moves) {
        int[][] squares = new int[moves.size()][];
        for (int i = 0; i < squares.length; i++) {
            String move = moves.get(i);
            squares[i] = new int[]{
                move.charAt(0) - 'a' + 8 * (move.charAt(1) - '1'),
                move.charAt(2) - 'a' + 8 * (move.charAt(3) - '1'),
            };
        }
        return squares;
    }

    /** The position as a FEN with all six fields, or null. */
    private static String fen(Object position) {
        try {
            if (fenGetter == null) fenGetter = findFenGetter(position.getClass());
            if (fenGetter == null) return null;
            Object value = fenGetter.invoke(position);
            if (!(value instanceof String)) return null;
            String[] fields = ((String) value).trim().split(" +");
            if (fields.length != 6 || fields[0].split("/", -1).length != 8) return null;
            StringBuilder fen = new StringBuilder(fields[0]);
            for (int i = 1; i < fields.length; i++) fen.append(' ').append(fields[i]);
            return fen.toString();
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static Method findFenGetter(Class<?> type) {
        String name = fenMethod();
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Class<?> implemented : c.getInterfaces()) {
                try {
                    Method method = implemented.getMethod(name);
                    if (method.getReturnType() == String.class) return method;
                } catch (NoSuchMethodException ignored) {
                    // Not this interface.
                }
            }
        }
        return null;
    }

    public static int depthIndex() {
        SharedPreferences preferences = Features.preferences();
        int index = preferences == null ? 1 : preferences.getInt(DEPTH, 1);
        return Math.max(0, Math.min(DEPTHS.length - 1, index));
    }

    public static void setDepthIndex(int index) {
        SharedPreferences preferences = Features.preferences();
        if (preferences != null) preferences.edit().putInt(DEPTH, index).apply();
        wanted = null;
    }

    public static int stockfishElo() {
        SharedPreferences preferences = Features.preferences();
        return preferences == null ? SF_ELO_MAX : preferences.getInt(SF_ELO, SF_ELO_MAX);
    }

    public static void setStockfishElo(int elo) {
        SharedPreferences preferences = Features.preferences();
        if (preferences != null) preferences.edit().putInt(SF_ELO, elo).apply();
        wanted = null;
    }

    private static int depth() {
        return DEPTHS[depthIndex()];
    }

    public static int lines() {
        SharedPreferences preferences = Features.preferences();
        int lines = preferences == null ? 2 : preferences.getInt(LINES, 2);
        return Math.max(1, Math.min(3, lines));
    }

    public static void setLines(int lines) {
        SharedPreferences preferences = Features.preferences();
        if (preferences != null) preferences.edit().putInt(LINES, lines).apply();
        wanted = null;
    }

    public static boolean arrows() {
        SharedPreferences preferences = Features.preferences();
        return preferences == null || preferences.getBoolean(ARROWS, true);
    }

    public static void setArrows(boolean on) {
        SharedPreferences preferences = Features.preferences();
        if (preferences != null) preferences.edit().putBoolean(ARROWS, on).apply();
        wanted = null;
    }

    public static boolean hideOpponentArrows() {
        SharedPreferences preferences = Features.preferences();
        return preferences == null || preferences.getBoolean(HIDE_OPPONENT_ARROWS, true);
    }

    public static void setHideOpponentArrows(boolean on) {
        SharedPreferences preferences = Features.preferences();
        if (preferences != null) preferences.edit().putBoolean(HIDE_OPPONENT_ARROWS, on).apply();
    }

    public static boolean mateAnnouncement() {
        return Features.preferences().getBoolean(MATE_ANNOUNCEMENT, false);
    }

    public static void setMateAnnouncement(boolean show) {
        Features.preferences().edit().putBoolean(MATE_ANNOUNCEMENT, show).apply();
    }

    public static boolean threatArrow() {
        SharedPreferences preferences = Features.preferences();
        return preferences != null && preferences.getBoolean(THREAT_ARROW, false);
    }

    public static void setThreatArrow(boolean on) {
        SharedPreferences preferences = Features.preferences();
        if (preferences != null) preferences.edit().putBoolean(THREAT_ARROW, on).apply();
        Arrows.invalidateAll();
    }

    public static boolean isAnalysisScreenActive() {
        Activity activity = Utils.topActivity();
        if (activity == null) return false;
        String name = activity.getClass().getName();
        return SCREENS.contains(name) || ARROW_SCREENS.contains(name);
    }

    public static String currentFen() {
        if (!isAnalysisScreenActive()) return null;
        String w = wanted;
        if (w != null) return w;
        Object pos = lastPosition;
        return pos == null ? null : fen(pos);
    }

    public static void copyFen(Activity activity) {
        String fen = currentFen();
        if (fen == null) {
            Utils.toast("No board position found");
            return;
        }
        Context c = activity != null ? activity : Utils.context();
        if (c == null) return;
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("FEN", fen));
            Utils.toast("FEN copied");
        }
    }

    public static void openInLichess(Activity activity) {
        String fen = currentFen();
        if (fen == null) {
            Utils.toast("No board position found");
            return;
        }
        Context c = activity != null ? activity : Utils.context();
        if (c == null) return;
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://lichess.org/analysis/" + fen.replace(' ', '_')));
        if (!(c instanceof Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(intent);
    }

    public static boolean bar() {
        SharedPreferences preferences = Features.preferences();
        return preferences == null || preferences.getBoolean(BAR, true);
    }

    public static void setBar(boolean on) {
        SharedPreferences preferences = Features.preferences();
        if (preferences != null) preferences.edit().putBoolean(BAR, on).apply();
        wanted = null;
    }

    public static float lastEvalScore() { return lastEvalScore; }
    public static int lastMate() { return lastMate; }
    public static int lastDepth() { return lastDepth; }
    public static String lastBestMove() { return lastBestMove; }
    public static boolean isRecentBlunder() {
        return lastBlunderAtMs > 0L && (System.currentTimeMillis() - lastBlunderAtMs) < 4000L;
    }
    public static float lastBlunderLoss() { return lastBlunderLoss; }
    public static boolean lastBlunderByPlayer() { return lastBlunderByPlayer; }

    public static float[] evalHistory() {
        synchronized (EVAL_HISTORY) {
            float[] out = new float[EVAL_HISTORY.size()];
            for (int i = 0; i < out.length; i++) out[i] = EVAL_HISTORY.get(i);
            return out;
        }
    }

    public static java.util.List<GameRecord> recentGames() {
        synchronized (EVAL_HISTORY) {
            ensureRecentLoadedLocked();
            return new java.util.ArrayList<>(RECENT_GAMES);
        }
    }

    public static int estimatedAccuracyPercent(float[] evals, boolean playerIsWhite) {
        if (evals == null || evals.length < 2) return -1;
        double sumLoss = 0;
        int count = 0;
        for (int i = 1; i < evals.length; i++) {
            boolean whiteMoved = (i % 2) == 1;
            if (whiteMoved != playerIsWhite) continue;
            float prev = playerIsWhite ? evals[i - 1] : -evals[i - 1];
            float curr = playerIsWhite ? evals[i] : -evals[i];
            sumLoss += Math.min(4.0, Math.max(0f, prev - curr));
            count++;
        }
        if (count == 0) return -1;
        double avgLoss = sumLoss / count;
        return (int) Math.max(15, Math.min(99, Math.round(100.0 * Math.exp(-0.35 * avgLoss))));
    }

    public static int materialBalance(String fen, boolean playerIsWhite) {
        if (fen == null) return 0;
        int space = fen.indexOf(' ');
        String board = space > 0 ? fen.substring(0, space) : fen;
        int white = 0, black = 0;
        for (int i = 0; i < board.length(); i++) {
            char c = board.charAt(i);
            int v = pieceVal(Character.toLowerCase(c));
            if (v > 0) {
                if (Character.isUpperCase(c)) white += v;
                else black += v;
            }
        }
        return playerIsWhite ? (white - black) : (black - white);
    }

    private static int pieceVal(char lc) {
        switch (lc) {
            case 'p': return 1;
            case 'n':
            case 'b': return 3;
            case 'r': return 5;
            case 'q': return 9;
            default: return 0;
        }
    }

    public static String gamePhaseLabel(String fen) {
        if (fen == null || fen.isEmpty()) return "Board";
        int space = fen.indexOf(' ');
        String board = space > 0 ? fen.substring(0, space) : fen;
        int nonPawnValue = 0;
        for (int i = 0; i < board.length(); i++) {
            char c = Character.toLowerCase(board.charAt(i));
            if (c == 'q') nonPawnValue += 9;
            else if (c == 'r') nonPawnValue += 5;
            else if (c == 'b' || c == 'n') nonPawnValue += 3;
        }
        int fullMove = parseFullMove(fen);
        if (nonPawnValue <= 26) return "Endgame";
        if (fullMove <= 10 && nonPawnValue >= 48) return "Opening";
        return "Middlegame";
    }

    private static int parseFullMove(String fen) {
        int lastSpace = fen.lastIndexOf(' ');
        if (lastSpace < 0) return 10;
        try {
            return Integer.parseInt(fen.substring(lastSpace + 1).trim());
        } catch (NumberFormatException e) {
            return 10;
        }
    }

    private static void recordEval(String fen, Engine.Result r) {
        if (r == null || !r.valid()) return;
        float clamped = r.mate != 0 ? (r.mate > 0 ? 10f : -10f) : Math.max(-10f, Math.min(10f, r.score));
        if (r.over && r.mate == 0 && Math.abs(r.score) < 0.05f && !EVAL_HISTORY.isEmpty()) {
            float prev = EVAL_HISTORY.get(EVAL_HISTORY.size() - 1);
            if (Math.abs(prev) >= 5.0f) {
                clamped = prev > 0 ? 10f : -10f;
                lastEvalScore = prev > 0 ? 99f : -99f;
                lastMate = prev > 0 ? 1 : -1;
            }
        }
        lastEvalScore = (r.over && Math.abs(lastEvalScore) >= 90f) ? lastEvalScore : r.score;
        lastMate = (r.over && Math.abs(lastEvalScore) >= 90f) ? lastMate : r.mate;
        lastDepth = r.depth;
        if (!r.moves.isEmpty()) lastBestMove = r.moves.get(0);
        synchronized (EVAL_HISTORY) {
            Activity top = Utils.topActivity();
            String screen = top != null ? top.getClass().getName() : "";
            if (!screen.isEmpty() && !screen.equals(lastTrackedScreen)) {
                archiveCurrentGameLocked();
                EVAL_HISTORY.clear();
                EVAL_PLIES.clear();
                gameArchived = false;
                lastTrackedScreen = screen;
            }
            int fullMove = parseFullMove(fen);
            boolean whiteTurn = fen.indexOf(" b ") < 0;
            int ply = Math.max(0, (fullMove - 1) * 2 + (whiteTurn ? 0 : 1));
            if (fullMove <= 1 && !fen.equals(lastTrackedFen)) {
                archiveCurrentGameLocked();
                EVAL_HISTORY.clear();
                EVAL_PLIES.clear();
                gameArchived = false;
                lastBlunderAtMs = 0L;
            }
            lastTrackedFen = fen;
            int existingIdx = EVAL_PLIES.indexOf(ply);
            if (existingIdx >= 0) {
                EVAL_HISTORY.set(existingIdx, clamped);
            } else {
                if (!EVAL_HISTORY.isEmpty()) {
                    float prev = EVAL_HISTORY.get(EVAL_HISTORY.size() - 1);
                    float moverLoss = whiteTurn ? (clamped - prev) : (prev - clamped);
                    if (moverLoss >= 1.5f) {
                        lastBlunderLoss = moverLoss;
                        lastBlunderByPlayer = (whiteTurn != lastPlayerIsWhite);
                        lastBlunderAtMs = System.currentTimeMillis();
                    }
                }
                if (EVAL_HISTORY.size() >= 300) {
                    EVAL_HISTORY.remove(0);
                    EVAL_PLIES.remove(0);
                }
                EVAL_PLIES.add(ply);
                EVAL_HISTORY.add(clamped);
            }
            if (r.over || Math.abs(r.mate) == 1) archiveCurrentGameLocked();
        }
    }

    private static void ensureRecentLoadedLocked() {
        if (RECENT_GAMES != null) return;
        RECENT_GAMES = new java.util.ArrayList<>();
        try {
            SharedPreferences prefs = Features.preferences();
            if (prefs == null) return;
            String raw = prefs.getString(RECENT_GAMES_KEY, null);
            if (raw == null || raw.isEmpty()) return;
            org.json.JSONArray arr = new org.json.JSONArray(raw);
            for (int i = 0; i < arr.length() && i < MAX_RECENT_GAMES; i++) {
                org.json.JSONObject o = arr.getJSONObject(i);
                org.json.JSONArray ea = o.optJSONArray("evals");
                float[] ev = new float[ea != null ? ea.length() : 0];
                for (int k = 0; k < ev.length; k++) ev[k] = (float) ea.optDouble(k, 0.0);
                RECENT_GAMES.add(new GameRecord(ev, o.optString("fen", ""), o.optString("best", ""),
                        (float) o.optDouble("lastEval", 0.0), o.optInt("lastMate", 0),
                        o.optBoolean("white", true), o.optLong("ts", 0L)));
            }
        } catch (Throwable ignored) {}
    }

    private static void archiveCurrentGameLocked() {
        if (gameArchived || EVAL_HISTORY.size() < 4) return;
        ensureRecentLoadedLocked();
        float[] evals = new float[EVAL_HISTORY.size()];
        for (int i = 0; i < evals.length; i++) evals[i] = EVAL_HISTORY.get(i);
        String fen = wanted != null ? wanted : lastTrackedFen;
        if (fen == null || fen.isEmpty()) return;
        if (!RECENT_GAMES.isEmpty() && fen.equals(RECENT_GAMES.get(0).fen)) {
            gameArchived = true;
            return;
        }
        RECENT_GAMES.add(0, new GameRecord(evals, fen, lastBestMove, lastEvalScore, lastMate, lastPlayerIsWhite, System.currentTimeMillis()));
        while (RECENT_GAMES.size() > MAX_RECENT_GAMES) RECENT_GAMES.remove(RECENT_GAMES.size() - 1);
        gameArchived = true;
        try {
            SharedPreferences prefs = Features.preferences();
            if (prefs == null) return;
            org.json.JSONArray arr = new org.json.JSONArray();
            for (GameRecord r : RECENT_GAMES) {
                org.json.JSONObject o = new org.json.JSONObject();
                org.json.JSONArray ea = new org.json.JSONArray();
                for (float v : r.evals) ea.put(Math.round(v * 100f) / 100f);
                o.put("evals", ea);
                o.put("fen", r.fen);
                o.put("best", r.bestMove);
                o.put("lastEval", r.lastEval);
                o.put("lastMate", r.lastMate);
                o.put("white", r.playerIsWhite);
                o.put("ts", r.timestamp);
                arr.put(o);
            }
            prefs.edit().putString(RECENT_GAMES_KEY, arr.toString()).apply();
        } catch (Throwable ignored) {}
    }

    public static final class PresetConfig {
        public String title;
        public boolean engineEnabled;
        public boolean arrows;
        public boolean bar;
        public boolean hideOpponentArrows;
        public boolean threatArrow;
        public boolean mateAnnouncement;
        public int depthIndex;
        public int lines;
        public int stockfishElo;
    }

    public static PresetConfig defaultPreset(int slot) {
        PresetConfig c = new PresetConfig();
        if (slot == 0) {
            c.title = "Quick";
            c.engineEnabled = true; c.arrows = true; c.bar = true;
            c.hideOpponentArrows = true; c.threatArrow = false; c.mateAnnouncement = true;
            c.depthIndex = 0; c.lines = 1; c.stockfishElo = SF_ELO_MAX;
        } else if (slot == 1) {
            c.title = "Deep";
            c.engineEnabled = true; c.arrows = true; c.bar = true;
            c.hideOpponentArrows = false; c.threatArrow = true; c.mateAnnouncement = true;
            c.depthIndex = DEPTHS.length - 1; c.lines = 3; c.stockfishElo = SF_ELO_MAX;
        } else {
            c.title = "Clean";
            c.engineEnabled = false; c.arrows = true; c.bar = true;
            c.hideOpponentArrows = true; c.threatArrow = false; c.mateAnnouncement = false;
            c.depthIndex = 1; c.lines = 2; c.stockfishElo = SF_ELO_MAX;
        }
        return c;
    }

    public static PresetConfig presetConfig(int slot) {
        int s = Math.max(0, Math.min(PRESET_COUNT - 1, slot));
        PresetConfig def = defaultPreset(s);
        SharedPreferences prefs = Features.preferences();
        String raw = prefs == null ? null : prefs.getString(PRESET_KEY_PREFIX + s, null);
        if (raw == null || raw.isEmpty()) return def;
        try {
            org.json.JSONObject j = new org.json.JSONObject(raw);
            String t = j.optString("title", def.title).trim();
            def.title = t.isEmpty() ? def.title : t;
            def.engineEnabled = j.optBoolean("engineEnabled", def.engineEnabled);
            def.arrows = j.optBoolean("arrows", def.arrows);
            def.bar = j.optBoolean("bar", def.bar);
            def.hideOpponentArrows = j.optBoolean("hideOpponentArrows", def.hideOpponentArrows);
            def.threatArrow = j.optBoolean("threatArrow", def.threatArrow);
            def.mateAnnouncement = j.optBoolean("mateAnnouncement", def.mateAnnouncement);
            def.depthIndex = Math.max(0, Math.min(DEPTHS.length - 1, j.optInt("depthIndex", def.depthIndex)));
            def.lines = Math.max(1, Math.min(3, j.optInt("lines", def.lines)));
            def.stockfishElo = Math.max(1300, Math.min(SF_ELO_MAX, j.optInt("stockfishElo", def.stockfishElo)));
        } catch (Throwable ignored) {}
        return def;
    }

    public static int activePreset() {
        SharedPreferences prefs = Features.preferences();
        return prefs == null ? -1 : prefs.getInt(ACTIVE_PRESET_KEY, -1);
    }

    public static void applyPreset(int slot) {
        SharedPreferences prefs = Features.preferences();
        if (prefs != null) prefs.edit().putInt(ACTIVE_PRESET_KEY, slot).apply();
        PresetConfig c = presetConfig(slot);
        Features.setEnabled(Features.STOCKFISH, c.engineEnabled);
        setArrows(c.arrows);
        setBar(c.bar);
        setHideOpponentArrows(c.hideOpponentArrows);
        setThreatArrow(c.threatArrow);
        setMateAnnouncement(c.mateAnnouncement);
        setDepthIndex(c.depthIndex);
        setLines(c.lines);
        setStockfishElo(c.stockfishElo);
        Arrows.invalidateAll();
    }
}
