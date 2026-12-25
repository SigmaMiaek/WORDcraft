package pl.wordcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import pl.wordcraft.core.Ele10Exam;
import pl.wordcraft.core.ExamSession;
import pl.wordcraft.core.PracticeSession;
import pl.wordcraft.data.Question;

import static pl.wordcraft.core.Ele10Exam.SIZE;

/** Keep the sheet, confirmations and question browser in one screen so the
 * clock never stops and changing the view never counts as abandoning a test. */
final class Ele10Screen extends WordcraftScreen implements StudyScreen {
    private static final int COLUMNS = 8;
    private static final int ROW_HEIGHT = 22;
    private enum View { QUESTION, LIST, HAND_IN, ABORT, EXPLANATION }

    private final WordcraftClient app;
    private final Ele10Exam exam;
    private final PracticeSession series;
    private final ExamSession.AnswerResult review;
    private final boolean reviewOnly;
    private Question question;
    private AbcQuestionLayout.Layout layout;
    private View view = View.QUESTION;
    private View beforeDialog = View.QUESTION;
    private int selected = -1;
    private boolean checked;
    private boolean recorded;
    private int left;
    private int area;
    private Button submit;

    private Ele10Screen(WordcraftClient app, Screen parent, Question question, Ele10Exam exam,
                        PracticeSession series, ExamSession.AnswerResult review, boolean reviewOnly) {
        super(exam != null ? "ELE.10 · Egzamin" : review != null ? "ELE.10 · Omówienie" : "ELE.10 · Nauka", parent);
        this.app = app;
        this.question = question;
        this.exam = exam;
        this.series = series;
        this.review = review;
        this.reviewOnly = reviewOnly;
        if (review != null) {
            selected = review.selectedIndex();
            checked = true;
        }
    }

    static Ele10Screen exam(WordcraftClient app, Screen parent, Ele10Exam exam) {
        return new Ele10Screen(app, parent, exam.current(), exam, null, null, false);
    }

    static Ele10Screen practice(WordcraftClient app, Screen parent, Question q, boolean reviewOnly) {
        return new Ele10Screen(app, parent, q, null, null, null, reviewOnly);
    }

    static Ele10Screen series(WordcraftClient app, Screen parent, PracticeSession series) {
        return new Ele10Screen(app, parent, series.currentQuestion(), null, series, null, false);
    }

    static Ele10Screen review(WordcraftClient app, Screen parent, Question q, ExamSession.AnswerResult answer) {
        return new Ele10Screen(app, parent, q, null, null, answer, false);
    }

    @Override public boolean isAutomaticPractice() { return series != null; }
    @Override public PracticeSession practiceSession() { return series; }
    @Override public boolean unanswered() { return !checked; }
    @Override public void deferForSafety() { minecraft.gui.setScreen(null); }

    private void show(View next) {
        if (next == View.ABORT || next == View.HAND_IN) beforeDialog = view;
        view = next;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        area = Math.min(620, width - 28);
        left = (width - area) / 2;
        submit = null;
        switch (view) {
            case QUESTION -> initQuestion();
            case LIST -> initList();
            case HAND_IN, ABORT -> {
                boolean abort = view == View.ABORT;
                int half = (area - 5) / 2;
                themedButton("Wróć do testu", left, height - 27, half, () -> show(beforeDialog), Tone.SECONDARY);
                themedButton(abort ? "Tak, przerwij" : "Potwierdź oddanie", left + half + 5, height - 27, half,
                        () -> finish(abort), abort ? Tone.DANGER : Tone.AMBER);
            }
            case EXPLANATION -> button("Wróć do pytania", left, height - 27, area, () -> show(View.QUESTION));
        }
    }

