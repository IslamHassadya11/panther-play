package controller;

import android.content.Intent;
import android.net.Uri;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import model.ActivityLog;
import model.Admin;
import model.Game;
import model.Question;
import model.QuestionBank;
import model.QuestionFile;
import model.QuestionFileCreator;
import model.QuestionStats;
import model.Security;
import view.AdminScreens;
import view.GameWindows;
import view.Texts;
import view.Widgets;

/**
 * The admin's part of the app on a phone, as the computer game's admin controller: question management with the
 * editor, import from a file on the phone, restoring the original questions, the question statistics, the activity
 * log and Edit Profile. Every change goes through the question bank of the model, which checks it.
 */
final class AdminController implements AdminScreens.QuestionsListener, AdminScreens.ProfileListener {

    private final AppController app;
    private final Admin admin;
    private final ActivityLog activity;
    private final QuestionStats stats;

    /**
     * @param app      the app
     * @param admin    the admin account
     * @param activity the activity log
     * @param stats    the question statistics
     */
    AdminController(AppController app, Admin admin, ActivityLog activity, QuestionStats stats) {
        this.app = app;
        this.admin = admin;
        this.activity = activity;
        this.stats = stats;
    }

    private QuestionBank bank() {
        return QuestionBank.instance();
    }

    /** Opens question management, for the admin only. */
    void showQuestions() {
        if (!admin.isAdmin()) {
            app.showMenu();
            return;
        }
        app.stage().show(AdminScreens.questions(app.activity(), admin.username().orElse("admin"), bank().questions(),
                this));
    }

    /** Opens Edit Profile, for the admin only. */
    void showProfile() {
        if (!admin.isAdmin()) {
            app.showMenu();
            return;
        }
        app.stage().show(AdminScreens.profile(app.activity(), admin.username().orElse(""), this));
    }

    @Override
    public void addChosen() {
        AdminScreens.editor(app.stage(), null, (text, answers, correct, explanation, level, topic) -> {
            List<String> problems = problems(text, answers, correct, explanation, level, topic);
            if (!problems.isEmpty()) {
                return problems;
            }
            try {
                Question added = bank().add(new Question(0, text, answers, correct, explanation, level, topic,
                        List.of(), java.util.Map.of()));
                activity.recordQuestion(ActivityLog.Kind.QUESTION_ADDED, null, added);
                showQuestions();
                return List.of();
            } catch (IOException | RuntimeException e) {
                return List.of(Texts.get("admin.saveFailed"));
            }
        });
    }

    @Override
    public void editChosen(Question question) {
        AdminScreens.editor(app.stage(), question, (text, answers, correct, explanation, level, topic) -> {
            List<String> problems = problems(text, answers, correct, explanation, level, topic);
            if (!problems.isEmpty()) {
                return problems;
            }
            Question changed = new Question(question.id(), text, answers, correct, explanation, level, topic,
                    question.whyWrong(), question.translations());
            try {
                bank().update(changed);
                activity.recordQuestion(ActivityLog.Kind.QUESTION_EDITED, question, changed);
                showQuestions();
                return List.of();
            } catch (IllegalStateException e) {
                return List.of(Texts.get("admin.levelTooSmall", 0, Texts.get("level." + question.level())),
                        Texts.get("admin.levelTooSmallFix"));
            } catch (IOException | RuntimeException e) {
                return List.of(Texts.get("admin.saveFailed"));
            }
        });
    }

    private static List<String> problems(String text, List<String> answers, int correct, String explanation,
                                         Game.Level level, Question.Topic topic) {
        List<String> words = new ArrayList<>();
        for (Question.Problem problem : Question.problems(text, answers, correct, explanation, level, topic)) {
            String key = "editor.problem." + problem.name();
            words.add(Texts.has(key) ? Texts.get(key) : problem.toString());
        }
        return words;
    }

