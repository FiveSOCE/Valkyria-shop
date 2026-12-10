# ValkyriaShop

## Downloads and compatibility

| Server target | Java | Final JAR name | Download |
| --- | --- | --- | --- |
| **Paper 1.18.2** | 17 | `MiraShop_1.18.2.jar` | [Download 1.18.2 JAR](https://github.com/FiveSOCE/Valkyria-shop/releases/download/dev-1.18.2/MiraShop_1.18.2.jar) |
| **Paper 1.21.11–26.3** | Java 21 baseline; Paper 26.3 requires Java 25 | `ValkyriaShop_1.21.11-26.3.jar` | [Download modern ValkyriaShop JAR](https://github.com/FiveSOCE/Valkyria-shop/releases/download/valkyria-modern-1.21.11-26.3/ValkyriaShop_1.21.11-26.3.jar) |

**Build status:** Latest QOL source `d047dbe` passed [CI run 47661962654](https://github.com/FiveSOCE/Valkyria-shop/actions/runs/47661962654) and the modern JAR is published. Release asset SHA-256: `bfc06332285ff2629bacedde51edc34501caac2c7f8f84fb611a50f079cfc5ba`. In-game testing remains outstanding.

**Installation:** Back up plugin data, remove older JAR copies and install only the build matching your server. Never install both builds together.

[Legacy source](https://github.com/FiveSOCE/Valkyria-shop/tree/compat/1.18.2) · [Modern source](https://github.com/FiveSOCE/Valkyria-shop) · [All releases](https://github.com/FiveSOCE/Valkyria-shop/releases)

## Dependencies and installation

- **Required for functional economy:** Paper matching the JAR, the correct Java runtime, **Vault** and a working Vault-compatible economy provider.
- **Optional:** EssentialsX for worth value synchronisation, MiraSpawners for typed spawner items, MiraCosmetics for purchase/sale sounds.
- **MiraCore:** Not required. ValkyriaShop runs its own configuration and economy services.
- **Compatibility note:** Materials introduced after 1.18.2 must be handled as optional data, not required registry values, in the legacy edition.

## Permissions

| Permission | Default | Purpose |
| --- | --- | --- |
| `mirashop.use` | All | Open shop and search |
| `mirashop.buy` | All | Purchase items |
| `mirashop.sell` | All | Sell items |
| `mirashop.sellall` | All | Use `/sellall` |
| `mirashop.admin` | OP | Admin shop management and economy analytics |
| `mirashop.section.*` | All | Access the configured sections |

## How ValkyriaShop Works

ValkyriaShop stores permanent shop sections/items and their base buy/sell prices in its shop data. Players browse the GUI by section, search for items, buy items when `mirashop.buy` is allowed and sell items when `mirashop.sell` is allowed. Items can be configured as Buy Only, Sell Only or Buy & Sell. The transaction GUI uses a compact 3-row layout with the selected item centered at the top. Buy controls sit on the left as `Buy 64`, `Buy 10`, `Buy 1`, while sell controls sit on the right as `Sell 1`, `Sell 10`, `Sell 64`, keeping the 1-item options closest to the selected item. Expensive-purchase confirmation is still enforced where configured.

`/sellall` sells eligible items from the player's hand or inventory using ValkyriaShop's current matching/pricing rules. Typed MiraSpawners items retain their exact spawner identity instead of collapsing to generic vanilla spawner material pricing.

Temporary sale events apply runtime price modifiers without rewriting permanent values. A sale can target `all`, `section:<section>` or `item:<item>`, and can independently affect buy/sell pricing according to the configured sale parameters. ValkyriaShop also records transaction analytics, supports economy overview/statistics, spawner ROI information and CSV economy exports. Successful transactions can be consumed by other Mira economy modules.

## Quick item search (modern edition)

Use `/shop <item>` or `/shop search <item>` with item IDs, material names, custom display names, or partial names. A unique match opens the existing transaction menu; multiple matches open a 45-item paginated results inventory. Back returns to the previous results page. Existing section shortcuts such as `/shop spawners` remain available; use `/shop search spawner` to search items instead. For duplicate item IDs, use `/shop <section>/<item>`. Tab completion suggests accessible sections and item IDs. Search does not change catalog prices, sale modifiers or purchase confirmation.

## Commands

| Command | Permission | What it does |
| --- | --- | --- |
| `/shop` | `mirashop.use` | Opens the main ValkyriaShop GUI. |
| `/shop <section>` | `mirashop.use` + applicable `mirashop.section.*` access | Opens a specific shop section. |
| `/shop <item>` / `/shop search <item>` | `mirashop.use` + section access | Opens a unique item or paginated search results. |
| `/shop <section>/<item>` | `mirashop.use` + section access | Opens a matching item within the selected section. |
| `/sellall hand` | `mirashop.sellall` | Sells eligible items matching the item held in hand. |
| `/sellall inventory` | `mirashop.sellall` | Sells eligible sellable items from the player's inventory. |
| `/sellall <material>` | `mirashop.sellall` | Sells matching eligible material/items from inventory. |
| `/valkyriashop edit` | `mirashop.admin` | Opens/starts administrative shop editing. |
| `/valkyriashop reload` | `mirashop.admin` | Reloads ValkyriaShop configuration/shop data. |
| `/valkyriashop stats <24h|7d|all>` | `mirashop.admin` | Shows transaction/economy statistics for the selected period. |
| `/valkyriashop eco` | `mirashop.admin` | Shows the economy overview/analytics view. |
| `/valkyriashop export` | `mirashop.admin` | Exports economy/shop analytics to CSV. |
| `/valkyriashop setprice ...` | `mirashop.admin` | Administratively changes configured item pricing. |
| `/valkyriashop addhand ...` | `mirashop.admin` | Adds the item held by the administrator to shop configuration. |
| `/valkyriashop remove ...` | `mirashop.admin` | Removes a configured shop entry. |
| `/valkyriashop sale start <id> <buy%> <sell%> <minutes> <scope>` | `mirashop.admin` | Starts a temporary runtime sale event without changing permanent prices. |
| `/valkyriashop sale list` | `mirashop.admin` | Lists active sale events. |
| `/valkyriashop sale stop <id>` | `mirashop.admin` | Stops an active sale event. |

## Permissions

| Permission | Default | What it does |
| --- | --- | --- |
| `mirashop.use` | Everyone | Allows opening/searching ValkyriaShop. |
| `mirashop.buy` | Everyone | Allows purchasing shop items. |
| `mirashop.sell` | Everyone | Allows selling items through shop interfaces. |
| `mirashop.sellall` | Everyone | Allows `/sellall`. |
| `mirashop.admin` | OP | Allows shop editing, reloads, pricing, sales and analytics administration. |
| `mirashop.section.*` | Everyone | Wildcard/default access to shop sections; section-specific nodes can be used to restrict individual sections. |

## MiraCosmetics Audio Integration (0.1.11)

MiraCosmetics audio hooks cover successful purchases, sales and bulk inventory sales. One completed transaction emits one audio event.


## Factions Economy Overhaul (0.1.14)

The default catalog is now tuned around a competitive Factions economy rather than generic survival pricing.

Main storefront sections:
- Blocks
- Farming
- Food
- Ores & Wealth
- Mob Drops
- Redstone
- Raiding
- Utility
- Decoration
- Spawners

The main GUI was expanded to a 5-row storefront with category item counts, a cleaner dark presentation, a balance panel, and sale status.

Staple Factions farms are intentionally viable while still staying below high-end grinder/mining income. High-value mining assets such as Diamond and Netherite retain stronger sell ratios. PvP, raiding, crafted utility and convenience items are predominantly buy-only to prevent crafting arbitrage.

Default spawners now range from Chicken at $25,000 through Iron Golem at $2,500,000, with Creeper, Slime, Blaze, Enderman, Witch and Guardian tiers included.


### Existing installs

v0.1.16 includes a one-time catalog migration. Existing `plugins/MiraShop/shops.yml` files receive the new built-in Factions sections, prices, and spawner tiers automatically on first startup. Unrelated custom sections are preserved.


## Factions Fine Tune (0.1.16)

The storefront was simplified back toward the original ValkyriaShop layout. The active built-in sections are Blocks, Farming, Food, Ores & Wealth, Mob Drops, Redstone, Raiding, Utility, Decoration and Spawners.

Staple automated farms now have meaningful sell values. A full 36-slot inventory of Cactus is worth about $16,128 and Sugar Cane about $18,432 at default pricing.

ValkyriaShop also refuses to load materials disabled by MiraCombat, including Mace, Shield, Wind Charge, Respawn Anchor, End Crystal, Totem of Undying, Heavy Core, Breeze Rod, Trial Keys, Bundle, Recovery Compass and related restricted combat items. Shulker shells and all Shulker Box variants are also excluded from the shop.

Useful Nether and End materials were folded into the existing logical sections instead of getting their own category.

## Rebrand compatibility

The old `/mshop` and `/mirashop` aliases, `mirashop.*` permissions and Java pricing APIs remain supported. New `valkyriashop.*` permission aliases grant the corresponding legacy nodes. Existing `plugins/MiraShop/` data is copied without overwriting existing destination files. Back up before migration; do not install both plugin identities.

## Farm Outpost integration
When ValkyriaOutposts is installed, crop sales receive the owning faction's `crop_sell` multiplier in shop transactions and previews. Applies to wheat, carrots, potatoes, beetroot, nether wart and cocoa beans, not custom templates or unrelated items. Buyable crops are capped at the current purchase price to avoid direct buy/sell arbitrage.
