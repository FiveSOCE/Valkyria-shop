package com.mira.shop.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class ShopHolder implements InventoryHolder {
    public enum Type { MAIN, SECTION, TRANSACTION, SEARCH }
    private final Type type;
    private final String section;
    private final String item;
    private Inventory inventory;
    public record Result(String section, String item) {}
    private java.util.List<Result> results = java.util.List.of();
    private int page;
    public java.util.List<Result> results() { return results; }
    public int page() { return page; }
    public void search(java.util.List<Result> results, int page) {
        this.results = java.util.List.copyOf(results);
        this.page = page;
    }

    public ShopHolder(Type type, String section, String item) {
        this.type = type; this.section = section; this.item = item;
    }
    public Type type() { return type; }
    public String section() { return section; }
    public String item() { return item; }
    public void bind(Inventory inventory) { this.inventory = inventory; }
    @Override public Inventory getInventory() { return inventory; }
}
