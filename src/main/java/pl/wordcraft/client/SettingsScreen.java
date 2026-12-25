package pl.wordcraft.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import pl.wordcraft.core.WordcraftConfig;
import pl.wordcraft.core.WordcraftConfig.Subject;

final class SettingsScreen extends WordcraftScreen {
    private final WordcraftClient app;
    private Button automaticButton;
    private Button manualImport;
    private Button bulkButton;
    private boolean preferences;
    private boolean loaded;

    SettingsScreen(WordcraftClient app, Screen parent) {
        super("WORDcraft · Nauka", parent);
        this.app = app;
    }

    private int top() {
        return Math.max(44, (height - 150) / 2);
    }

    @Override
    protected void init() {
        automaticButton = manualImport = bulkButton = null;
        loaded = app.ready();
        int area = Math.min(520, width - 24);
        int left = (width - area) / 2;
        int half = (area - 6) / 2;
        int right = left + half + 6;
        int y = top();
        if (loaded && preferences) {
            addPreferences(left, right, y, area, half);
        } else if (loaded) {
            boolean ele = app.isEle10();
            themedButton("Prawo jazdy B", left, y, half, () -> choose(Subject.DRIVING_B),
                    ele ? Tone.QUIET : Tone.SELECTED, Items.BOOK);
            themedButton("ELE.10 · OZE", right, y, half, () -> choose(Subject.ELE10),
                    ele ? Tone.SELECTED : Tone.QUIET, Items.SUNFLOWER);
            themedButton("Pytanie ręcznie", left, y + 65, half, () -> app.requestQuestion(this, false, false),
                    Tone.PRIMARY, Items.BOOK).active = !ele || !app.usable().isEmpty();
            themedButton("Statystyki i powtórki", right, y + 65, half,
                    () -> minecraft.gui.setScreen(new StatsScreen(app, this)), Tone.SECONDARY, Items.EXPERIENCE_BOTTLE);
            themedButton(ele ? "Próbny egzamin ELE.10" : "Rozpocznij próbny egzamin", left, y + 89, area,
                    () -> minecraft.gui.setScreen(new ExamIntroScreen(app, this)), Tone.AMBER, Items.GOLD_INGOT);
            if (ele) {
                themedButton("Wybierz dział", left, y + 113, half,
                        () -> minecraft.gui.setScreen(new Ele10TopicsScreen(app, this)), Tone.SECONDARY, Items.PAPER);
                themedButton("Jak działa ELE.10?", left, y + 137, area, this::aboutEle10, Tone.QUIET);
            } else {
                automaticButton = themedButton(automaticLabel(), left, y + 113, half, app::prepareAutomatic, Tone.QUIET);
                addBulkControls(left, right, y + 137, half);
            }
            themedButton("Ustawienia nauki", right, y + 113, half, () -> {
                preferences = true;
                rebuildWidgets();
            }, Tone.QUIET, Items.REDSTONE_TORCH);
        }
        themedButton(preferences ? "Wróć" : "Gotowe", width / 2 - 60, height - 26, 120,
                this::onClose, preferences ? Tone.QUIET : Tone.PRIMARY);
        tick();
    }

    private void choose(Subject subject) {
        if (app.config().subject == subject) return;
        app.selectSubject(subject);
        rebuildWidgets();
    }

    private void addPreferences(int left, int right, int y, int area, int half) {
        WordcraftConfig config = app.config();
        themedButton("Mod: " + (config.enabled ? "włączony" : "wyłączony"), left + 7, y + 17, half - 7, () -> {
            config.enabled = !config.enabled;
            app.save();
            rebuildWidgets();
        }, config.enabled ? Tone.PRIMARY : Tone.QUIET, Items.LEVER);
        themedButton("Co " + config.intervalMinutes + " min", right, y + 17, half - 7, () -> {
            config.cycleInterval();
            app.save();
            rebuildWidgets();
        }, Tone.SECONDARY, Items.CLOCK);
        themedButton("Tryb: " + (config.mode == WordcraftConfig.Mode.FREE ? "swobodny" : "egzaminacyjny"), left + 7, y + 41, half - 7, () -> {
            config.mode = config.mode == WordcraftConfig.Mode.FREE ? WordcraftConfig.Mode.EXAM : WordcraftConfig.Mode.FREE;
            app.save();
            rebuildWidgets();
        }, Tone.QUIET);
        themedButton("Ochrona walki: " + (config.suppressCombat ? "TAK" : "NIE"), right, y + 41, half - 7, () -> {
            config.suppressCombat = !config.suppressCombat;
            app.save();
            rebuildWidgets();
        }, Tone.QUIET);

        if (app.isEle10()) {
            themedButton("Wybierz dział do nauki", left + 7, y + 90, area - 14,
                    () -> minecraft.gui.setScreen(new Ele10TopicsScreen(app, this)), Tone.SECONDARY, Items.BOOK);
            themedButton("O pytaniach ELE.10", left + 7, y + 114, area - 14, this::aboutEle10, Tone.QUIET);
        } else {
            automaticButton = themedButton(automaticLabel(), left + 7, y + 90, area - 14,
                    app::prepareAutomatic, Tone.SECONDARY, Items.COMPASS);
            themedButton("Raport bazy", left + 7, y + 114, half - 7,
                    () -> minecraft.gui.setScreen(new TextScreen("WORDcraft · Baza pytań",
                            app.audit().isEmpty() ? List.of(app.status()) : app.audit(), this)), Tone.QUIET, Items.PAPER);
            manualImport = themedButton("Import z plików…", right, y + 114, half - 7,
                    () -> minecraft.gui.setScreen(new ManualImportScreen(app, this)), Tone.QUIET, Items.CHEST);
            addBulkControls(left, right, y + 141, half);
        }
    }

