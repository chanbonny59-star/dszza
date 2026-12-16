package pl.gazikclient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * GazikClient in-game dashboard inspired by the supplied Fire Client references.
 * Only modules backed by real client code are exposed as working switches.
 */
public class GazikHudEditorScreen extends Screen {
    private enum Tab { MODULES, CHAT, INTERFACE, WAYPOINTS }
    private Tab tab = Tab.MODULES;
    private String selected = "FPS";
    private int scroll = 0;
    private int panelX, panelY, panelW, panelH;
    private static final int ORANGE = 0xFFFF7100;
    private static final int PANEL = 0xF20E0E10;
    private static final int ROW = 0xFF1A1A1D;
    private static final int MUTED = 0xFF9A9AA2;

    private record Module(String name, String group, String description,
                          java.util.function.Supplier<Boolean> get,
                          java.util.function.Consumer<Boolean> set) {}

    private List<Module> modules() {
        ClientConfig c = ClientConfig.get();
        List<Module> m = new ArrayList<>();
        m.add(new Module("FPS", "HUD", "Licznik klatek na sekundę", () -> c.showFps, v -> c.showFps = v));
        m.add(new Module("Ping", "HUD", "Opóźnienie połączenia z serwerem", () -> c.showPing, v -> c.showPing = v));
        m.add(new Module("Współrzędne", "HUD", "Pozycja X, Y i Z gracza", () -> c.showCoords, v -> c.showCoords = v));
        m.add(new Module("Keystrokes", "HUD", "Podgląd klawiszy WASD i skoku", () -> c.showKeystrokes, v -> c.showKeystrokes = v));
        m.add(new Module("Armor Status", "HUD", "Trwałość założonej zbroi", () -> c.showArmorStatus, v -> c.showArmorStatus = v));
        m.add(new Module("Low Fire", "PvP", "Obniżenie widoku ognia", () -> c.lowFire, v -> c.lowFire = v));
        m.add(new Module("Low Shield", "PvP", "Zmniejszenie zasłaniania tarczą", () -> c.lowShield, v -> c.lowShield = v));
        m.add(new Module("Toggle Sprint", "PvP", "Automatyczne sprintowanie podczas ruchu", () -> c.toggleSprint, v -> c.toggleSprint = v));
        m.add(new Module("CPS", "HUD", "Licznik kliknięć lewego i prawego przycisku", () -> c.showCps, v -> c.showCps = v));
        m.add(new Module("Widoczność efektów", "HUD", "Aktywne efekty mikstur i ich czas", () -> c.showEffects, v -> c.showEffects = v));
        m.add(new Module("Item cooldown", "HUD", "Postęp odnowienia ataku", () -> c.showItemCooldown, v -> c.showItemCooldown = v));
        m.add(new Module("Waypoints", "Narzędzia", "Wyświetla zapisane punkty i odległość", () -> c.showWaypoints, v -> c.showWaypoints = v));
        m.add(new Module("Zoom", "Obraz i kamera", "Przytrzymaj C, aby przybliżyć obraz", () -> c.zoomEnabled, v -> c.zoomEnabled = v));
        m.add(new Module("Gamma", "Obraz i kamera", "Rozjaśnia obraz do maksymalnej jasności", () -> c.gammaBoost, v -> c.gammaBoost = v));
        m.add(new Module("Celownik", "PvP", "Dodatkowy celownik ekranowy", () -> c.showCrosshair, v -> c.showCrosshair = v));
        m.add(new Module("Biome", "HUD", "Pokazuje nazwę biomu", () -> c.showBiome, v -> c.showBiome = v));
        m.add(new Module("Kierunek", "HUD", "Pokazuje kierunek patrzenia", () -> c.showDirection, v -> c.showDirection = v));
        m.add(new Module("Czas świata", "HUD", "Pokazuje czas Minecraft", () -> c.showWorldTime, v -> c.showWorldTime = v));
        m.add(new Module("Trwałość przedmiotu", "HUD", "Pokazuje trwałość narzędzia w ręce", () -> c.showHeldDurability, v -> c.showHeldDurability = v));
        m.add(new Module("Prędkość", "HUD", "Pokazuje prędkość poruszania w blokach na sekundę", () -> c.showSpeed, v -> c.showSpeed = v));
        m.add(new Module("Wymiar", "HUD", "Pokazuje aktualny wymiar Minecraft", () -> c.showDimension, v -> c.showDimension = v));
        return m;
    }

    public GazikHudEditorScreen() { super(Text.literal("GazikClient")); }