    private void initQuestion() {
        layout = AbcQuestionLayout.fit(area + 28, height, question.text(), question.answers(), false, false,
                (text, w) -> font.split(Component.literal(text), w).size(), 10);
        for (int i = 0; i < 4; i++) addRenderableWidget(new AnswerButton(i, layout.answers().get(i)));
        int quarter = (area - 12) / 4;
        int half = (area - 4) / 2;
        int y = height - 51;
        if (exam != null) {
            int index = exam.index();
            button("← Wstecz", left, y, quarter, () -> navigate(index - 1)).active = index > 0;
            boolean marked = exam.flagged(index);
            themedButton(marked ? "★ Usuń" : "☆ Oznacz", left + quarter + 4, y, quarter, () -> {
                exam.toggleFlag(System.nanoTime());
                rebuildWidgets();
            }, marked ? Tone.AMBER : Tone.QUIET);
            themedButton("Lista", left + 2 * (quarter + 4), y, quarter, () -> show(View.LIST), Tone.SECONDARY);
            themedButton(index + 1 == SIZE ? "Podsumuj" : "Dalej →", left + 3 * (quarter + 4), y,
                    area - 3 * (quarter + 4), this::next, Tone.PRIMARY);
            button("Przerwij", left, y + 24, quarter, () -> show(View.ABORT));
            button("Wyczyść", left + quarter + 4, y + 24, quarter, () -> select(-1)).active = selected >= 0;
            themedButton("Oddaj test", left + 2 * (quarter + 4), y + 24, area - 2 * (quarter + 4),
                    () -> show(View.HAND_IN), Tone.AMBER);
        } else {
            boolean marked = app.stats().isMarkedForReview(question.id());
            themedButton(marked ? "✓ W powtórkach" : "+ Do powtórek", left, y, half, () -> {
                app.stats().toggleReview(question.id());
                app.save();
                rebuildWidgets();
            }, marked ? Tone.SELECTED : Tone.QUIET);
            themedButton("Wyjaśnienie", left + half + 4, y, half, () -> show(View.EXPLANATION), Tone.SECONDARY).active = checked;
            if (review == null) {
                String after = series != null && !series.hasNext() ? "Zakończ serię" : "Następne pytanie";
                submit = themedButton(checked ? after : "Sprawdź", left, y + 24, half, this::checkOrContinue, Tone.PRIMARY);
                submit.active = checked || selected >= 0;
                button("Zamknij", left + half + 4, y + 24, half, this::onClose);
            } else {
                button("Wróć", left, y + 24, area, this::onClose);
            }
        }
    }

    private void initList() {
        int step = (area + 3) / COLUMNS;
        int start = listTop();
        for (int i = 0; i < SIZE; i++) {
            int index = i;
            int answer = exam.answer(i);
            String space = step < 46 ? "" : " ";
            String label = Integer.toString(i + 1) + (answer < 0 ? "" : space + (char)('A' + answer))
                    + (exam.flagged(i) ? space + "★" : "");
            Tone tone = exam.flagged(i) ? Tone.AMBER : answer >= 0 ? Tone.PRIMARY : Tone.QUIET;
            themedButton(label, left + i % COLUMNS * step, start + i / COLUMNS * ROW_HEIGHT, step - 3, () -> navigate(index), tone);
        }
        int half = (area - 4) / 2;
        int blank = 0;
        while (blank < SIZE && exam.answer(blank) >= 0) blank++;
        int first = blank;
        themedButton("Pierwsze puste", left, height - 51, half, () -> navigate(first), Tone.SECONDARY).active = first < SIZE;
        button("Wróć do zadania", left + half + 4, height - 51, half, () -> show(View.QUESTION));
        themedButton("Oddaj test", left, height - 27, area, () -> show(View.HAND_IN), Tone.AMBER);
    }

    private int listTop() { return Math.max(58, (height - 128) / 2); }

    private void navigate(int index) {
        exam.goTo(index, System.nanoTime());
        question = exam.current();
        selected = exam.answer(exam.index());
        show(View.QUESTION);
    }

    private void next() {
        if (exam.index() + 1 < SIZE) navigate(exam.index() + 1);
        else show(View.LIST);
    }

    private void select(int choice) {
        if (checked || view != View.QUESTION) return;
        if (exam == null) {
            selected = choice;
            submit.active = choice >= 0;
        } else {
            exam.select(choice, System.nanoTime());
            selected = exam.answer(exam.index());
            rebuildWidgets();
        }
    }

