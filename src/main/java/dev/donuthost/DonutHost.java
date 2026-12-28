package dev.donuthost;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import org.slf4j.*;

public class DonutHost implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("donuthost");

    @Override
    public void onInitializeClient() {
        State.load();
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donuthost", "main"));
        KeyMapping menu = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
        KeyMapping end = key("end", InputConstants.UNKNOWN.getValue(), cat);
        KeyMapping hide = key("hide", InputConstants.UNKNOWN.getValue(), cat);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            podium(mc);
            while (menu.consumeClick()) mc.setScreen(new Menu());
            while (end.consumeClick()) State.finish();
            while (hide.consumeClick()) State.hidden = !State.hidden;
            if (State.running() && System.currentTimeMillis() >= State.endsAt) State.finish();
        });
        ClientReceiveMessageEvents.GAME.register((msg, actionBar) -> {
            if (!actionBar) Chat.game(ChatFormatting.stripFormatting(msg.getString()));
        });
        ClientReceiveMessageEvents.CHAT.register((msg, signed, sender, params, time) ->
                Chat.game(ChatFormatting.stripFormatting(msg.getString())));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("donuthost", "overlay"),
                (g, delta) -> hud(g));
    }

    private static final List<ItemEntity> shown = new ArrayList<>();

    /** A floating prize on a block, three blocks ahead. Only you see it and you can walk through it. */
    private static void podium(Minecraft mc) {
        boolean want = State.auction && State.running() && mc.level != null && mc.player != null;
        if (!want || !shown.isEmpty() && shown.get(0).level() != mc.level) {
            for (ItemEntity e : shown) e.discard();
            shown.clear();
            return;
        }
        if (shown.isEmpty()) {
            var look = mc.player.getLookAngle().multiply(1, 0, 1).normalize().scale(3);
            double x = mc.player.getX() + look.x, y = mc.player.getY(), z = mc.player.getZ() + look.z;
            ItemStack[] stacks = {new ItemStack(Items.QUARTZ_PILLAR), State.prize.copy()};
            for (int i = 0; i < 2; i++) {
                ItemEntity e = new ItemEntity(mc.level, x, y + i * 0.8, z, stacks[i]);
                e.setId(-7100 - i);
                e.setNoGravity(true);
                e.setDeltaMovement(0, 0, 0);
                mc.level.addEntity(e);
                shown.add(e);
            }
        }
        long sec = Math.max(0, (State.endsAt - System.currentTimeMillis() + 999) / 1000);
        shown.get(1).setCustomName(Component.literal(sec / 60 + ":" + String.format("%02d", sec % 60)
                + (State.topBidder.isEmpty() ? "" : "  " + State.topBidder + " $" + State.money(State.topBid))));
        shown.get(1).setCustomNameVisible(true);
    }

    private static KeyMapping key(String id, int code, KeyMapping.Category cat) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.donuthost." + id, InputConstants.Type.KEYSYM, code, cat));
    }

    /** Large text, with stacked darker copies behind it for the 3D style. */
    private static void big(GuiGraphics g, String s, int cx, int y, int color, boolean depth) {
        if (s.isEmpty()) return;
        var font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(2.5f, 2.5f);
        int x = -font.width(s) / 2;
        if (depth) for (int i = 3; i > 0; i--)
            g.drawString(font, s, x + i, i, 0xFF000000 | (color >> 1 & 0x7F7F7F), false);
        g.drawString(font, s, x, 0, 0xFF000000 | color);
        g.pose().popMatrix();
    }

    private static void hud(GuiGraphics g) {
        if (State.hidden) return;
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        Theme t = Theme.current();

        double p = State.today();
        if (State.save.showProfit) g.drawString(mc.font, "Profit today: " + (p < 0 ? "-$" : "+$") + State.money(Math.abs(p)),
                4, 4, p < 0 ? 0xFFFF5555 : 0xFF55FF55);

        int y = h / 2 - 40;
        if (State.save.showChat) for (String line : Twitch.lines) {
            g.drawString(mc.font, mc.font.plainSubstrByWidth(line, 140), 4, y, 0xFFFFFFFF);
            y += 10;
        }

        long now = System.currentTimeMillis();
        int ty = State.save.textMiddle ? h / 2 + 24 : 72; // below the event box
        big(g, State.save.screenText, w / 2, ty, t.accent, State.save.text3d);
        long left = (State.timerEnds - now + 999) / 1000;
        if (left > 0) big(g, String.format("%d:%02d", left / 60, left % 60), w / 2, ty + 28, 0xFFFFFF, State.save.text3d);
        if (State.save.dates.contains(java.time.LocalDate.now().toString()))
            g.drawString(mc.font, "Reminder: today is a date you marked", 4, 16, 0xFFFFE066);
        if (!State.running() && now >= State.resultUntil) return;
        int bw = 190, bh = 58;
        int pos = State.save.position;
        int x = pos == 1 ? 4 : pos == 2 ? w - bw - 4 : (w - bw) / 2;
        int by = pos == 3 ? h / 2 - bh - 10 : pos == 1 ? 16 : 4;
        Menu.round(g, x, by, bw, bh, 0xE0000000 | t.panel);
        g.fill(x + 3, by, x + bw - 3, by + 2, 0xFF000000 | t.accent);
        g.renderItem(State.prize, x + 6, by + 8);
        String title = (State.auction ? "Auction: " : "Giveaway: ") + State.amount + "x "
                + State.prize.getHoverName().getString();
        g.drawString(mc.font, mc.font.plainSubstrByWidth(title, bw - 34), x + 28, by + 8, 0xFF000000 | t.accent);
        long s = Math.max(0, (State.endsAt - now + 999) / 1000);
        String status = State.running() ? String.format("%d:%02d left", s / 60, s % 60) : State.result;
        g.drawString(mc.font, status, x + 28, by + 20, 0xFFFFFFFF);
        String info = State.auction
                ? (State.topBidder.isEmpty() ? "/pay " + mc.getUser().getName() + " <amount>" : "Top: " + State.topBidder + " $" + State.money(State.topBid))
                : State.entries.size() + " joined - type !join [IGN name]";
        g.drawString(mc.font, info, x + 6, by + 33, 0xFFFFFFFF);
        if (!State.auction) {
            String names = String.join(", ", State.entries.values().stream()
                    .skip(Math.max(0, State.entries.size() - 4)).toList());
            g.drawString(mc.font, mc.font.plainSubstrByWidth(names, bw - 12), x + 6, by + 45, 0xFFAAAAAA);
        }
    }
}
