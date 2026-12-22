package org.karlssonsmp.durabilityping;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.karlssonsmp.durabilityping.config.DurabilityPingConfig;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DurabilityPing implements ClientModInitializer {

	private static final List<EquipmentSlot> SLOTS = List.of(
			EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

	private static final double RESET_MARGIN = 0.05;

	private record Warning(EquipmentSlot slot, Item item) {}

	private final Set<Warning> warned = new HashSet<>();

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			warned.clear(); // warn again after rejoining
			return;
		}

		for (EquipmentSlot slot : SLOTS) {
			check(player, slot);
		}
	}

	private void check(LocalPlayer player, EquipmentSlot slot) {
		ItemStack stack = player.getItemBySlot(slot);
		if (!stack.isDamageableItem()) return;

		double remaining = (double) (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
		double threshold = thresholdFor(stack);
		Warning warning = new Warning(slot, stack.getItem());

		if (remaining > threshold + RESET_MARGIN) {
			warned.remove(warning);
		} else if (remaining <= threshold && warned.add(warning)) {
			warnPlayer(player, stack);
		}
	}

	private static double thresholdFor(ItemStack stack) {
		double multiplier = switch (unbreakingLevel(stack)) {
			case 1 -> 1.2;
			case 2 -> 1.5;
			case 3 -> 2.0;
			default -> 1.0;
		};
		return Math.min(DurabilityPingConfig.getInstance().threshold * multiplier, 1.0);
	}

	private static int unbreakingLevel(ItemStack stack) {
		for (var entry : stack.getEnchantments().entrySet()) {
			if (entry.getKey().is(Enchantments.UNBREAKING)) return entry.getIntValue();
		}
		return 0;
	}

	private static void warnPlayer(LocalPlayer player, ItemStack stack) {
		if (DurabilityPingConfig.getInstance().enableSound) {
			player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1f);
		}

		player.sendOverlayMessage(Component.literal("⚠ Your " + stack.getHoverName().getString() + " is almost broken!")
				.withStyle(ChatFormatting.RED));
	}
}