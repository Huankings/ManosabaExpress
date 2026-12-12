package dev.doctor4t.wathe.client.gui;

import dev.doctor4t.wathe.Wathe;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** 这些资源沿用各屏幕的 UV 和尺寸，格子、按钮及进度的坐标由原界面负责。 */
public final class InventoryTheme {
    public static final int LABEL_COLOR = 0xF1DFEB;
    private static final Map<Identifier, Identifier> TEXTURES = createTextures();
    private static final Map<Identifier, Identifier> SPRITES = createSprites();
    private static final Map<Identifier, Identifier> EMPTY_EQUIPMENT_SLOTS = createEmptyEquipmentSlots();

    private InventoryTheme() {
    }

    public static Identifier texture(Identifier id) {
        return TEXTURES.getOrDefault(id, id);
    }

    public static Identifier sprite(Identifier id) {
        return SPRITES.getOrDefault(id, id);
    }

    public static Identifier emptyEquipmentSlot(Identifier id) {
        return EMPTY_EQUIPMENT_SLOTS.get(id);
    }

    private static Map<Identifier, Identifier> createEmptyEquipmentSlots() {
        Map<Identifier, Identifier> slots = new HashMap<>();
        for (String part : new String[]{"helmet", "chestplate", "leggings", "boots", "shield"}) {
            slots.put(Identifier.ofVanilla("item/empty_armor_slot_" + part),
                    Wathe.id("inventory_theme/container/inventory/empty_" + part));
        }
        return Map.copyOf(slots);
    }

    private static Map<Identifier, Identifier> createTextures() {
        Map<Identifier, Identifier> textures = new HashMap<>();
        for (String name : new String[]{
                "book", "recipe_book", "container/generic_54", "container/inventory",
                "container/crafting_table", "container/furnace", "container/blast_furnace",
                "container/smoker", "container/brewing_stand", "container/anvil", "container/gamemode_switcher",
                "container/creative_inventory/tab_items", "container/creative_inventory/tab_item_search",
                "container/creative_inventory/tab_inventory"
        }) {
            textures.put(Identifier.ofVanilla("textures/gui/" + name + ".png"),
                    Wathe.id("textures/gui/inventory_theme/" + name + ".png"));
        }
        // Fabric 的每个翻页按钮为 10×12。U 从 0/10 起算，悬停再加 20，禁用时从 V=12 取样。
        textures.put(Identifier.of("fabric", "textures/gui/creative_buttons.png"),
                Wathe.id("textures/gui/inventory_theme/compat/creative_buttons.png"));

        // Amendments 的讲台编辑页继承原版编辑屏幕，墨水和笔尖各自按格式切换贴图。
        for (String color : new String[]{
                "aqua", "black", "blue", "dark_aqua", "dark_blue", "dark_gray", "dark_green", "dark_purple",
                "dark_red", "gold", "gray", "green", "light_purple", "red", "white", "yellow"
        }) {
            addBookAccessory(textures, "ink_well/" + color);
        }
        for (String style : new String[]{"bold", "default", "italic", "obfuscated", "strikethrough", "underline"}) {
            addBookAccessory(textures, "quill/" + style);
        }
        return Map.copyOf(textures);
    }

    private static void addBookAccessory(Map<Identifier, Identifier> textures, String name) {
        textures.put(Identifier.of("amendments", "textures/gui/" + name + ".png"),
                Wathe.id("textures/gui/inventory_theme/compat/" + name + ".png"));
    }

    private static Map<Identifier, Identifier> createSprites() {
        Map<Identifier, Identifier> sprites = new HashMap<>();
        // 玩家与旁观传送栏取用相同的图集 ID。旁观栏的显示、淡出与传送行为仍由 SpectatorHud 处理。
        for (String hotbarPart : new String[]{"hotbar", "hotbar_selection", "hotbar_offhand_left", "hotbar_offhand_right"}) {
            sprites.put(Identifier.ofVanilla("hud/" + hotbarPart), Wathe.id("hud/" + hotbarPart));
        }
        // 背包状态效果栏独立使用宽版和窄版图集纹理。F3+F4 的选中框叠在模式物品图标之上。
        for (String name : new String[]{
                "container/inventory/effect_background_large", "container/inventory/effect_background_small",
                "gamemode_switcher/slot", "gamemode_switcher/selection",
                "container/creative_inventory/scroller", "container/creative_inventory/scroller_disabled",
                "container/anvil/text_field", "container/anvil/text_field_disabled", "container/anvil/error",
                "container/brewing_stand/brew_progress", "container/brewing_stand/bubbles", "container/brewing_stand/fuel_length"
        }) {
            addSprite(sprites, name);
        }
        for (String oven : new String[]{"furnace", "blast_furnace", "smoker"}) {
            addSprite(sprites, "container/" + oven + "/lit_progress");
            addSprite(sprites, "container/" + oven + "/burn_progress");
        }
        for (String position : new String[]{"top", "bottom"}) {
            for (String state : new String[]{"selected", "unselected"}) {
                for (int index = 1; index <= 7; index++) {
                    addSprite(sprites, "container/creative_inventory/tab_" + position + "_" + state + "_" + index);
                }
            }
        }
        for (String direction : new String[]{"forward", "backward"}) {
            addSprite(sprites, "widget/page_" + direction);
            addSprite(sprites, "widget/page_" + direction + "_highlighted");
        }
        for (String recipePart : new String[]{
                "button", "button_highlighted", "tab", "tab_selected", "page_backward", "page_backward_highlighted",
                "page_forward", "page_forward_highlighted", "slot_craftable", "slot_uncraftable", "slot_many_craftable",
                "slot_many_uncraftable", "filter_disabled", "filter_disabled_highlighted", "filter_enabled",
                "filter_enabled_highlighted", "furnace_filter_disabled", "furnace_filter_disabled_highlighted",
                "furnace_filter_enabled", "furnace_filter_enabled_highlighted"
        }) {
            addSprite(sprites, "recipe_book/" + recipePart);
        }
        return Map.copyOf(sprites);
    }

    private static void addSprite(Map<Identifier, Identifier> sprites, String name) {
        sprites.put(Identifier.ofVanilla(name), Wathe.id("inventory_theme/" + name));
    }
}
