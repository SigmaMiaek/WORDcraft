package pl.wordcraft.data;

import java.util.List;
import java.util.Objects;

public record Question(String id, String text, List<String> answers, int correctIndex, boolean basic,
                       int points, String media, String legalBasis, Ele10Bank.Topic topic, String explanation) {
    // The driving catalogue keeps its strict numeric IDs and two/three-choice format.
    public Question(String id, String text, List<String> answers, int correctIndex, boolean basic,
                    int points, String media, String legalBasis) {
        this(id, text, answers, correctIndex, basic, points, media, legalBasis, null, "");
    }

    public Question {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(text, "text");
        answers = List.copyOf(answers);
        media = Objects.requireNonNullElse(media, "");
        legalBasis = Objects.requireNonNullElse(legalBasis, "");
        explanation = Objects.requireNonNullElse(explanation, "");
        boolean driving = topic == null;
        if (text.isBlank() || !(driving ? id.matches("[1-9][0-9]*") : id.matches("E" + topic.number() + "-[0-9]{2}"))) {
            throw new IllegalArgumentException("Nieprawidłowy identyfikator lub treść pytania " + id);
        }
        int count = driving ? (basic ? 2 : 3) : 4;
        if (answers.size() != count || answers.stream().anyMatch(String::isBlank)
                || correctIndex < 0 || correctIndex >= count || points < 1 || points > 3
                || !driving && (basic || points != 1 || !media.isEmpty() || explanation.isBlank()
                    || answers.stream().distinct().count() != count)) {
            throw new IllegalArgumentException("Pytanie " + id + " ma nieprawidłowe odpowiedzi lub punktację.");
        }
    }

    public boolean isEle10() {
        return topic != null;
    }

    public String answerLabel(int index) {
        if (index < 0) return "brak";
        if (index >= answers.size()) return "nr " + (index + 1);
        return basic ? answers.get(index) : Character.toString((char) ('A' + index));
    }
}
