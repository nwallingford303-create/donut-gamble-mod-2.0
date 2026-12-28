package dev.donuthost;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public enum Theme {
    MIDNIGHT("Midnight", 0x14161C, 0xD4AF6A),
    HALLOWEEN("Halloween", 0x1C1108, 0xFF7A1A),
    CHRISTMAS("Christmas", 0x0D1C16, 0xE0455A),
    THANKSGIVING("Thanksgiving", 0x1E130C, 0xD98B2B),
    EASTER("Easter", 0x1A1626, 0xC79BFF);

    public final String label;
    public final int panel, accent;

    Theme(String label, int panel, int accent) {
        this.label = label; this.panel = panel; this.accent = accent;
    }

    public static Theme current() {
        return values()[Math.floorMod(State.save.theme, values().length)];
    }

    private static void art(GuiGraphics g, String name, int x, int y, int w, int h) {
        g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("donuthost", "textures/gui/" + name + ".png"),
                x, y, 0f, 0f, w, h, w, h);
    }

    /** Falling particles behind the mouse, plus an icicle at the pointer on Christmas. */
    public void cursor(GuiGraphics g, java.util.Deque<int[]> trail, int mx, int my) {
        if (this == MIDNIGHT) return;
        g.nextStratum();
        trail.addFirst(new int[]{mx, my});
        while (trail.size() > 18) trail.removeLast();
        int color = this == CHRISTMAS ? 0xFFFFFF : accent, i = 0;
        for (int[] p : trail) {
            int x = p[0] + (i * 7 % 9) - 4, y = p[1] + i + 6, a = 255 - i * 13;
            g.fill(x, y, x + 2, y + 2, a << 24 | color);
            i++;
        }
        if (this == CHRISTMAS) for (int r = 0; r < 12; r++)
            g.fill(mx + r / 3, my + r, mx + r / 3 + Math.max(1, 5 - r / 3), my + r + 1, 0xE0BFE8FF);
    }

    /** Scenery behind the buttons. x, y, w, h is the menu panel. */
    public void scenery(GuiGraphics g, int x, int y, int w, int h) {
        long t = System.currentTimeMillis();
        int f = y + h - 2;
        switch (this) {
            case CHRISTMAS -> {
                for (int i = 0; i < 40; i++)
                    art(g, "snowball", x + i * 97 % (w - 4), y + (int) ((t / (30 + i % 4 * 10) + i * 53) % (h - 4)), 3, 3);
                art(g, "tree", x + 175, f - 100, 70, 100);
                String gift = t % 65_000 >= 60_000 ? "gift_open" : "gift"; // closed 60s, open 5s
                art(g, gift, x + 155, f - 28, 24, 28);
                art(g, gift, x + 240, f - 28, 24, 28);
                Cubes.textured(g, Cubes.SNOWMAN, x + 20, f - 6, Math.sin(t / 900.0) * 0.9);
                Cubes.textured(g, Cubes.SNOWMAN, x + w - 20, f - 6, Math.sin(t / 1100.0 + 2) * 0.9);
            }
            case HALLOWEEN -> {
                for (int k = 0; k <= 4; k++) for (int i = 0; i < 44; i++) // cobweb spokes
                    g.fill(x + i * (4 - k) / 4, y + i * k / 4, x + i * (4 - k) / 4 + 1, y + i * k / 4 + 1, 0x90FFFFFF);
                for (int r = 14; r <= 42; r += 14) for (int i = 0; i <= r; i++) // cobweb rings
                    g.fill(x + i, y + r - i, x + i + 1, y + r - i + 1, 0x90FFFFFF);
                g.fill(x, y, x + w, y + 26, 0xFFC65A0A);
                art(g, "moon", x + w - 55, y + 30, 40, 40);
                for (int k = 0; k <= 4; k++) for (int i = 0; i < 40; i++) {
                    double a = k * Math.PI / 8;
                    g.fill(x + (int) (Math.cos(a) * i), y + (int) (Math.sin(a) * i),
                            x + (int) (Math.cos(a) * i) + 1, y + (int) (Math.sin(a) * i) + 1, 0x90FFFFFF);
                    if (i % 4 == 0 && i > 0) g.fill(x + (int) (Math.cos(a + .2) * i), y + (int) (Math.sin(a + .2) * i),
                            x + (int) (Math.cos(a + .2) * i) + 1, y + (int) (Math.sin(a + .2) * i) + 1, 0x90FFFFFF);
                }
                for (int i = 0; i < 6; i++) art(g, "grave", x + 50 + i * 58, f - 32, 24, 32);
                for (int i = 0; i < 3; i++) art(g, "zombie", x + (int) ((t / 45 + i * 140) % (w - 24)),
                        f - 36 - (int) (t / 250 % 2), 24, 36);
                Cubes.textured(g, Cubes.LANTERN, x + 20, f - 9, t / 900.0);
                Cubes.textured(g, Cubes.LANTERN, x + w - 20, f - 9, -t / 900.0);
            }
            case THANKSGIVING -> {
                Cubes.draw(g, Cubes.TURKEY, x + 22, f - 34, t / 1000.0);
                Cubes.draw(g, Cubes.TURKEY, x + w - 22, f - 34, -t / 1000.0);
                for (int i = 0; i < 9; i++) {
                    if (i % 2 == 0) art(g, "pie", x + 12 + i * 46, f - 20, 36, 20);
                    else art(g, "turkey", x + 12 + i * 46, f - 30, 36, 30);
                }
            }
            case EASTER -> {
                Cubes.draw(g, Cubes.BUNNY, x + 22, f - 34, t / 1000.0);
                Cubes.draw(g, Cubes.BUNNY, x + w - 22, f - 34, -t / 1000.0);
                for (int i = 0; i < 5; i++) art(g, "basket", x + 30 + i * 80, f - 30, 34, 30);
                for (int i = 0; i < 4; i++)
                    art(g, "egg", x + (i % 2 == 0 ? 3 : w - 19), i < 2 ? y + 30 : f - 20, 16, 20);
                art(g, "bunny", x + (int) (t / 30 % (w - 30)),
                        f - 58 - (int) Math.abs(Math.sin(t / 180.0) * 8), 30, 34);
            }
            default -> { }
        }
    }

    /** Things flying across the whole screen, in front of the menu. */
    public void flyers(GuiGraphics g, int width, int height) {
        if (this != CHRISTMAS && this != THANKSGIVING) return;
        long t = System.currentTimeMillis();
        for (int i = 0; i < (this == CHRISTMAS ? 8 : 3); i++) {
            int fx = (int) ((t / (5 + i % 3 * 2) + i * 173) % (width + 40)) - 20;
            int fy = 20 + i * 67 % Math.max(1, height - 60) + (int) (Math.sin(t / 300.0 + i) * 8);
            if (this == CHRISTMAS) art(g, "snowball", fx, fy, 8, 8);
            else art(g, "turkey", fx, fy, 36, 30);
        }
    }
}