    private void aboutEle10() {
        minecraft.gui.setScreen(new TextScreen("WORDcraft · ELE.10", List.of(
            "Montaż i uruchamianie urządzeń i systemów energetyki odnawialnej",
            "Ćwiczysz na autorskich zadaniach WORDcraft opracowanych z pomocą AI. To materiał do nauki, nie oficjalna baza ani arkusz CKE.",
            "Pytania i wyjaśnienia są w modzie. Do nauki ELE.10 nie potrzebujesz internetu ani materiałów z kategorii B.",
            "Wybierz dział do nauki ręcznej (J) i automatycznych serii. Po zatwierdzeniu odpowiedzi otwórz wyjaśnienie. Błędne odpowiedzi trafiają do powtórek.",
            "Próbny egzamin obejmuje wszystkie działy. Wyniki, błędy i powtórki ELE.10 są oddzielone od kategorii B.",
            "Zakres i format egzaminu: informator CKE dla zawodu technik urządzeń i systemów energetyki odnawialnej (311930), formuła 2019.",
            "https://bip.cke.gov.pl/attachments/download/8620"
        ), this));
    }

    private void addBulkControls(int left, int right, int y, int half) {
        bulkButton = themedButton("Materiały (eksperymentalne)", left, y, half,
                () -> minecraft.gui.setScreen(new BulkDownloadScreen(app, this)), Tone.AMBER);
        themedButton("Folder materiałów", right, y, half,
                () -> BulkMediaFeature.openFolder(app, this), Tone.QUIET, Items.CHEST);
    }

    private String automaticLabel() {
        if (width < 380 && !preferences) {
            if (app.importing()) return "Przygotowywanie…";
            return app.source().automatic() && !app.usable().isEmpty() ? "Sprawdź bazę" : "Przygotuj bazę";
        }
        if (app.importing()) return "Przygotowywanie bazy…";
        return app.source().automatic() && !app.usable().isEmpty() ? "Sprawdź bazę automatyczną" : "Przygotuj bazę automatycznie";
    }

    @Override
    public void tick() {
        if (loaded != app.ready()) {
            rebuildWidgets();
            return;
        }
        if (automaticButton == null) return;
        boolean busy = BulkMediaFeature.manager(app).snapshot().state().busy();
        automaticButton.active = !app.importing() && !busy;
        automaticButton.setMessage(Component.literal(automaticLabel()));
        if (manualImport != null) manualImport.active = !busy && !app.importing();
        if (bulkButton != null) {
            var state = BulkMediaFeature.displaySnapshot(app);
            String label = width < 380 ? "Materiały (eksperyment)" : "Materiały (eksperymentalne)";
            bulkButton.setMessage(Component.literal(busy ? "Pobieranie " + state.ready() + "/" + state.total() : label));
        }
    }

    @Override
    public void onClose() {
        if (preferences) {
            preferences = false;
            rebuildWidgets();
        } else super.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        boolean ele = loaded && app.isEle10();
        backdrop(g, preferences ? "Ustawienia nauki" : ele ? "ELE.10 · Montaż i uruchamianie systemów OZE" : "Kategoria B · Teoria prawa jazdy");
        int area = Math.min(520, width - 24);
        int left = (width - area) / 2;
        int y = top();
        if (preferences) {
            card(g, left, y, area, 67);
            section(g, "NAUKA W GRZE", left + 7, y + 5, area - 14);
            card(g, left, y + 72, area, 67);
            section(g, ele ? "ELE.10 · ĆWICZENIA OFFLINE" : "BAZA PYTAŃ", left + 7, y + 77, area - 14);
        } else {
            card(g, left, y + 25, area, 35);
            boolean ready = !app.usable().isEmpty();
            itemIcon(g, ready ? Items.EMERALD : Items.COMPASS, left + 9, y + 34);
            String state = !loaded ? "Wczytywanie…" : !ele && app.importing() ? "Przygotowywanie bazy"
                    : !ready ? "Baza niedostępna" : (ele ? "Ćwiczenia offline" : "Baza gotowa") + " · " + app.usable().size() + " pytań";
            String detail = ele && ready && app.practiceTopic() != null ? "Nauka · " + app.practiceTopic().label() : app.status();
            g.text(font, state, left + 33, y + 32, ready ? MINT : AMBER, false);
            g.text(font, font.plainSubstrByWidth(detail, area - 40), left + 33, y + 45, MUTED, false);
        }
        super.extractRenderState(g, mx, my, delta);
    }
}
