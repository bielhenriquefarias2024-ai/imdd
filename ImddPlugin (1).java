package net.imdd.paper;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.data.Levelled;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class ImddPlugin extends JavaPlugin implements Listener {

    private static final double SPY_SCALE = 0.06;
    private static final int SPY_TICKS = 9600;

    private NamespacedKey spyKey;
    /** Blocos de magma criados pela Relíquia do Explorador (revertidos ao desligar). */
    private final Set<Block> magmaBlocks = new HashSet<>();

    // ------------------------------------------------------------------ ciclo de vida

    @Override
    public void onEnable() {
        spyKey = new NamespacedKey(this, "spy_until");
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::tick, 20L, 10L);
        Bukkit.getScheduler().runTaskTimer(this, this::refreshSpies, 20L, 1L);
        getLogger().info("IMDD carregado com " + Relic.values().length + " relíquias. [build espiao-armadura v3]");
    }

    @Override
    public void onDisable() {
        for (Block b : new ArrayList<>(magmaBlocks)) {
            if (b.getType() == Material.MAGMA_BLOCK) b.setType(Material.LAVA, false);
        }
        magmaBlocks.clear();
    }

    // ------------------------------------------------------------------ passivas (tick)

    private void tick() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerInventory inv = p.getInventory();

            Relic helmet = Relic.of(inv.getHelmet());
            Relic legs = Relic.of(inv.getLeggings());
            Relic boots = Relic.of(inv.getBoots());

            if (helmet == Relic.NETHER) {
                fx(p, PotionEffectType.FIRE_RESISTANCE, 60, 0);
            } else if (helmet == Relic.TARTARUGA) {
                fx(p, PotionEffectType.SLOWNESS, 40, 2);
                fx(p, PotionEffectType.RESISTANCE, 40, 2);
                fx(p, PotionEffectType.WATER_BREATHING, 220, 0);
            }

            if (legs == Relic.FAZENDEIRO) {
                fx(p, PotionEffectType.HERO_OF_THE_VILLAGE, 60, 4);
            } else if (legs == Relic.INVASOR) {
                fx(p, PotionEffectType.BAD_OMEN, 60, 4);
            }

            if (boots == Relic.INVISIBILIDADE) {
                fx(p, PotionEffectType.INVISIBILITY, 40, 0);
            } else if (boots == Relic.EXPLORADOR) {
                magmaWalk(p);
            }

            // Itens que funcionam só por estarem no inventário
            boolean hasLuck = false;
            boolean hasEgg = false;
            for (ItemStack it : inv.getContents()) {
                Relic r = Relic.of(it);
                if (r == Relic.SORTE) hasLuck = true;
                else if (r == Relic.DRAGAO) hasEgg = true;
            }
            if (hasLuck) fx(p, PotionEffectType.LUCK, 60, 9);
            if (hasEgg) award(p, "end/dragon_egg");

            // Espião: encolhe o jogador enquanto o efeito durar
            Long until = p.getPersistentDataContainer().get(spyKey, PersistentDataType.LONG);
            if (until != null) {
                if (now < until) {
                    setScale(p, SPY_SCALE);
                    fx(p, PotionEffectType.INVISIBILITY, 40, 0);
                } else {
                    endSpy(p);
                }
            }
        }
    }

    private void fx(Player p, PotionEffectType type, int ticks, int amp) {
        p.addPotionEffect(new PotionEffect(type, ticks, amp, false, false, false));
    }

    private void setScale(Player p, double value) {
        AttributeInstance attr = p.getAttribute(Attribute.SCALE);
        if (attr != null && attr.getBaseValue() != value) attr.setBaseValue(value);
    }

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private NamespacedKey armorKey(EquipmentSlot slot) {
        return new NamespacedKey(this, "spy_armor_" + slot.name().toLowerCase(Locale.ROOT));
    }

    private static boolean isEmpty(ItemStack it) {
        return it == null || it.getType().isAir();
    }

    /** Guarda a armadura do jogador (salva no próprio jogador, sobrevive a restart) e tira dos slots. */
    private void stashArmor(Player p) {
        PlayerInventory inv = p.getInventory();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack it = inv.getItem(slot);
            if (isEmpty(it)) continue;
            p.getPersistentDataContainer().set(armorKey(slot), PersistentDataType.BYTE_ARRAY, it.serializeAsBytes());
            inv.setItem(slot, null);
        }
    }

    /** Lê e apaga a armadura guardada. */
    private Map<EquipmentSlot, ItemStack> takeStash(Player p) {
        Map<EquipmentSlot, ItemStack> out = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            NamespacedKey key = armorKey(slot);
            byte[] data = p.getPersistentDataContainer().get(key, PersistentDataType.BYTE_ARRAY);
            if (data == null) continue;
            p.getPersistentDataContainer().remove(key);
            try {
                out.put(slot, ItemStack.deserializeBytes(data));
            } catch (Exception ex) {
                getLogger().warning("Falha ao restaurar armadura de " + p.getName() + ": " + ex.getMessage());
            }
        }
        return out;
    }

    private void giveBack(Player p, ItemStack it) {
        p.getInventory().addItem(it).values()
                .forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
    }

    private void endSpy(Player p) {
        p.getPersistentDataContainer().remove(spyKey);
        setScale(p, 1.0);
        PlayerInventory inv = p.getInventory();
        for (Map.Entry<EquipmentSlot, ItemStack> en : takeStash(p).entrySet()) {
            if (isEmpty(inv.getItem(en.getKey()))) inv.setItem(en.getKey(), en.getValue());
            else giveBack(p, en.getValue());
        }
    }

    /** Enquanto o Espião estiver ativo, não deixa vestir armadura (devolve pro inventário). */
    private void refreshSpies() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Long until = p.getPersistentDataContainer().get(spyKey, PersistentDataType.LONG);
            if (until == null || now >= until) continue;
            PlayerInventory inv = p.getInventory();
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack it = inv.getItem(slot);
                if (isEmpty(it)) continue;
                inv.setItem(slot, null);
                giveBack(p, it);
                p.sendActionBar(Component.text("Você não pode vestir armadura com o Espião ativo.",
                        NamedTextColor.RED));
            }
        }
    }

    private void magmaWalk(Player p) {
        Location l = p.getLocation();
        World w = l.getWorld();
        int y = l.getBlockY() - 1;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Block b = w.getBlockAt(l.getBlockX() + dx, y, l.getBlockZ() + dz);
                if (b.getType() == Material.LAVA
                        && b.getBlockData() instanceof Levelled lv && lv.getLevel() == 0) {
                    b.setType(Material.MAGMA_BLOCK, false);
                    magmaBlocks.add(b);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (magmaBlocks.remove(b) && b.getType() == Material.MAGMA_BLOCK) {
                            b.setType(Material.LAVA, false);
                        }
                    }, 80L);
                }
            }
        }
    }

    private void award(Player p, String advancementKey) {
        Advancement adv = Bukkit.getAdvancement(NamespacedKey.minecraft(advancementKey));
        if (adv == null) return;
        AdvancementProgress progress = p.getAdvancementProgress(adv);
        if (progress.isDone()) return;
        for (String criteria : new ArrayList<>(progress.getRemainingCriteria())) {
            progress.awardCriteria(criteria);
        }
    }

    // ------------------------------------------------------------------ habilidades ativas

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = e.getItem();
        Relic relic = Relic.of(item);
        if (relic == null) return;
        Player p = e.getPlayer();

        switch (relic) {
            case DRAGAO -> {
                e.setCancelled(true); // não deixa colocar o ovo no chão
                dragonTeleport(p);
            }
            case ESPIAO -> {
                e.setCancelled(true);
                if (p.hasCooldown(item)) return;
                p.setCooldown(item, SPY_TICKS);
                long until = System.currentTimeMillis() + SPY_TICKS * 50L;
                boolean alreadyActive = p.getPersistentDataContainer().has(spyKey, PersistentDataType.LONG);
                p.getPersistentDataContainer().set(spyKey, PersistentDataType.LONG, until);
                if (!alreadyActive) stashArmor(p);
                setScale(p, SPY_SCALE);
                fx(p, PotionEffectType.INVISIBILITY, 40, 0);
            }
            case VENTO -> {
                e.setCancelled(true);
                if (p.hasCooldown(item)) return;
                p.setCooldown(item, 15);
                shootWind(p);
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (p.isOnline()) shootWind(p);
                }, 1L);
            }
            case WARDEN -> {
                e.setCancelled(true);
                if (p.hasCooldown(item)) return;
                p.setCooldown(item, 200);
                sonicBoom(p);
            }
            default -> {
            }
        }
    }

    private void shootWind(Player p) {
        Vector dir = p.getEyeLocation().getDirection().normalize().multiply(1.5);
        p.launchProjectile(WindCharge.class, dir);
    }

    private void sonicBoom(Player p) {
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        w.playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.VOICE, 1f, 1f);

        Set<UUID> hit = new HashSet<>();
        DamageSource source = DamageSource.builder(DamageType.SONIC_BOOM)
                .withCausingEntity(p).withDirectEntity(p).build();
        for (int i = 1; i <= 15; i++) {
            Location point = eye.clone().add(dir.clone().multiply(i));
            w.spawnParticle(Particle.SONIC_BOOM, point, 1, 0, 0, 0, 0);
            for (Entity en : w.getNearbyEntities(point, 1, 1, 1)) {
                if (en != p && en instanceof LivingEntity le && hit.add(en.getUniqueId())) {
                    le.damage(14.0, source);
                }
            }
        }
    }

    private void dragonTeleport(Player p) {
        Location o = p.getLocation();
        World w = o.getWorld();
        w.playSound(o, Sound.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.NEUTRAL, 1f, 1f);
        w.spawnParticle(Particle.PORTAL, o.clone().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.2);

        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < 30; i++) {
            double ang = r.nextDouble() * Math.PI * 2;
            double dist = 10 + r.nextDouble() * 5;
            int x = o.getBlockX() + (int) Math.round(Math.cos(ang) * dist);
            int z = o.getBlockZ() + (int) Math.round(Math.sin(ang) * dist);
            Location dest = safeSpot(w, x, z, o.getBlockY());
            if (dest != null) {
                dest.setYaw(o.getYaw());
                dest.setPitch(o.getPitch());
                p.teleport(dest);
                w.playSound(dest, Sound.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.NEUTRAL, 1f, 1f);
                return;
            }
        }
    }

    private Location safeSpot(World w, int x, int z, int refY) {
        int top = Math.min(refY + 8, w.getMaxHeight() - 3);
        int bottom = Math.max(refY - 24, w.getMinHeight() + 1);
        for (int y = top; y >= bottom; y--) {
            Block floor = w.getBlockAt(x, y, z);
            Block a = floor.getRelative(0, 1, 0);
            Block b = floor.getRelative(0, 2, 0);
            Material ft = floor.getType();
            if (ft.isSolid() && ft != Material.MAGMA_BLOCK && ft != Material.CACTUS
                    && a.isPassable() && !a.isLiquid() && b.isPassable() && !b.isLiquid()) {
                return new Location(w, x + 0.5, y + 1, z + 0.5);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ totem da imortalidade

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (p.getHealth() - e.getFinalDamage() > 0) return;

        EntityDamageEvent.DamageCause cause = e.getCause();
        if (cause == EntityDamageEvent.DamageCause.VOID
                || cause == EntityDamageEvent.DamageCause.KILL
                || cause == EntityDamageEvent.DamageCause.SUICIDE) return;

        ItemStack hand = p.getInventory().getItemInMainHand();
        if (Relic.of(hand) != Relic.IMORTALIDADE || p.hasCooldown(hand)) return;

        e.setCancelled(true);
        p.setHealth(1.0);
        p.clearActivePotionEffects();
        p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 800, 0));
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 900, 1));
        p.setCooldown(hand, 240);
        p.playEffect(EntityEffect.TOTEM_RESURRECT);
        p.getWorld().playSound(p.getLocation(), Sound.ITEM_TOTEM_USE, SoundCategory.NEUTRAL, 1f, 1f);
        award(p, "adventure/totem_of_undying");
    }

    /** Impede que o totem vanilla (item base da relíquia) seja consumido. */
    @EventHandler
    public void onResurrect(EntityResurrectEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (Relic.of(p.getInventory().getItemInMainHand()) == Relic.IMORTALIDADE
                || Relic.of(p.getInventory().getItemInOffHand()) == Relic.IMORTALIDADE) {
            e.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------ outros eventos

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent e) {
        Relic r = Relic.of(e.getItem());
        if (r == Relic.ESPIAO) {
            e.setCancelled(true);
        } else if (r == Relic.FOME) {
            // Reutilizável: dá a comida, mas não gasta o item (cooldown de 30 ticks).
            e.setCancelled(true);
            Player p = e.getPlayer();
            p.setFoodLevel(Math.min(20, p.getFoodLevel() + 15));
            p.setSaturation(Math.min(p.getFoodLevel(), p.getSaturation() + 6f));
            p.setCooldown(e.getItem(), 30);
        }
    }

    /** Relíquias não somem do chão (igual ao mod, que recriava o item sem tempo de vida). */
    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        Item drop = e.getItemDrop();
        if (Relic.of(drop.getItemStack()) != null) {
            drop.setUnlimitedLifetime(true);
            drop.setInvulnerable(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        Map<EquipmentSlot, ItemStack> stash = takeStash(p);
        if (e.getKeepInventory()) {
            stash.forEach((slot, it) -> p.getInventory().setItem(slot, it));
        } else {
            e.getDrops().addAll(stash.values());
        }
        p.getPersistentDataContainer().remove(spyKey);
        setScale(p, 1.0);
    }

    // ------------------------------------------------------------------ menu /relics

    private static class RelicMenu implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private void openMenu(Player p) {
        RelicMenu holder = new RelicMenu();
        Component title = Component.text("IMDD", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                .append(Component.text("» ", NamedTextColor.GRAY))
                .append(Component.text("Relíquia", NamedTextColor.DARK_GRAY));
        Inventory inv = Bukkit.createInventory(holder, 27, title);
        holder.inventory = inv;
        for (Relic r : Relic.values()) inv.addItem(r.create());
        p.openInventory(inv);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof RelicMenu)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;
        Relic r = Relic.of(e.getCurrentItem());
        if (r != null && p.hasPermission("imdd.admin")) giveRelic(p, r);
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof RelicMenu) e.setCancelled(true);
    }

    private void giveRelic(Player p, Relic r) {
        p.getInventory().addItem(r.create()).values()
                .forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
        p.sendMessage(Component.text("IMDD", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                .append(Component.text(">> ", NamedTextColor.GRAY))
                .append(Component.text("Você pegou a Relíquia: ", NamedTextColor.WHITE))
                .append(r.coloredName()));
    }

    // ------------------------------------------------------------------ comandos

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase(Locale.ROOT);

        if (name.equals("fanbase")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("Apenas jogadores podem usar este comando.");
                return true;
            }
            giveRelic(p, Relic.TARTARUGA);
            giveRelic(p, Relic.FOME);
            return true;
        }

        if (name.equals("relics")) {
            if (args.length == 0) {
                if (sender instanceof Player p) openMenu(p);
                else sender.sendMessage("Use: /relics give <relíquia> <jogador>");
                return true;
            }
            if (args[0].equalsIgnoreCase("give") && args.length >= 2) {
                Relic r = Relic.byId(args[1]);
                if (r == null) {
                    sender.sendMessage("Relíquia desconhecida. Disponíveis: " + String.join(", ", ids()));
                    return true;
                }
                Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2])
                        : (sender instanceof Player sp ? sp : null);
                if (target == null) {
                    sender.sendMessage("Jogador não encontrado.");
                    return true;
                }
                giveRelic(target, r);
                return true;
            }
            sender.sendMessage("Use: /relics [give <relíquia> [jogador]]");
            return true;
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("relics")) return List.of();
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.add("give");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            out.addAll(ids());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            Bukkit.getOnlinePlayers().forEach(pl -> out.add(pl.getName()));
        }
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }

    private List<String> ids() {
        List<String> list = new ArrayList<>();
        for (Relic r : Relic.values()) list.add(r.id);
        return list;
    }
}
