package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * The screens before a game, as in the approved phone mock-ups: who is playing (guest or admin), the admin login and
 * the main menu with the music bar.
 */
public final class StartScreens {

    private StartScreens() {
    }

    /**
     * @param context the app
     * @param content the column of the screen
     * @return the column in a scroll view on the background, with room around it
     */
    static ScrollView scrolling(Context context, LinearLayout content) {
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        content.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(22));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    /**
     * @param context the app
     * @param start   the view at the start of the line, or {@code null}
     * @param more    a view next to it, or {@code null}
     * @param gear    the gear key, or {@code null}
     * @return the top line of a screen: BACK and a tag at the start, the gear at the end
     */
    static LinearLayout topLine(Context context, View start, View more, View gear) {
        LinearLayout line = Widgets.row(context);
        if (start != null) {
            line.addView(start, Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (more != null) {
            LinearLayout.LayoutParams params = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMarginStart(Ui.dp(8));
            line.addView(more, params);
        }
        line.addView(Widgets.filler(context));
        if (gear != null) {
            line.addView(gear);
        }
        return line;
    }

    /**
     * @param context the app
     * @param size    its width in dp
     * @return the logo of the game for the look now
     */
    static ImageView logo(Context context, int size) {
        ImageView logo = new ImageView(context);
        logo.setImageBitmap(Ui.image(Ui.isDark() ? "images/logo_dark.png" : "images/logo_light.png"));
        logo.setAdjustViewBounds(true);
        LinearLayout.LayoutParams params = Widgets.lp(Ui.dp(size), ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        logo.setLayoutParams(params);
        logo.setContentDescription(Texts.get("app.window"));
        return logo;
    }

    /**
     * @param context the app
     * @param bitmap  a picture
     * @param size    its size in dp
     * @return the picture in a square view
     */
    static ImageView picture(Context context, Bitmap bitmap, int size) {
        ImageView image = new ImageView(context);
        image.setImageBitmap(bitmap);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setLayoutParams(Widgets.lp(Ui.dp(size), Ui.dp(size)));
        return image;
    }

    // ------------------------------------------------------------------ who is playing

    /** Told what the user chose on the welcome screen. */
    public interface WelcomeListener {
        void guestChosen();

        void adminChosen();

        void exitChosen();

        void settingsChosen();
    }

    /**
     * @param context  the app
     * @param listener told what the user chooses
     * @return WHO'S PLAYING TODAY?: I'm a Guest, I'm the Admin, Leaving so soon?
     */
    public static View welcome(Context context, WelcomeListener listener) {
        LinearLayout column = Widgets.column(context);
        Widgets.RoundKey gear = Widgets.gear(context);
        gear.setOnClickListener(v -> listener.settingsChosen());
        column.addView(topLine(context, null, null, gear));
        column.addView(logo(context, 140));
        column.addView(new Widgets.Title(context, Texts.upper("welcome.who"), 30), Widgets.wide(4, 2));
        LinearLayout ribbonRow = Widgets.row(context);
        ribbonRow.setGravity(Gravity.CENTER);
        ribbonRow.addView(new Widgets.Ribbon(context, Texts.upper("welcome.pick"), 15));
        column.addView(ribbonRow, Widgets.wide(4, 14));

        LinearLayout guest = choiceCard(context, guestPicture(context), Texts.upper("welcome.guestTitle"),
                Texts.get("welcome.guestText"));
        Widgets.ComicKey play = new Widgets.ComicKey(context, Texts.upper("welcome.guestGo"), Widgets.CYAN_BLUE);
        play.setOnClickListener(v -> listener.guestChosen());
        guest.addView(play, Widgets.wide(12, 0));
        column.addView(guest, Widgets.wide(0, 14));

        LinearLayout admin = choiceCard(context, picture(context, Ui.image("images/icons/quiz_master.png"), 60),
                Texts.upper("welcome.adminTitle"), Texts.get("welcome.adminText"));
        Widgets.ComicKey logIn = new Widgets.ComicKey(context, Texts.upper("welcome.adminGo"), Widgets.PINK_PURPLE);
        logIn.setOnClickListener(v -> listener.adminChosen());
        admin.addView(logIn, Widgets.wide(12, 0));
        column.addView(admin, Widgets.wide(0, 14));

        Widgets.RoundKey power = new Widgets.RoundKey(context, null, "⏻", Ui.RED, 52);
        LinearLayout exit = choiceCard(context, power, Texts.upper("welcome.exitTitle"),
                Texts.get("welcome.exitText"));
        exit.setClickable(true);
        exit.setOnClickListener(v -> listener.exitChosen());
        power.setOnClickListener(v -> listener.exitChosen());
        column.addView(exit, Widgets.wide(0, 18));

        TextView footer = Widgets.label(context, Texts.get("app.title") + " - " + Texts.get("app.team"), 13, false,
                Ui.muted());
        footer.setGravity(Gravity.CENTER);
        column.addView(footer, Widgets.wide(0, 0));
        return scrolling(context, column);
    }

    private static View guestPicture(Context context) {
        FrameLayout three = new FrameLayout(context);
        String[] colors = {"pink", "blue", "green"};
        for (int i = 0; i < colors.length; i++) {
            ImageView face = picture(context, Ui.image("images/panthers/avatar_" + colors[i] + ".png"), 40);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(Ui.dp(40), Ui.dp(40));
            params.setMarginStart(Ui.dp(i * 26));
            params.topMargin = Ui.dp(10);
            three.addView(face, params);
        }
        three.setLayoutParams(Widgets.lp(Ui.dp(96), Ui.dp(60)));
        return three;
    }

    private static LinearLayout choiceCard(Context context, View picture, String title, String text) {
        LinearLayout card = Widgets.card(context);
        LinearLayout row = Widgets.row(context);
        row.addView(picture);
        LinearLayout words = Widgets.column(context);
        words.addView(new ComicLabel(context, title, 24, Ui.PINK), Widgets.wide(0, 2));
        words.addView(Widgets.label(context, text, 14, false, Ui.text()));
        LinearLayout.LayoutParams params = Widgets.share(1);
        params.setMarginStart(Ui.dp(12));
        row.addView(words, params);
        card.addView(row);
        return card;
    }

    // ------------------------------------------------------------------ admin login

    /** Told what the user does on the admin login. */
    public interface LoginListener {
        void loginRequested(String username, char[] password);

        void backChosen();

        void settingsChosen();
    }

    /** The admin login, with a place for its message. */
    public static final class Login extends ScrollView {
        private final TextView message;
        private final EditText username;
        private final EditText password;

        /**
         * @param context  the app
         * @param create   {@code true} when no admin account exists yet, so one is made
         * @param listener told what the user does
         */
        public Login(Context context, boolean create, LoginListener listener) {
            super(context);
            setFillViewport(true);
            LinearLayout column = Widgets.column(context);
            column.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(22));
            Widgets.ComicKey back = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
            back.setOnClickListener(v -> listener.backChosen());
            Widgets.RoundKey gear = Widgets.gear(context);
            gear.setOnClickListener(v -> listener.settingsChosen());
            column.addView(topLine(context, back, null, gear));
            // The logo at its own width (120), as on the computer's phone screen, not across the whole column.
            ImageView mark = logo(context, 120);
            ((LinearLayout.LayoutParams) mark.getLayoutParams()).topMargin = Ui.dp(6);
            column.addView(mark);
            LinearLayout card = Widgets.card(context);
            card.addView(new Widgets.Title(context, Texts.get(create ? "login.createTitle" : "login.title"), 30),
                    Widgets.wide(0, 6));
            card.addView(infoBox(context, Texts.get(create ? "login.createIntro" : "login.intro")),
                    Widgets.wide(0, 12));
            card.addView(Widgets.heading(context, Texts.get("login.username")));
            username = Widgets.field(context, Texts.get("login.username"));
            username.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            card.addView(username, Widgets.wide(4, 12));
            card.addView(Widgets.heading(context, Texts.get("login.password")));
            password = Widgets.field(context, Texts.get("login.password"));
            password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            card.addView(password, Widgets.wide(4, 6));
            message = Widgets.label(context, "", 14, true, Ui.RED);
            message.setVisibility(GONE);
            card.addView(message, Widgets.wide(4, 4));
            Widgets.ComicKey go = new Widgets.ComicKey(context,
                    Texts.upper(create ? "login.create" : "login.logIn"), Widgets.PINK_PURPLE);
            go.setOnClickListener(v -> {
                char[] typed = new char[password.length()];
                password.getText().getChars(0, password.length(), typed, 0);
                listener.loginRequested(username.getText().toString().strip(), typed);
            });
            card.addView(go, Widgets.wide(10, 8));
            TextView secure = Widgets.label(context, Texts.get("login.secure"), 12, false, Ui.muted());
            card.addView(secure);
            column.addView(card, Widgets.wide(10, 12));
            TextView guests = Widgets.label(context, Texts.get("login.guests"), 14, false, Ui.muted());
            guests.setGravity(Gravity.CENTER);
            column.addView(guests, Widgets.wide(0, 0));
            addView(column, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        /** @param text the message under the fields, or {@code null} for none */
        public void showMessage(String text) {
            message.setText(text == null ? "" : text);
            message.setVisibility(text == null ? GONE : VISIBLE);
        }

        /** Empties the password after a try. */
        public void clearPassword() {
            password.setText("");
        }
    }

    /**
     * @param context the app
     * @param text    the words
     * @return the words in the soft box with the (i) sign
     */
    static LinearLayout infoBox(Context context, String text) {
        LinearLayout box = Widgets.row(context);
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(Ui.isDark() ? 0xFF2A2550 : 0xFFEFF6FF);
        background.setCornerRadius(Ui.dp(12));
        background.setStroke(Ui.dp(1.5f), Ui.alpha(Ui.BLUE, 0.6));
        box.setBackground(background);
        box.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(12), Ui.dp(8));
        Widgets.RoundKey sign = new Widgets.RoundKey(context, null, "i", Ui.BLUE, 24);
        sign.setClickable(false);
        box.addView(sign);
        TextView words = Widgets.label(context, text, 13, false, Ui.text());
        LinearLayout.LayoutParams params = Widgets.share(1);
        params.setMarginStart(Ui.dp(10));
        box.addView(words, params);
        return box;
    }

    // ------------------------------------------------------------------ main menu

    /** Told what the user chose on the main menu. */
    public interface MenuListener {
        void newGameChosen();

        void continueChosen();

        void onlineChosen();

        void howToPlayChosen();

        void achievementsChosen();

        void historyChosen();

        void newsChosen();

        void questionsChosen();

        void profileChosen();

        void testGameChosen();

        void logOutChosen();

        void settingsChosen();

        void exitChosen();
    }

    /**
     * @param context     the app
     * @param admin       the admin's name, or {@code null} for a guest
     * @param canContinue {@code true} when a saved game can be continued
     * @param listener    told what the user chooses
     * @return the main menu: PLAY, MORE, MANAGE for the admin, EXIT, and the music bar under it
     */
    public static View menu(Context context, String admin, boolean canContinue, MenuListener listener) {
        LinearLayout column = Widgets.column(context);
        Widgets.ComicKey back = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
        back.setOnClickListener(v -> listener.logOutChosen());
        Widgets.ComicKey who = Widgets.smallKey(context, admin == null ? Texts.get("menu.guest")
                : Texts.get("menu.adminUser", admin).toUpperCase(Texts.locale()), admin == null ? Widgets.CYAN_BLUE
                : Widgets.PINK_PURPLE);
        who.setClickable(admin != null);
        if (admin != null) {
            who.setOnClickListener(v -> listener.profileChosen());
        }
        Widgets.RoundKey gear = Widgets.gear(context);
        gear.setOnClickListener(v -> listener.settingsChosen());
        column.addView(topLine(context, back, who, gear));
        column.addView(logo(context, 96));
        column.addView(new Widgets.Title(context, Texts.get("app.title"), 28), Widgets.wide(0, 0));
        LinearLayout ribbonRow = Widgets.row(context);
        ribbonRow.setGravity(Gravity.CENTER);
        String subtitle = Texts.get("app.subtitle");
        int dash = subtitle.indexOf(" - ");
        ribbonRow.addView(new Widgets.Ribbon(context, (dash > 0 ? subtitle.substring(0, dash) + "!" : subtitle)
                .toUpperCase(Texts.locale()), 15));
        column.addView(ribbonRow, Widgets.wide(2, 2));
        if (dash > 0) {
            String line = subtitle.substring(dash + 3);
            TextView words = Widgets.label(context, Character.toUpperCase(line.charAt(0)) + line.substring(1), 13,
                    false, Ui.muted());
            words.setGravity(Gravity.CENTER);
            column.addView(words, Widgets.wide(0, 8));
        }

        LinearLayout card = Widgets.card(context);
        card.addView(Widgets.heading(context, Texts.get("menu.play")));
        if (canContinue) {
            card.addView(menuKey(context, Texts.upper("menu.continue"), Widgets.GREEN, "images/icons/icon_win.png",
                    v -> listener.continueChosen()), Widgets.wide(6, 0));
        }
        card.addView(menuKey(context, Texts.upper("menu.newGame"), Widgets.PINK_PURPLE,
                "images/icons/tile_dice.png", v -> listener.newGameChosen()), Widgets.wide(6, 0));
        card.addView(menuKey(context, Texts.upper("menu.online"), Widgets.PURPLE, "images/icons/icon_players.png",
                v -> listener.onlineChosen()), Widgets.wide(6, 10));
        card.addView(Widgets.heading(context, Texts.get("menu.more")));
        card.addView(menuKey(context, Texts.upper("menu.howToPlay"), Widgets.GOLD, "images/icons/tile_question.png",
                v -> listener.howToPlayChosen()), Widgets.wide(6, 0));
        card.addView(menuKey(context, Texts.upper("menu.achievements"), Widgets.ORANGE_GOLD,
                "images/icons/icon_ranking.png", v -> listener.achievementsChosen()), Widgets.wide(6, 0));
        card.addView(menuKey(context, Texts.upper("menu.history"), Widgets.CYAN_BLUE,
                "images/icons/icon_history.png", v -> listener.historyChosen()), Widgets.wide(6, 0));
        card.addView(menuKey(context, Texts.upper("news.title"), Widgets.PINK, "images/icons/feature_crown_pawn.png",
                v -> listener.newsChosen()), Widgets.wide(6, 10));
        if (admin != null) {
            card.addView(Widgets.heading(context, Texts.get("menu.manage")));
            card.addView(menuKey(context, Texts.upper("menu.questions"), Widgets.TEAL,
                    "images/icons/feature_quiz_master.png", v -> listener.questionsChosen()), Widgets.wide(6, 0));
            card.addView(menuKey(context, Texts.upper("menu.testGame"), new int[]{0xFF818CF8, 0xFF4F46E5},
                    "images/icons/feature_game_bot.png", v -> listener.testGameChosen()), Widgets.wide(6, 0));
            card.addView(menuKey(context, Texts.upper("menu.profile"), Widgets.SLATE,
                    "images/icons/icon_players.png", v -> listener.profileChosen()), Widgets.wide(6, 10));
        }
        View line = new View(context);
        line.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{Ui.PINK, Ui.CYAN}));
        LinearLayout.LayoutParams lineParams = Widgets.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(4));
        lineParams.setMargins(Ui.dp(40), Ui.dp(8), Ui.dp(40), Ui.dp(8));
        card.addView(line, lineParams);
        Widgets.ComicKey exit = new Widgets.ComicKey(context, Texts.upper("common.exit"), Widgets.RED);
        exit.setOnClickListener(v -> listener.exitChosen());
        card.addView(exit, Widgets.wide(0, 0));
        column.addView(card, Widgets.wide(4, 12));

        FrameLayout screen = new FrameLayout(context);
        ScrollView scroll = scrolling(context, column);
        LinearLayout whole = Widgets.column(context);
        whole.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        MusicBar bar = new MusicBar(context);
        LinearLayout.LayoutParams barParams = Widgets.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        barParams.setMargins(Ui.dp(12), Ui.dp(4), Ui.dp(12), Ui.dp(10));
        whole.addView(bar, barParams);
        screen.addView(whole);
        return screen;
    }

