package com.obsidianultimate;

import java.util.Map;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ObsidianUltimate implements ModInitializer {
    public static final String MOD_ID = "obsidianultimate";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static ResourceKey<Item> itemKey(String path) {
        return ResourceKey.create(Registries.ITEM, id(path));
    }

    private static Item register(String path, Item.Properties properties) {
        ResourceKey<Item> key = itemKey(path);
        Item item = new Item(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    private static Item registerArmor(String path, ArmorType type) {
        ResourceKey<Item> key = itemKey(path);
        Item.Properties properties = new Item.Properties()
                .setId(key)
                .humanoidArmor(ARMOR_MATERIAL, type);
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties));
    }

    private static Item registerTool(String path, java.util.function.Function<Item.Properties, Item.Properties> factory) {
        ResourceKey<Item> key = itemKey(path);
        Item.Properties properties = factory.apply(new Item.Properties().setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties));
    }

    public static final TagKey<Item> REPAIRS_OBSIDIAN =
            TagKey.create(Registries.ITEM, id("repairs_obsidian"));
    public static final TagKey<Block> INCORRECT_FOR_OBSIDIAN_TOOL =
            TagKey.create(Registries.BLOCK, id("incorrect_for_obsidian_tool"));

    private static final ResourceKey<EquipmentAsset> ARMOR_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, id("obsidian"));

    private static final ArmorMaterial ARMOR_MATERIAL = new ArmorMaterial(
            90,
            Map.of(
                    ArmorType.HELMET, 8,
                    ArmorType.CHESTPLATE, 20,
                    ArmorType.LEGGINGS, 16,
                    ArmorType.BOOTS, 8
            ),
            30,
            net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_NETHERITE,
            8.0F,
            0.25F,
            REPAIRS_OBSIDIAN,
            ARMOR_ASSET
    );

    private static final ToolMaterial TOOL_MATERIAL = new ToolMaterial(
            INCORRECT_FOR_OBSIDIAN_TOOL,
            2600,
            10.0F,
            5.0F,
            24,
            REPAIRS_OBSIDIAN
    );

    public static final Item OBSIDIAN_SCRAP = register("obsidian_scrap", new Item.Properties());
    public static final Item OBSIDIAN_INGOT = register("obsidian_ingot", new Item.Properties());

    public static final Item OBSIDIAN_HELMET = registerArmor("obsidian_helmet", ArmorType.HELMET);
    public static final Item OBSIDIAN_CHESTPLATE = registerArmor("obsidian_chestplate", ArmorType.CHESTPLATE);
    public static final Item OBSIDIAN_LEGGINGS = registerArmor("obsidian_leggings", ArmorType.LEGGINGS);
    public static final Item OBSIDIAN_BOOTS = registerArmor("obsidian_boots", ArmorType.BOOTS);

    public static final Item OBSIDIAN_SWORD = registerTool("obsidian_sword",
            p -> p.sword(TOOL_MATERIAL, 5.0F, -2.2F));
    public static final Item OBSIDIAN_PICKAXE = registerTool("obsidian_pickaxe",
            p -> p.pickaxe(TOOL_MATERIAL, 1.5F, -2.7F));
    public static final Item OBSIDIAN_AXE = registerTool("obsidian_axe",
            p -> p.axe(TOOL_MATERIAL, 6.0F, -3.0F));
    public static final Item OBSIDIAN_SHOVEL = registerTool("obsidian_shovel",
            p -> p.shovel(TOOL_MATERIAL, 1.5F, -3.0F));
    public static final Item OBSIDIAN_HOE = registerTool("obsidian_hoe",
            p -> p.hoe(TOOL_MATERIAL, -3.0F, 0.0F));

    public static boolean hasFullSet(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(OBSIDIAN_HELMET)
                && player.getItemBySlot(EquipmentSlot.CHEST).is(OBSIDIAN_CHESTPLATE)
                && player.getItemBySlot(EquipmentSlot.LEGS).is(OBSIDIAN_LEGGINGS)
                && player.getItemBySlot(EquipmentSlot.FEET).is(OBSIDIAN_BOOTS);
    }

    @Override
    public void onInitialize() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (Player player : world.players()) {
                if (hasFullSet(player)) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
                    player.setRemainingFireTicks(0);
                }
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof Player player && hasFullSet(player)
                    && (source.is(DamageTypes.FALL) || source.is(DamageTypeTags.IS_FIRE))) {
                return false;
            }
            return true;
        });

        ItemGroupEvents.modifyOutputEvent(net.minecraft.world.item.CreativeModeTabs.INGREDIENTS)
                .register(entries -> {
                    entries.accept(OBSIDIAN_SCRAP);
                    entries.accept(OBSIDIAN_INGOT);
                });
        ItemGroupEvents.modifyOutputEvent(net.minecraft.world.item.CreativeModeTabs.COMBAT)
                .register(entries -> {
                    entries.accept(OBSIDIAN_HELMET);
                    entries.accept(OBSIDIAN_CHESTPLATE);
                    entries.accept(OBSIDIAN_LEGGINGS);
                    entries.accept(OBSIDIAN_BOOTS);
                    entries.accept(OBSIDIAN_SWORD);
                });
        ItemGroupEvents.modifyOutputEvent(net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> {
                    entries.accept(OBSIDIAN_PICKAXE);
                    entries.accept(OBSIDIAN_AXE);
                    entries.accept(OBSIDIAN_SHOVEL);
                    entries.accept(OBSIDIAN_HOE);
                });

        LOGGER.info("Obsidian Ultimate loaded.");
    }
}
