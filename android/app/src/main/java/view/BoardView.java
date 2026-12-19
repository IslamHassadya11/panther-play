package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import model.Board;
import model.Game;
import model.Move;
import model.Piece;
import model.Player;
import model.Square;

/**
 * The board of a match, drawn from the model: the castles in the players' colors with their names, the squares
 * (start #, arrows, home lanes, stars, question ? in the color of their level, surprise gifts), the home in the middle
 * and the panther statues. It shows the board flat from above (2D), from the front with more tilt (3D, still, as
 * approved), or through the eyes of the panther of the player on turn (first person). The panthers that can move
 * glow; a tap picks one. A move walks the panther square by square.
 */
public final class BoardView extends View {

    /** How the board is looked at. */
    public enum ViewMode { FLAT, RAISED, FIRST_PERSON }

    /** The look of the board itself: the light board, or the black board. */
    public enum BoardLook { LIGHT, BLACK }

    /** The weather over the board, by day or by night. */
    public enum Weather { CLEAR, CLOUDY, RAIN, THUNDERSTORM }

    /** The looks of the minimap of first person, as on the computer. */
    public enum MinimapStyle {
        /** A round window around the panther, turned the way it looks. */
        ROUND,
        /** The whole board, small and flat. */
        FLAT
    }

    private static MinimapStyle minimap = MinimapStyle.ROUND;

    /** @param style the look of the minimap from now on, on every board */
    public static void setMinimap(MinimapStyle style) {
        minimap = style == null ? MinimapStyle.ROUND : style;
    }

    private static BoardLook look = BoardLook.LIGHT;
    private static Weather weather = Weather.CLEAR;
    private static boolean night;

    /**
     * Sets the look of every board, as chosen in Settings.
     *
     * @param boardLook  the light or the black board
     * @param atNight    {@code true} for night
     * @param newWeather the weather over the board
     */
    public static void setLook(BoardLook boardLook, boolean atNight, Weather newWeather) {
        look = boardLook == null ? BoardLook.LIGHT : boardLook;
        night = atNight;
        weather = newWeather == null ? Weather.CLEAR : newWeather;
    }

    /** @return {@code true} if the board is drawn dark: in dark mode, or the black board */
    private static boolean darkBoard() {
        return Ui.isDark() || look == BoardLook.BLACK;
    }

    /** @return {@code true} while it rains, with or without thunder */
    private static boolean wet() {
        return weather == Weather.RAIN || weather == Weather.THUNDERSTORM;
    }

    /** @return {@code true} while the board moves by itself: rain or a storm */
    private static boolean moving() {
        return wet();
    }

    /**
     * @return the see-through color the weather lays over the board, as on the computer, or 0 on a clear day
     */
    private static int boardShade() {
        boolean black = look == BoardLook.BLACK;
        if (night) {
            return wet() ? (black ? 0xD700000A : 0xC80C0E32) : black ? 0xCC010110 : 0xB8161453;
        }
        switch (weather) {
            case RAIN:
                return black ? 0x9602020C : 0x802F3B4B;
            case THUNDERSTORM:
                return black ? 0xBE000008 : 0x8C0B1228;
            case CLOUDY:
                return black ? 0x5A04040E : 0x46464C60;
            default:
                return 0;
        }
    }

    /** Seconds between two flashes of lightning in a thunderstorm. */
    private static final double FLASH_EVERY = 15;

    /**
     * @param seconds seconds since the app started
     * @return how bright the lightning is now: full, a short dip, bright again, then fading out within 0.45 seconds
     */
    private static double flash(double seconds) {
        double since = seconds % FLASH_EVERY;
        return since < 0.05 ? 1 : since < 0.09 ? 0.15 : since < 0.2 ? 0.8 : since < 0.45 ? 0.8 * (1 - (since - 0.2) / 0.25)
                : 0;
    }

