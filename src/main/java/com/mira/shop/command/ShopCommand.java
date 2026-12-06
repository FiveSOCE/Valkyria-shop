package com.mira.shop.command;

import com.mira.shop.MiraShopPlugin;
import com.mira.shop.gui.ShopGuiService;
import com.mira.shop.model.ShopItem;
import com.mira.shop.model.ShopSection;
import com.mira.shop.service.ShopCatalog;
import org.bukkit.command.Command;
import org.bukkit.command.TabExecutor;
import com.mira.shop.gui.ShopHolder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ShopCommand implements TabExecutor {
    private final MiraShopPlugin plugin;
    private final ShopCatalog catalog;
    private final ShopGuiService gui;

    public ShopCommand(MiraShopPlugin plugin, ShopCatalog catalog, ShopGuiService gui) {
        this.plugin = plugin; this.catalog = catalog; this.gui = gui;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) return true;
        if (!player.hasPermission("mirashop.use")) { plugin.msg(player, plugin.message("no-permission")); return true; }
        if (args.length == 0) { gui.openMain(player); return true; }

        boolean explicit = args[0].equalsIgnoreCase("search");
        if (explicit && args.length == 1) { plugin.msg(player, "&eUsage: &f/shop <item>"); return true; }
        String query = normalize(String.join(" ", java.util.Arrays.copyOfRange(args, explicit ? 1 : 0, args.length)));
        String sectionFilter = "";
        if (query.contains("/")) {
            String[] parts = query.split("/", 2);
            sectionFilter = parts[0]; query = parts[1];
        }
        if (query.isBlank()) return true;
        if (!explicit && args.length == 1 && sectionFilter.isEmpty()) {
            ShopSection section = catalog.section(query).orElse(null);
            if (section != null && allowed(player, section)) { gui.openSection(player, section); return true; }
        }
        List<Match> exact = new ArrayList<>(), partial = new ArrayList<>();
        for (ShopSection section : catalog.sections()) {
            if (!allowed(player, section) || !sectionFilter.isEmpty() && !section.id().equalsIgnoreCase(sectionFilter)) continue;
            for (ShopItem item : section.items()) {
                if (!item.canBuy() && !item.canSell()) continue;
                String id = normalize(item.id()), material = normalize(item.material().name());
                String name = displayName(item);
                if (id.equals(query) || material.equals(query) || name.equals(query)) exact.add(new Match(section, item));
                else if (id.contains(query) || material.contains(query) || name.contains(query)) partial.add(new Match(section, item));
            }
        }
        List<Match> matches = exact.isEmpty() ? partial : exact;
        if (matches.size() == 1) {
            Match match = matches.getFirst();
            gui.openTransaction(player, match.section().id(), match.item());
            return true;
        }
        if (matches.isEmpty()) plugin.msg(player, "&cNo accessible shop items matched &f" + query.replace('_', ' ') + "&c.");
        else gui.openSearch(player, matches.stream().map(match -> new ShopHolder.Result(match.section().id(), match.item().id())).toList(), 0);
        return true;
    }

    private static String displayName(ShopItem item) {
        var meta = item.template().getItemMeta();
        var name = meta.displayName();
        return name == null ? "" : normalize(PlainTextComponentSerializer.plainText().serialize(name));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player player) || !player.hasPermission("mirashop.use") || args.length == 0) return List.of();
        boolean explicit = args[0].equalsIgnoreCase("search");
        if ((!explicit && args.length != 1) || (explicit && args.length != 2)) return List.of();
        String prefix = normalize(args[args.length - 1]);
        var options = new java.util.TreeSet<String>();
        if (!explicit) options.add("search");
        for (ShopSection section : catalog.sections()) {
            if (!allowed(player, section)) continue;
            if (!explicit) options.add(section.id());
            for (ShopItem item : section.items()) {
                if (!item.canBuy() && !item.canSell()) continue;
                options.add(item.id());
                options.add(section.id() + "/" + item.id());
            }
        }
        return options.stream().filter(option -> normalize(option).startsWith(prefix)).limit(100).toList();
    }

    private static boolean allowed(Player player, ShopSection section) {
        return player.hasPermission("mirashop.section.*") || player.hasPermission("mirashop.section." + section.id());
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT).replaceFirst("^minecraft:", "").replaceAll("\\s+", "_");
    }

    private record Match(ShopSection section, ShopItem item) {}

    private static String pretty(String input) {
        StringBuilder out = new StringBuilder();
        for (String part : input.toLowerCase(Locale.ROOT).split("_")) {
            if (part.isBlank()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }
}