    @Override
    public void deleteChosen(Question question) {
        QuestionBank.DeleteCheck check = bank().deleteProblem(question.id());
        if (check != null && check != QuestionBank.DeleteCheck.ALLOWED) {
            GameWindows.info(app.stage(), Texts.get("admin.delete"), Texts.get(
                    check == QuestionBank.DeleteCheck.TOO_FEW_TOTAL ? "admin.tooFewTotal" : "admin.tooFewLevel",
                    check == QuestionBank.DeleteCheck.TOO_FEW_TOTAL ? 30 : 10, Texts.get("level." + question.level())) + "\n" + Texts.get("admin.tooFewFix"));
            return;
        }
        GameWindows.message(app.stage(), Texts.get("admin.delete"), Texts.get("admin.confirmDelete", question.id(),
                question.text()), List.of(
                new GameWindows.Choice(Texts.get("admin.delete"), Widgets.RED, () -> {
                    try {
                        bank().delete(question.id());
                        activity.recordQuestion(ActivityLog.Kind.QUESTION_DELETED, question, null);
                        showQuestions();
                    } catch (IOException | RuntimeException e) {
                        GameWindows.info(app.stage(), Texts.get("admin.saveFailed"), Texts.get("admin.saveFailedFix"));
                    }
                }),
                new GameWindows.Choice(Texts.get("common.cancel"), Widgets.CYAN_BLUE, null)));
    }

