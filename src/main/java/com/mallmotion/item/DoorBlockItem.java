package com.mallmotion.item;

import com.mallmotion.ModRegistry;
import com.mallmotion.block.DoorBlock;
import com.mallmotion.block.DoorStructure;
import com.mallmotion.door.DoorType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;

/** Places the whole multi-block door in one go. The glass variant comes from the item's data component. */
public class DoorBlockItem extends BlockItem {
    public DoorBlockItem(DoorBlock block, Properties props) {
        super(block, props);
    }

    @Override
    public InteractionResult place(BlockPlaceContext ctx) {
        if (!(getBlock() instanceof DoorBlock door)) {
            return InteractionResult.FAIL;
        }
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos origin = ctx.getClickedPos();
        DoorType type = door.type();
        int w = type.defaultWidth;
        int h = type.defaultHeight;
        if (!DoorStructure.canPlace(level, origin, facing, w, h)) {
            if (player != null && !level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.mallmotion.no_space", w, h));
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            ItemStack stack = ctx.getItemInHand();
            int glass = stack.getOrDefault(ModRegistry.GLASS.get(), 0);
            DoorStructure.place(level, origin, facing, door, w, h, glass);
            level.playSound(null, origin, SoundType.METAL.getPlaceSound(), SoundSource.BLOCKS, 1.0f, 0.9f);
            if (player == null || !player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
