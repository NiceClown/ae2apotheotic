---
navigation:
  parent: ae2apotheotic/index.md
  title: Pattern Encoder
  icon: ae2apotheotic:pattern_encoder
  position: 10
categories:
- machines
item_ids:
- ae2apotheotic:pattern_encoder
---

# Apotheotic Pattern Encoder

<Row gap="20">
  <BlockImage id="ae2apotheotic:pattern_encoder" scale="8" />
</Row>

The <ItemLink id="ae2apotheotic:pattern_encoder" /> is the central planning and encoding terminal for all Apotheosis autocrafting operations. Standard AE2 pattern encoding terminals cannot handle gem cutting recipes, purity progression, or enchanting table stat requirements. The Apotheotic Pattern Encoder solves this by generating specialized pattern cards understood by our Pattern Providers.

<br clear="all" />

## Interface Layout

Switch modes with the tabs on the right. A blue highlight marks the current choice.

1. Select **Upgrade**, **Crush** or **Infusion**. The **?** tab opens this page.
2. Place a gem or an infusion ingredient in the sample slot at the top left.
3. Put blank AE2 patterns in the slot to the left of **Encode**.
4. Pick the starting purity, material options or table stats. Check the preview and the message above **Encode**.
5. Click **Encode** and take the finished pattern from the slot on the right. A pattern already in that slot stays there until you remove it.

<br clear="all" />

![Pattern Encoder in Action](assets/encoder_setup.png)

<br clear="all" />

## Mode 1: Gem Upgrades (Gem Case)

This mode encodes recipes for upgrading gem purity through an adjacent Gem Case (`2x Gems + Materials → 1x Next Purity Gem`).

1. Insert any gem into the sample slot. The starting purity tier defaults to the sample gem's purity.
2. Click a numbered button to select the starting purity. Hover over the button for its name. The arrow below the buttons shows the upgrade.
3. If an Apotheosis cutting recipe provides multiple material options (for example, *3 Arcane Shards* **or** *1 Tattered Cloth*), choose your preferred variant using the arrow buttons below the material slots.
4. Click **Encode** to write an <ItemLink id="ae2apotheotic:gem_upgrade_pattern" />.

### Encoding a chain

Hold **Shift** and click **Encode** to write successive upgrades from the selected purity to **Perfect**.
* Each step uses one blank pattern in survival mode. If there are fewer blanks than steps, the encoder stops when it runs out. The patterns go to your inventory.
* When all 5 patterns of the chain are placed into an <ItemLink id="ae2apotheotic:gem_pattern_provider" />, the ME network can calculate the exact amounts of Cracked gems, dust, and materials needed to craft a Perfect gem on demand.

<br clear="all" />

## Mode 2: Gem Crushing (Gem Dust)

The **This gem** and **Purity** filters set the dust yield according to the selected purity.

* **Cracked:** 1 Gem Dust
* **Chipped:** 1 Gem Dust
* **Flawed:** 2 Gem Dust
* **Normal:** 3 Gem Dust
* **Flawless:** 4 Gem Dust
* **Perfect:** 5 Gem Dust

### Filter Options

Choose one of the three buttons below the recipe preview.
* **This gem** matches the sample's gem type at the selected purity.
* **Purity** accepts any gem at the selected purity.
* **Any gem** accepts every type and purity for a fixed yield of one dust. Keep rare gems out of the network when using this mode.

Click **Encode** to produce an <ItemLink id="ae2apotheotic:gem_crush_pattern" />.

<br clear="all" />

## Mode 3: Table Infusion

This mode automates enchanting table infusion recipes (e.g. Infused Dragon's Breath, special bookshelves):

1. Place the item to be infused into the sample slot.
2. If multiple infusion recipes exist, select the target recipe using the top navigation arrows.
3. Configure the required enchanting stats:
   * **Eterna** (max power level)
   * **Quanta** (variance)
   * **Arcana** (rarity)
   * Click a bar to set its value. Use `-` and `+` for single steps, or hold **Shift** for steps of 10. Hover over a bar to see the allowed range.
4. Click **Auto** to fill in the recipe's minimum stats.
5. Check the XP cost and the recipe status above **Encode**.
6. Click **Encode** to write an <ItemLink id="ae2apotheotic:infusion_pattern" /> (`Item + 3x Lapis Lazuli + XP → Result`).

<br clear="all" />

## Crafting Recipe

<RecipeFor id="ae2apotheotic:pattern_encoder" />