    @Override
    public void importChosen() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("*/*");
        pick.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/csv", "text/comma-separated-values", "text/plain",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"});
        app.activity().startActivityForResult(pick, AppController.IMPORT_REQUEST);
    }

    /**
     * Reads a question file the admin chose on the phone and offers to add its questions or replace the bank.
     *
     * @param uri the chosen file
     */
    void importFile(Uri uri) {
        String name = uri.getLastPathSegment() == null ? "questions.csv" : uri.getLastPathSegment();
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._ -]", "_");
        if (!name.toLowerCase().endsWith(".csv") && !name.toLowerCase().endsWith(".xlsx")) {
            name = name + ".csv";
        }
        QuestionFile.Contents contents;
        Path file;
        try {
            file = app.copyIn(uri, name);
            contents = QuestionFileCreator.forFile(file).load(file);
        } catch (QuestionFile.NotAQuestionFileException wrong) {
            GameWindows.info(app.stage(), Texts.get("import.notQuestions." + wrong.reason().name()),
                    Texts.get("import.notQuestionsFix"));
            return;
        } catch (IOException | RuntimeException e) {
            GameWindows.info(app.stage(), Texts.get("import.cannotRead"), Texts.get("import.cannotReadFix"));
            return;
        }
        String fileName = name;
        List<Question> incoming = contents.questions();
        QuestionBank.ImportPlan add = bank().planImport(incoming, QuestionBank.ImportMode.ADD);
        String about = Texts.get("import.new") + ": " + add.toAdd().size() + "   " + Texts.get("import.duplicates")
                + ": " + add.duplicates();
        GameWindows.message(app.stage(), Texts.get("import.title"), fileName + "\n" + about, List.of(
                new GameWindows.Choice(Texts.get("import.add"), Widgets.GREEN, () -> doImport(add, fileName)),
                new GameWindows.Choice(Texts.get("import.replace"), Widgets.RED, () -> doImport(
                        bank().planImport(incoming, QuestionBank.ImportMode.REPLACE), fileName)),
                new GameWindows.Choice(Texts.get("common.cancel"), Widgets.CYAN_BLUE, null)));
    }

    private void doImport(QuestionBank.ImportPlan plan, String fileName) {
        if (plan.allowed() != null && plan.allowed() != QuestionBank.DeleteCheck.ALLOWED) {
            GameWindows.info(app.stage(), Texts.get("import.title"), Texts.get(
                    plan.allowed() == QuestionBank.DeleteCheck.TOO_FEW_TOTAL ? "import.tooFewTotal"
                            : "import.tooFewLevel", plan.allowed() == QuestionBank.DeleteCheck.TOO_FEW_TOTAL ? 30 : 10, ""));
            return;
        }
        if (plan.toAdd().isEmpty()) {
            GameWindows.info(app.stage(), Texts.get("import.title"), Texts.get("import.nothingNew"));
            return;
        }
        try {
            int added = bank().importQuestions(plan);
            List<Question> all = bank().questions();
            activity.recordImport(plan.mode() == QuestionBank.ImportMode.REPLACE ? ActivityLog.Kind.BANK_REPLACED
                    : ActivityLog.Kind.QUESTIONS_IMPORTED, fileName,
                    all.subList(Math.max(0, all.size() - added), all.size()));
            GameWindows.info(app.stage(), Texts.get("import.title"), Texts.get(added == 1 ? "import.doneOne"
                    : "import.done", added));
            showQuestions();
        } catch (IOException | RuntimeException e) {
            GameWindows.info(app.stage(), Texts.get("admin.saveFailed"), Texts.get("admin.saveFailedFix"));
        }
    }

    @Override
    public void restoreChosen() {
        int added = bank().addedCount();
        Runnable keep = () -> restore(true);
        Runnable delete = () -> restore(false);
        if (added == 0) {
            GameWindows.message(app.stage(), Texts.get("admin.restore"), Texts.get("restore.question",
                    QuestionBank.originalCount()), List.of(
                    new GameWindows.Choice(Texts.get("admin.restore"), Widgets.ORANGE_GOLD, keep),
                    new GameWindows.Choice(Texts.get("common.cancel"), Widgets.CYAN_BLUE, null)));
        } else {
            GameWindows.message(app.stage(), Texts.get("admin.restore"), Texts.get("restore.added", added), List.of(
                    new GameWindows.Choice(Texts.get("restore.keep"), Widgets.GREEN, keep),
                    new GameWindows.Choice(Texts.get("restore.delete"), Widgets.RED, delete),
                    new GameWindows.Choice(Texts.get("common.cancel"), Widgets.CYAN_BLUE, null)));
        }
    }

    private void restore(boolean keepAdded) {
        try {
            int changed = bank().restoreDefaults(keepAdded);
            activity.record(ActivityLog.Kind.QUESTIONS_RESTORED, keepAdded ? "KEPT" : "DELETED", changed);
            GameWindows.info(app.stage(), Texts.get("admin.restore"), Texts.get("restore.done",
                    QuestionBank.originalCount()));
            showQuestions();
        } catch (IOException | RuntimeException e) {
            GameWindows.info(app.stage(), Texts.get("admin.saveFailed"), Texts.get("admin.saveFailedFix"));
        }
    }

    @Override
    public void statisticsChosen() {
        app.stage().show(AdminScreens.statistics(app.activity(), stats.results(bank().questions()),
                this::showQuestions));
    }

    @Override
    public void activityLogChosen() {
        app.stage().show(AdminScreens.activityLog(app.activity(), activity.entries(), this::showQuestions));
    }

    @Override
    public void logOutChosen() {
        app.logOutChosen();
    }

    @Override
    public void backChosen() {
        app.showMenu();
    }

    @Override
    public List<String> saveRequested(char[] current, String username, char[] newPassword, char[] repeat) {
        try {
            List<Security.Problem> problems = admin.updateProfile(current, username, newPassword, repeat);
            List<String> words = new ArrayList<>();
            for (Security.Problem problem : problems) {
                words.add(Texts.get("account.problem." + problem.name()));
            }
            activity.record(problems.isEmpty() ? ActivityLog.Kind.USERNAME_CHANGED : ActivityLog.Kind.PROFILE_REFUSED,
                    admin.username().orElse(username));
            return words;
        } finally {
            Arrays.fill(current, '\0');
            Arrays.fill(newPassword, '\0');
            Arrays.fill(repeat, '\0');
        }
    }
}
