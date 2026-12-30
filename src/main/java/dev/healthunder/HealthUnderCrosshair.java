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

        // Red heart then hearts left with up to 1 decimal: 10, 9.5, 8.7
        float hearts = (target.getHealth() + target.getAbsorptionAmount()) / 2f;
        String text = "\u2764" + new java.math.BigDecimal(Float.toString(hearts))
                .setScale(1, java.math.RoundingMode.CEILING)
                .stripTrailingZeros()
                .toPlainString();
        int color = 0xFFFF5555;

        graphics.drawCenteredString(client.font, text,
                graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 12, color);

        if (target instanceof Player other) {
            renderArmor(graphics, client, other);
        }
    }

    // Red plus with an L shape (two equal 2px arms) in each corner
    private static void renderReachCrosshair(GuiGraphics graphics) {
        int cx = (graphics.guiWidth() - 15) / 2 + 7;
        int cy = (graphics.guiHeight() - 15) / 2 + 7;
        int red = 0xFFE00020;

        graphics.fill(cx - 4, cy, cx + 5, cy + 1, red);
        graphics.fill(cx, cy - 4, cx + 1, cy + 5, red);
        for (int sx : new int[] {-1, 1}) {
            for (int sy : new int[] {-1, 1}) {
                int x = cx + sx * 3; // outer corner of the L
                int y = cy + sy * 3;
                int innerX = cx + sx * 2;
                int innerY = cy + sy * 2;
                graphics.fill(Math.min(x, innerX), y, Math.max(x, innerX) + 1, y + 1, red);
                graphics.fill(x, Math.min(y, innerY), x + 1, Math.max(y, innerY) + 1, red);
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
