package com.mira.shop.gui;

import com.mira.shop.MiraShopPlugin;
import com.mira.shop.model.ShopItem;
import com.mira.shop.model.ShopSection;
import com.mira.shop.service.EconomyService;
import com.mira.shop.service.ShopCatalog;
import com.mira.shop.service.TransactionService;
import com.mira.shop.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public final class ShopGuiService {
    private static final List<Integer> MAIN_SECTION_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    );

    private final MiraShopPlugin plugin;
    private final ShopCatalog catalog;
    private final TransactionService transactions;
    private final EconomyService economy;
    private final Map<UUID, PendingBuy> pendingBuys = new HashMap<>();

    public ShopGuiService(MiraShopPlugin plugin, ShopCatalog catalog, TransactionService transactions, EconomyService economy) {
        this.plugin = plugin;
        this.catalog = catalog;
        this.transactions = transactions;
        this.economy = economy;
    }

    public void openMain(Player player) {
        ShopHolder holder = new ShopHolder(ShopHolder.Type.MAIN, "", "");
        Inventory inv = Bukkit.createInventory(holder, 45, Text.c(plugin.getConfig().getString("shop.title", "&5&lMira Shop &8• &fFactions Market")));
        holder.bind(inv);
        fill(inv);
        List<ShopSection> visible = visibleSections(player);
        for (int i = 0; i < visible.size() && i < MAIN_SECTION_SLOTS.size(); i++) {
            ShopSection section = visible.get(i);
            inv.setItem(MAIN_SECTION_SLOTS.get(i), button(section.icon(), section.displayName(), List.of("&8" + section.items().size() + " items", "", "&eClick to browse")));
        }
        inv.setItem(40, button(Material.GOLD_INGOT, "&6&lYour Balance", List.of("&7Available funds", "&f" + plugin.money(economy.balance(player)))));
        inv.setItem(4, button(Material.EMERALD, "&5&lMira Shop", List.of(
                "&7Faction supplies, materials & progression",
                "&8Buy smart. Sell farmables carefully."
        )));
        if (!plugin.sales().active().isEmpty()) inv.setItem(36, button(Material.FIREWORK_STAR, "&d&lServer Sale Active", plugin.sales().active().stream().limit(5).map(s -> "&7" + s.id() + " &f" + s.scope() + " &a-" + s.buyDiscountPercent() + "% buy &b+" + s.sellBonusPercent() + "% sell &8(" + s.minutesRemaining() + "m)").toList()));
        player.openInventory(inv);
    }

    public void openSection(Player player, ShopSection section) {
        if (!allowed(player, section.id())) return;
        int rows = Math.max(3, Math.min(6, ((section.items().size() + 6) / 7) + 2));
        int size = rows * 9;
        ShopHolder holder = new ShopHolder(ShopHolder.Type.SECTION, section.id(), "");
        Inventory inv = Bukkit.createInventory(holder, size, Text.c("&5Mira Shop &8» " + section.displayName()));
        holder.bind(inv);
        fill(inv);
        List<Integer> slots = contentSlots(size);
        for (int i = 0; i < section.items().size() && i < slots.size(); i++) inv.setItem(slots.get(i), display(player, section.items().get(i)));
        inv.setItem(size - 5, button(Material.ARROW, "&cBack", List.of()));
        player.openInventory(inv);
    }

    public void openSearch(Player player, List<ShopHolder.Result> results, int requestedPage) {
        if (!player.hasPermission("mirashop.use")) return;
        List<ShopHolder.Result> visible = results.stream().filter(key -> resolve(player, key) != null).toList();
        int pages = Math.max(1, (visible.size() + 44) / 45);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        ShopHolder holder = new ShopHolder(ShopHolder.Type.SEARCH, "", "");
        holder.search(visible, page);
        Inventory inv = Bukkit.createInventory(holder, 54, Text.c("&5Shop Search &7" + (page + 1) + "/" + pages));
        holder.bind(inv);
        for (int i = 0; i < 45 && page * 45 + i < visible.size(); i++) {
            ShopHolder.Result key = visible.get(page * 45 + i);
            ShopItem item = resolve(player, key);
            if (item == null) continue;
            ItemStack icon = display(player, item);
            ItemMeta meta = icon.getItemMeta();
            var lore = new ArrayList<>(meta.lore());
            lore.add(Text.c("&7Section: &f" + key.section()));
            meta.lore(lore);
            icon.setItemMeta(meta);
            inv.setItem(i, icon);
        }
        if (page > 0) inv.setItem(45, button(Material.ARROW, "&ePrevious Page", List.of()));
        inv.setItem(49, button(Material.BARRIER, "&cBack to Shop", List.of("&7" + visible.size() + " matches")));
        if (page + 1 < pages) inv.setItem(53, button(Material.ARROW, "&eNext Page", List.of()));
        player.openInventory(inv);
    }

    private boolean allowed(Player player, String section) {
        return player.hasPermission("mirashop.use") && (player.hasPermission("mirashop.section.*") || player.hasPermission("mirashop.section." + section));
    }

    private ShopItem resolve(Player player, ShopHolder.Result key) {
        if (!allowed(player, key.section())) return null;
        return catalog.section(key.section()).flatMap(section -> section.items().stream()
                .filter(item -> item.id().equals(key.item()) && (item.canBuy() || item.canSell())).findFirst()).orElse(null);
    }

    public void openTransaction(Player player, String sectionId, ShopItem item) {
        openTransaction(player, sectionId, item, null);
    }

    private void openTransaction(Player player, String sectionId, ShopItem item, ShopHolder origin) {
        if (!allowed(player, sectionId)) return;
        ShopHolder holder = new ShopHolder(ShopHolder.Type.TRANSACTION, sectionId, item.id());
        if (origin != null) holder.search(origin.results(), origin.page());
        Inventory inv = Bukkit.createInventory(holder, 27, Text.c("&5" + pretty(item.id())));
        holder.bind(inv);
        fill(inv);
        inv.setItem(4, display(player, item));
        double buy = plugin.sales().buyPrice(item);
        double sell = transactions.sellPrice(player,item);
        inv.setItem(10, buttonAmount(Material.GOLD_INGOT, 64, "&aBuy 64", List.of("&7Cost: &f" + price(buy, 64, item.canBuy()))));
        inv.setItem(11, buttonAmount(Material.GOLD_INGOT, 10, "&aBuy 10", List.of("&7Cost: &f" + price(buy, 10, item.canBuy()))));
        inv.setItem(12, buttonAmount(Material.GOLD_INGOT, 1, "&aBuy 1", List.of("&7Cost: &f" + price(buy, 1, item.canBuy()))));
        inv.setItem(14, buttonAmount(Material.REDSTONE, 1, "&cSell 1", List.of("&7Value: &f" + price(sell, 1, item.canSell()))));
        inv.setItem(15, buttonAmount(Material.REDSTONE, 10, "&cSell 10", List.of("&7Value: &f" + price(sell, 10, item.canSell()))));
        inv.setItem(16, buttonAmount(Material.REDSTONE, 64, "&cSell 64", List.of("&7Value: &f" + price(sell, 64, item.canSell()))));
        inv.setItem(22, button(Material.ARROW, "&cBack", List.of()));
        player.openInventory(inv);
    }

    public void handle(Player player, ShopHolder holder, int slot) {
        if (!player.hasPermission("mirashop.use")) { player.closeInventory(); return; }
        if (holder.type() == ShopHolder.Type.SEARCH) {
            if (slot == 49) { openMain(player); return; }
            if (slot == 45 && holder.page() > 0) { openSearch(player, holder.results(), holder.page() - 1); return; }
            if (slot == 53 && (holder.page() + 1) * 45 < holder.results().size()) { openSearch(player, holder.results(), holder.page() + 1); return; }
            int index = holder.page() * 45 + slot;
            if (slot >= 0 && slot < 45 && index < holder.results().size()) {
                var key = holder.results().get(index);
                ShopItem item = resolve(player, key);
                if (item != null) openTransaction(player, key.section(), item, holder);
            }
            return;
        }
        if (holder.type() != ShopHolder.Type.MAIN && !allowed(player, holder.section())) { player.closeInventory(); return; }
        if (holder.type() == ShopHolder.Type.MAIN) {
            int index = MAIN_SECTION_SLOTS.indexOf(slot);
            if (index < 0) return;
            List<ShopSection> visible = visibleSections(player);
            if (index < visible.size()) openSection(player, visible.get(index));
            return;
        }
        if (holder.type() == ShopHolder.Type.SECTION) {
            ShopSection section = catalog.section(holder.section()).orElse(null);
            if (section == null) return;
            int backSlot = player.getOpenInventory().getTopInventory().getSize() - 5;
            if (slot == backSlot) { openMain(player); return; }
            List<Integer> slots = contentSlots(player.getOpenInventory().getTopInventory().getSize());
            int index = slots.indexOf(slot);
            if (index >= 0 && index < section.items().size()) openTransaction(player, section.id(), section.items().get(index));
            return;
        }
        ShopSection section = catalog.section(holder.section()).orElse(null);
        if (section == null) return;
        ShopItem item = section.items().stream().filter(x -> x.id().equals(holder.item())).findFirst().orElse(null);
        if (item == null) return;
        switch (slot) {
            case 10 -> requestBuy(player, item, 64);
            case 11 -> requestBuy(player, item, 10);
            case 12 -> requestBuy(player, item, 1);
            case 14 -> transactions.sell(player, item, 1);
            case 15 -> transactions.sell(player, item, 10);
            case 16 -> transactions.sell(player, item, 64);
            case 22 -> { if (holder.results().isEmpty()) openSection(player, section); else openSearch(player, holder.results(), holder.page()); return; }
            default -> { return; }
        }
        openTransaction(player, section.id(), item, holder);
    }

    private void requestBuy(Player player, ShopItem item, int amount) {
        if (!item.canBuy()) return;
        double total = plugin.sales().buyPrice(item) * amount;
        double threshold = plugin.getConfig().getDouble("shop.buy-confirmation-threshold", 500000D);
        if (!plugin.getConfig().getBoolean("shop.buy-confirmation", true) || total < threshold) {
            transactions.buy(player, item, amount);
            pendingBuys.remove(player.getUniqueId());
            return;
        }
        long now = System.currentTimeMillis();
        long timeout = Math.max(1L, plugin.getConfig().getLong("shop.buy-confirmation-seconds", 10L)) * 1000L;
        PendingBuy pending = pendingBuys.get(player.getUniqueId());
        if (pending != null && pending.itemId.equals(item.id()) && pending.amount == amount && now - pending.createdAt <= timeout) {
            pendingBuys.remove(player.getUniqueId());
            transactions.buy(player, item, amount);
            return;
        }
        pendingBuys.put(player.getUniqueId(), new PendingBuy(item.id(), amount, now));
        plugin.msg(player, "&eLarge purchase: &f" + amount + "x " + pretty(item.id()) + " &efor &f" + plugin.money(total) + "&e. Click the same Buy button again within &f" + (timeout / 1000L) + "s&e to confirm.");
    }

    private List<ShopSection> visibleSections(Player player) {
        List<ShopSection> visible = new ArrayList<>();
        for (ShopSection section : catalog.sections()) if (player.hasPermission("mirashop.section.*") || player.hasPermission("mirashop.section." + section.id())) visible.add(section);
        return visible;
    }

    private List<Integer> contentSlots(int size) {
        int rows = size / 9;
        List<Integer> slots = new ArrayList<>();
        for (int row = 1; row < rows - 1; row++) for (int col = 1; col <= 7; col++) slots.add(row * 9 + col);
        return slots;
    }

    private void fill(Inventory inv) {
        ItemStack filler = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        meta.displayName(Text.c(" "));
        meta.setEnchantmentGlintOverride(true);
        filler.setItemMeta(meta);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, filler);
    }

    private String price(double unit, int amount, boolean enabled) { return enabled ? plugin.money(unit * amount) : "Disabled"; }

    private ItemStack display(Player player, ShopItem item) {
        ItemStack shown = item.template().clone();
        shown.setAmount(1);
        ItemMeta meta = shown.getItemMeta();
        List<net.kyori.adventure.text.Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.add(Text.c(""));
        if (item.canBuy() && item.canSell()) lore.add(Text.c("&eMode: &fBuy & Sell"));
        else if (item.canBuy()) lore.add(Text.c("&aMode: &fBuy Only"));
        else if (item.canSell()) lore.add(Text.c("&cMode: &fSell Only"));
        double buy = plugin.sales().buyPrice(item);
        double sell = transactions.sellPrice(player,item);
        lore.add(Text.c(item.canBuy() ? "&aBuy: &f" + plugin.money(buy) : "&cNot purchasable"));
        lore.add(Text.c(item.canSell() ? "&cSell: &f" + plugin.money(sell) : "&7Not sellable"));
        var saleList = plugin.sales().salesFor(item);
        if (!saleList.isEmpty()) {
            lore.add(Text.c(""));
            lore.add(Text.c("&dSALE ACTIVE"));
            for (var sale : saleList) lore.add(Text.c("&7" + sale.id() + " &8(" + sale.minutesRemaining() + "m left)"));
            if (item.canBuy() && Math.abs(buy - item.buyPrice()) > 0.001D) lore.add(Text.c("&8Base buy: " + plugin.money(item.buyPrice())));
            if (item.canSell() && Math.abs(sell - item.sellPrice()) > 0.001D) lore.add(Text.c("&8Base sell: " + plugin.money(item.sellPrice())));
        }
        lore.add(Text.c(""));
        lore.add(Text.c("&eClick to trade"));
        meta.lore(lore);
        shown.setItemMeta(meta);
        return shown;
    }

    private static ItemStack button(Material material, String name, List<String> lore) { ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta(); meta.displayName(Text.c(name)); meta.lore(lore.stream().map(Text::c).toList()); item.setItemMeta(meta); return item; }
    private static ItemStack buttonAmount(Material material, int amount, String name, List<String> lore) { ItemStack item = button(material, name, lore); item.setAmount(Math.max(1, Math.min(material.getMaxStackSize(), amount))); return item; }
    private static String pretty(String input) { StringBuilder out = new StringBuilder(); for (String part : input.toLowerCase().split("_")) { if (!out.isEmpty()) out.append(' '); out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)); } return out.toString(); }
    private record PendingBuy(String itemId, int amount, long createdAt) {}
}
