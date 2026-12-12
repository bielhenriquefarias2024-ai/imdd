package net.imdd.paper;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.components.FoodComponent;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.function.Consumer;

/** Todas as relíquias do mod IMDD, recriadas com itens vanilla + PersistentDataContainer. */
public enum Relic {

    BIZONHO("bizonho", "Relíquia do Bizonho", 0xcc9900, Material.STICK,
            m -> m.addEnchant(Enchantment.KNOCKBACK, 50, true)),

    BIZONHO2("bizonho2", "Relíquia do Bizonho", 0xcc9900, Material.DIAMOND_AXE,
            m -> m.addEnchant(Enchantment.KNOCKBACK, 150, true)),

    CACADOR("cacador", "Relíquia do Caçador", 0xff3366, Material.CROSSBOW, m -> {
        m.addEnchant(Enchantment.MULTISHOT, 3, true);
        m.addEnchant(Enchantment.PIERCING, 10, true);
        m.addEnchant(Enchantment.QUICK_CHARGE, 5, true);
    }),

    DRAGAO("dragao", "Relíquia do Dragão", 0xaa00aa, Material.DRAGON_EGG, m -> {
    }),

    FIM("fim", "Relíquia do Fim", 0xffff66, Material.ELYTRA, m -> {
        m.addEnchant(Enchantment.PROTECTION, 15, true);
        m.lore(List.of(Component.text("Proteção XV", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)));
    }),

    ESPIAO("espiao", "Relíquia do Espião", 0xff9900, Material.COOKIE, m -> {
    }),

    EXPLORADOR("explorador", "Relíquia do Explorador", 0xffcc00, Material.DIAMOND_BOOTS,
            m -> m.addEnchant(Enchantment.FROST_WALKER, 2, true)),

    GUERREIRO("guerreiro", "Relíquia do Guerreiro", 0xff0000, Material.NETHERITE_SWORD, m -> {
        m.addEnchant(Enchantment.BANE_OF_ARTHROPODS, 5, true);
        m.addEnchant(Enchantment.KNOCKBACK, 3, true);
        m.addEnchant(Enchantment.LOOTING, 3, true);
        m.addEnchant(Enchantment.SHARPNESS, 10, true);
        m.addEnchant(Enchantment.SMITE, 5, true);
        m.addEnchant(Enchantment.SWEEPING_EDGE, 3, true);
    }),

    IMORTALIDADE("imortalidade", "Relíquia da Imortalidade", 0x33ff99, Material.TOTEM_OF_UNDYING, m -> {
    }),

    INVISIBILIDADE("invisibilidade", "Relíquia da Invisibilidade", 0xffffff, Material.LEATHER_BOOTS,
            m -> m.addEnchant(Enchantment.PROTECTION, 10, true)),

    NETHER("nether", "Relíquia do Nether", 0xffaa00, Material.GOLDEN_HELMET,
            m -> m.addEnchant(Enchantment.PROTECTION, 8, true)),

    OCEANO("oceano", "Relíquia do Oceano", 0x55ffff, Material.TRIDENT, m -> {
        m.addEnchant(Enchantment.CHANNELING, 1, true);
        m.addEnchant(Enchantment.IMPALING, 10, true);
        m.addEnchant(Enchantment.LOOTING, 3, true);
        m.addEnchant(Enchantment.LOYALTY, 3, true);
        m.addEnchant(Enchantment.SHARPNESS, 5, true);
    }),

    STOMPER("stomper", "Relíquia do Stomper", 0x666666, Material.MACE, m -> {
        m.addEnchant(Enchantment.DENSITY, 6, true);
        // No mod original o item substitui os atributos padrão da maça.
        // Aqui mantemos o dano base da maça (+5) para ela não ficar com dano de punho.
        m.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(
                new NamespacedKey("imdd", "stomper_damage"), 5.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        m.addAttributeModifier(Attribute.SAFE_FALL_DISTANCE, new AttributeModifier(
                new NamespacedKey("imdd", "stomper_fall"), 1024.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.HAND));
        m.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(
                new NamespacedKey("imdd", "stomper_speed"), -3.2,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
    }),

    TARTARUGA("tartaruga", "Relíquia da Tartaruga", 0x00aa00, Material.TURTLE_HELMET, m -> {
    }),

    FAZENDEIRO("fazendeiro", "Relíquia do Fazendeiro", 0x00aa00, Material.LEATHER_LEGGINGS,
            m -> m.addEnchant(Enchantment.PROTECTION, 8, true)),

    INVASOR("invasor", "Relíquia do Invasor", 0x555555, Material.LEATHER_LEGGINGS, m -> {
        m.addEnchant(Enchantment.BINDING_CURSE, 1, true);
        m.addEnchant(Enchantment.PROTECTION, 8, true);
        m.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
        if (m instanceof LeatherArmorMeta lm) lm.setColor(Color.fromRGB(0x555555));
    }),

    SORTE("sorte", "Relíquia da Sorte", 0x55ff55, Material.RABBIT_FOOT, m -> {
    }),

    VENTO("vento", "Relíquia do Deus do Vento", 0xffffff, Material.WIND_CHARGE, m -> {
    }),

    DEFESA("defesa", "Relíquia da Defesa", 0xaaaaaa, Material.SHIELD,
            m -> m.addEnchant(Enchantment.THORNS, 5, true)),

    MINERADOR("minerador", "Relíquia do Minerador", 0xffff55, Material.NETHERITE_PICKAXE, m -> {
        m.addEnchant(Enchantment.EFFICIENCY, 10, true);
        m.addEnchant(Enchantment.FORTUNE, 3, true);
    }),

    WARDEN("warden", "Relíquia do Warden", 0x00aaaa, Material.RECOVERY_COMPASS, m -> {
    }),

    FOME("fome", "Relíquia da Fome", 0xffff55, Material.COOKED_BEEF, m -> {
        FoodComponent food = m.getFood();
        food.setNutrition(15);
        food.setSaturation(6.0f);
        food.setCanAlwaysEat(true);
        m.setFood(food);
    });

    public static final NamespacedKey KEY = new NamespacedKey("imdd", "relic");

    public final String id;
    public final String displayName;
    public final int rgb;
    public final Material material;
    private final Consumer<ItemMeta> extra;

    Relic(String id, String displayName, int rgb, Material material, Consumer<ItemMeta> extra) {
        this.id = id;
        this.displayName = displayName;
        this.rgb = rgb;
        this.material = material;
        this.extra = extra;
    }

    /** Nome colorido (negrito + sublinhado), igual ao mod. */
    public Component coloredName() {
        return Component.text(displayName, TextColor.color(rgb))
                .decoration(TextDecoration.BOLD, true)
                .decoration(TextDecoration.UNDERLINED, true)
                .decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack create() {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(coloredName());
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        meta.setEnchantmentGlintOverride(true);
        meta.setMaxStackSize(1);
        extra.accept(meta);
        meta.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, id);
        stack.setItemMeta(meta);
        return stack;
    }

    /** Retorna a relíquia correspondente ao item, ou null se não for uma relíquia. */
    public static Relic of(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) return null;
        String id = stack.getItemMeta().getPersistentDataContainer().get(KEY, PersistentDataType.STRING);
        if (id == null) return null;
        for (Relic r : values()) if (r.id.equals(id)) return r;
        return null;
    }

    public static Relic byId(String id) {
        for (Relic r : values()) if (r.id.equalsIgnoreCase(id)) return r;
        return null;
    }
}
