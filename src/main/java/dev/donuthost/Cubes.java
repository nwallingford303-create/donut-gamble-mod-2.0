package dev.donuthost;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import java.util.*;

/** Tiny software 3D: spinning block models. A box is {x, y, z, width, height, depth, colour}; y points up. */
class Cubes {
    private record Face(float[] xs, float[] ys, float depth, int color) {}
    private static final int[][] SIDES = {{4, 5, 6, 7}, {1, 0, 3, 2}, {5, 1, 2, 6}, {0, 4, 7, 3}, {7, 6, 2, 3}};
    private static final float[] LIGHT = {1f, .6f, .8f, .72f, 1.12f};

    static void draw(GuiGraphics g, int[][] boxes, int sx, int sy, double yaw) {
        List<Face> faces = new ArrayList<>();
        for (int[] b : boxes) {
            float[] px = new float[8], py = new float[8], pz = new float[8];
            for (int i = 0; i < 8; i++) {
                double x = b[0] + ((i & 3) == 1 || (i & 3) == 2 ? b[3] : -b[3]) / 2.0;
                double y = b[1] + ((i & 3) >= 2 ? b[4] : -b[4]) / 2.0;
                double z = b[2] + (i >= 4 ? b[5] : -b[5]) / 2.0;
                pz[i] = (float) (-x * Math.sin(yaw) + z * Math.cos(yaw));
                px[i] = (float) (x * Math.cos(yaw) + z * Math.sin(yaw)) * 2;
                py[i] = (float) (-y + pz[i] * 0.35) * 2;
            }
            for (int s = 0; s < 5; s++) {
                float[] xs = new float[4], ys = new float[4];
                float depth = 0;
                for (int k = 0; k < 4; k++) {
                    int i = SIDES[s][k];
                    xs[k] = px[i]; ys[k] = py[i]; depth += pz[i] / 4;
                }
                float turn = (xs[1] - xs[0]) * (ys[2] - ys[0]) - (ys[1] - ys[0]) * (xs[2] - xs[0]);
                if (turn >= 0) continue; // facing away
                int c = b[6];
                int shaded = Math.min(255, (int) ((c >> 16 & 255) * LIGHT[s])) << 16
                        | Math.min(255, (int) ((c >> 8 & 255) * LIGHT[s])) << 8
                        | Math.min(255, (int) ((c & 255) * LIGHT[s]));
                faces.add(new Face(xs, ys, depth, 0xFF000000 | shaded));
            }
        }
        faces.sort(Comparator.comparingDouble(Face::depth));
        g.pose().pushMatrix();
        g.pose().translate((float) sx, (float) sy);
        g.pose().scale(0.5f, 0.5f);
        for (Face f : faces) {
            float top = Math.min(Math.min(f.ys[0], f.ys[1]), Math.min(f.ys[2], f.ys[3]));
            float bottom = Math.max(Math.max(f.ys[0], f.ys[1]), Math.max(f.ys[2], f.ys[3]));
            for (int row = (int) Math.floor(top); row < bottom; row++) {
                float y = row + .5f, lo = 1e9f, hi = -1e9f;
                for (int k = 0; k < 4; k++) {
                    float y1 = f.ys[k], y2 = f.ys[(k + 1) % 4];
                    if ((y1 <= y) == (y2 <= y)) continue;
                    float x = f.xs[k] + (y - y1) / (y2 - y1) * (f.xs[(k + 1) % 4] - f.xs[k]);
                    lo = Math.min(lo, x); hi = Math.max(hi, x);
                }
                if (hi > lo) g.fill(Math.round(lo), row, Math.round(hi), row + 1, f.color);
            }
        }
        g.pose().popMatrix();
    }

