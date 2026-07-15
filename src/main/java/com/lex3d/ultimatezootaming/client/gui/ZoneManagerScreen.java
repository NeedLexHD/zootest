package com.lex3d.ultimatezootaming.client.gui;

import com.lex3d.ultimatezootaming.core.network.AssignKeeperC2SPacket;
import com.lex3d.ultimatezootaming.core.network.NetworkHandler;
import com.lex3d.ultimatezootaming.core.network.RenameZoneC2SPacket;
import com.lex3d.ultimatezootaming.core.network.SyncZonesS2CPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Tableau de bord du zoo, look "tycoon" : fond sombre, header avec la note
 * globale + rang, liste des enclos avec barres de bien-etre colorees et
 * alertes, panneau de details + affectation des soigneurs.
 */
public class ZoneManagerScreen extends Screen {

    private static final int PANEL_W = 360;
    private static final int PANEL_H = 250;
    private static final int ROW_H = 24;
    private static final int VISIBLE = 5;

    // Palette sombre "pro"
    private static final int BG = 0xF01A1B22;
    private static final int PANEL = 0xFF23242E;
    private static final int PANEL_LIGHT = 0xFF2C2E3A;
    private static final int ACCENT = 0xFF4FD08A;
    private static final int TEXT = 0xFFE8E8F0;
    private static final int TEXT_DIM = 0xFF9A9CB0;
    private static final int RED = 0xFFE05555;
    private static final int YELLOW = 0xFFE0B94F;

    private final List<SyncZonesS2CPacket.ZoneInfo> zones;
    private final List<SyncZonesS2CPacket.KeeperInfo> keepers;
    private final int zooScore;
    private final int globalSpecies;
    private final int treasury;

    private int leftPos, topPos;
    private int selectedZone = 0;
    /** Onglet : 0 = Enclos (animaux), 1 = Zones employes. */
    private int tab = 0;
    private int zoneScroll = 0, keeperScroll = 0;
    private EditBox renameBox;

    public ZoneManagerScreen(List<SyncZonesS2CPacket.ZoneInfo> zones,
                             List<SyncZonesS2CPacket.KeeperInfo> keepers,
                             int zooScore, int globalSpecies, int treasury) {
        super(Component.translatable("gui.ultimatezootaming.zones.title"));
        this.zones = new ArrayList<>(zones);
        this.keepers = new ArrayList<>(keepers);
        this.zooScore = zooScore;
        this.globalSpecies = globalSpecies;
        this.treasury = treasury;
    }

    @Override
    protected void init() {
        super.init();
        leftPos = (width - PANEL_W) / 2;
        topPos = (height - PANEL_H) / 2;
        rebuild();
    }

    /** Les zones de l'onglet courant. */
    private List<SyncZonesS2CPacket.ZoneInfo> shown() {
        List<SyncZonesS2CPacket.ZoneInfo> out = new ArrayList<>();
        for (SyncZonesS2CPacket.ZoneInfo z : zones) {
            boolean staff = z.zoneType() != 0;
            if ((tab == 1) == staff) out.add(z);
        }
        return out;
    }

    private SyncZonesS2CPacket.ZoneInfo selected() {
        List<SyncZonesS2CPacket.ZoneInfo> list = shown();
        if (list.isEmpty()) return null;
        if (selectedZone >= list.size()) selectedZone = 0;
        return list.get(selectedZone);
    }

    private UUID selectedZoneId() {
        SyncZonesS2CPacket.ZoneInfo z = selected();
        return z == null ? null : z.id();
    }