    @Override protected void init() {
        clearChildren();
        panelW = Math.min(900, width - 28);
        panelH = Math.min(570, height - 24);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        int top = panelY + 10;
        int x = panelX + 12;
        addTab("Moduły", Tab.MODULES, x, top, 88);
        addTab("Czat", Tab.CHAT, x + 92, top, 70);
        addTab("Interfejs", Tab.INTERFACE, x + 166, top, 88);
        addTab("Waypoints", Tab.WAYPOINTS, x + 258, top, 100);
        addDrawableChild(ButtonWidget.builder(Text.literal("Edytuj HUD"), b -> {
            tab = Tab.MODULES; selected = "HUD"; init();
        }).dimensions(panelX + panelW - 142, top, 100, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("✕"), b -> close())
            .dimensions(panelX + panelW - 34, top, 22, 22).build());

        if (tab == Tab.WAYPOINTS) {
            addDrawableChild(ButtonWidget.builder(Text.literal("+ Zapisz moją pozycję"), b -> {
                if (MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().world != null) {
                    var p = MinecraftClient.getInstance().player.getBlockPos();
                    String name = "Punkt " + (ClientConfig.get().waypoints.size() + 1);
                    String dim = MinecraftClient.getInstance().world.getRegistryKey().getValue().toString();
                    ClientConfig.get().waypoints.add(new ClientConfig.Waypoint(name, dim, p.getX(), p.getY(), p.getZ()));
                    ClientConfig.save(); init();
                }
            }).dimensions(panelX + 30, panelY + 110, 180, 26).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Usuń ostatni punkt"), b -> {
                var points = ClientConfig.get().waypoints;
                if (!points.isEmpty()) points.remove(points.size()-1);
                ClientConfig.save(); init();
            }).dimensions(panelX + 220, panelY + 110, 160, 26).build());
        }
        if (tab == Tab.MODULES) {
            List<Module> all = modules();
            int listX = panelX + 12, listY = panelY + 48;
            int listW = Math.min(310, panelW / 2 - 20);
            int visible = Math.max(4, (panelH - 105) / 34);
            int start = Math.max(0, Math.min(scroll, Math.max(0, all.size() - visible)));
            for (int i = start; i < Math.min(all.size(), start + visible); i++) {
                Module mod = all.get(i);
                int yy = listY + (i - start) * 34;
                addDrawableChild(ButtonWidget.builder(
                    Text.literal((selected.equals(mod.name()) ? "▸ " : "") + mod.name() + "   " + (mod.get().get() ? "●" : "○")),
                    b -> { selected = mod.name(); init(); })
                    .dimensions(listX, yy, listW, 29).build());
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("▲"), b -> { scroll = Math.max(0, scroll - 1); init(); })
                .dimensions(listX + listW - 28, panelY + panelH - 48, 26, 22).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("▼"), b -> { scroll++; init(); })
                .dimensions(listX + listW - 28, panelY + panelH - 24, 26, 22).build());

            Module current = all.stream().filter(v -> v.name().equals(selected)).findFirst().orElse(all.get(0));
            int rightX = listX + listW + 16;
            int rightW = panelX + panelW - 16 - rightX;
            int rightY = panelY + 52;
            addDrawableChild(ButtonWidget.builder(
                Text.literal(current.get().get() ? "Włączony  ✓" : "Wyłączony"),
                b -> { current.set().accept(!current.get().get()); ClientConfig.save(); init(); })
                .dimensions(rightX + rightW - 126, rightY, 116, 25).build());
            if (current.name().equals("HUD")) {
                addDrawableChild(ButtonWidget.builder(Text.literal("Włącz/wyłącz przeciąganie HUD — otwórz menu i przeciągnij elementy"),
                    b -> {}).dimensions(rightX, rightY + 40, rightW, 28).build());
            }
        }
    }

    private void addTab(String label, Tab target, int x, int y, int w) {
        addDrawableChild(ButtonWidget.builder(Text.literal((tab == target ? "● " : "") + label), b -> {
            tab = target; init();
        }).dimensions(x, y, w, 22).build());
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Keep the game world crisp; overlay uses a translucent tint, not the vanilla blur.
        ctx.fill(0, 0, width, height, 0x55000000);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + 3, ORANGE);
        ctx.fill(panelX + 1, panelY + 38, panelX + panelW - 1, panelY + 39, 0xFF343438);
        ctx.drawTextWithShadow(textRenderer, Text.literal("🔥  GAZIKCLIENT"), panelX + 14, panelY + 17, 0xFFFFFFFF);

        if (tab == Tab.MODULES) renderModules(ctx);
        else renderOtherTab(ctx);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderModules(DrawContext ctx) {
        int listX = panelX + 12, listY = panelY + 48;
        int listW = Math.min(310, panelW / 2 - 20);
        ctx.fill(listX, listY - 5, listX + listW, panelY + panelH - 48, 0xAA111114);
        ctx.drawTextWithShadow(textRenderer, Text.literal("HUD  •  PvP"), listX + 8, listY - 1, MUTED);
        List<Module> all = modules();
        int visible = Math.max(4, (panelH - 105) / 34);
        int start = Math.max(0, Math.min(scroll, Math.max(0, all.size() - visible)));
        for (int i = start; i < Math.min(all.size(), start + visible); i++) {
            Module mod = all.get(i);
            int yy = listY + 18 + (i - start) * 34;
            if (mod.name().equals(selected)) ctx.fill(listX + 2, yy, listX + listW - 2, yy + 29, 0xFF29292D);
            ctx.fill(listX + 7, yy + 5, listX + 34, yy + 25, mod.group().equals("PvP") ? 0xFF3B2028 : 0xFF1D3442);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(mod.group().equals("PvP") ? "⚔" : "▤"), listX + 20, yy + 11, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, Text.literal(mod.name()), listX + 43, yy + 10, 0xFFF0F0F0);
            ctx.fill(listX + listW - 35, yy + 8, listX + listW - 9, yy + 22, mod.get().get() ? 0xFF35C477 : 0xFF57313A);
            ctx.fill(listX + listW - (mod.get().get() ? 18 : 31), yy + 10, listX + listW - (mod.get().get() ? 11 : 24), yy + 20, 0xFFFFFFFF);
        }
        int rx = listX + listW + 16;
        int rw = panelX + panelW - rx - 14;
        ctx.fill(rx, panelY + 48, rx + rw, panelY + panelH - 14, 0xAA171719);
        Module current = all.stream().filter(v -> v.name().equals(selected)).findFirst().orElse(all.get(0));
        ctx.fill(rx, panelY + 48, rx + 4, panelY + 88, ORANGE);
        ctx.drawTextWithShadow(textRenderer, Text.literal(current.name()), rx + 18, panelY + 59, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal(current.description()), rx + 18, panelY + 75, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Ustawienia modułu"), rx + 18, panelY + 112, 0xFFFFA24D);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Stan: " + (current.get().get() ? "Włączony" : "Wyłączony")), rx + 18, panelY + 139, 0xFFE6E6E6);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Kliknij przełącznik po lewej lub przycisk u góry panelu."), rx + 18, panelY + 160, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Ustawienia zapisują się automatycznie."), rx + 18, panelY + 180, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Aktywne moduły: " + all.stream().filter(v -> v.get().get()).count() + " / " + all.size()),
            rx + 18, panelY + panelH - 36, 0xFFB7B7BF);
    }

    private void renderOtherTab(DrawContext ctx) {
        int x = panelX + 28, y = panelY + 70;
        String heading = switch (tab) {
            case CHAT -> "Czat";
            case INTERFACE -> "Interfejs";
            case WAYPOINTS -> "Waypoints";
            default -> "Moduły";
        };
        ctx.drawTextWithShadow(textRenderer, Text.literal(heading), x, y, 0xFFFFFFFF);
        if (tab == Tab.WAYPOINTS) {
            var points = ClientConfig.get().waypoints;
            ctx.drawTextWithShadow(textRenderer, Text.literal("Zapisane punkty: " + points.size()), x, y + 24, 0xFFFFA24D);
            int yy = y + 52;
            for (var wp : points) {
                ctx.drawTextWithShadow(textRenderer, Text.literal(wp.name + "  " + wp.x + " " + wp.y + " " + wp.z + "  (" + wp.dimension + ")"), x, yy, 0xFFE6E6E6);
                yy += 18;
                if (yy > panelY + panelH - 20) break;
            }
            ctx.drawTextWithShadow(textRenderer, Text.literal("Dodawanie zapisuje Twoją aktualną pozycję; punkty są lokalne."), x, panelY + panelH - 34, MUTED);
        } else {
            ctx.drawTextWithShadow(textRenderer, Text.literal("Ustawienia tej sekcji są dodawane etapami."), x, y + 24, MUTED);
            ctx.drawTextWithShadow(textRenderer, Text.literal("Nieaktywne funkcje nie są oznaczane jako działające."), x, y + 42, MUTED);
        }
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && tab == Tab.MODULES) {
            int lx = panelX + 12, ly = panelY + 66, lw = Math.min(310, panelW / 2 - 20);
            List<Module> all = modules();
            int visible = Math.max(4, (panelH - 105) / 34);
            int start = Math.max(0, Math.min(scroll, Math.max(0, all.size() - visible)));
            for (int i = start; i < Math.min(all.size(), start + visible); i++) {
                int yy = ly + 18 + (i - start) * 34;
                if (mouseX >= lx && mouseX <= lx + lw && mouseY >= yy && mouseY <= yy + 29) {
                    Module m = all.get(i); m.set().accept(!m.get().get()); selected = m.name();
                    ClientConfig.save(); init(); return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean shouldPause() { return false; }
}
