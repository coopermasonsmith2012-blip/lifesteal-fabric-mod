package com.example.lifesteal;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class LifestealMod implements ModInitializer {
    public static final double MAX_HEARTS = 25.0 * 2.0; // 25 hearts = 50 health points
    public static final double MIN_HEARTS = 3.0 * 2.0;  // 3 hearts = 6 health points

    @Override
    public void onInitialize() {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            // Keep track of max health across deaths
            EntityAttributeInstance oldMaxHealth = oldPlayer.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            EntityAttributeInstance newMaxHealth = newPlayer.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            
            if (oldMaxHealth != null && newMaxHealth != null) {
                newMaxHealth.setBaseValue(oldMaxHealth.getBaseValue());
                newPlayer.setHealth((float) oldMaxHealth.getBaseValue());
            }
        });

        // Handle player killing another player
        // Note: For advanced item drops on death, a Mixin into PlayerInventory or LivingEntity is typically used.
    }

    public static void handlePlayerKill(ServerPlayerEntity killer, ServerPlayerEntity victim) {
        EntityAttributeInstance victimMax = victim.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        EntityAttributeInstance killerMax = killer.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);

        if (victimMax == null || killerMax == null) return;

        // Check if victim is already at the 3-heart limit
        if (victimMax.getBaseValue() <= MIN_HEARTS) {
            killer.sendMessage(Text.literal("You cannot steal hearts from this player anymore!"), false);
            return;
        }

        // Deduct 1 heart (2 health points) from victim
        victimMax.setBaseValue(victimMax.getBaseValue() - 2.0);

        // Add 1 heart to killer if under the 25 heart limit
        if (killerMax.getBaseValue() < MAX_HEARTS) {
            killerMax.setBaseValue(Math.min(MAX_HEARTS, killerMax.getBaseValue() + 2.0));
        } else {
            // Drop a heart item if killer is maxed out
            killer.sendMessage(Text.literal("You are at max hearts! Heart dropped."), false);
            victim.dropItem(Items.NETHER_STAR, false); // Using Nether Star as placeholder heart
        }
    }
}