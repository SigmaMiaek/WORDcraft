package pl.wordcraft.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import pl.wordcraft.data.Ele10Bank.Topic;

final class Ele10TopicsScreen extends WordcraftScreen {
    private final WordcraftClient app;

    Ele10TopicsScreen(WordcraftClient app, Screen parent) {
        super("ELE.10 · Wybierz dział do nauki", parent);
        this.app = app;
    }

    @Override
    protected void init() {
        int step = Math.min(26, (height - 76) / 8);
        int y = Math.max(43, (height - step * 8) / 2);
        addTopic(null, y, step);
        for (Topic topic : Topic.values()) addTopic(topic, y + topic.number() * step, step);
        button("Wróć", width / 2 - 60, height - 26, 120, this::onClose);
    }

    private void addTopic(Topic topic, int y, int step) {
        int area = Math.min(500, width - 24);
        var questions = app.usable().stream().filter(q -> topic == null || q.topic() == topic).toList();
        long attempted = questions.stream().filter(q -> app.stats().questionStats(q.id()).attempts() > 0).count();
        String name = topic == null ? "Wszystkie działy" : topic.number() + ". " + topic.label();
        boolean selected = app.practiceTopic() == topic;
        String label = (selected ? "✓ " : "") + name + " · " + attempted + "/" + questions.size();
        themedButton(label, (width - area) / 2, y, area, () -> {
            app.selectPracticeTopic(topic);
            onClose();
        }, selected ? Tone.SELECTED : Tone.QUIET).setHeight(Math.min(20, step - 2));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        backdrop(g, "Przećwiczone · na egzaminie wszystkie działy");
        super.extractRenderState(g, mx, my, delta);
    }
}
