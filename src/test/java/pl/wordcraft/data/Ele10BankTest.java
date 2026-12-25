package pl.wordcraft.data;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.wordcraft.client.AbcQuestionLayout;

class Ele10BankTest {
    @Test void allExercisesAreSelfContainedWithStableIdsAndFourDistinctOptions() throws IOException {
        var bank = Ele10Bank.load();
        assertEquals(160, bank.size());
        Set<String> ids = new HashSet<>(), prompts = new HashSet<>();
        for (var topic : Ele10Bank.Topic.values()) {
            assertEquals(4 * topic.quota(), bank.stream().filter(q -> q.topic() == topic).count());
        }
        for (Question q : bank) {
            assertTrue(ids.add(q.id()));
            assertTrue(prompts.add(q.text()));
            assertTrue(q.isEle10());
            assertEquals(4, new HashSet<>(q.answers()).size());
            assertEquals(1, q.points());
            assertTrue(q.media().isEmpty());
            assertTrue(q.legalBasis().isEmpty());
            assertFalse(q.explanation().isBlank());
            assertEquals("D", q.answerLabel(3));
            assertTrue(q.correctIndex() >= 0 && q.correctIndex() < 4);
        }
    }

    @Test void theDrivingConstructorStillRejectsFourAnswersAndNonNumericIds() {
        var four = List.of("A", "B", "C", "D");
        assertThrows(IllegalArgumentException.class, () -> new Question("5", "Test", four, 2, false, 1, "", ""));
        assertThrows(IllegalArgumentException.class, () -> new Question("E1-01", "Test", four.subList(0, 3), 0, false, 1, "", ""));
    }

    @Test void rejectsBadKeysMissingReasonsDuplicateChoicesAndIdsAtTheOffendingLine() {
        String row = "E1-01\tPytanie\ta\tb\tc\td\tD\tWyjaśnienie";
        for (String invalid : List.of(row.replace("\tD\t", "\tE\t"), row.replace("Wyjaśnienie", ""),
                row.replace("\td\t", "\tb\t"), row.replace("E1-01", "E8-01"))) {
            assertTrue(failure(invalid).contains("wiersz 1"));
        }
        assertTrue(failure(row + "\n" + row).contains("wiersz 2"));
        assertTrue(failure(row + "\n" + row.replace("01", "02")).contains("wiersz 2"));
    }

    private String failure(String content) {
        return assertThrows(IOException.class, () -> Ele10Bank.read(new BufferedReader(new StringReader(content)))).getMessage();
    }

    @Test void allFourClickableCardsFitTheSmallestStandardGui() throws IOException {
        for (Question q : Ele10Bank.load()) {
            var layout = AbcQuestionLayout.fit(320, 240, q.text(), q.answers(), false, false,
                    (text, width) -> Math.ceilDiv(text.length() * 6, width), 10);
            assertTrue(layout.fullTextFits(), q.id());
            assertEquals(4, layout.answers().size());
            int bottom = layout.prompt().bottom();
            for (var answer : layout.answers()) {
                assertTrue(answer.box().y() > bottom);
                assertTrue(answer.box().height() >= 14);
                bottom = answer.box().bottom();
            }
            assertTrue(bottom <= 240 - 58);
        }
    }
}
