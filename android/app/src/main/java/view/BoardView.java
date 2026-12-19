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

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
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
        // The panthers, from the top of the board to the bottom.
        for (Drawn drawn : panthers()) {
            float x = originX + (drawn.place.x + 0.5f) * cell;
            float y = originY + (drawn.place.y + 0.5f) * cell;
            drawPanther(canvas, drawn.piece, x, y, cell * 0.95f, drawn.lift);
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
        int key = game.board().hashCode() * 31 + (Ui.isDark() ? 1 : 0);
        if (flatPicture == null || flatPictureKey != key) {
            flatPicture = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas flat = new Canvas(flatPicture);
            float c = size / units;
            flat.translate(c * 0.5f, c * 0.5f);
            paintBoard(flat, c);
            flatPictureKey = key;
        }
        float unit = size / units;
        Camera camera = new Camera();
        camera.save();
        camera.rotateX(eyes ? 62 : 38);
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
            Piece eye = followed();
            PointF at = eye == null ? new PointF(game.board().cols() / 2f, game.board().rows() / 2f) : placeOf(eye);
            float ground = 48f / unit;
            pre.postTranslate(-(at.x + 0.5f) * unit, -(at.y + 0.5f) * unit);
            pre.postRotate(-headingOf(eye));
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
            paint.setShader(new android.graphics.LinearGradient(0, 0, 0, getHeight() * 0.6f,
                    Ui.isDark() ? new int[]{0xFF0B0830, 0xFF2A1E5C} : new int[]{0xFF7DD3FC, 0xFFE0F2FE}, null,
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
        canvas.drawBitmap(flatPicture, 0, 0, paint);
        canvas.restore();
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
        placed.sort(Comparator.comparingDouble(p -> p[1]));
        for (float[] p : placed) {
            Drawn d = drawn.get((int) p[3]);
            drawPanther(canvas, d.piece, p[0], p[1] - p[2] * 0.42f, p[2] * 1.1f, d.lift);
        }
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
            canvas.drawBitmap(statue, null, where, paint);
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
        paint.setColor(Ui.isDark() ? 0xFF1E1A3A : 0xFFF7F4FD);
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
        paint.setColor(Ui.mix(color, Ui.isDark() ? 0xFF1E1A3A : 0xFFFFFFFF, 0.78));
        canvas.drawRoundRect(r, c * 0.4f, c * 0.4f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(c * 0.13f);
        paint.setColor(color);
        canvas.drawRoundRect(r, c * 0.4f, c * 0.4f, paint);
        RectF den = rect(area, c);
        den.inset(c * 0.8f, c * 0.8f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.isDark() ? 0x55000000 : 0xBFF2F0F8);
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
        paint.setColor(owner == null ? Ui.muted() : Ui.text());
        canvas.drawText(label, den.centerX() - paint.measureText(label) / 2, den.top + paint.getTextSize() * 1.05f,
                paint);
    }

    private void paintSquare(Canvas canvas, Square square, float c) {
        Board.GridPosition p = square.position();
        RectF tile = new RectF(p.col() * c, p.row() * c, (p.col() + 1) * c, (p.row() + 1) * c);
        tile.inset(c * 0.06f, c * 0.06f);
        int seatColor = square.owner() == null ? 0xFFDDD8EE : colorOf(square.owner());
        int surface = Ui.isDark() ? 0xFF2A2550 : 0xFFFFFFFF;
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
                fill = Ui.isDark() ? 0xFF241F45 : 0xFFF4F2FA;
        }
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        canvas.drawRoundRect(tile, c * 0.2f, c * 0.2f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1, c * 0.03f));
        paint.setColor(Ui.isDark() ? 0x33FFFFFF : 0xFFE6E1F2);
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
        paint.setColor(Ui.isDark() ? 0xFF0E1230 : 0xFFFFFFFF);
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
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            return true;
        }
        if (event.getAction() != MotionEvent.ACTION_UP || game == null) {
            return super.onTouchEvent(event);
        }
        Piece best = null;
        double nearest = Double.MAX_VALUE;
        for (Map.Entry<Piece, RectF> area : tapAreas.entrySet()) {
            RectF r = area.getValue();
            if (r.contains(event.getX(), event.getY())) {
                double d = Math.hypot(r.centerX() - event.getX(), r.centerY() - event.getY());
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
        if (best != null) {
            listener.pieceTapped(best);
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
