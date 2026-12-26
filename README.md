<p align="center"><img src="src/main/resources/logo.png" alt="AE2 Apotheotic Automation" width="420"></p>

# AE2 Apotheotic Automation

An addon for **Applied Energistics 2** that connects AE2 autocrafting directly to **Apotheosis** and **Apothic Enchanting** mechanics:

* **Gem Case:** Automates gem purity upgrading (2 gems + materials → 1 gem of the next purity tier) and crushing gems into gem dust.
* **Raven's Enchanting Table:** Automates infusion crafting (special items such as custom bookshelves or Infused Dragon's Breath). Standard item enchantments are **not** automated by this addon.

---

## Requirements & Compatibility

* **Environment:** Minecraft 26.1.2, NeoForge 26.1.2.x
* **Required Dependencies:**
  * **Applied Energistics 2** (`26.1.13-beta+`)
  * **Apotheosis** (`9.1.0+`)
  * **Apothic Enchanting** (`2.1.0+`)
  * **Apothic Attributes** (`3.1.0+`)
  * **Placebo** (`10.0.2+`)
  * **GuideME** (`26.1.15-beta+`)
* **Optional Integrations:**
  * **JEI** (`29.5.0.26+`) — recipe transfer buttons for Gem Cutting and Table Infusion recipes.
  * **Jade** (`26.0.0+`) — in-world provider and encoder tooltips.
  * **Just Dire Things** (supported for adjacent liquid experience storage via the Experience Holder)



---

## Blocks & Devices

| Block | Visual Style | Capacity | Purpose |
| :--- | :--- | :--- | :--- |
| **Apotheotic Pattern Encoder** | Light AE2 panels, a recessed violet display and a pattern slot | 1 sample, 1 blank pattern stack, 1 output | Encodes upgrades, crushing and infusion recipes |
| **Apotheotic Gem Pattern Provider** | Teal and gold gem emblem with side windows | 5 upgrade steps and 1 dust slot per gem, plus 27 bulk slots | Upgrades gems in an adjacent Gem Case and crushes gems internally |
| **Apotheotic Infusion Pattern Provider** | Amethyst emblem with animated green XP windows | 9 patterns in one row | Crafts infusion items at an adjacent enchanting table |

Pattern Providers act as full ME network nodes:
* Require 1 ME channel.
* Can be connected by cable or placed against dense/normal cables and other ME blocks on any side.
* Pattern slots are directly visible and accessible through the **ME Pattern Access Terminal**.
* Addon patterns function exclusively in their designated providers (standard AE2 ME Pattern Providers will ignore them).

---

## In-Game Guidebook (GuideME)

The addon includes comprehensive in-game documentation powered by **GuideME**:
* Open the **AE2 Guide** item (`ae2:guide`) to access the dedicated **"Apotheotic Automation"** chapter with live 3D block models, setup illustrations, and recipes.
* Click **`?`** on the right of any machine screen to open its guide page.
* Hover over any block or pattern card in your inventory, JEI, REI, or EMI and press the Guide key (**`G`**) to jump directly to its guide page.
* Fully localized in both **English** and **Russian**.

---

## Pattern Encoder

Use the three tabs on the right of the **Apotheotic Pattern Encoder** to switch between upgrades, crushing and infusion. The preview shows the ingredients and output for the selected recipe.
* **Sample Slot** (top-left): Place a gem or infusion base item.
* **AE2 Blank Patterns Slot** (bottom-left): Supplies blank patterns.
* **Encoded Pattern Output Slot** (bottom-right): Holds the encoded output card. Take the finished pattern out before encoding another one.
* **Encode Button**: Encodes one blank pattern into the output slot. It never overwrites a pattern that is already there.

### 1. Gem Upgrading (Gem Case)
1. Place a gem in the sample slot. Click a numbered button to select its starting purity. Hover over a number to see the purity name.
2. If the cutting recipe has multiple material choices (e.g. 3 Arcane Shards **or** 1 Tattered Cloth), use the selector buttons below the materials to choose your variant.
3. Click **Encode** to write a pattern: `2x Gem + Materials → 1x Next Purity Gem`.
4. **Shift + Encode:** Automatically generates the entire upgrade chain up to **Perfect** purity (consuming one blank pattern per step and sending the resulting patterns straight to your inventory). When the full chain is placed into a Gem Pattern Provider, the ME network can calculate the exact amounts of Cracked gems, dust, and materials needed to craft a Perfect gem on demand.

The Gem Pattern Provider automatically places the two gems and materials directly into the adjacent Gem Case, executes the native upgrade operation, extracts the upgraded gem, and deposits it into the ME network.

