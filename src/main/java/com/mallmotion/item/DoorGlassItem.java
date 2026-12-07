package com.mallmotion.item;

import com.mallmotion.block.DoorBlock;
import com.mallmotion.block.DoorBlockEntity;
import com.mallmotion.door.GlassType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Right-click an installed sliding door to swap its glass. */
public class DoorGlassItem extends Item {
    private final GlassType glass;

    public DoorGlassItem(GlassType glass, Properties props) {
        super(props);
        this.glass = glass;
    }

    public GlassType glass() {
        return glass;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(DoorBlock.controllerPos(pos, state)) instanceof DoorBlockEntity be && be.glassIndex() != glass.ordinal()) {
            be.setGlass(glass.ordinal());
            Player player = ctx.getPlayer();
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("message.mallmotion.glass_swapped"));
                if (!player.hasInfiniteMaterials()) {
                    ctx.getItemInHand().shrink(1);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }
}
