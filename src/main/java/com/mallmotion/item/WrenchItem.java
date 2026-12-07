package com.mallmotion.item;

import com.mallmotion.ModRegistry;
import com.mallmotion.block.DoorBlock;
import com.mallmotion.block.DoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/**
 * Door adjuster. Sneak + right-click cycles the selected property; plain right-click on a door
 * advances that property (width, height, sensor range, close delay, speeds, lights, slide side).
 */
public class WrenchItem extends Item {
    public enum Mode {
        WIDTH, HEIGHT, RANGE, CLOSE_DELAY, OPEN_SPEED, CLOSE_SPEED, SENSOR_LIGHTS, SLIDE_SIDE;

        public static Mode byIndex(int i) {
            Mode[] v = values();
            return v[Math.floorMod(i, v.length)];
        }
    }

    public WrenchItem(Properties props) {
        super(props);
    }

    private static Mode mode(ItemStack stack) {
        return Mode.byIndex(stack.getOrDefault(ModRegistry.WRENCH_MODE.get(), 0));
    }

    private static Component cycle(ItemStack stack) {
        Mode next = Mode.byIndex(mode(stack).ordinal() + 1);
        stack.set(ModRegistry.WRENCH_MODE.get(), next.ordinal());
        return Component.translatable("wrench.mallmotion.selected",
                Component.translatable("wrench.mallmotion." + next.name().toLowerCase(Locale.ROOT)));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(cycle(stack));
            }
        } else if (!level.isClientSide()) {
            player.sendOverlayMessage(Component.translatable("message.mallmotion.no_door"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        ItemStack stack = ctx.getItemInHand();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            player.sendOverlayMessage(cycle(stack));
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DoorBlock) {
            BlockPos ctrl = DoorBlock.controllerPos(pos, state);
            if (level.getBlockEntity(ctrl) instanceof DoorBlockEntity be) {
                player.sendOverlayMessage(be.applyWrench(level, ctrl, mode(stack)));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }
}
