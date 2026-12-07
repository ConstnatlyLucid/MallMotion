package com.mallmotion;

import com.mallmotion.block.ControlPanelBlock;
import com.mallmotion.block.DoorBlock;
import com.mallmotion.block.DoorBlockEntity;
import com.mallmotion.door.DoorType;
import com.mallmotion.door.FrameColor;
import com.mallmotion.door.GlassType;
import com.mallmotion.item.DoorBlockItem;
import com.mallmotion.item.DoorGlassItem;
import com.mallmotion.item.WrenchItem;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class ModRegistry {
    private ModRegistry() {
    }

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MallMotion.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MallMotion.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MallMotion.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MallMotion.MOD_ID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MallMotion.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MallMotion.MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MallMotion.MOD_ID, path);
    }

    // ---- data components ----
    /** Glass variant stored on door items (index into {@link GlassType}). */
    public static final Supplier<DataComponentType<Integer>> GLASS = COMPONENTS.register("glass",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** Currently selected property on the door adjuster. */
    public static final Supplier<DataComponentType<Integer>> WRENCH_MODE = COMPONENTS.register("wrench_mode",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    // ---- sounds ----
    public static final Supplier<SoundEvent> DOOR_OPEN = sound("door_open");
    public static final Supplier<SoundEvent> DOOR_CLOSE = sound("door_close");
    public static final Supplier<SoundEvent> DOOR_LATCH = sound("door_latch");
    public static final Supplier<SoundEvent> PANEL_BEEP = sound("panel_beep");
    public static final Supplier<SoundEvent> PANEL_DENIED = sound("panel_denied");

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    // ---- blocks & items ----
    public static final Map<String, DeferredBlock<DoorBlock>> DOOR_BLOCKS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<DoorBlockItem>> DOOR_ITEMS = new LinkedHashMap<>();
    public static final Map<FrameColor, DeferredItem<Item>> PROFILES = new LinkedHashMap<>();
    public static final Map<GlassType, DeferredItem<DoorGlassItem>> GLASS_ITEMS = new LinkedHashMap<>();

    static {
        for (DoorType type : DoorType.values()) {
            for (FrameColor frame : FrameColor.values()) {
                String name = doorName(frame, type);
                DeferredBlock<DoorBlock> block = BLOCKS.registerBlock(name, p -> new DoorBlock(type, frame, p), () -> doorProperties());
                DOOR_BLOCKS.put(name, block);
                DOOR_ITEMS.put(name, ITEMS.registerItem(name, p -> new DoorBlockItem(block.get(), p.useBlockDescriptionPrefix())));
            }
        }
        for (FrameColor frame : FrameColor.values()) {
            PROFILES.put(frame, ITEMS.registerSimpleItem(frame.id + "_aluminium_profile"));
        }
        for (GlassType glass : GlassType.values()) {
            GLASS_ITEMS.put(glass, ITEMS.registerItem(glass.id + "_door_glass", p -> new DoorGlassItem(glass, p)));
        }
    }

    public static String doorName(FrameColor frame, DoorType type) {
        return frame.id + "_" + type.id + "_sliding_door";
    }

    private static BlockBehaviour.Properties doorProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.5F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion()
                .dynamicShape()
                .isViewBlocking((s, l, p, shape) -> false)
                .isSuffocating((s, l, p) -> false)
                .noLootTable();
    }

    public static final DeferredBlock<ControlPanelBlock> CONTROL_PANEL = BLOCKS.registerBlock("control_panel", ControlPanelBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F, 3.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredItem<Item> CONTROL_PANEL_ITEM = ITEMS.registerItem("control_panel",
            p -> new net.minecraft.world.item.BlockItem(CONTROL_PANEL.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<Item> MOTION_SENSOR = ITEMS.registerSimpleItem("motion_sensor");
    public static final DeferredItem<WrenchItem> WRENCH = ITEMS.registerItem("door_wrench", WrenchItem::new, () -> new Item.Properties().stacksTo(1));

    // ---- block entity ----
    public static final Supplier<BlockEntityType<DoorBlockEntity>> DOOR_BE = BLOCK_ENTITIES.register("sliding_door",
            () -> new BlockEntityType<>(DoorBlockEntity::new,
                    DOOR_BLOCKS.values().stream().map(b -> (Block) b.get()).collect(Collectors.toSet())));

    // ---- creative tab ----
    public static final Supplier<CreativeModeTab> TAB = TABS.register("mallmotion", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.mallmotion"))
            .icon(() -> new ItemStack(DOOR_ITEMS.get(doorName(FrameColor.SILVER, DoorType.DOUBLE)).get()))
            .displayItems((params, out) -> {
                for (DoorType type : DoorType.values()) {
                    for (FrameColor frame : FrameColor.values()) {
                        DoorBlockItem item = DOOR_ITEMS.get(doorName(frame, type)).get();
                        for (GlassType glass : GlassType.values()) {
                            ItemStack stack = new ItemStack(item);
                            stack.set(GLASS.get(), glass.ordinal());
                            stack.set(DataComponents.ITEM_NAME, Component.translatable(item.getBlock().getDescriptionId())
                                    .append(Component.literal(" - "))
                                    .append(Component.translatable("glass.mallmotion." + glass.id)));
                            out.accept(stack);
                        }
                    }
                }
                out.accept(CONTROL_PANEL_ITEM.get());
                out.accept(MOTION_SENSOR.get());
                out.accept(WRENCH.get());
                for (FrameColor frame : FrameColor.values()) {
                    out.accept(PROFILES.get(frame).get());
                }
                for (GlassType glass : GlassType.values()) {
                    out.accept(GLASS_ITEMS.get(glass).get());
                }
            }).build());

    public static Set<Block> allDoorBlocks() {
        return DOOR_BLOCKS.values().stream().map(b -> (Block) b.get()).collect(Collectors.toSet());
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        SOUNDS.register(bus);
        COMPONENTS.register(bus);
        TABS.register(bus);
    }
}