### Categorized Gem Pattern Provider Interface
The **Gem Pattern Provider** remembers the last selected gem.
* Search by gem name or ID. Press **Enter** to select the first match or right-click to clear the field. Use the eye tab to show only gems with installed patterns. Bulk Crushing stays available at the start of the grid.
* **Tier Slots (I to V + Dust):**
  * Tiers I–V accept the matching upgrade step for the selected gem. A lock marks steps below the gem's minimum purity.
  * Dust slot: crushing exactly this gem.
* **Bulk Crushing:** 27 slots for any crushing pattern.
* **Smart Auto-Routing:** Shift-clicking a pattern in your inventory puts it into its slot and opens that category.
* Patterns are stored by gem id, so adding/removing gems never moves them. Old saves are sorted in automatically.
* The Gem Pattern Provider is also shown in the **ME Pattern Access Terminal**; its categorized slots are exposed as one composite inventory, so patterns can be viewed and managed from there too.

The **This gem** and **Purity** filters use the selected purity to determine how much gem dust each gem produces.
Crushes gems into gem dust. Autocrafting guarantees the minimum threshold matching native Apotheosis salvaging recipes:
* **Cracked:** 1 Gem Dust
* **Chipped:** 1 Gem Dust
* **Flawed:** 2 Gem Dust
* **Normal:** 3 Gem Dust
* **Flawless:** 4 Gem Dust
* **Perfect:** 5 Gem Dust

Select a filter below the recipe preview.
* **This gem** matches the sampled gem type at the selected purity.
* **Purity** accepts any gem of the selected purity.
* **Any gem** accepts any type and purity. Even a Perfect gem yields just one dust in this mode.

Crushing is performed internally by the Gem Pattern Provider — a Gem Case is not required for crushing operations.

### 3. Infusion (Raven's Enchanting Table)
1. Place the item to be infused (e.g. Dragon's Breath, Bookshelf) into the sample slot.
2. Select the target recipe with the navigation buttons if multiple recipes exist.
3. Click a stat bar or use `-` and `+` to adjust **Eterna**, **Quanta** and **Arcana**. Hold **Shift** to change a value by 10. Hover over a bar to see the recipe limits.
4. Click **Auto** to automatically populate the exact minimum requirements for the recipe.
5. Click **Encode** to write the pattern: `Item + 3x Lapis Lazuli → Result`.

* **With Raven's Enchanting Table:** The provider applies the exact stat values stored inside the encoded pattern.
* **With Standard Apothic Enchanting Tables:** Stats are determined by bookshelves surrounding the table. The crafting job executes only if surrounding shelves meet or exceed the required stats.

#### Experience Handling
The experience cost matches table enchanting (`level = max(ceil(recipe Eterna), 3)`). XP is consumed automatically in this strict order:
1. **ME Network Storage (Primary):** Pulls liquid experience directly from connected ME storage (`c:experience` / `neoforge:experience`) using ME network energy and storage services.
2. **Internal XP Buffer:** Provider buffer (configurable capacity, default 1,000,000 pts). Manageable via GUI buttons (**"+1 lvl"**, **"+All"**, **"Take"**) or piped in via fluid pipes.
3. **Adjacent Fluid Tanks:** External tanks holding liquid experience (20 mB = 1 XP point) — such as the **Experience Holder** from **Just Dire Things**.

---

## Crafting Recipes

* **Apotheotic Pattern Encoder:** 1x AE2 Blank Pattern, 2x Gem Dust, 1x Crafting Table, 1x Engineering Processor.
* **Apotheotic Gem Pattern Provider:** 1x ME Pattern Provider, 1x Anvil, 2x Gem Dust, 1x Logic Processor.
* **Apotheotic Infusion Pattern Provider:** 1x ME Pattern Provider, 1x Enchanting Table, 2x Lapis Lazuli Blocks, 1x Engineering Processor.

---

## Configuration (`serverconfig/ae2apotheotic-server.toml`)

* `infusion.requiresExperience`: Whether infusion requires XP (default: `true`).
* `infusion.experienceMultiplier`: Multiplier applied to the XP cost (default: `1.0`).
* `infusion.bufferCapacity`: Capacity of the internal XP buffer in points (default: `1000000`).

---

## Building

### Quick Build (No Gradle Required)
Using Git Bash and Prism Launcher dependencies:
```bash
./build-local.sh
```
Builds `build/libs/ae2apotheotic-2.3.1.jar` using JDK 25 and the local NeoForge/Minecraft libraries. If the test client's `mods` directory exists, the script replaces its copy of this mod.

### Gradle Build
Standard ModDevGradle configuration is included in `build.gradle` and `settings.gradle`.
