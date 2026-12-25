package pl.wordcraft.client;

import net.minecraft.client.gui.screens.Screen;
import pl.wordcraft.core.ExamSession;
import pl.wordcraft.core.PracticeSession;
import pl.wordcraft.data.Question;

/** Common lifecycle for both subjects, including interruption during combat. */
interface StudyScreen {
    PracticeSession practiceSession();
    boolean isAutomaticPractice();
    boolean unanswered();
    void deferForSafety();
    void recordAbortedOnExit();

    static Screen automatic(WordcraftClient app, Screen parent, PracticeSession series) {
        return series.currentQuestion().isEle10()
            ? Ele10Screen.series(app, parent, series)
            : QuestionScreen.automatic(app, parent, series);
    }

    static Screen practice(WordcraftClient app, Screen parent, Question question, boolean reviewOnly) {
        return question.isEle10()
            ? Ele10Screen.practice(app, parent, question, reviewOnly)
            : QuestionScreen.practice(app, parent, question, false);
    }

    static Screen review(WordcraftClient app, Screen parent, Question question, ExamSession.AnswerResult answer) {
        return question.isEle10()
            ? Ele10Screen.review(app, parent, question, answer)
            : QuestionScreen.review(app, parent, question, answer);
    }
}