    /**
     * Lays the weather over a part of the screen: behind the panthers the shade of the time and the weather, in front
     * of them the falling rain and the lightning of a storm.
     *
     * @param canvas the screen
     * @param area   the part of the screen the board takes
     * @param front  {@code false} for the shade, {@code true} for the rain and the lightning
     */
    private void paintWeather(Canvas canvas, Path area, boolean front) {
        int shade = boardShade();
        if (front ? !wet() : shade == 0) {
            return;
        }
        canvas.save();
        canvas.clipPath(area);
        RectF bounds = new RectF();
        area.computeBounds(bounds, true);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        if (!front) {
            paint.setColor(shade);
            canvas.drawRect(bounds, paint);
            canvas.restore();
            return;
        }
        double seconds = System.nanoTime() / 1e9;
        if (wet()) {
            // Light slanted drops falling across the board.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(Math.max(1f, Ui.dp(1.2f)));
            paint.setColor(night ? 0x8CC8D7FF : 0xA6FFFFFF);
            int drops = weather == Weather.THUNDERSTORM ? 70 : 48;
            float length = Ui.dp(16);
            for (int i = 0; i < drops; i++) {
                double seedX = (i * 0.6180339887) % 1;
                double seedY = (i * 0.7548776662) % 1;
                double fall = (seedY + seconds * (0.9 + (i % 5) * 0.08)) % 1;
                float x = (float) (bounds.left + ((seedX + fall * 0.12) % 1) * bounds.width());
                float y = (float) (bounds.top + fall * (bounds.height() + length) - length);
                canvas.drawLine(x, y, x - length * 0.25f, y + length, paint);
            }
            paint.setStrokeCap(Paint.Cap.BUTT);
        }
        if (weather == Weather.THUNDERSTORM) {
            double light = flash(seconds);
            if (light > 0) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.alpha(0xFFFFFFFF, (float) (0.45 * light)));
                canvas.drawRect(bounds, paint);
            }
        }
        canvas.restore();
    }

    /** Told which panther the user tapped. */
    public interface Listener {
        void pieceTapped(Piece piece);
    }

    private Game.State game;
    private Listener listener = piece -> {
    };
    private ViewMode mode = ViewMode.FLAT;
    private Set<Piece> glowing = Set.of();
    private Piece selected;
    private float zoom = 1f;

    // The walk of a moving panther.
    private Piece walker;
    private List<PointF> walk = List.of();
    private long walkStart;
    private int stepMillis = 150;
    private Runnable walkDone;
    private final Map<Piece, PointF> hidden = new HashMap<>();

    // The first-person eye: the panther it looks through, and its jump from one panther to another.
    private static final int JUMP_MILLIS = 550;
    private Piece eyePiece;
    private PointF eyeAt;
    private float eyeHeading;
    private PointF jumpFrom;
    private float jumpFromHeading;
    private long jumpStart;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    /** Draws pictures whole, never see-through with the color left in the paint of the shapes. */
    private final Paint pictures = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private float cell;
    private float originX;
    private float originY;
    private final Map<Piece, RectF> tapAreas = new HashMap<>();
    private Bitmap flatPicture;
    private int flatPictureKey;

    /**
     * @param context the app
     */
    public BoardView(Context context) {
        super(context);
        setFocusable(true);
    }

    /**
     * @param state the match to show
     */
    public void setGame(Game.State state) {
        game = state;
        flatPicture = null;
        invalidate();
    }

    /** @param onTap told which panther the user tapped */
    public void setListener(Listener onTap) {
        listener = onTap;
    }

    /** @param newMode how the board is looked at from now on */
    public void setMode(ViewMode newMode) {
        mode = newMode == null ? ViewMode.FLAT : newMode;
        invalidate();
    }

    /** @return how the board is looked at */
    public ViewMode mode() {
        return mode;
    }

    /**
     * @param pieces   the panthers that glow because they can be picked
     * @param picked   the panther picked now, or {@code null}
     */
    public void setChoices(Set<Piece> pieces, Piece picked) {
        glowing = pieces == null ? Set.of() : pieces;
        selected = picked;
        invalidate();
    }

    /** @param nearer how much nearer than the whole board, from 1 to 2 */
    public void setZoom(float nearer) {
        zoom = Math.max(1f, Math.min(2.2f, nearer));
        invalidate();
    }

    /** @return how much nearer than the whole board */
    public float zoom() {
        return zoom;
    }

    /** @param millis how long a panther takes for one square */
    public void setStepMillis(int millis) {
        stepMillis = Math.max(40, millis);
    }

    /** @return {@code true} while a panther walks */
    public boolean isWalking() {
        return walker != null;
    }

    /** Forgets the picture of the board, after the look or the colors changed. */
    public void refreshLook() {
        flatPicture = null;
        invalidate();
    }

    // ------------------------------------------------------------------ the walk

    /**
     * Shows a move: the panther walks from where it was, square by square, to where it is now. Captured panthers stay
     * where they were until it arrives.
     *
     * @param result the move, already made in the model
     * @param done   what to do when it arrives
     */
    public void animate(Move.Result result, Runnable done) {
        if (game == null) {
            done.run();
            return;
        }
        Piece piece = result.move().piece();
        List<PointF> points = new ArrayList<>();
        int from = result.move().from();
        points.add(from < 0 ? castleSlot(piece) : center(piece.path().get(Math.min(from, piece.path().size() - 1))));
        for (Square square : result.move().traversedSquares()) {
            points.add(center(square));
        }
        points.add(placeOf(piece));
        hidden.clear();
        for (Piece eaten : result.captured()) {
            hidden.put(eaten, center(result.move().destination()));
        }
        walker = piece;
        walk = points;
        walkStart = System.currentTimeMillis();
        walkDone = done;
        invalidate();
    }

    private void finishWalk() {
        walker = null;
        walk = List.of();
        hidden.clear();
        Runnable done = walkDone;
        walkDone = null;
        if (done != null) {
            done.run();
        }
    }

    // ------------------------------------------------------------------ places on the board

    private PointF center(Square square) {
        Board.GridPosition p = square.position();
        return new PointF(p.col() + 0.5f, p.row() + 0.5f);
    }

    private PointF castleSlot(Piece piece) {
        Board.GridArea area = game.board().castleArea(piece.owner().seat());
        int i = piece.number() - 1;
        if (i < 0 || i > 3) {
            i = Math.floorMod(piece.number(), 4);
        }
        float cx = area.col() + area.cols() / 2f;
        float cy = area.row() + area.rows() / 2f + 0.25f;
        float dx = area.cols() * 0.2f;
        float dy = area.rows() * 0.18f;
        return new PointF(cx + (i % 2 == 0 ? -dx : dx), cy + (i < 2 ? -dy : dy));
    }

    private PointF homePlace(Piece piece) {
        Board.GridArea middle = game.board().centerArea();
        float cx = middle.col() + middle.cols() / 2f;
        float cy = middle.row() + middle.rows() / 2f;
        float r = Math.min(middle.cols(), middle.rows()) * 0.22f;
        switch (piece.owner().seat()) {
            case TOP_LEFT:
                return new PointF(cx - r, cy - r * 0.2f);
            case TOP_RIGHT:
                return new PointF(cx + r * 0.2f, cy - r);
            case BOTTOM_RIGHT:
                return new PointF(cx + r, cy + r * 0.2f);
            default:
                return new PointF(cx - r * 0.2f, cy + r);
        }
    }

    private PointF placeOf(Piece piece) {
        if (piece.isInCastle()) {
            return castleSlot(piece);
        }
        if (piece.isFinished()) {
            return homePlace(piece);
        }
        return center(piece.currentSquare());
    }

    private int colorOf(Board.Seat seat) {
        for (Player player : game.players()) {
            if (player.seat() == seat) {
                return Ui.solid(player.color().rgb());
            }
        }
        return 0xFFB9B4CC;
    }

    private Player playerAt(Board.Seat seat) {
        for (Player player : game.players()) {
            if (player.seat() == seat) {
                return player;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int height = MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED ? width
                : Math.min(width, MeasureSpec.getSize(heightSpec));
        if (MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY) {
            height = MeasureSpec.getSize(heightSpec);
        }
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (game == null) {
            return;
        }
        tapAreas.clear();
        long now = System.currentTimeMillis();
        boolean walking = walker != null;
        if (walking && now - walkStart >= (long) stepMillis * (walk.size() - 1)) {
            walking = false;
        }
        switch (mode) {
            case FLAT:
                drawFlat(canvas);
                break;
            case RAISED:
                drawRaised(canvas, false);
                break;
            default:
                drawRaised(canvas, true);
                break;
        }
        if (walker != null) {
            if (walking) {
                postInvalidateOnAnimation();
            } else {
                post(this::finishWalk);
            }
        } else if (moving()) {
            postInvalidateOnAnimation();
        } else if (!glowing.isEmpty()) {
            postInvalidateDelayed(50);
        }
    }

    private float boardUnits() {
        return Math.max(game.board().cols(), game.board().rows()) + 1f;
    }

    /** The flat board from above, the whole of it or nearer around the panther picked. */
    private void drawFlat(Canvas canvas) {
        float units = boardUnits();
        cell = Math.min(getWidth(), getHeight()) / units * zoom;
        float boardSize = units * cell;
        float focusX = game.board().cols() / 2f;
        float focusY = game.board().rows() / 2f;
        if (zoom > 1.01f && selected != null) {
            PointF p = placeOf(selected);
            focusX = p.x;
            focusY = p.y;
        }
        originX = getWidth() / 2f - (focusX + 0.5f) * cell;
        originY = getHeight() / 2f - (focusY + 0.5f) * cell;
        originX = Math.min(0, Math.max(getWidth() - boardSize, originX));
        originY = Math.min(0, Math.max(getHeight() - boardSize, originY));
        if (zoom <= 1.01f) {
            originX = (getWidth() - boardSize) / 2;
            originY = (getHeight() - boardSize) / 2;
        }
        canvas.save();
        canvas.translate(originX + cell * 0.5f, originY + cell * 0.5f);
        paintBoard(canvas, cell);
        canvas.restore();
        // The weather on the board only.
        float left = originX + cell * 0.5f - cell * 0.42f;
        float top = originY + cell * 0.5f - cell * 0.42f;
        Path area = new Path();
        area.addRoundRect(new RectF(left, top, left + (game.board().cols() + 0.84f) * cell,
                top + (game.board().rows() + 0.84f) * cell), cell * 0.5f, cell * 0.5f, Path.Direction.CW);
        paintWeather(canvas, area, false);
        // The panthers, from the top of the board to the bottom.
        for (Drawn drawn : panthers()) {
            float x = originX + (drawn.place.x + 0.5f) * cell;
            float y = originY + (drawn.place.y + 0.5f) * cell;
            drawPanther(canvas, drawn.piece, x, y, cell * 0.95f, drawn.lift);
        }
        paintWeather(canvas, area, true);
        paintSpot(canvas);
        paintDragged(canvas);
    }

    /** The squares the tutorial points at, with a pulsing gold ring. */
    private void paintSpot(Canvas canvas) {
        if (spot.isEmpty()) {
            return;
        }
        float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 220.0));
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(2.5f) + pulse * Ui.dp(1.5f));
        paint.setColor(0xFFFFB020);
        for (Board.GridPosition p : spot) {
            RectF r = new RectF(originX + (p.col() + 0.5f) * cell, originY + (p.row() + 0.5f) * cell,
                    originX + (p.col() + 1.5f) * cell, originY + (p.row() + 1.5f) * cell);
            r.inset(-cell * 0.06f, -cell * 0.06f);
            canvas.drawRoundRect(r, cell * 0.2f, cell * 0.2f, paint);
        }
        postInvalidateDelayed(40);
    }

    /** The panther the admin takes across the board, under the finger, and the square under it lit. */
    private void paintDragged(Canvas canvas) {
        if (dragged == null || dragAt == null) {
            return;
        }
        int color = Ui.solid(dragged.owner().color().rgb());
        Square under = squareAt(dragAt.x, dragAt.y);
        if (under != null) {
            Board.GridPosition p = under.position();
            RectF r = new RectF(originX + (p.col() + 0.5f) * cell, originY + (p.row() + 0.5f) * cell,
                    originX + (p.col() + 1.5f) * cell, originY + (p.row() + 1.5f) * cell);
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Ui.alpha(color, 0.35));
            canvas.drawRect(r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(2.5f));
            paint.setColor(color);
            canvas.drawRect(r, paint);
        }
        Bitmap statue = Ui.statue(color);
        if (statue != null) {
            float h = cell * 1.6f;
            float w = h * statue.getWidth() / statue.getHeight();
            pictures.setAlpha(220);
            canvas.drawBitmap(statue, null, new RectF(dragAt.x - w / 2, dragAt.y - h * 0.9f, dragAt.x + w / 2,
                    dragAt.y + h * 0.1f), pictures);
            pictures.setAlpha(255);
        }
    }

    /**
     * The board seen at a slant: from the front with more tilt (3D), or low through the eyes of the panther of the
     * player on turn (first person). The board is drawn flat into a picture first, then laid at the slant; the
     * panthers stand up on it, nearer ones larger.
     */
    private void drawRaised(Canvas canvas, boolean eyes) {
        float units = boardUnits();
        int size = 1100;
        int key = (game.board().hashCode() * 31 + game.board().changes()) * 31 + (darkBoard() ? 1 : 0);
        if (flatPicture == null || flatPictureKey != key) {
            flatPicture = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas flat = new Canvas(flatPicture);
            float c = size / units;
            flat.translate(c * 0.5f, c * 0.5f);
            paintBoard(flat, c);
            flatPictureKey = key;
        }
        float unit = size / units;
        // Through the eyes the view follows the panther it looks through, and jumps from one panther to another.
        float leap = 0;
        if (eyes) {
            leap = updateEye();
        }
        Camera camera = new Camera();
        camera.save();
        camera.rotateX(eyes ? 62 - 26 * leap : 38);
        Matrix tilt = new Matrix();
        camera.getMatrix(tilt);
        camera.restore();
        // pre: from the picture of the board to the ground around the eye; proj: from the ground to the screen.
        Matrix pre = new Matrix();
        Matrix proj = new Matrix(tilt);
        float clipAhead = Float.MAX_VALUE;
        if (!eyes) {
            // The board around its middle, tilted back from the front, as large as the view allows.
            float ground = 360f / size;
            pre.postTranslate(-size / 2f, -size / 2f);
            pre.postScale(ground, ground);
            Matrix both = new Matrix(pre);
            both.postConcat(proj);
            RectF bounds = new RectF(0, 0, size, size);
            both.mapRect(bounds);
            float scale = Math.min(getWidth() * 0.96f / bounds.width(), getHeight() * 0.92f / bounds.height()) * zoom;
            proj.postScale(scale, scale);
            both = new Matrix(pre);
            both.postConcat(proj);
            RectF placedBoard = new RectF(0, 0, size, size);
            both.mapRect(placedBoard);
            proj.postTranslate(getWidth() / 2f - placedBoard.centerX(), getHeight() / 2f - placedBoard.centerY());
        } else {
            // Through the eyes: the board turned so the panther looks up the screen, the eye in its head.
            PointF at = eyeAt;
            float ground = 48f / unit;
            pre.postTranslate(-(at.x + 0.5f) * unit, -(at.y + 0.5f) * unit);
            pre.postRotate(-eyeHeading);
            pre.postScale(ground, ground);
            pre.postTranslate(0, -48f * 1.2f);
            clipAhead = 48f * 0.6f;
            float scale = getWidth() / 420f * zoom;
            proj.postScale(scale, scale);
            proj.postTranslate(getWidth() / 2f, getHeight() * 0.72f);
        }
        Matrix full = new Matrix(pre);
        full.postConcat(proj);
        canvas.save();
        canvas.clipRect(0, 0, getWidth(), getHeight());
        if (eyes) {
            // The sky ahead, behind the far edge of the board.
            paint.setShader(new android.graphics.LinearGradient(0, 0, 0, getHeight() * 0.6f, sky(), null,
                    Shader.TileMode.CLAMP));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setShader(null);
        }
        float[] corners = {0, 0, size, 0, size, size, 0, size};
        full.mapPoints(corners);
        if (!eyes) {
            Path edge = new Path();
            float depth = Ui.dp(10);
            edge.moveTo(corners[6], corners[7]);
            edge.lineTo(corners[4], corners[5]);
            edge.lineTo(corners[4], corners[5] + depth);
            edge.lineTo(corners[6], corners[7] + depth);
            edge.close();
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF5B2FC9);
            canvas.drawPath(edge, paint);
        }
        canvas.concat(proj);
        if (eyes) {
            canvas.clipRect(-100_000, -100_000, 100_000, clipAhead);
        }
        canvas.concat(pre);
        canvas.drawBitmap(flatPicture, 0, 0, pictures);
        canvas.restore();
        // The weather: on the board in 3D, over the whole view in first person.
        Path area = new Path();
        if (eyes) {
            area.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        } else {
            area.moveTo(corners[0], corners[1]);
            for (int k = 2; k < 8; k += 2) {
                area.lineTo(corners[k], corners[k + 1]);
            }
            area.close();
        }
        paintWeather(canvas, area, false);
        // The panthers stand on the board.
        float[] ground = new float[2];
        float[] point = new float[2];
        float[] beside = new float[2];
        List<Drawn> drawn = panthers();
        List<float[]> placed = new ArrayList<>();
        Piece eye = eyes ? followed() : null;
        for (int i = 0; i < drawn.size(); i++) {
            Drawn d = drawn.get(i);
            if (eyes && d.piece == eye) {
                continue;
            }
            ground[0] = (d.place.x + 0.5f) * unit;
            ground[1] = (d.place.y + 0.5f) * unit;
            pre.mapPoints(ground);
            if (ground[1] > clipAhead) {
                continue;
            }
            point[0] = (d.place.x + 0.5f) * unit;
            point[1] = (d.place.y + 0.5f) * unit;
            beside[0] = point[0] + unit;
            beside[1] = point[1];
            full.mapPoints(point);
            full.mapPoints(beside);
            float local = (float) Math.hypot(beside[0] - point[0], beside[1] - point[1]);
            if (point[1] < -local * 2 || point[1] > getHeight() + local * 2 || local > getWidth() * 0.6f) {
                continue;
            }
            placed.add(new float[]{point[0], point[1], local, i});
        }
        // The gold crown of the agreed 3D home stands in the middle of the home, among the panthers.
        Board.GridArea middle = game.board().centerArea();
        ground[0] = (middle.col() + middle.cols() / 2f + 0.5f) * unit;
        ground[1] = (middle.row() + middle.rows() / 2f + 0.5f) * unit;
        pre.mapPoints(ground);
        if (ground[1] <= clipAhead) {
            point[0] = (middle.col() + middle.cols() / 2f + 0.5f) * unit;
            point[1] = (middle.row() + middle.rows() / 2f + 0.5f) * unit;
            beside[0] = point[0] + unit;
            beside[1] = point[1];
            full.mapPoints(point);
            full.mapPoints(beside);
            float local = (float) Math.hypot(beside[0] - point[0], beside[1] - point[1]);
            if (local < getWidth() * 0.6f) {
                placed.add(new float[]{point[0], point[1], local, -1});
            }
        }
        placed.sort(Comparator.comparingDouble(p -> p[1]));
        for (float[] p : placed) {
            if (p[3] < 0) {
                paintCrown(canvas, p[0], p[1], p[2] * 0.62f);
                continue;
            }
            Drawn d = drawn.get((int) p[3]);
            drawPanther(canvas, d.piece, p[0], p[1] - p[2] * 0.42f, p[2] * 1.1f, d.lift);
        }
        paintWeather(canvas, area, true);
        if (eyes) {
            paintMinimap(canvas, unit);
        }
    }

    /**
     * The minimap in the corner of first person, as on the computer: round around the panther and turned the way it
     * looks, or the whole board small and flat; the panther as an arrow in its player's color and every other panther
     * as a dot.
     *
     * @param unit how wide a square is in the picture of the board
     */
    private void paintMinimap(Canvas canvas, float unit) {
        if (eyeAt == null) {
            return;
        }
        float d = Math.min(getWidth(), getHeight()) * 0.3f;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        float left = rtl ? getWidth() - Ui.dp(12) - d : Ui.dp(12);
        float top = getHeight() - Ui.dp(12) - d;
        RectF box = new RectF(left, top, left + d, top + d);
        boolean round = minimap == MinimapStyle.ROUND;
        Path window = new Path();
        if (round) {
            window.addOval(box, Path.Direction.CW);
        } else {
            window.addRoundRect(box, Ui.dp(12), Ui.dp(12), Path.Direction.CW);
        }
        float units = boardUnits();
        // From the picture of the board to the map.
        Matrix map = new Matrix();
        float eyeX = (eyeAt.x + 0.5f) * unit;
        float eyeY = (eyeAt.y + 0.5f) * unit;
        if (round) {
            float scale = d / (units * 0.46f * unit);
            map.postTranslate(-eyeX, -eyeY);
            map.postRotate(-eyeHeading);
            map.postScale(scale, scale);
            map.postTranslate(box.centerX(), box.centerY() + d * 0.15f);
        } else {
            float scale = d / (units * unit);
            map.postScale(scale, scale);
            map.postTranslate(left, top);
        }
        canvas.save();
        canvas.clipPath(window);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(darkBoard() ? 0xFF1E1A3A : 0xFFF7F4FD);
        canvas.drawRect(box, paint);
        canvas.save();
        canvas.concat(map);
        canvas.drawBitmap(flatPicture, 0, 0, pictures);
        canvas.restore();
        // Every panther on the board as a dot in its color.
        float[] at = new float[2];
        for (Player player : game.players()) {
            for (Piece piece : player.pieces()) {
                if (piece == eyePiece) {
                    continue;
                }
                PointF place = placeOf(piece);
                at[0] = (place.x + 0.5f) * unit;
                at[1] = (place.y + 0.5f) * unit;
                map.mapPoints(at);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.solid(player.color().rgb()));
                canvas.drawCircle(at[0], at[1], d * 0.03f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Ui.dp(1));
                paint.setColor(Ui.INK);
                canvas.drawCircle(at[0], at[1], d * 0.03f, paint);
            }
        }
        // The panther the eye looks through, as an arrow the way it looks.
        at[0] = eyeX;
        at[1] = eyeY;
        map.mapPoints(at);
        float turn = round ? 0 : eyeHeading;
        canvas.save();
        canvas.rotate(turn, at[0], at[1]);
        float s = d * 0.07f;
        Path arrow = new Path();
        arrow.moveTo(at[0], at[1] - s);
        arrow.lineTo(at[0] + s * 0.8f, at[1] + s * 0.8f);
        arrow.lineTo(at[0], at[1] + s * 0.4f);
        arrow.lineTo(at[0] - s * 0.8f, at[1] + s * 0.8f);
        arrow.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(eyePiece == null ? Ui.PURPLE : Ui.solid(eyePiece.owner().color().rgb()));
        canvas.drawPath(arrow, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(1.5f));
        paint.setColor(Ui.INK);
        canvas.drawPath(arrow, paint);
        canvas.restore();
        canvas.restore();
        // The frame: white, with an ink line.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(5));
        paint.setColor(0xFFFFFFFF);
        canvas.drawPath(window, paint);
        paint.setStrokeWidth(Ui.dp(2));
        paint.setColor(Ui.INK);
        canvas.drawPath(window, paint);
    }

    /**
     * Moves the first-person eye: onto the panther it follows now, along the squares while that panther walks, and in a
     * short jump when it changes to another panther, instead of switching at once.
     *
     * @return how high the jump is now, from 0 (on the ground) to 1 (at the top of the jump)
     */
    private float updateEye() {
        Piece eye = followed();
        PointF target;
        float heading;
        if (eye == null) {
            target = new PointF(game.board().cols() / 2f, game.board().rows() / 2f);
            heading = 0;
        } else if (eye == walker && walk.size() > 1) {
            // Along the squares of the walk, looking the way it goes.
            float t = (System.currentTimeMillis() - walkStart) / (float) stepMillis;
            int i = Math.max(0, Math.min(walk.size() - 2, (int) t));
            float f = Math.max(0, Math.min(1, t - i));
            PointF a = walk.get(i);
            PointF b = walk.get(i + 1);
            target = new PointF(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f);
            heading = b.equals(a) ? eyeHeading
                    : (float) Math.toDegrees(Math.atan2(b.x - a.x, -(b.y - a.y)));
        } else {
            target = placeOf(eye);
            heading = headingOf(eye);
        }
        long now = System.currentTimeMillis();
        if (eye != eyePiece) {
            if (eyePiece != null && eyeAt != null) {
                jumpFrom = new PointF(eyeAt.x, eyeAt.y);
                jumpFromHeading = eyeHeading;
                jumpStart = now;
            }
            eyePiece = eye;
        }
        float leap = 0;
        if (jumpFrom != null && now - jumpStart < JUMP_MILLIS) {
            float t = (now - jumpStart) / (float) JUMP_MILLIS;
            float eased = t * t * (3 - 2 * t);
            float turn = ((heading - jumpFromHeading) % 360 + 540) % 360 - 180;
            eyeAt = new PointF(jumpFrom.x + (target.x - jumpFrom.x) * eased,
                    jumpFrom.y + (target.y - jumpFrom.y) * eased);
            eyeHeading = jumpFromHeading + turn * eased;
            leap = (float) Math.sin(Math.PI * t);
            postInvalidateOnAnimation();
        } else {
            jumpFrom = null;
            eyeAt = target;
            eyeHeading = heading;
        }
        return leap;
    }

    /** @return the sky ahead in first person, from its top to the horizon, by the time of day and the weather */
    private static int[] sky() {
        if (night) {
            return wet() ? new int[]{0xFF05061A, 0xFF1A1D3A} : new int[]{0xFF0B0830, 0xFF2A1E5C};
        }
        switch (weather) {
            case CLOUDY:
                return new int[]{0xFF9AA5B8, 0xFFD5DBE5};
            case RAIN:
                return new int[]{0xFF5D6B80, 0xFFAAB5C4};
            case THUNDERSTORM:
                return new int[]{0xFF2B3346, 0xFF5B6478};
            default:
                return new int[]{0xFF7DD3FC, 0xFFE0F2FE};
        }
    }

    /**
     * The 3D gold crown of the agreed picture of the home: a round gold band seen a little from above, with its dark
     * inside showing at the top, six points standing on its rim with a gold ball on each tip, and small jewels on the
     * front of the band; shaded, without black outlines.
     *
     * @param x    the middle of its foot on the screen
     * @param foot where it stands
     * @param r    the half width of its band
     */
    private void paintCrown(Canvas canvas, float x, float foot, float r) {
        if (r < 3) {
            return;
        }
        float ry = r * 0.34f;
        float bottom = foot - r * 0.15f;
        float top = bottom - r * 0.78f;
        int light = 0xFFFFE38A;
        int gold = 0xFFF2B723;
        int deep = 0xFF9A6A0E;
        int inside = 0xFF6B4708;
        paint.setStyle(Paint.Style.FILL);
        int count = 6;
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < count; k++) {
                double a = k * 2 * Math.PI / count + Math.PI / count;
                boolean back = Math.sin(a) < 0;
                if (back != (pass == 0)) {
                    continue;
                }
                float bx = (float) (x + Math.cos(a) * r);
                float by = (float) (top + Math.sin(a) * ry);
                float half = r * 0.36f;
                float tipX = (float) (x + Math.cos(a) * r * 0.92);
                float tipY = by - r * 0.95f;
                float side = (float) (half * Math.abs(Math.sin(a)) + half * 0.4);
                Path point = new Path();
                point.moveTo(bx - side, by);
                point.quadTo(tipX - half * 0.2f, tipY + r * 0.35f, tipX, tipY);
                point.quadTo(tipX + half * 0.2f, tipY + r * 0.35f, bx + side, by);
                point.close();
                float shade = (float) ((Math.cos(a) + 1) / 2);
                paint.setShader(new android.graphics.LinearGradient(bx - half, tipY, bx + half, by,
                        back ? Ui.mix(gold, deep, 0.55f) : Ui.mix(light, gold, 1 - shade),
                        back ? deep : Ui.mix(gold, deep, 1 - shade * 0.8f), Shader.TileMode.CLAMP));
                canvas.drawPath(point, paint);
                float ball = r * 0.13f;
                paint.setShader(new RadialGradient(tipX - ball * 0.4f, tipY - ball * 0.4f, ball * 1.6f,
                        new int[]{0xFFFFF4C2, back ? deep : gold}, null, Shader.TileMode.CLAMP));
                canvas.drawCircle(tipX, tipY, ball, paint);
            }
            if (pass == 0) {
                // The dark inside of the crown, seen from above, then the band in front of it.
                paint.setShader(null);
                paint.setColor(inside);
                canvas.drawOval(new RectF(x - r, top - ry, x + r, top + ry), paint);
                Path band = new Path();
                band.moveTo(x - r, top);
                band.lineTo(x - r, bottom);
                band.arcTo(new RectF(x - r, bottom - ry, x + r, bottom + ry), 180, -180);
                band.lineTo(x + r, top);
                band.arcTo(new RectF(x - r, top - ry, x + r, top + ry), 0, 180);
                band.close();
                paint.setShader(new android.graphics.LinearGradient(x - r, 0, x + r, 0,
                        new int[]{gold, light, gold, deep}, new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawPath(band, paint);
                paint.setShader(null);
                // A bright rim along the top of the band.
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(Math.max(1, r * 0.08f));
                paint.setColor(0xFFFFF0B0);
                canvas.drawArc(new RectF(x - r, top - ry, x + r, top + ry), 0, 180, false, paint);
                paint.setStrokeCap(Paint.Cap.BUTT);
                paint.setStyle(Paint.Style.FILL);
                // The jewels on the front of the band.
                int[] jewels = {0xFFE0245E, 0xFF22C55E, 0xFF2E9BFF};
                for (int j = 0; j < 3; j++) {
                    double a = Math.PI * (0.3 + j * 0.2);
                    float jx = (float) (x + Math.cos(a) * r * 0.75);
                    float jy = (float) ((top + bottom) / 2 + Math.sin(a) * ry * 0.9);
                    float size = r * 0.16f;
                    paint.setColor(jewels[j]);
                    canvas.drawOval(new RectF(jx - size, jy - size * 0.8f, jx + size, jy + size * 0.8f), paint);
                    paint.setColor(0xAAFFFFFF);
                    canvas.drawOval(new RectF(jx - size * 0.45f, jy - size * 0.55f, jx + size * 0.05f,
                            jy - size * 0.15f), paint);
                }
            }
        }
        paint.setShader(null);
    }

    /** @return the panther the first-person eye follows: the picked one, or the lead panther of the player on turn */
    private Piece followed() {
        if (selected != null) {
            return selected;
        }
        Player player = game.currentPlayer();
        Piece best = null;
        for (Piece piece : player.pieces()) {
            if (piece.isOnBoard() && (best == null || piece.progress() > best.progress())) {
                best = piece;
            }
        }
        if (best == null) {
            best = player.pieces().get(0);
        }
        return walker != null && walker.owner() == player ? walker : best;
    }

    /** @return the way the panther looks along its path, in degrees from up the board, turning right */
    private float headingOf(Piece piece) {
        if (piece == null) {
            return 0;
        }
        List<Square> path = piece.path();
        int index = Math.max(0, Math.min(path.size() - 2, piece.isInCastle() ? 0 : piece.progress()));
        Board.GridPosition a = path.get(index).position();
        Board.GridPosition b = path.get(Math.min(path.size() - 1, index + 2)).position();
        return (float) Math.toDegrees(Math.atan2(b.col() - a.col(), -(b.row() - a.row())));
    }

    /** A panther to draw, where it is now on the board, and how high it hops. */
    private record Drawn(Piece piece, PointF place, float lift) {
    }

    private List<Drawn> panthers() {
        List<Drawn> list = new ArrayList<>();
        Map<String, Integer> sharing = new HashMap<>();
        long now = System.currentTimeMillis();
        for (Player player : game.players()) {
            for (Piece piece : player.pieces()) {
                PointF place;
                float lift = 0;
                if (piece == walker && walk.size() > 1) {
                    float t = (now - walkStart) / (float) stepMillis;
                    int i = Math.min(walk.size() - 2, (int) t);
                    float f = Math.min(1, t - i);
                    PointF a = walk.get(i);
                    PointF b = walk.get(i + 1);
                    place = new PointF(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f);
                    lift = (float) Math.sin(Math.PI * f) * 0.35f;
                } else if (hidden.containsKey(piece)) {
                    place = hidden.get(piece);
                } else {
                    place = placeOf(piece);
                }
                if (!piece.isInCastle() && piece != walker) {
                    String spot = Math.round(place.x * 10) + ":" + Math.round(place.y * 10);
                    int already = sharing.merge(spot, 1, Integer::sum) - 1;
                    if (already > 0) {
                        place = new PointF(place.x + 0.16f * already, place.y - 0.12f * already);
                    }
                }
                list.add(new Drawn(piece, place, lift));
            }
        }
        list.sort(Comparator.comparingDouble(d -> d.place.y));
        return list;
    }

    private void drawPanther(Canvas canvas, Piece piece, float x, float y, float size, float lift) {
        int color = Ui.solid(piece.owner().color().rgb());
        float hop = lift * size;
        boolean glow = glowing.contains(piece);
        if (glow || piece == selected) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 180.0));
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(x, y + size * 0.18f, size * 0.62f,
                    new int[]{Ui.alpha(color, 0.75), Ui.alpha(color, 0)}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y + size * 0.18f, size * 0.62f, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(piece == selected ? Ui.dp(3) : Ui.dp(2) + pulse * Ui.dp(1.2f));
            paint.setColor(piece == selected ? Ui.ink() : 0xFFFFFFFF);
            canvas.drawOval(new RectF(x - size * 0.42f, y + size * 0.05f, x + size * 0.42f, y + size * 0.36f), paint);
        }
        // Its shadow on the board.
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(0x44000000);
        canvas.drawOval(new RectF(x - size * 0.3f, y + size * 0.18f, x + size * 0.3f, y + size * 0.32f), paint);
        Bitmap statue = Ui.statue(color);
        float h = size * 1.05f;
        float w = statue == null ? h * 0.7f : h * statue.getWidth() / (float) statue.getHeight();
        RectF where = new RectF(x - w / 2, y + size * 0.28f - h - hop, x + w / 2, y + size * 0.28f - hop);
        if (statue != null) {
            canvas.drawBitmap(statue, null, where, pictures);
        } else {
            paint.setColor(color);
            canvas.drawOval(where, paint);
        }
        tapAreas.put(piece, new RectF(where.left - size * 0.15f, where.top, where.right + size * 0.15f,
                where.bottom + size * 0.1f));
    }

    // ------------------------------------------------------------------ the flat board

    /**
     * Paints the board without its panthers, its grid starting at 0,0, every square c wide.
     */
    private void paintBoard(Canvas canvas, float c) {
        Board board = game.board();
        float w = board.cols() * c;
        float h = board.rows() * c;
        // The frame of the board.
        RectF frame = new RectF(-c * 0.42f, -c * 0.42f, w + c * 0.42f, h + c * 0.42f);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(darkBoard() ? 0xFF1E1A3A : 0xFFF7F4FD);
        canvas.drawRoundRect(frame, c * 0.5f, c * 0.5f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(c * 0.14f);
        paint.setColor(0xFF9B6BFF);
        canvas.drawRoundRect(frame, c * 0.5f, c * 0.5f, paint);
        paint.setStrokeWidth(c * 0.04f);
        paint.setColor(0xFFD9CCFF);
        RectF inner = new RectF(frame);
        inner.inset(c * 0.14f, c * 0.14f);
        canvas.drawRoundRect(inner, c * 0.4f, c * 0.4f, paint);
        for (Board.Seat seat : Board.Seat.values()) {
            paintCastle(canvas, seat, board.castleArea(seat), c);
        }
        for (Square square : board.squares()) {
            if (square.type() != Square.Type.FINISH) {
                paintSquare(canvas, square, c);
            }
        }
        paintCenter(canvas, board.centerArea(), c);
    }

    private RectF rect(Board.GridArea area, float c) {
        return new RectF(area.col() * c, area.row() * c, (area.col() + area.cols()) * c, (area.row() + area.rows()) * c);
    }

    private void paintCastle(Canvas canvas, Board.Seat seat, Board.GridArea area, float c) {
        RectF r = rect(area, c);
        r.inset(c * 0.12f, c * 0.12f);
        int color = colorOf(seat);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.mix(color, darkBoard() ? 0xFF1E1A3A : 0xFFFFFFFF, 0.78));
        canvas.drawRoundRect(r, c * 0.4f, c * 0.4f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(c * 0.13f);
        paint.setColor(color);
        canvas.drawRoundRect(r, c * 0.4f, c * 0.4f, paint);
        RectF den = rect(area, c);
        den.inset(c * 0.8f, c * 0.8f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(darkBoard() ? 0x55000000 : 0xBFF2F0F8);
        canvas.drawRoundRect(den, c * 0.3f, c * 0.3f, paint);
        Player owner = playerAt(seat);
        for (int i = 0; i < 4; i++) {
            float cx = area.col() + area.cols() / 2f + (i % 2 == 0 ? -1 : 1) * area.cols() * 0.2f;
            float cy = area.row() + area.rows() / 2f + 0.25f + (i < 2 ? -1 : 1) * area.rows() * 0.18f;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1, c * 0.05f));
            paint.setColor(Ui.alpha(color, 0.45));
            canvas.drawCircle(cx * c, cy * c, c * 0.52f, paint);
        }
        String label = owner == null ? Texts.get("board.freeCorner") : owner.name();
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Ui.body(true));
        paint.setTextSize(Math.max(8, c * 0.42f));
        Ui.fit(paint, label, den.width() - c * 0.2f, 6);
        int named = darkBoard() ? 0xFFFFFFFF : Ui.text();
        paint.setColor(owner == null ? (darkBoard() ? 0xFFB4B4CC : Ui.muted()) : named);
        canvas.drawText(label, den.centerX() - paint.measureText(label) / 2, den.top + paint.getTextSize() * 1.05f,
                paint);
    }

    private void paintSquare(Canvas canvas, Square square, float c) {
        Board.GridPosition p = square.position();
        RectF tile = new RectF(p.col() * c, p.row() * c, (p.col() + 1) * c, (p.row() + 1) * c);
        tile.inset(c * 0.06f, c * 0.06f);
        int seatColor = square.owner() == null ? 0xFFDDD8EE : colorOf(square.owner());
        int surface = darkBoard() ? 0xFF2A2550 : 0xFFFFFFFF;
        int fill;
        switch (square.type()) {
            case START:
                fill = surface;
                break;
            case ARROW:
                fill = Ui.mix(seatColor, surface, 0.62);
                break;
            case HOME_LANE:
                fill = Ui.mix(seatColor, surface, 0.7);
                break;
            default:
                fill = darkBoard() ? 0xFF241F45 : 0xFFF4F2FA;
        }
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        canvas.drawRoundRect(tile, c * 0.2f, c * 0.2f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1, c * 0.03f));
        paint.setColor(darkBoard() ? 0x33FFFFFF : 0xFFE6E1F2);
        canvas.drawRoundRect(tile, c * 0.2f, c * 0.2f, paint);
        float cx = tile.centerX();
        float cy = tile.centerY();
        switch (square.type()) {
            case START:
                neonTile(canvas, tile, seatColor, "#", c);
                break;
            case QUESTION:
                neonTile(canvas, tile, levelColor(square.questionLevel()), "?", c);
                break;
            case SURPRISE:
                neonTile(canvas, tile, 0xFFFF4FD8, null, c);
                gift(canvas, cx, cy, c * 0.5f);
                break;
            case STAR:
                star(canvas, cx, cy, c * 0.32f, 0xFFFFC93D);
                break;
            case ARROW:
                arrow(canvas, square, cx, cy, c, seatColor);
                break;
            case HOME_LANE:
                chevrons(canvas, square, cx, cy, c, seatColor);
                break;
            default:
                break;
        }
    }

    private static int levelColor(Game.Level level) {
        if (level == null) {
            return 0xFF22C55E;
        }
        switch (level) {
            case EASY:
                return 0xFF22C55E;
            case MEDIUM:
                return 0xFFEAB308;
            default:
                return 0xFFEF4444;
        }
    }

    private void neonTile(Canvas canvas, RectF tile, int color, String glyph, float c) {
        RectF box = new RectF(tile);
        box.inset(c * 0.04f, c * 0.04f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(darkBoard() ? 0xFF0E1230 : 0xFFFFFFFF);
        canvas.drawRoundRect(box, c * 0.22f, c * 0.22f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1, c * 0.06f));
        paint.setColor(color);
        canvas.drawRoundRect(box, c * 0.22f, c * 0.22f, paint);
        if (glyph != null) {
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Ui.body(true));
            paint.setTextSize(c * 0.62f);
            paint.setColor(color);
            Paint.FontMetrics fm = paint.getFontMetrics();
            canvas.drawText(glyph, box.centerX() - paint.measureText(glyph) / 2,
                    box.centerY() - (fm.ascent + fm.descent) / 2, paint);
        }
    }

    private void gift(Canvas canvas, float cx, float cy, float s) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFF4FD8);
        RectF box = new RectF(cx - s * 0.42f, cy - s * 0.1f, cx + s * 0.42f, cy + s * 0.45f);
        canvas.drawRoundRect(box, s * 0.08f, s * 0.08f, paint);
        RectF lid = new RectF(cx - s * 0.5f, cy - s * 0.3f, cx + s * 0.5f, cy - s * 0.06f);
        canvas.drawRoundRect(lid, s * 0.08f, s * 0.08f, paint);
        paint.setColor(0xFFFFFFFF);
        canvas.drawRect(cx - s * 0.07f, cy - s * 0.3f, cx + s * 0.07f, cy + s * 0.45f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(s * 0.09f);
        paint.setColor(0xFFFF4FD8);
        canvas.drawOval(new RectF(cx - s * 0.32f, cy - s * 0.55f, cx - s * 0.02f, cy - s * 0.3f), paint);
        canvas.drawOval(new RectF(cx + s * 0.02f, cy - s * 0.55f, cx + s * 0.32f, cy - s * 0.3f), paint);
    }

    private void star(Canvas canvas, float cx, float cy, float r, int color) {
        Path star = new Path();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI / 5 * i - Math.PI / 2;
            float rr = i % 2 == 0 ? r : r * 0.45f;
            float x = cx + (float) Math.cos(a) * rr;
            float y = cy + (float) Math.sin(a) * rr;
            if (i == 0) {
                star.moveTo(x, y);
            } else {
                star.lineTo(x, y);
            }
        }
        star.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawPath(star, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r * 0.12f);
        paint.setColor(0xFFB7791F);
        canvas.drawPath(star, paint);
    }

    /** @return the way to the next square of the square's own path, as dx and dy */
    private int[] wayOf(Square square) {
        if (square.owner() == null) {
            return new int[]{1, 0};
        }
        List<Square> path = game.board().pathFor(square.owner());
        int index = path.indexOf(square);
        if (index < 0 || index + 1 >= path.size()) {
            return new int[]{1, 0};
        }
        Board.GridPosition next = path.get(index + 1).position();
        return new int[]{Integer.signum(next.col() - square.position().col()),
                Integer.signum(next.row() - square.position().row())};
    }

    private void arrow(Canvas canvas, Square square, float cx, float cy, float c, int color) {
        int[] way = wayOf(square);
        float s = c * 0.26f;
        Path tri = new Path();
        tri.moveTo(cx + way[0] * s, cy + way[1] * s);
        tri.lineTo(cx - way[0] * s - way[1] * s, cy - way[1] * s + way[0] * s);
        tri.lineTo(cx - way[0] * s + way[1] * s, cy - way[1] * s - way[0] * s);
        tri.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.mix(color, 0xFF000000, 0.15));
        canvas.drawPath(tri, paint);
    }

    private void chevrons(Canvas canvas, Square square, float cx, float cy, float c, int color) {
        int[] way = wayOf(square);
        float s = c * 0.17f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.2f, c * 0.07f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(Ui.mix(color, 0xFF000000, 0.1));
        for (int k = 0; k < 2; k++) {
            float off = (k - 0.5f) * s * 1.3f;
            float tipX = cx + way[0] * (s + off);
            float tipY = cy + way[1] * (s + off);
            Path chevron = new Path();
            chevron.moveTo(tipX - way[0] * s - way[1] * s, tipY - way[1] * s + way[0] * s);
            chevron.lineTo(tipX, tipY);
            chevron.lineTo(tipX - way[0] * s + way[1] * s, tipY - way[1] * s - way[0] * s);
            canvas.drawPath(chevron, paint);
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private void paintCenter(Canvas canvas, Board.GridArea area, float c) {
        RectF r = rect(area, c);
        float cx = r.centerX();
        float cy = r.centerY();
        Board.Seat[] order = {Board.Seat.TOP_RIGHT, Board.Seat.BOTTOM_RIGHT, Board.Seat.BOTTOM_LEFT,
                Board.Seat.TOP_LEFT};
        float[][] corners = {{r.left, r.top}, {r.right, r.top}, {r.right, r.bottom}, {r.left, r.bottom}};
        for (int i = 0; i < 4; i++) {
            Path tri = new Path();
            tri.moveTo(cx, cy);
            tri.lineTo(corners[i][0], corners[i][1]);
            tri.lineTo(corners[(i + 1) % 4][0], corners[(i + 1) % 4][1]);
            tri.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Ui.mix(colorOf(order[i]), 0xFFFFFFFF, 0.15));
            canvas.drawPath(tri, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(c * 0.08f);
        paint.setColor(0xFFFFFFFF);
        canvas.drawRect(r, paint);
    }

    // ------------------------------------------------------------------ taps

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (testEdits != null && mode == ViewMode.FLAT && game != null && testTouch(event)) {
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            return true;
        }
        if (event.getAction() != MotionEvent.ACTION_UP || game == null) {
            return super.onTouchEvent(event);
        }
        Piece best = pieceAt(event.getX(), event.getY());
        if (best != null) {
            listener.pieceTapped(best);
            performClick();
        } else if (testEdits != null && mode == ViewMode.FLAT) {
            Square square = squareAt(event.getX(), event.getY());
            if (square != null) {
                testEdits.squareClicked(square);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ the test panel and the tutorial

    /**
     * What the board tells the admin's test panel in a test game: a panther dropped somewhere, a square tapped.
     */
    public interface TestEdits {

        /**
         * @param piece    the panther the admin took
         * @param square   the square it was dropped on: a square of the board, the home square of its path when it
         *                 was dropped on the home in the middle, or {@code null} off the track
         * @param inCastle {@code true} if it was dropped in its own castle
         */
        void pantherDropped(Piece piece, Square square, boolean inCastle);

        /** @param square the square the admin tapped */
        void squareClicked(Square square);
    }

    private TestEdits testEdits;
    /** The panther the admin is taking across the board, or {@code null}. */
    private Piece dragged;
    private PointF dragAt;
    private PointF downAt;
    /** The squares the tutorial points at, or none. */
    private List<Board.GridPosition> spot = List.of();

    /** @param edits the test panel of a test game, or {@code null} */
    public void setTestEdits(TestEdits edits) {
        testEdits = edits;
        dragged = null;
        dragAt = null;
    }

    /** @param cells the squares the tutorial points at now, or an empty list */
    public void setSpot(List<Board.GridPosition> cells) {
        spot = cells == null ? List.of() : List.copyOf(cells);
        invalidate();
    }

    /** Takes a panther across the flat board in a test game. */
    private boolean testTouch(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downAt = new PointF(x, y);
                dragged = walker == null ? pieceAt(x, y) : null;
                dragAt = null;
                return dragged != null;
            case MotionEvent.ACTION_MOVE:
                if (dragged != null && (dragAt != null || Math.hypot(x - downAt.x, y - downAt.y) > Ui.dp(8))) {
                    dragAt = new PointF(x, y);
                    getParent().requestDisallowInterceptTouchEvent(true);
                    invalidate();
                }
                return dragged != null;
            case MotionEvent.ACTION_UP:
                if (dragged != null && dragAt != null) {
                    Piece piece = dragged;
                    dragged = null;
                    dragAt = null;
                    invalidate();
                    drop(piece, x, y);
                    return true;
                }
                dragged = null;
                dragAt = null;
                return false;
            default:
                dragged = null;
                dragAt = null;
                invalidate();
                return false;
        }
    }

    private void drop(Piece piece, float x, float y) {
        int col = (int) Math.floor((x - originX) / cell - 0.5f);
        int row = (int) Math.floor((y - originY) / cell - 0.5f);
        Board board = game.board();
        if (inside(board.castleArea(piece.owner().seat()), row, col)) {
            testEdits.pantherDropped(piece, null, true);
        } else if (inside(board.centerArea(), row, col)) {
            testEdits.pantherDropped(piece, piece.path().get(piece.lastIndex()), false);
        } else {
            testEdits.pantherDropped(piece, squareAt(x, y), false);
        }
    }

    private static boolean inside(Board.GridArea area, int row, int col) {
        return row >= area.row() && row < area.row() + area.rows() && col >= area.col()
                && col < area.col() + area.cols();
    }

    /** @return the square of the flat board under a point of the view, or {@code null} */
    private Square squareAt(float x, float y) {
        if (mode != ViewMode.FLAT || cell <= 0) {
            return null;
        }
        int col = (int) Math.floor((x - originX) / cell - 0.5f);
        int row = (int) Math.floor((y - originY) / cell - 0.5f);
        for (Square square : game.board().squares()) {
            if (square.position().row() == row && square.position().col() == col) {
                return square;
            }
        }
        return null;
    }

    /** @return the panther under a point of the view, the one that may move first, or {@code null} */
    private Piece pieceAt(float x, float y) {
        Piece best = null;
        double nearest = Double.MAX_VALUE;
        for (Map.Entry<Piece, RectF> area : tapAreas.entrySet()) {
            RectF r = area.getValue();
            if (r.contains(x, y)) {
                double d = Math.hypot(r.centerX() - x, r.centerY() - y);
                boolean glows = glowing.contains(area.getKey());
                if (glows) {
                    d -= 10_000;
                }
                if (d < nearest) {
                    nearest = d;
                    best = area.getKey();
                }
            }
        }
        return best;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