    private void checkOrContinue() {
        if (!checked) {
            if (selected < 0) return;
            checked = true;
            app.record(question, selected);
            rebuildWidgets();
        } else if (series == null) {
            if (reviewOnly && app.stats().reviewIds().isEmpty()) onClose();
            else app.requestQuestion(parent, false, reviewOnly);
        } else if (series.advance()) {
            question = series.currentQuestion();
            selected = -1;
            checked = false;
            rebuildWidgets();
        } else onClose();
    }

    @Override
    public void tick() {
        if (exam != null && !recorded && !exam.tick(System.nanoTime())) finish(false);
    }

    private void finish(boolean abort) {
        if (recorded) return;
        long now = System.nanoTime();
        var result = abort ? exam.abort(now) : exam.handIn(now);
        recorded = true;
        app.recordExam(result);
        minecraft.gui.setScreen(new ExamResultsScreen(app, parent, result, ""));
    }

    @Override
    public void recordAbortedOnExit() {
        if (exam != null && !recorded) {
            recorded = true;
            app.recordExam(exam.abort(System.nanoTime()));
        }
    }

    @Override public void removed() { recordAbortedOnExit(); }

    @Override
    public void onClose() {
        switch (view) {
            case LIST, EXPLANATION -> show(View.QUESTION);
            case HAND_IN, ABORT -> show(beforeDialog);
            case QUESTION -> {
                if (exam != null) show(View.ABORT);
                else super.onClose();
            }
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        // SDL reports lock states even when no shortcut modifier is held.
        int shortcuts = InputConstants.MOD_CONTROL | InputConstants.MOD_ALT | InputConstants.MOD_SUPER | InputConstants.MOD_SHIFT;
        if (view == View.QUESTION && !checked && (event.modifiers() & shortcuts) == 0) {
            if (key >= InputConstants.KEY_A && key <= InputConstants.KEY_D) {
                select(key - InputConstants.KEY_A);
                return true;
            }
            if (key >= InputConstants.KEY_1 && key <= InputConstants.KEY_4) {
                select(key - InputConstants.KEY_1);
                return true;
            }
            if (exam != null && key == InputConstants.KEY_RIGHT) {
                next();
                return true;
            }
            if (exam != null && key == InputConstants.KEY_LEFT) {
                navigate(exam.index() - 1);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    private int correctIndex() {
        return review == null ? question.correctIndex() : review.correctIndex();
    }

    private String subtitle() {
        if (exam != null) {
            return "Pytanie " + (exam.index() + 1) + "/" + SIZE + " · Odpowiedzi " + exam.answeredCount()
                    + "/" + SIZE + " · ★ " + exam.flaggedCount();
        }
        if (checked) {
            if (review != null && !review.presented()) return "Pytanie pominięte w przerwanej próbie";
            String note = selected == correctIndex() ? "Poprawnie!" : selected < 0 ? "Brak odpowiedzi" : "Błędna odpowiedź";
            return note + " · Twój wybór " + question.answerLabel(selected) + " · Poprawna " + question.answerLabel(correctIndex());
        }
        String prefix = series == null ? "" : "Seria " + (series.questionIndex() + 1) + "/" + series.size() + " · ";
        return prefix + question.topic().number() + ". " + question.topic().label();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        backdrop(g, subtitle());
        if (exam != null) {
            long seconds = exam.remainingSeconds();
            String clock = String.format(Locale.ROOT, "Czas %02d:%02d", seconds / 60, seconds % 60);
            g.text(font, clock, width - font.width(clock) - 14, 10, seconds <= 300 ? AMBER : MINT, false);
            g.fill(0, 37, width * exam.answeredCount() / SIZE, 39, MINT);
        }
        switch (view) {
            case QUESTION -> {
                var prompt = layout.prompt();
                card(g, left, prompt.y(), area, prompt.height());
                g.fill(left, prompt.y(), left + 3, prompt.bottom(), AMBER);
                scaledParagraph(g, question.text(), left + 8, prompt.y() + 8, area - 16, layout.promptScale(), TEXT);
            }
            case LIST -> {
                int top = listTop();
                section(g, "LISTA PYTAŃ", left, top - 14, area);
                int step = (area + 3) / COLUMNS;
                int x = left + exam.index() % COLUMNS * step;
                int y = top + exam.index() / COLUMNS * ROW_HEIGHT;
                g.outline(x - 1, y - 1, step - 1, 22, BLUE);
                g.text(font, "Litera = odpowiedź   ·   ★ = do sprawdzenia", left,
                        top + ROW_HEIGHT * (SIZE / COLUMNS) + 3, MUTED, false);
            }
            case EXPLANATION -> {
                int y = 55;
                section(g, "WYJAŚNIENIE · " + question.id(), left, y, area);
                card(g, left, y + 15, area, height - y - 56);
                y = paragraph(g, question.answerLabel(correctIndex()) + ". " + question.answers().get(correctIndex()),
                        left + 10, y + 25, area - 20, MINT);
                paragraph(g, correctIndex() == question.correctIndex() ? question.explanation() :
                        "Klucz w zapisanej próbie różni się od bieżącego. Wyjaśnienie dotyczy nowszej wersji zadania.",
                        left + 10, y + 10, area - 20, TEXT);
            }
            case ABORT, HAND_IN -> {
                boolean abort = view == View.ABORT;
                int y = Math.max(50, height / 2 - 60);
                card(g, left, y, area, 118);
                g.text(font, abort ? "Przerwać egzamin?" : "Oddać test do oceny?", left + 12, y + 12, AMBER, false);
                g.text(font, "Odpowiedzi " + exam.answeredCount() + "/" + SIZE
                        + " · Puste " + (SIZE - exam.answeredCount()) + " · ★ " + exam.flaggedCount(), left + 12, y + 32, TEXT, false);
                paragraph(g, abort ? "Próba zostanie zapisana jako przerwana. Puste zadania nie trafią do błędów."
                        : "Po oddaniu testu nie zmienisz odpowiedzi. Każde puste zadanie otrzyma 0 punktów.",
                        left + 12, y + 54, area - 24, MUTED);
            }
        }
        super.extractRenderState(g);
    }

    private final class AnswerButton extends Button {
        private final int index;
        private final AbcQuestionLayout.Answer position;

        AnswerButton(int index, AbcQuestionLayout.Answer position) {
            super(Ele10Screen.this.left, position.box().y(), position.box().width(), position.box().height(),
                    Component.literal(question.answerLabel(index) + ". " + question.answers().get(index)),
                    button -> select(index), DEFAULT_NARRATION);
            this.index = index;
            this.position = position;
            active = !checked;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean chosen = selected == index;
            boolean correct = checked && index == correctIndex();
            boolean wrong = checked && chosen && !correct;
            int accent = correct ? MINT : wrong ? 0xFFFF8888 : chosen || isHighlighted() && active ? BLUE : BORDER;
            int fill = correct ? 0xFF173B35 : wrong ? 0xFF482936 : chosen ? 0xFF204465 : PANEL;
            int x = getX(), y = getY(), h = getHeight(), w = getWidth();
            g.fill(x, y, x + w, y + h, fill);
            g.outline(x, y, w, h, accent);
            if (chosen || correct) g.fill(x + 1, y + 1, x + 4, y + h - 1, accent);
            String letter = question.answerLabel(index);
            g.text(font, letter, x + 9, y + (h - 9) / 2, accent == BORDER ? BLUE : accent, false);
            int linesHeight = (int)Math.ceil(position.lines() * 10 * position.scale());
            scaledParagraph(g, question.answers().get(index), x + 24, y + (h - linesHeight) / 2,
                    w - 30, position.scale(), correct || wrong ? accent : TEXT);
            if (!layout.fullTextFits() && isHighlighted()) g.setTooltipForNextFrame(font, getMessage(), g.mouseX(), g.mouseY());
        }
    }
}