    private void rebuild() {
        clearWidgets();
        int leftX = leftPos + 10;
        int rightX = leftPos + 196;
        int listY = topPos + 58;
        List<SyncZonesS2CPacket.ZoneInfo> list = shown();

        // ---- Onglets ----
        Button tab0 = Button.builder(Component.translatable("gui.ultimatezootaming.tab.animals"),
                        b -> { tab = 0; selectedZone = 0; zoneScroll = 0; rebuild(); })
                .bounds(leftPos + 10, topPos + 43, 84, 13).build();
        tab0.active = tab != 0;
        addRenderableWidget(tab0);
        Button tab1 = Button.builder(Component.translatable("gui.ultimatezootaming.tab.staff"),
                        b -> { tab = 1; selectedZone = 0; zoneScroll = 0; rebuild(); })
                .bounds(leftPos + 96, topPos + 43, 84, 13).build();
        tab1.active = tab != 1;
        addRenderableWidget(tab1);

        // ---- Zones (gauche) : lignes cliquables ----
        int zoneMax = Math.max(0, list.size() - VISIBLE);
        zoneScroll = Math.max(0, Math.min(zoneScroll, zoneMax));
        for (int row = 0; row < VISIBLE; row++) {
            int idx = zoneScroll + row;
            if (idx >= list.size()) break;
            final int fi = idx;
            Button b = Button.builder(Component.empty(), btn -> { selectedZone = fi; keeperScroll = 0; rebuild(); })
                    .bounds(leftX, listY + row * ROW_H, 168, ROW_H - 2).build();
            b.setAlpha(0.0f);
            addRenderableWidget(b);
        }
        if (list.size() > VISIBLE) {
            addScroll(leftX + 170, listY, () -> { zoneScroll--; rebuild(); },
                    () -> { zoneScroll++; rebuild(); }, zoneScroll > 0, zoneScroll < zoneMax);
        }

        // Renommage + changement de type de la zone selectionnee
        SyncZonesS2CPacket.ZoneInfo sel = selected();
        if (sel != null) {
            renameBox = new EditBox(font, leftX, topPos + PANEL_H - 30, 118, 16, Component.empty());
            renameBox.setMaxLength(32);
            renameBox.setValue(sel.name());
            addRenderableWidget(renameBox);
            addRenderableWidget(Button.builder(Component.translatable("gui.ultimatezootaming.zones.save"),
                            b -> saveRename())
                    .bounds(leftX + 122, topPos + PANEL_H - 31, 46, 18).build());
            // Fiche des animaux (enclos uniquement)
            if (sel.zoneType() == 0) {
                addRenderableWidget(Button.builder(
                                Component.translatable("gui.ultimatezootaming.zones.view_animals",
                                        sel.animalCount()),
                                b -> NetworkHandler.CHANNEL.sendToServer(
                                        new com.lex3d.ultimatezootaming.core.network.RequestAnimalsC2SPacket(sel.id())))
                        .bounds(rightX, topPos + PANEL_H - 50, 140, 16).build());
            }
            // Cycle de type : Enclos -> Repos -> Vente -> Stockage
            addRenderableWidget(Button.builder(
                            Component.translatable("gui.ultimatezootaming.zonetype."
                                    + typeKey(sel.zoneType())),
                            b -> cycleType())
                    .bounds(leftX, topPos + PANEL_H - 50, 168, 16).build());
        }

        // ---- Soigneurs (droite) ----
        UUID zoneId = selectedZoneId();
        int keeperMax = Math.max(0, keepers.size() - VISIBLE);
        keeperScroll = Math.max(0, Math.min(keeperScroll, keeperMax));
        for (int row = 0; row < VISIBLE; row++) {
            int idx = keeperScroll + row;
            if (idx >= keepers.size()) break;
            SyncZonesS2CPacket.KeeperInfo k = keepers.get(idx);
            final int fi = idx;
            boolean here = zoneId != null && zoneId.equals(k.assignedZone());
            boolean elsewhere = k.assignedZone() != null && !here;
            String prefix = here ? "\u2714 " : elsewhere ? "\u25CB " : "   ";
            String jobTag = switch (k.job()) {
                case 1 -> " [V]";
                case 2 -> " [N]";
                case 3 -> " [G]";
                case 4 -> " [Ve]";
                default -> "";
            };
            addRenderableWidget(Button.builder(Component.literal(prefix + k.name() + jobTag),
                            btn -> toggleKeeper(fi))
                    .bounds(rightX, listY + row * (ROW_H - 4), 140, 18).build());
        }
        if (keepers.size() > VISIBLE) {
            addScroll(rightX + 142, listY, () -> { keeperScroll--; rebuild(); },
                    () -> { keeperScroll++; rebuild(); }, keeperScroll > 0, keeperScroll < keeperMax);
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.ultimatezootaming.zones.close"),
                        b -> onClose())
                .bounds(leftPos + PANEL_W - 66, topPos + PANEL_H - 31, 56, 18).build());
    }

    private void toggleKeeper(int index) {
        UUID zoneId = selectedZoneId();
        if (zoneId == null) return;
        SyncZonesS2CPacket.KeeperInfo k = keepers.get(index);
        UUID next = zoneId.equals(k.assignedZone()) ? null : zoneId;
        NetworkHandler.CHANNEL.sendToServer(new AssignKeeperC2SPacket(k.entityId(), next));
        keepers.set(index, new SyncZonesS2CPacket.KeeperInfo(k.entityId(), k.name(), next, k.job()));
        rebuild();
    }

    private void saveRename() {
        SyncZonesS2CPacket.ZoneInfo z = selected();
        if (renameBox == null || z == null) return;
        String newName = renameBox.getValue().trim();
        if (newName.isEmpty()) return;
        NetworkHandler.CHANNEL.sendToServer(new RenameZoneC2SPacket(z.id(), newName));
        replaceZone(z, new SyncZonesS2CPacket.ZoneInfo(z.id(), newName, z.size(),
                z.animalCount(), z.speciesCount(), z.avgWelfare(), z.sickCount(),
                z.feederCount(), z.animalNames(), z.zoneType()));
        rebuild();
    }

    /** Change le type de la zone selectionnee (cycle 0-3). */
    private void cycleType() {
        SyncZonesS2CPacket.ZoneInfo z = selected();
        if (z == null) return;
        int next = (z.zoneType() + 1) % 4;
        NetworkHandler.CHANNEL.sendToServer(
                new com.lex3d.ultimatezootaming.core.network.SetZoneTypeC2SPacket(z.id(), next));
        replaceZone(z, new SyncZonesS2CPacket.ZoneInfo(z.id(), z.name(), z.size(),
                z.animalCount(), z.speciesCount(), z.avgWelfare(), z.sickCount(),
                z.feederCount(), z.animalNames(), next));
        selectedZone = 0;
        rebuild();
    }

    private void replaceZone(SyncZonesS2CPacket.ZoneInfo oldZ, SyncZonesS2CPacket.ZoneInfo newZ) {
        int i = zones.indexOf(oldZ);
        if (i >= 0) zones.set(i, newZ);
    }

    private static String typeKey(int type) {
        return switch (type) {
            case 1 -> "rest";
            case 2 -> "sale";
            case 3 -> "storage";
            default -> "animal";
        };
    }

    private void addScroll(int x, int y, Runnable up, Runnable down, boolean upA, boolean downA) {
        Button u = Button.builder(Component.literal("\u25B2"), b -> up.run()).bounds(x, y, 12, 16).build();
        u.active = upA; addRenderableWidget(u);
        Button d = Button.builder(Component.literal("\u25BC"), b -> down.run())
                .bounds(x, y + (VISIBLE - 1) * ROW_H, 12, 16).build();
        d.active = downA; addRenderableWidget(d);
    }

    private String rankKey() {
        if (zooScore >= 90) return "world";
        if (zooScore >= 70) return "national";
        if (zooScore >= 50) return "regional";
        if (zooScore >= 25) return "local";
        return "refuge";
    }

    private int welfareColor(int w, int animals) {
        if (animals == 0) return TEXT_DIM;
        if (w >= 75) return ACCENT;
        if (w >= 40) return YELLOW;
        return RED;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);

        // Panneau principal
        g.fill(leftPos - 2, topPos - 2, leftPos + PANEL_W + 2, topPos + PANEL_H + 2, 0xFF000000);
        g.fill(leftPos, topPos, leftPos + PANEL_W, topPos + PANEL_H, BG);

        // ---- HEADER : titre + note + rang ----
        g.fill(leftPos, topPos, leftPos + PANEL_W, topPos + 40, PANEL);
        g.fill(leftPos, topPos + 40, leftPos + PANEL_W, topPos + 41, ACCENT);
        g.drawString(font, Component.translatable("gui.ultimatezootaming.tycoon.title"),
                leftPos + 10, topPos + 7, TEXT, false);
        g.drawString(font, Component.translatable("gui.ultimatezootaming.tycoon.rank_" + rankKey()),
                leftPos + 10, topPos + 22, ACCENT, false);
        // Note /100 + barre
        String score = zooScore + "/100";
        g.drawString(font, score, leftPos + PANEL_W - 10 - font.width(score), topPos + 7, TEXT, false);
        int barX = leftPos + PANEL_W - 110, barY = topPos + 24, barW = 100;
        g.fill(barX, barY, barX + barW, barY + 8, PANEL_LIGHT);
        g.fill(barX, barY, barX + (int) (barW * (zooScore / 100.0)), barY + 8,
                welfareColor(zooScore, 1));
        // especes + tresorerie
        g.drawString(font, Component.translatable("gui.ultimatezootaming.tycoon.species", globalSpecies),
                leftPos + 118, topPos + 22, TEXT_DIM, false);
        g.drawString(font, Component.translatable("gui.ultimatezootaming.tycoon.treasury", treasury),
                leftPos + 118, topPos + 7, 0xFF6FE0A0, false);

        // ---- En-tetes de colonnes ----
        g.drawString(font, Component.translatable("gui.ultimatezootaming.zones.col_zones"),
                leftPos + 10, topPos + 47, TEXT_DIM, false);
        g.drawString(font, Component.translatable("gui.ultimatezootaming.zones.col_keepers"),
                leftPos + 196, topPos + 47, TEXT_DIM, false);

        // ---- Lignes de zones (dessinees, les boutons invisibles gerent le clic) ----
        int listY = topPos + 58;
        List<SyncZonesS2CPacket.ZoneInfo> list = shown();
        if (list.isEmpty()) {
            g.drawString(font, Component.translatable(tab == 1
                            ? "gui.ultimatezootaming.zones.empty_staff"
                            : "gui.ultimatezootaming.zones.empty"),
                    leftPos + 10, topPos + 90, TEXT_DIM, false);
        }
        for (int row = 0; row < VISIBLE; row++) {
            int idx = zoneScroll + row;
            if (idx >= list.size()) break;
            SyncZonesS2CPacket.ZoneInfo z = list.get(idx);
            int y = listY + row * ROW_H;
            boolean sel = idx == selectedZone;
            g.fill(leftPos + 10, y, leftPos + 178, y + ROW_H - 3, sel ? PANEL_LIGHT : PANEL);
            if (sel) g.fill(leftPos + 10, y, leftPos + 12, y + ROW_H - 3, ACCENT);

            String name = z.name();
            if (z.zoneType() == 0 && (z.sickCount() > 0 || (z.animalCount() > 0 && z.avgWelfare() < 25))) {
                name = "\u26A0 " + name;
            }
            g.drawString(font, name, leftPos + 16, y + 3, z.sickCount() > 0 ? YELLOW : TEXT, false);
            if (z.zoneType() == 0) {
                int bw = 70, bx = leftPos + 16, by = y + 14;
                g.fill(bx, by, bx + bw, by + 5, PANEL_LIGHT);
                if (z.animalCount() > 0) {
                    g.fill(bx, by, bx + (int) (bw * (z.avgWelfare() / 100.0)), by + 5,
                            welfareColor(z.avgWelfare(), z.animalCount()));
                }
                g.drawString(font, z.animalCount() + "\u2665", leftPos + 92, y + 13, TEXT_DIM, false);
                g.drawString(font, "(" + countKeepersIn(z.id()) + "\u2691)", leftPos + 122, y + 13, TEXT_DIM, false);
            } else {
                g.drawString(font, Component.translatable("gui.ultimatezootaming.zonetype."
                                + typeKey(z.zoneType())), leftPos + 16, y + 13, ACCENT, false);
                g.drawString(font, z.size() + " \u25A0", leftPos + 122, y + 13, TEXT_DIM, false);
            }
        }

        // ---- Panneau de details (droite bas) ----
        SyncZonesS2CPacket.ZoneInfo z = selected();
        if (z != null && z.zoneType() != 0) {
            int ix = leftPos + 196, iy = topPos + PANEL_H - 82;
            g.fill(ix - 4, iy - 4, leftPos + PANEL_W - 8, iy + 46, PANEL);
            g.drawString(font, Component.translatable("gui.ultimatezootaming.zonetype."
                    + typeKey(z.zoneType())), ix, iy, ACCENT, false);
            var lines = font.split(Component.translatable("gui.ultimatezootaming.zonehelp."
                    + typeKey(z.zoneType())), PANEL_W - 210);
            int hy = iy + 12;
            for (var l : lines) { g.drawString(font, l, ix, hy, TEXT_DIM, false); hy += 10; }
        } else if (z != null) {
            int ix = leftPos + 196, iy = topPos + PANEL_H - 82;
            g.fill(ix - 4, iy - 4, leftPos + PANEL_W - 8, iy + 46, PANEL);
            g.drawString(font, Component.translatable("gui.ultimatezootaming.zones.info_animals",
                    z.animalCount(), z.speciesCount()), ix, iy, TEXT, false);
            g.drawString(font, Component.translatable("gui.ultimatezootaming.zones.info_welfare")
                            .append(" " + (z.animalCount() == 0 ? "-" : z.avgWelfare() + "%")),
                    ix, iy + 11, welfareColor(z.avgWelfare(), z.animalCount()), false);
            g.drawString(font, Component.translatable("gui.ultimatezootaming.zones.info_feeders",
                    z.feederCount()), ix, iy + 22, TEXT, false);
            if (z.sickCount() > 0) {
                g.drawString(font, Component.translatable("gui.ultimatezootaming.zones.info_sick",
                        z.sickCount()), ix, iy + 33, RED, false);
            }
            // Les animaux de l'enclos (jusqu'a 12 noms, en petit)
            if (!z.animalNames().isEmpty()) {
                String joined = String.join(", ", z.animalNames());
                if (z.animalCount() > z.animalNames().size()) joined += " +" + (z.animalCount() - z.animalNames().size());
                // coupe en 2 lignes max
                int maxW = PANEL_W - 210;
                String l1 = font.plainSubstrByWidth(joined, maxW);
                String rest = joined.substring(l1.length());
                g.drawString(font, l1, ix, iy - 16, TEXT_DIM, false);
                if (!rest.isEmpty()) g.drawString(font, font.plainSubstrByWidth(rest.trim(), maxW), ix, iy - 26, TEXT_DIM, false);
            }
        }

        super.render(g, mx, my, pt);
    }

    private int countKeepersIn(UUID zoneId) {
        int n = 0;
        for (SyncZonesS2CPacket.KeeperInfo k : keepers) if (zoneId.equals(k.assignedZone())) n++;
        return n;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