    // Textured models: {x, y, z, width, height, depth, block}. 0 snow, 1 carved pumpkin, 2 jack o'lantern, 3 log
    static final int[][] LANTERN = {{0, 10, 0, 20, 20, 20, 2}};
    static final int[][] SNOWMAN = {{0, 7, 0, 14, 14, 14, 0}, {0, 19, 0, 11, 10, 11, 0}, {0, 29, 0, 10, 10, 10, 1},
            {-10, 20, 0, 9, 2, 2, 3}, {10, 20, 0, 9, 2, 2, 3}};

    private record Quad(Matrix3x2f place, float depth, String texture, int tint) {}

    /** Draws boxes with the game's own block textures. Each visible face is one skewed square. */
    static void textured(GuiGraphics g, int[][] boxes, int sx, int sy, double yaw) {
        List<Quad> quads = new ArrayList<>();
        for (int[] b : boxes) {
            float[] px = new float[8], py = new float[8], pz = new float[8];
            for (int i = 0; i < 8; i++) {
                double x = b[0] + ((i & 3) == 1 || (i & 3) == 2 ? b[3] : -b[3]) / 2.0;
                double y = b[1] + ((i & 3) >= 2 ? b[4] : -b[4]) / 2.0;
                double z = b[2] + (i >= 4 ? b[5] : -b[5]) / 2.0;
                pz[i] = (float) (-x * Math.sin(yaw) + z * Math.cos(yaw));
                px[i] = sx + (float) (x * Math.cos(yaw) + z * Math.sin(yaw));
                py[i] = sy + (float) (-y + pz[i] * 0.35);
            }
            for (int s = 0; s < 5; s++) {
                int[] v = SIDES[s];
                float ax = px[v[2]] - px[v[3]], ay = py[v[2]] - py[v[3]]; // texture's top edge
                float bx = px[v[0]] - px[v[3]], by = py[v[0]] - py[v[3]]; // texture's left edge
                if (ax * by - ay * bx <= 0) continue; // facing away
                String texture = switch (b[6]) {
                    case 0 -> "snow";
                    case 3 -> "oak_log";
                    default -> s == 4 ? "pumpkin_top" : s != 0 ? "pumpkin_side"
                            : b[6] == 1 ? "carved_pumpkin" : "jack_o_lantern";
                };
                int light = Math.min(255, (int) (LIGHT[s] * 235));
                float depth = (pz[v[0]] + pz[v[2]]) / 2;
                quads.add(new Quad(new Matrix3x2f(ax / 16, ay / 16, bx / 16, by / 16, px[v[3]], py[v[3]]),
                        depth, texture, 0xFF000000 | light << 16 | light << 8 | light));
            }
        }
        quads.sort(Comparator.comparingDouble(Quad::depth));
        for (Quad q : quads) {
            g.pose().pushMatrix();
            g.pose().mul(q.place);
            g.blit(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("textures/block/" + q.texture + ".png"),
                    0, 0, 0f, 0f, 16, 16, 16, 16, q.tint);
            g.pose().popMatrix();
        }
    }

    static final int[][] TURKEY = {{0, 9, 0, 14, 12, 14, 0x7A4A24}, {0, 14, -9, 24, 18, 2, 0xC8702A},
            {0, 19, 7, 7, 7, 7, 0x96603A}, {0, 18, 12, 3, 2, 3, 0xF2C230}, {0, 15, 11, 2, 4, 2, 0xC0392B},
            {-4, 1, 0, 2, 4, 2, 0xF2C230}, {4, 1, 0, 2, 4, 2, 0xF2C230}};
    static final int[][] BUNNY = {{0, 6, -2, 12, 12, 14, 0xF0ECE8}, {0, 17, 3, 10, 10, 9, 0xF6F2EE},
            {-3, 27, 2, 3, 11, 2, 0xF4B0C8}, {3, 27, 2, 3, 11, 2, 0xF4B0C8}, {-2, 19, 8, 2, 2, 1, 0x222222},
            {2, 19, 8, 2, 2, 1, 0x222222}, {0, 16, 8, 2, 2, 1, 0xF07AA0}, {0, 6, -10, 5, 5, 4, 0xFFFFFF}};
}
