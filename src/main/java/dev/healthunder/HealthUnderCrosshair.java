package dev.healthunder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class HealthUnderCrosshair implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath("healthunder", "health"),
                HealthUnderCrosshair::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !(client.crosshairPickEntity instanceof LivingEntity target)) {
            return;
        }
        if (target.isInvisibleTo(client.player)) {
            return;
        }

        // crosshairPickEntity is only set when the target is within reach
        if (client.options.getCameraType().isFirstPerson()) {
            renderReachCrosshair(graphics);
        }

        // Red heart then a whole number, e.g. a heart followed by 2
        String text = "\u2764" + (int) Math.ceil(target.getHealth() + target.getAbsorptionAmount());
        int color = 0xFFFF5555;

        graphics.drawCenteredString(client.font, text,
                graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 12, color);

        if (target instanceof Player other) {
            renderArmor(graphics, client, other);
        }
    }

    // Red plus with a small square in each corner, drawn over the normal crosshair
    private static void renderReachCrosshair(GuiGraphics graphics) {
        int cx = (graphics.guiWidth() - 15) / 2 + 7;
        int cy = (graphics.guiHeight() - 15) / 2 + 7;
        int color = 0xFFFF1744;

        graphics.fill(cx - 4, cy, cx + 5, cy + 1, color);
        graphics.fill(cx, cy - 4, cx + 1, cy + 5, color);
        for (int dx : new int[] {-4, 3}) {
            for (int dy : new int[] {-4, 3}) {
                graphics.fill(cx + dx, cy + dy, cx + dx + 2, cy + dy + 2, color);
            }
        }
    }

    // Icon plus remaining durability for each armor piece, in one straight column at the top right
    private static void renderArmor(GuiGraphics graphics, Minecraft client, Player other) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        // Room for a 10px icon, a 3px gap and a 4-digit number, 4px from the edge
        int x = graphics.guiWidth() - 17 - client.font.width("0000");
        int y = 56; // below your own potion effect icons

        for (EquipmentSlot slot : slots) {
            ItemStack stack = other.getItemBySlot(slot);
            if (stack.isEmpty() || !stack.isDamageableItem()) {
                continue;
            }
            int left = stack.getMaxDamage() - stack.getDamageValue();
            float ratio = Math.clamp((float) left / stack.getMaxDamage(), 0f, 1f);
            int red = (int) (255 * Math.min(1f, 2f * (1f - ratio)));
            int green = (int) (255 * Math.min(1f, 2f * ratio));

            // Items are 16px; draw them at 10px
            graphics.pose().pushMatrix();
            graphics.pose().translate(x, y);
            graphics.pose().scale(0.625f, 0.625f);
            graphics.renderItem(stack, 0, 0);
            graphics.pose().popMatrix();

            graphics.drawString(client.font, Integer.toString(left), x + 13, y + 1,
                    0xFF000000 | (red << 16) | (green << 8));
            y += 12;
        }
    }
}
