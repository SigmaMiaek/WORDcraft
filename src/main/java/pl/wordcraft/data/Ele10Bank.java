package pl.wordcraft.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Original practice material. No downloads or game-directory files are needed. */
public final class Ele10Bank {
    private Ele10Bank() {}

    // Quotas keep the practice test balanced. They are not an official CKE blueprint.
    public enum Topic {
        SAFETY(1, "Bezpieczeństwo i higiena pracy", 3),
        ENERGY(2, "Podstawy energetyki", 8),
        TECHNOLOGY(3, "Technologia montażu OZE", 11),
        INSTALLATION(4, "Montaż, uruchamianie i wycena", 12),
        ENGLISH(5, "Język angielski zawodowy", 2),
        COMMUNICATION(6, "Kompetencje personalne i społeczne", 2),
        TEAMWORK(7, "Organizacja pracy małych zespołów", 2);

        private final int number;
        private final String label;
        private final int quota;

        Topic(int number, String label, int quota) {
            this.number = number;
            this.label = label;
            this.quota = quota;
        }

        public int number() { return number; }
        public String label() { return label; }
        public int quota() { return quota; }
    }

    public static List<Question> load() throws IOException {
        try (InputStream stream = Ele10Bank.class.getResourceAsStream("/assets/wordcraft/ele10/pl_pl.tsv")) {
            if (stream == null) throw new IOException("Brak zestawu ćwiczeń ELE.10 w pliku moda.");
            return read(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)));
        }
    }

    static List<Question> read(BufferedReader reader) throws IOException {
        List<Question> bank = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        Set<String> prompts = new HashSet<>();
        int lineNumber = 0;
        for (String line; (line = reader.readLine()) != null;) {
            lineNumber++;
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] fields = line.split("\t", -1);
            try {
                if (fields.length != 8 || !fields[0].matches("E[1-7]-[0-9]{2}") || !fields[6].matches("[A-D]")) {
                    throw new IllegalArgumentException("Nieprawidłowy format lub klucz odpowiedzi.");
                }
                if (!ids.add(fields[0]) || !prompts.add(fields[1].strip().toLowerCase(Locale.ROOT))) {
                    throw new IllegalArgumentException("Powtórzony numer lub treść pytania.");
                }
                Topic topic = Topic.values()[fields[0].charAt(1) - '1'];
                bank.add(new Question(fields[0], fields[1], List.of(fields[2], fields[3], fields[4], fields[5]),
                        fields[6].charAt(0) - 'A', false, 1, "", "", topic, fields[7]));
            } catch (IllegalArgumentException ex) {
                throw new IOException("ELE.10, wiersz " + lineNumber + ". " + ex.getMessage(), ex);
            }
        }
        for (Topic topic : Topic.values()) {
            if (bank.stream().filter(q -> q.topic() == topic).count() < topic.quota()) {
                throw new IOException("Za mało pytań w dziale „" + topic.label() + "”.");
            }
        }
        return List.copyOf(bank);
    }
}
