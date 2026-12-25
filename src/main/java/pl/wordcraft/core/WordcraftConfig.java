package pl.wordcraft.core;

import java.util.List;
import pl.wordcraft.data.Ele10Bank;

public final class WordcraftConfig {
    public static final List<Integer> INTERVALS = List.of(5, 10, 15, 20, 30);
    public boolean enabled = true;
    public int intervalMinutes = 15;
    public WordcraftConfig.Mode mode = WordcraftConfig.Mode.FREE;
    public Subject subject = Subject.DRIVING_B;
    public Ele10Bank.Topic ele10Topic;
    public boolean suppressCombat = true;

    public void normalize() {
        if (this.subject == null) this.subject = Subject.DRIVING_B;
        if (!INTERVALS.contains(this.intervalMinutes)) {
            this.intervalMinutes = 15;
        }

        if (this.mode == null) {
            this.mode = WordcraftConfig.Mode.FREE;
        }
    }

    public void cycleInterval() {
        this.normalize();
        this.intervalMinutes = INTERVALS.get((INTERVALS.indexOf(this.intervalMinutes) + 1) % INTERVALS.size());
    }

    public enum Mode {
        FREE,
        EXAM;
    }

    public enum Subject {
        DRIVING_B("progress.json"),
        ELE10("progress-ele10.json");

        final String progressFile;

        Subject(String progressFile) {
            this.progressFile = progressFile;
        }
    }
}