    private static Widgets.ComicKey menuKey(Context context, String text, int[] colors, String icon,
                                            View.OnClickListener action) {
        Widgets.ComicKey key = new Widgets.ComicKey(context, text, colors).size(46, 22);
        key.setIcon(Ui.image(icon));
        key.setOnClickListener(action);
        return key;
    }

    // ------------------------------------------------------------------ music bar

    /**
     * The music bar of the mock-ups: the cover of the song, NOW PLAYING with its title and artist, how far it is,
     * and the back, pause and next keys.
     */
    public static final class MusicBar extends LinearLayout implements Sounds.Listener {
        private final ImageView cover;
        private final TextView title;
        private final TextView artist;
        private final Progress progress;
        private final Widgets.RoundKey pause;
        private final Runnable ticker = new Runnable() {
            @Override
            public void run() {
                progress.invalidate();
                postDelayed(this, 500);
            }
        };

        /**
         * @param context the app
         */
        public MusicBar(Context context) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setBackground(new Ui.ComicDrawable(new int[]{Ui.card()}, 14, 2.5f, 4));
            setPadding(Ui.dp(10), Ui.dp(12), Ui.dp(12), Ui.dp(12));
            cover = new ImageView(context);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cover.setClipToOutline(true);
            android.graphics.drawable.GradientDrawable round = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{Ui.LIGHT_PURPLE, Ui.BLUE});
            round.setCornerRadius(Ui.dp(10));
            cover.setBackground(round);
            addView(cover, Widgets.lp(Ui.dp(52), Ui.dp(52)));
            LinearLayout words = Widgets.column(context);
            TextView now = Widgets.label(context, Texts.upper("music.nowPlaying"), 11, true, Ui.muted());
            now.setLetterSpacing(0.08f);
            words.addView(now);
            title = Widgets.label(context, Texts.get("music.silence"), 15, true, Ui.text());
            title.setSingleLine(true);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            words.addView(title);
            artist = Widgets.label(context, "", 12, false, Ui.muted());
            artist.setSingleLine(true);
            words.addView(artist);
            progress = new Progress(context);
            words.addView(progress, Widgets.wide(4, 0));
            LayoutParams wordsParams = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            wordsParams.setMarginStart(Ui.dp(10));
            wordsParams.setMarginEnd(Ui.dp(6));
            addView(words, wordsParams);
            Widgets.RoundKey back = new Widgets.RoundKey(context, null, "⏮", Ui.card(), 34);
            back.setOnClickListener(v -> Sounds.back());
            pause = new Widgets.RoundKey(context, null, "⏸", Ui.LIGHT_PURPLE, 38);
            pause.setOnClickListener(v -> Sounds.pauseOrPlay());
            Widgets.RoundKey next = new Widgets.RoundKey(context, null, "⏭", Ui.card(), 34);
            next.setOnClickListener(v -> Sounds.next());
            back.setContentDescription("Back");
            pause.setContentDescription("Pause");
            next.setContentDescription("Next");
            addView(back);
            LayoutParams pauseParams = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            pauseParams.setMargins(Ui.dp(4), 0, Ui.dp(4), 0);
            addView(pause, pauseParams);
            addView(next);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            Sounds.addListener(this);
            post(ticker);
        }

        @Override
        protected void onDetachedFromWindow() {
            Sounds.removeListener(this);
            removeCallbacks(ticker);
            super.onDetachedFromWindow();
        }

        @Override
        public void songChanged(Sounds.Song song, boolean playing) {
            if (song == null) {
                title.setText(Texts.get("music.silence"));
                artist.setText("");
                cover.setImageBitmap(null);
            } else {
                title.setText(song.title());
                artist.setText(song.artist());
                cover.setImageBitmap(Ui.image("music/covers/" + song.cover()));
            }
            pause.setSign(playing ? "⏸" : "▶", Ui.LIGHT_PURPLE);
        }

        /** The line that shows how far the song is. */
        private static final class Progress extends View {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            Progress(Context context) {
                super(context);
            }

            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(6));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                RectF track = new RectF(0, 0, getWidth(), getHeight());
                paint.setShader(null);
                paint.setColor(Ui.isDark() ? 0xFF3A3466 : 0xFFE6DDF7);
                canvas.drawRoundRect(track, getHeight() / 2f, getHeight() / 2f, paint);
                float done = Sounds.progress();
                if (done > 0) {
                    boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
                    RectF part = rtl ? new RectF(getWidth() * (1 - done), 0, getWidth(), getHeight())
                            : new RectF(0, 0, getWidth() * done, getHeight());
                    paint.setShader(new LinearGradient(0, 0, getWidth(), 0, new int[]{Ui.PINK, Ui.PURPLE, Ui.CYAN},
                            null, Shader.TileMode.CLAMP));
                    canvas.drawRoundRect(part, getHeight() / 2f, getHeight() / 2f, paint);
                }
            }
        }
    }

    /**
     * @param context the app
     * @param title   the title of the window
     * @param lines   the lines, such as the news
     * @return a card with a title and lines, for PANTHER NEWS
     */
    public static LinearLayout linesCard(Context context, String title, List<String> lines) {
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, title, 28), Widgets.wide(0, 8));
        for (String line : lines) {
            TextView words = Widgets.label(context, line, 15, false, Ui.text());
            card.addView(words, Widgets.wide(4, 4));
        }
        return card;
    }
}
