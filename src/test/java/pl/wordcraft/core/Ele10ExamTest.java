package pl.wordcraft.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pl.wordcraft.core.WordcraftConfig.Subject;
import pl.wordcraft.data.Ele10Bank;
import pl.wordcraft.data.Ele10Bank.Topic;
import pl.wordcraft.data.Question;

class Ele10ExamTest {
    private static List<Question> bank;
    private static final long LIMIT = TimeUnit.MINUTES.toNanos(60);

    @BeforeAll static void load() throws IOException { bank = Ele10Bank.load(); }

    @Test void eachSheetHasFortyDistinctQuestionsAndCoversEveryUnit() {
        var random = new Random(410);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            var sheet = new Ele10Exam(bank, random, 0).questions();
            assertEquals(40, sheet.size());
            assertEquals(40, sheet.stream().map(Question::id).distinct().count());
            for (Topic topic : Topic.values()) {
                assertEquals(topic.quota(), sheet.stream().filter(q -> q.topic() == topic).count());
            }
            sheet.forEach(q -> seen.add(q.id()));
        }
        assertEquals(bank.size(), seen.size());
    }

    @Test void rejectsIncompleteDuplicateAndMixedBanks() {
        var mixed = new ArrayList<>(bank);
        mixed.add(mixed.getFirst());
        assertThrows(IllegalArgumentException.class, () -> new Ele10Exam(mixed, new Random(), 0));
        mixed.removeLast();
        mixed.add(driving());
        assertThrows(IllegalArgumentException.class, () -> new Ele10Exam(mixed, new Random(), 0));
        assertThrows(IllegalArgumentException.class, () -> new Ele10Exam(bank.subList(1, 38), new Random(), 0));
        assertThrows(IllegalArgumentException.class, () -> ExamSession.create(bank, new Random(), 0));
    }

    @Test void canSkipReturnChangeAndClearAnAnswerWithoutRevealingResults() {
        var exam = new Ele10Exam(bank, new Random(3), 0);
        exam.select(3, 10);
        exam.toggleFlag(11);
        exam.goTo(39, 12);
        exam.goTo(40, 13);
        assertEquals(39, exam.index());
        assertEquals(-1, exam.answer(39));
        assertEquals(1, exam.answeredCount());
        assertTrue(exam.flagged(0));
        exam.goTo(0, 14);
        assertEquals(3, exam.answer(0));
        exam.select(1, 15);
        exam.select(4, 16);
        assertEquals(1, exam.answer(0));
        exam.select(-1, 17);
        exam.toggleFlag(18);
        assertEquals(0, exam.answeredCount());
        assertEquals(0, exam.flaggedCount());
        assertTrue(exam.result().isEmpty());
    }

    @Test void boundaryAtTwentyAndNoPenaltyForWrongChoices() {
        for (int correct : List.of(0, 19, 20, 40)) {
            var exam = new Ele10Exam(bank, new Random(correct), 0);
            for (int i = 0; i < 40; i++) {
                exam.goTo(i, i);
                int key = exam.current().correctIndex();
                if (i < correct) exam.select(key, i);
                else if (i % 2 == 0) exam.select((key + 1) % 4, i);
            }
            var result = exam.handIn(100);
            assertEquals(40, result.maxScore());
            assertEquals(correct, result.score());
            assertEquals(correct >= 20, result.passed());
            assertFalse(result.aborted());
            assertEquals(40, result.answers().size());
            assertTrue(result.answers().stream().allMatch(ExamSession.AnswerResult::presented));
            assertSame(result, exam.abort(200));
        }
    }

    @Test void oneHourClockCountsBrowsingTimeAndRejectsLateInput() {
        var exam = new Ele10Exam(bank, new Random(40), 100);
        assertEquals(3600, exam.remainingSeconds());
        int key = exam.current().correctIndex();
        exam.select(key, 100 + TimeUnit.MINUTES.toNanos(5));
        assertEquals(3300, exam.remainingSeconds());
        assertTrue(exam.tick(0));
        assertEquals(3300, exam.remainingSeconds());
        assertTrue(exam.tick(100 + LIMIT - 1));
        assertEquals(1, exam.remainingSeconds());
        exam.select((key + 1) % 4, 100 + LIMIT);
        var result = exam.result().orElseThrow();
        assertEquals(1, result.score());
        assertEquals(3_600_000, result.elapsedMillis());
        assertEquals(0, exam.remainingSeconds());
        assertSame(result, exam.abort(100 + LIMIT * 2));
        var delayed = new Ele10Exam(bank, new Random(5), 0);
        assertFalse(delayed.tick(2 * LIMIT));
        assertEquals(3_600_000, delayed.result().orElseThrow().elapsedMillis());
    }

    @Test void abandonedSheetLogsOnlyAnswersActuallyEntered() {
        var exam = new Ele10Exam(bank, new Random(5), 0);
        for (int i = 0; i < 23; i++) {
            exam.goTo(i, i);
            exam.select(exam.current().correctIndex(), i);
        }
        var result = exam.abort(40);
        assertTrue(result.aborted());
        assertFalse(result.passed());
        assertEquals(23, result.score());
        var stats = new LearningStats();
        stats.addExamResult(result);
        assertEquals(23, stats.solvedCount());
        assertTrue(stats.errors().isEmpty());
    }

    @Test void oldDrivingProgressSurvivesSubjectSwitchSaveAndBackupRecovery(@TempDir Path root) throws IOException {
        Files.writeString(root.resolve("config.json"), "{\"mode\":\"FREE\",\"intervalMinutes\":5}");
        var store = new ProgressStore(root);
        store.load();
        assertEquals(Subject.DRIVING_B, store.config().subject);
        assertEquals(5, store.config().intervalMinutes);
        store.stats().record(driving(), 1);
        store.save();
        String original = Files.readString(root.resolve("progress.json"));
        store.config().subject = Subject.ELE10;
        store.config().ele10Topic = Topic.ENERGY;
        assertTrue(store.stats().reviewIds().isEmpty());
        var exam = new Ele10Exam(bank, new Random(6), 0);
        exam.select(3, 10);
        store.stats().addExamResult(exam.handIn(11));
        store.config().subject = Subject.DRIVING_B;
        store.save(); // Simulate the asynchronous save after a rapid switch.
        assertEquals(original, Files.readString(root.resolve("progress.json")));
        assertFalse(Files.exists(root.resolve("progress.json.bak")));
        store.config().subject = Subject.ELE10;
        store.stats().record(bank.getFirst(), 3);
        store.save();
        var restored = new ProgressStore(root);
        restored.load();
        assertEquals(Subject.ELE10, restored.config().subject);
        assertEquals(Topic.ENERGY, restored.config().ele10Topic);
        assertEquals(41, restored.stats().solvedCount());
        assertEquals(3, restored.stats().examHistory().getFirst().result().answers().getFirst().selectedIndex());
        assertFalse(restored.stats().isMarkedForReview("1"));
        Files.writeString(root.resolve("progress-ele10.json"), "bad");
        restored.load();
        assertEquals(40, restored.stats().solvedCount());
        restored.config().subject = Subject.DRIVING_B;
        assertEquals(Set.of("1"), restored.stats().reviewIds());
        assertEquals(1, restored.stats().solvedCount());
        assertTrue(restored.stats().examHistory().isEmpty());
    }

    @Test void automaticSeriesContainsThreeDifferentQuestionsFromChosenTopic() {
        for (Topic topic : Topic.values()) {
            var pool = bank.stream().filter(q -> q.topic() == topic).toList();
            var series = PracticeSession.create(pool, new WeightedQuestionPicker(), new LearningStats(), new Random(3));
            assertEquals(3, series.size());
            assertEquals(3, series.questions().stream().map(Question::id).distinct().count());
            assertTrue(series.questions().stream().allMatch(q -> q.topic() == topic));
        }
    }

    private static Question driving() {
        return new Question("1", "Test?", List.of("TAK", "NIE"), 0, true, 3, "", "");
    }
}
