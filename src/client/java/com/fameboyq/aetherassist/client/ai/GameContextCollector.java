package com.fameboyq.aetherassist.client.ai;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class GameContextCollector {
    private GameContextCollector() {}

    public static OfflineKnowledgeBase.PlayerContext collect(Minecraft mc) {
        if (mc == null || mc.player == null || mc.level == null) {
            return null;
        }
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        String heldItem = main.isEmpty() ? "Empty hand" : main.getHoverName().getString() + " x" + main.getCount();
        String offhandItem = off.isEmpty() ? "Empty" : off.getHoverName().getString() + " x" + off.getCount();

        String dimension = formatId(level.dimension().identifier().getPath());
        BlockPos pos = player.blockPosition();
        String biome = level.getBiome(pos)
                .unwrapKey()
                .map(k -> formatId(k.identifier().getPath()))
                .orElse("Unknown");

        String targetName = "Air";
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            targetName = level.getBlockState(bhr.getBlockPos()).getBlock().getName().getString();
        } else if (hit instanceof EntityHitResult ehr) {
            targetName = ehr.getEntity().getDisplayName().getString();
        }

        return new OfflineKnowledgeBase.PlayerContext(
                heldItem,
                offhandItem,
                dimension,
                biome,
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                Math.round(player.getHealth()),
                Math.round(player.getMaxHealth()),
                player.getFoodData().getFoodLevel(),
                targetName
        );
    }

    private static String formatId(String path) {
        if (path == null || path.isEmpty()) return "Unknown";
        String spaced = path.replace('_', ' ');
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }
}
