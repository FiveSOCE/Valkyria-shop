package com.mira.shop.command;

import com.mira.shop.MiraShopPlugin;
import com.mira.shop.gui.ShopGuiService;
import com.mira.shop.model.ShopItem;
import com.mira.shop.model.ShopSection;
import com.mira.shop.service.ShopCatalog;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ShopCommand implements CommandExecutor {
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
        List<Match> exact = new ArrayList<>(), partial = new ArrayList<>();
        for (ShopSection section : catalog.sections()) {
            if (!allowed(player, section) || !sectionFilter.isEmpty() && !section.id().equalsIgnoreCase(sectionFilter)) continue;
            for (ShopItem item : section.items()) {
                if (!item.canBuy() && !item.canSell()) continue;
                String id = normalize(item.id()), material = normalize(item.material().name());
                if (id.equals(query) || sectionFilter.isEmpty() && material.equals(query)) exact.add(new Match(section, item));
                else if (id.contains(query) || material.contains(query)) partial.add(new Match(section, item));
            }
        }
        List<Match> matches = exact.isEmpty() ? partial : exact;
        if (matches.size() == 1) {
            Match match = matches.getFirst();
            gui.openTransaction(player, match.section().id(), match.item());
            return true;
        }
        if (!explicit && exact.isEmpty() && args.length == 1) {
            ShopSection section = catalog.section(args[0]).orElse(null);
            if (section != null && allowed(player, section)) { gui.openSection(player, section); return true; }
        }
        if (matches.isEmpty()) plugin.msg(player, "&cNo accessible shop items matched &f" + query.replace('_', ' ') + "&c.");
        else {
            plugin.msg(player, "&dShop Search &7- &f" + matches.size() + " matches");
            for (Match match : matches.stream().limit(28).toList()) {
                String id = match.item().id();
                String commandText = "/shop " + match.section().id() + "/" + id;
                player.sendMessage(net.kyori.adventure.text.Component.text(pretty(id) + " [" + match.section().id() + "]")
                    .clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand(commandText)));
            }
            if (matches.size() > 28) plugin.msg(player, "&7Refine your search to see more items.");
        }
        return true;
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
