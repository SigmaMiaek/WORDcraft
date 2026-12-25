package pl.wordcraft.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.random.RandomGenerator;
import pl.wordcraft.data.Ele10Bank.Topic;
import pl.wordcraft.data.Question;

/** One running clock, editable answers and unrestricted navigation until hand-in. */
public final class Ele10Exam {
    public static final int SIZE = 40;
    public static final int PASS = 20;
    public static final long DURATION = TimeUnit.MINUTES.toNanos(60);

    private final List<Question> questions;
    private final int[] answers = new int[SIZE];
    private final BitSet flagged = new BitSet(SIZE);
    private final long started;
    private long elapsed;
    private int index;
    private ExamSession.Result result;

    public Ele10Exam(List<Question> bank, RandomGenerator random, long now) {
        EnumMap<Topic, List<Question>> groups = new EnumMap<>(Topic.class);
        Set<String> ids = new HashSet<>();
        for (Topic topic : Topic.values()) groups.put(topic, new ArrayList<>());
        for (Question q : bank) {
            if (!q.isEle10() || !ids.add(q.id())) throw new IllegalArgumentException("Błędne pytanie ELE.10 " + q.id());
            groups.get(q.topic()).add(q);
        }
        List<Question> selected = new ArrayList<>(SIZE);
        groups.forEach((topic, pool) -> {
            if (pool.size() < topic.quota()) throw new IllegalArgumentException("Brak pytań z działu „" + topic.label() + "”.");
            Collections.shuffle(pool, random);
            selected.addAll(pool.subList(0, topic.quota()));
        });
        if (selected.size() != SIZE) throw new IllegalStateException("Błędna liczba pytań ELE.10");
        Collections.shuffle(selected, random);
        questions = List.copyOf(selected);
        Arrays.fill(answers, -1);
        started = now;
    }

    public List<Question> questions() { return questions; }
    public Question current() { return questions.get(index); }
    public int index() { return index; }
    public int answer(int at) { return answers[at]; }
    public boolean flagged(int at) { return flagged.get(at); }
    public int flaggedCount() { return flagged.cardinality(); }
    public Optional<ExamSession.Result> result() { return Optional.ofNullable(result); }

    public int answeredCount() {
        int count = 0;
        for (int answer : answers) if (answer >= 0) count++;
        return count;
    }

    public long remainingSeconds() {
        return result != null ? 0 : (DURATION - elapsed + 999_999_999L) / 1_000_000_000L;
    }

    /** Test for expiry before every input, including a click between game ticks. */
    public boolean tick(long now) {
        if (result == null) {
            elapsed = Math.clamp(now - started, elapsed, DURATION);
            if (elapsed == DURATION) finish(false);
        }
        return result == null;
    }

    public void goTo(int at, long now) {
        if (tick(now) && at >= 0 && at < SIZE) index = at;
    }

    public void select(int choice, long now) {
        if (tick(now) && choice >= -1 && choice < current().answers().size()) answers[index] = choice;
    }

    public void toggleFlag(long now) {
        if (tick(now)) flagged.flip(index);
    }

    public ExamSession.Result handIn(long now) {
        if (tick(now)) finish(false);
        return result;
    }

    public ExamSession.Result abort(long now) {
        if (tick(now)) finish(true);
        return result;
    }

    private void finish(boolean aborted) {
        List<ExamSession.AnswerResult> graded = new ArrayList<>(SIZE);
        int score = 0;
        for (int i = 0; i < SIZE; i++) {
            Question q = questions.get(i);
            boolean correct = answers[i] == q.correctIndex();
            if (correct) score++;
            // An intentionally submitted sheet includes blanks. Closing the game
            // mid-test must not add every unanswered question to the error log.
            graded.add(new ExamSession.AnswerResult(q.id(), answers[i], q.correctIndex(),
                    correct ? 1 : 0, correct, !aborted || answers[i] >= 0));
        }
        result = new ExamSession.Result(score, SIZE, !aborted && score >= PASS, aborted,
                TimeUnit.NANOSECONDS.toMillis(elapsed), graded);
    }
}
