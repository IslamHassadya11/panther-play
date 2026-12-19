package view;

import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import model.ActivityLog;
import model.Game;
import model.Question;
import model.QuestionStats;

/**
 * The admin's screens on a phone: question management (search, level, add, edit, delete, import, restore the
 * originals), the question editor, the question statistics, the activity log and Edit Profile.
 */
public final class AdminScreens {

    private AdminScreens() {
    }

    /** Told what the admin does on question management. */
    public interface QuestionsListener {
        void addChosen();

        void editChosen(Question question);

        void deleteChosen(Question question);

        void importChosen();

        void restoreChosen();

        void statisticsChosen();

        void activityLogChosen();

        void logOutChosen();

        void backChosen();
    }

    /**
     * @param context   the app
     * @param admin     the admin's name
     * @param questions the questions of the bank
     * @param listener  told what the admin does
     * @return QUESTION MANAGEMENT: STATISTICS and ACTIVITY LOG on top, the count of every level, the search, the
     *         keys and every question as a card with Edit and Delete
     */
    public static View questions(Context context, String admin, List<Question> questions,
                                 QuestionsListener listener) {
        LinearLayout column = Widgets.column(context);
        Widgets.ComicKey back = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
        back.setOnClickListener(v -> listener.backChosen());
        column.addView(StartScreens.topLine(context, back, null, null));
        LinearLayout titleCard = Widgets.card(context);
        titleCard.addView(new Widgets.Title(context, Texts.upper("admin.title"), 28), Widgets.wide(0, 2));
        TextView subtitle = Widgets.label(context, Texts.get("admin.subtitle"), 13, false, Ui.muted());
        subtitle.setGravity(Gravity.CENTER);
        titleCard.addView(subtitle);
        LinearLayout who = Widgets.row(context);
        who.addView(Widgets.label(context, Texts.get("admin.loggedInAs", admin), 14, true, Ui.text()),
                Widgets.share(1));
        Widgets.ComicKey out = Widgets.smallKey(context, Texts.upper("menu.logOut"), Widgets.RED);
        out.setOnClickListener(v -> listener.logOutChosen());
        who.addView(out);
        titleCard.addView(who, Widgets.wide(8, 4));
        LinearLayout tops = Widgets.row(context);
        Widgets.ComicKey stats = Widgets.smallKey(context, Texts.upper("admin.statistics"), Widgets.PURPLE);
        stats.setOnClickListener(v -> listener.statisticsChosen());
        Widgets.ComicKey log = Widgets.smallKey(context, Texts.upper("admin.activityLog"), Widgets.TEAL);
        log.setOnClickListener(v -> listener.activityLogChosen());
        tops.addView(stats, Widgets.share(1));
        LinearLayout.LayoutParams logParams = Widgets.share(1);
        logParams.setMarginStart(Ui.dp(8));
        tops.addView(log, logParams);
        titleCard.addView(tops, Widgets.wide(6, 0));
        column.addView(titleCard, Widgets.wide(6, 10));

        int easy = 0;
        int medium = 0;
        int hard = 0;
        for (Question q : questions) {
            if (q.level() == Game.Level.EASY) {
                easy++;
            } else if (q.level() == Game.Level.MEDIUM) {
                medium++;
            } else {
                hard++;
            }
        }
        LinearLayout counts = Widgets.row(context);
        counts.setGravity(Gravity.CENTER);
        int[] numbers = {easy, medium, hard};
        Game.Level[] levels = Game.Level.values();
        for (int i = 0; i < 3; i++) {
            TextView pill = Widgets.pill(context, Texts.get("level." + levels[i]) + "  " + numbers[i], true);
            Widgets.stylePill(pill, true, InfoScreens.levelColor(levels[i]));
            LinearLayout.LayoutParams params = Widgets.lp(-2, -2);
            params.setMargins(Ui.dp(4), 0, Ui.dp(4), 0);
            counts.addView(pill, params);
        }
        column.addView(counts, Widgets.wide(0, 10));

        LinearLayout keys = Widgets.row(context);
        Widgets.ComicKey add = new Widgets.ComicKey(context, Texts.upper("admin.add"), Widgets.PINK_PURPLE)
                .size(44, 18);
        add.setOnClickListener(v -> listener.addChosen());
        keys.addView(add, Widgets.share(1.3f));
        Widgets.ComicKey importKey = new Widgets.ComicKey(context, Texts.upper("admin.import"), Widgets.CYAN_BLUE)
                .size(44, 18);
        importKey.setOnClickListener(v -> listener.importChosen());
        LinearLayout.LayoutParams importParams = Widgets.share(1);
        importParams.setMarginStart(Ui.dp(8));
        keys.addView(importKey, importParams);
        column.addView(keys, Widgets.wide(0, 8));
        Widgets.ComicKey restore = new Widgets.ComicKey(context, Texts.upper("admin.restore"), Widgets.ORANGE_GOLD)
                .size(42, 18);
        restore.setOnClickListener(v -> listener.restoreChosen());
        column.addView(restore, Widgets.wide(0, 10));

        EditText search = Widgets.field(context, Texts.get("admin.search"));
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        column.addView(search, Widgets.wide(0, 6));
        Widgets.Choice<String> filter = new Widgets.Choice<>(context, List.of("ALL", "EASY", "MEDIUM", "HARD"),
                List.of(Texts.get("activity.filter.ALL"), Texts.get("level.EASY"), Texts.get("level.MEDIUM"),
                        Texts.get("level.HARD")), "ALL");
        column.addView(filter, Widgets.wide(0, 6));
        TextView shown = Widgets.label(context, "", 13, false, Ui.muted());
        column.addView(shown, Widgets.wide(0, 6));
        LinearLayout list = Widgets.column(context);
        column.addView(list);
        Runnable fill = () -> {
            list.removeAllViews();
            String words = search.getText().toString().strip().toLowerCase(Locale.ROOT);
            int count = 0;
            List<Question> sorted = new ArrayList<>(questions);
            sorted.sort((a, b) -> Integer.compare(a.id(), b.id()));
            for (Question q : sorted) {
                if (!filter.chosen().equals("ALL") && !q.level().name().equals(filter.chosen())) {
                    continue;
                }
                if (!words.isEmpty() && !(q.text().toLowerCase(Locale.ROOT).contains(words)
                        || String.valueOf(q.id()).equals(words))) {
                    continue;
                }
                count++;
                if (count <= 150) {
                    list.addView(questionCard(context, q, listener), Widgets.wide(0, 8));
                }
            }
            shown.setText(Texts.get("admin.count", count, questions.size(), numbers[0], numbers[1], numbers[2]));
        };
        filter.setListener(v -> fill.run());
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                fill.run();
            }
        });
        fill.run();
        return StartScreens.scrolling(context, column);
    }

    private static View questionCard(Context context, Question q, QuestionsListener listener) {
        LinearLayout card = Widgets.card(context);
        card.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(14), Ui.dp(14));
        LinearLayout top = Widgets.row(context);
        top.addView(Widgets.label(context, "#" + q.id(), 14, true, Ui.PURPLE));
        TextView level = Widgets.pill(context, Texts.get("level." + q.level()), true);
        level.setTextSize(12);
        Widgets.stylePill(level, true, InfoScreens.levelColor(q.level()));
        LinearLayout.LayoutParams levelParams = Widgets.lp(-2, -2);
        levelParams.setMarginStart(Ui.dp(8));
        top.addView(level, levelParams);
        TextView topic = Widgets.label(context, Texts.get("topic." + q.topic()), 12, true, Ui.muted());
        LinearLayout.LayoutParams topicParams = Widgets.share(1);
        topicParams.setMarginStart(Ui.dp(8));
        top.addView(topic, topicParams);
        card.addView(top);
        card.addView(Widgets.label(context, q.text(), 15, true, Ui.text()), Widgets.wide(6, 2));
        card.addView(Widgets.label(context, "✓ " + q.correctAnswer(), 13, false, Ui.GREEN));
        LinearLayout keys = Widgets.row(context);
        keys.setGravity(Gravity.END);
        Widgets.ComicKey edit = Widgets.smallKey(context, Texts.upper("admin.edit"), Widgets.CYAN_BLUE);
        edit.setOnClickListener(v -> listener.editChosen(q));
        Widgets.ComicKey delete = Widgets.smallKey(context, Texts.upper("admin.delete"), Widgets.RED);
        delete.setOnClickListener(v -> listener.deleteChosen(q));
        keys.addView(edit);
        LinearLayout.LayoutParams deleteParams = Widgets.lp(-2, -2);
        deleteParams.setMarginStart(Ui.dp(8));
        keys.addView(delete, deleteParams);
        card.addView(keys, Widgets.wide(8, 0));
        return card;
    }

    // ------------------------------------------------------------------ the editor

    /** Told what the admin does in the editor. */
    public interface EditorListener {
        /**
         * @return the problems of the question, as words; empty when it was saved
         */
        List<String> saveRequested(String text, List<String> answers, int correct, String explanation,
                                   Game.Level level, Question.Topic topic);
    }

    /**
     * Opens the editor of a question: the level, the topic, the question, four answers with the correct one marked,
     * and the explanation.
     *
     * @param stage    the window of the app
     * @param question the question to change, or {@code null} for a new one
     * @param listener told when the admin saves
     */
    public static void editor(Stage stage, Question question, EditorListener listener) {
        Context context = stage.getContext();
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper(question == null ? "editor.addTitle" : "editor.editTitle"),
                28), Widgets.wide(0, 6));
        card.addView(Widgets.heading(context, Texts.get("editor.level")));
        Widgets.Choice<Game.Level> level = new Widgets.Choice<>(context, List.of(Game.Level.values()),
                List.of(Texts.get("level.EASY"), Texts.get("level.MEDIUM"), Texts.get("level.HARD")),
                question == null ? Game.Level.EASY : question.level());
        card.addView(level, Widgets.wide(4, 8));
        card.addView(Widgets.heading(context, Texts.get("editor.topic")));
        List<Question.Topic> topics = List.of(Question.Topic.values());
        List<String> topicNames = new ArrayList<>();
        for (Question.Topic topic : topics) {
            topicNames.add(Texts.get("topic." + topic));
        }
        Widgets.Choice<Question.Topic> topic = new Widgets.Choice<>(context, topics, topicNames,
                question == null ? topics.get(0) : question.topic());
        android.widget.HorizontalScrollView topicScroll = new android.widget.HorizontalScrollView(context);
        topicScroll.addView(topic);
        card.addView(topicScroll, Widgets.wide(4, 8));
        card.addView(Widgets.heading(context, Texts.get("editor.cap.question")));
        EditText text = Widgets.field(context, Texts.get("editor.cap.question"));
        text.setSingleLine(false);
        text.setMinLines(2);
        text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (question != null) {
            text.setText(question.text());
        }
        card.addView(text, Widgets.wide(4, 8));
        card.addView(Widgets.heading(context, Texts.get("editor.cap.answers")));
        List<EditText> answers = new ArrayList<>();
        Widgets.Choice<Integer> correct = new Widgets.Choice<>(context, List.of(0, 1, 2, 3),
                List.of("A", "B", "C", "D"), question == null ? 0 : question.correctIndex());
        for (int i = 0; i < 4; i++) {
            EditText answer = Widgets.field(context, Texts.get("editor.answer", (char) ('A' + i)));
            if (question != null && i < question.answers().size()) {
                answer.setText(question.answers().get(i));
            }
            answers.add(answer);
            card.addView(answer, Widgets.wide(4, 0));
        }
        LinearLayout correctRow = Widgets.row(context);
        correctRow.addView(Widgets.label(context, Texts.get("editor.correct") + ":  ", 14, true, Ui.text()));
        correctRow.addView(correct);
        card.addView(correctRow, Widgets.wide(8, 8));
        card.addView(Widgets.heading(context, Texts.get("editor.explanation", 300).split("\\(")[0]));
        EditText explanation = Widgets.field(context, "");
        explanation.setSingleLine(false);
        explanation.setMinLines(2);
        explanation.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (question != null && question.explanation() != null) {
            explanation.setText(question.explanation());
        }
        card.addView(explanation, Widgets.wide(4, 6));
        TextView problems = Widgets.label(context, "", 13, true, Ui.RED);
        problems.setVisibility(View.GONE);
        card.addView(problems, Widgets.wide(4, 4));
        Stage.Window[] window = new Stage.Window[1];
        Widgets.ComicKey save = new Widgets.ComicKey(context, Texts.upper("common.save"), Widgets.GREEN);
        save.setOnClickListener(v -> {
            List<String> typed = new ArrayList<>();
            answers.forEach(a -> typed.add(a.getText().toString().strip()));
            List<String> wrong = listener.saveRequested(text.getText().toString().strip(), typed, correct.chosen(),
                    explanation.getText().toString().strip(), level.chosen(), topic.chosen());
            if (wrong.isEmpty()) {
                window[0].close();
            } else {
                problems.setText(String.join("\n", wrong));
                problems.setVisibility(View.VISIBLE);
            }
        });
        Widgets.ComicKey cancel = new Widgets.ComicKey(context, Texts.upper("common.cancel"), Widgets.CYAN_BLUE);
        cancel.setOnClickListener(v -> window[0].close());
        card.addView(save, Widgets.wide(8, 0));
        card.addView(cancel, Widgets.wide(8, 0));
        window[0] = stage.open(card, null);
    }

    // ------------------------------------------------------------------ statistics

    /**
     * @param context the app
     * @param results how every question was answered
     * @param back    goes back
     * @return QUESTION STATISTICS: the share answered right, by topic, and every answered question with the share of
     *         every answer
     */
    public static View statistics(Context context, List<QuestionStats.Result> results, Runnable back) {
        LinearLayout column = Widgets.column(context);
        Widgets.ComicKey key = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
        key.setOnClickListener(v -> back.run());
        column.addView(StartScreens.topLine(context, key, null, null));
        LinearLayout title = Widgets.card(context);
        title.addView(new Widgets.Title(context, Texts.upper("stats.title"), 28));
        QuestionStats.Total total = QuestionStats.total(results);
        title.addView(Widgets.label(context, total.answered() + " " + Texts.get("stats.answers") + "   "
                + total.percentRight() + "% " + Texts.get("stats.right"), 15, true, Ui.text()),
                Widgets.wide(6, 0));
        column.addView(title, Widgets.wide(6, 10));
        LinearLayout topics = Widgets.card(context);
        topics.addView(new ComicLabel(context, Texts.upper("stats.byTopic"), 20, Ui.PURPLE), Widgets.wide(0, 4));
        for (Map.Entry<Question.Topic, QuestionStats.Total> entry : QuestionStats.byTopic(results).entrySet()) {
            topics.addView(Widgets.label(context, Texts.get("topic." + entry.getKey()) + ": "
                    + entry.getValue().percentRight() + "%  (" + entry.getValue().answered() + ")", 14, false,
                    Ui.text()), Widgets.wide(2, 2));
        }
        column.addView(topics, Widgets.wide(0, 10));
        for (QuestionStats.Result result : results) {
            if (result.answered() == 0) {
                continue;
            }
            Question q = result.question().in(Texts.language().code());
            LinearLayout card = Widgets.card(context);
            card.addView(Widgets.label(context, "#" + q.id() + "  " + Texts.get("level." + q.level()) + "  "
                    + Texts.get("topic." + q.topic()), 12, true, Ui.muted()));
            card.addView(Widgets.label(context, q.text(), 15, true, Ui.text()), Widgets.wide(4, 4));
            for (int i = 0; i < q.answers().size(); i++) {
                int picks = i < result.picks().size() ? result.picks().get(i) : 0;
                int share = Math.round(picks * 100f / Math.max(1, result.answered()));
                TextView line = Widgets.label(context, (char) ('A' + i) + "  " + q.answers().get(i) + "   " + share
                        + "%", 13, i == q.correctIndex(), i == q.correctIndex() ? Ui.GREEN : Ui.text());
                card.addView(line);
            }
            column.addView(card, Widgets.wide(0, 8));
        }
        return StartScreens.scrolling(context, column);
    }

    // ------------------------------------------------------------------ activity log

    /**
     * @param context the app
     * @param entries the entries, newest first
     * @param back    goes back
     * @return ACTIVITY LOG: every admin action, newest first, with its details under it
     */
    public static View activityLog(Context context, List<ActivityLog.Entry> entries, Runnable back) {
        LinearLayout column = Widgets.column(context);
        Widgets.ComicKey key = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
        key.setOnClickListener(v -> back.run());
        column.addView(StartScreens.topLine(context, key, null, null));
        LinearLayout ribbonRow = Widgets.row(context);
        ribbonRow.setGravity(Gravity.CENTER);
        ribbonRow.addView(new Widgets.Ribbon(context, Texts.upper("activity.title"), 24));
        column.addView(ribbonRow, Widgets.wide(8, 4));
        column.addView(Widgets.label(context, Texts.get("activity.subtitle"), 13, false, Ui.muted()),
                Widgets.wide(0, 10));
        if (entries.isEmpty()) {
            column.addView(Widgets.label(context, Texts.get("activity.empty"), 15, false, Ui.muted()));
        }
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
        for (ActivityLog.Entry entry : entries) {
            LinearLayout card = Widgets.card(context);
            card.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(14), Ui.dp(12));
            card.addView(Widgets.label(context, format.format(entry.time()), 12, false, Ui.muted()));
            String kind = "activity.kind." + entry.kind().name();
            card.addView(Widgets.label(context, Texts.get(kind, entry.values().toArray()), 15, true, Ui.text()));
            if (!entry.values().isEmpty()) {
                card.addView(Widgets.label(context, String.join(", ", entry.values()), 13, false, Ui.muted()));
            }
            column.addView(card, Widgets.wide(0, 8));
        }
        return StartScreens.scrolling(context, column);
    }

    // ------------------------------------------------------------------ profile

    /** Told when the admin saves the profile. */
    public interface ProfileListener {
        /**
         * @return the problems as words; empty when it was saved
         */
        List<String> saveRequested(char[] current, String username, char[] newPassword, char[] repeat);

        void backChosen();
    }

    /**
     * @param context  the app
     * @param username the username now
     * @param listener told when the admin saves
     * @return EDIT PROFILE: the username, the current password, a new password twice, and Save
     */
    public static View profile(Context context, String username, ProfileListener listener) {
        LinearLayout column = Widgets.column(context);
        Widgets.ComicKey key = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
        key.setOnClickListener(v -> listener.backChosen());
        column.addView(StartScreens.topLine(context, key, null, null));
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.get("profile.title"), 30), Widgets.wide(0, 4));
        card.addView(StartScreens.infoBox(context, Texts.get("profile.intro")), Widgets.wide(0, 10));
        card.addView(Widgets.heading(context, Texts.get("profile.usernameCaption")));
        EditText name = Widgets.field(context, Texts.get("profile.usernameCaption"));
        name.setText(username);
        card.addView(name, Widgets.wide(4, 8));
        EditText current = password(context, card, Texts.get("profile.currentCaption"), Texts.get("profile.current"));
        EditText fresh = password(context, card, Texts.get("profile.newCaption"), Texts.get("profile.new"));
        EditText repeat = password(context, card, Texts.get("profile.repeatCaption"), Texts.get("profile.repeat"));
        TextView message = Widgets.label(context, "", 14, true, Ui.RED);
        card.addView(message, Widgets.wide(4, 4));
        Widgets.ComicKey save = new Widgets.ComicKey(context, Texts.upper("profile.save"), Widgets.PINK_PURPLE);
        save.setOnClickListener(v -> {
            List<String> problems = listener.saveRequested(chars(current), name.getText().toString().strip(),
                    chars(fresh), chars(repeat));
            if (problems.isEmpty()) {
                message.setTextColor(Ui.GREEN);
                message.setText(Texts.get("profile.saved"));
                current.setText("");
                fresh.setText("");
                repeat.setText("");
            } else {
                message.setTextColor(Ui.RED);
                message.setText(String.join("\n", problems));
            }
        });
        card.addView(save, Widgets.wide(8, 0));
        column.addView(card, Widgets.wide(8, 0));
        return StartScreens.scrolling(context, column);
    }

    private static EditText password(Context context, LinearLayout card, String caption, String hint) {
        card.addView(Widgets.heading(context, caption));
        EditText field = Widgets.field(context, hint);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(field, Widgets.wide(4, 8));
        return field;
    }

    private static char[] chars(EditText field) {
        char[] typed = new char[field.length()];
        field.getText().getChars(0, field.length(), typed, 0);
        return typed;
    }
}
