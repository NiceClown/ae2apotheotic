# Changelog

All notable changes to **AE2 Apotheotic Automation** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [2.3.1] - 2026-12-26

### Changed
* All three machine screens now use AE2's own window textures, controls and inventory spacing. The largest screen is 195 × 238 GUI pixels.
* The Pattern Encoder has right-hand mode tabs, numbered purity buttons and a separate recipe preview. The selected purity and crushing filter stay highlighted. Infusion bars show the recipe range and the player's Eterna limit.
* The Gem Pattern Provider keeps its 9 × 3 gem grid, five upgrade slots and one dust slot per gem, plus 27 bulk crushing slots. Press Enter to select the first search result or right-click to clear the search. The eye tab filters gems with installed patterns.
* The Infusion Pattern Provider places all nine patterns in one row above a horizontal XP gauge. The screen shows the stored amount, capacity and external XP separately.
* The three blocks use AE2's machine casing textures around recessed displays. The encoder has a violet panel, the gem provider has a teal and gold emblem, and the infusion provider has an amethyst panel with green XP windows. Powered providers retain their animations.
* Updated the English and Russian guides, tooltips and in-game setup screenshots.

### Fixed
* Machine screens and their guide tabs fit within a 320 × 240 GUI area. Long gem names wrap onto a second line. Text that still exceeds the available space keeps the normal font size and shows the full message on hover.
* Gem tier tooltips use Apotheosis's localized purity names. The crushing filters explain which gems they accept and warn that **Any gem** always yields one dust.
* Removed the success flash that could appear before the server processed an encoding request.

Existing worlds and encoded patterns keep their slot order, storage format and crafting rules.

---

## [2.3.0] - 2026-11-29

### Changed
* **Native AE2 Steel × Apotheotic Arcane Block Redesign:**
  * Replaced all legacy 32×32 block textures with crisp, hand-crafted 16×16 pixel-art textures generated reproducibly via `art/GenArt.java` (Arcane Fluix for Pattern Encoder, Certus Teal & Antique Gold for Gem Pattern Provider, Amethyst & Liquid XP Emerald for Infusion Pattern Provider).
  * Upgraded all three machines to 3D multi-element recessed block models with emissive fullbright active elements and 4-frame animated shimmer textures (including rising liquid XP bubbles in the Infusion Pattern Provider's side glass tank windows).
  * Added horizontal `FACING` placement (with wrench rotation/mirror support) to all three blocks and `ONLINE` ME network blockstate sync to both Pattern Providers (distinct unlit offline vs glowing online models).
* **Refined Pattern Sprites, Logo & Icon:**
  * Redesigned the three encoded pattern item sprites (`gem_upgrade_pattern`, `gem_crush_pattern`, `infusion_pattern`) to preserve AE2's silver-steel blank pattern frame while giving each type a distinct glowing screen and centered emblem.
  * Regenerated the mod logo (`logo.png`) and CurseForge project icon (`art/curseforge_icon.png`) from the new 16×16 active block textures.
* **Cohesive AE2 Steel × Arcane GUI Overhaul:**
  * Unified all three machine screens under a cool silver-steel AE2 window frame with notched corners, dark slate display insets, unified beveled buttons, procedural pixel icons, and an external top-right `?` GuideME side tab.
  * **Infusion Pattern Provider:** Redesigned with a dark slate status card (ME online/offline LED, real Enchanting Table / Raven's Enchanting Table icon indicator, pattern count) and a vertical glass emerald **Liquid XP Tank** gauge with capacity sync and detailed hover tooltip.
  * **Pattern Encoder:** Added faint ghost item hints in empty Sample, Blank Pattern, and Output slots; seamless Fluix mode tabs; faceted Purity chips; Eterna/Quanta/Arcana stat bars with pixel emblems, target range ticks, and player max Eterna cap marker; and a Shift-Chain gold highlight + confirmation flash on the Encode button.
  * **Gem Pattern Provider:** Replaced letter status boxes with crisp AE2-style pixel icon badges, moved category fill indicators off gem icons for unobstructed readability, framed the 6 tier slots in a recessed sub-panel with a delineated Crush section, and refined search empty-state behavior.
* **Refreshed GuideME Screenshots:**
  * Updated `GuideScreenshotCapture` to build powered server-side AE2 setups facing the camera and recaptured all 6 GuideME setup screenshots (`en_us` and `ru_ru`) showing the new online 3D blocks.

### Added
* **Throttled In-World Craft Particles:**
  * Providers now emit subtle, throttled server-side particles when autocrafting executes (sharing the 10-tick sound throttle): Certus/Gold sparkles between the Gem Pattern Provider and Gem Case on upgrade, dust/crit sparks on gem crushing, and enchanting glyphs + XP sparkles between the Infusion Pattern Provider and Enchanting Table.

---

## [2.2.0] - 2026-11-09

### Added
* **JEI Recipe Transfer Integration (`@JeiPlugin`):**
  * Clicking the `+` button in JEI for **Gem Cutting / Purity Upgrade** and **Table Infusion** recipes now instantly configures the Pattern Encoder!
  * Automatically sets the encoder mode, transfers the input sample, selects target purity, and configures exact required Eterna, Quanta, and Arcana stats.
  * Supported by a server-authoritative network payload (`TransferRecipePayload`): the server validates the sample, resolves the clicked infusion recipe itself and never trusts client-supplied items.
* **Jade / Waila In-World HUD Tooltips (`@WailaPlugin`):**
  * **Gem Pattern Provider:** displays ME Network online/offline status, adjacent Gem Case detection, total active patterns count, and active problem warnings.
  * **Infusion Pattern Provider:** displays ME Network status, connected Enchanting Table type (Standard vs Raven Enchanting Table), internal stored XP (pts) and available network XP (mB), active patterns, and problem warnings.
  * **Pattern Encoder:** displays current mode (Upgrade, Crushing, Infusion) and current sample item name.
* **ME Pattern Access Terminal Integration:**
  * Re-enabled full visibility in the ME Pattern Access Terminal (`isVisibleInTerminal() = true`).
  * Added a virtual `CompositeTerminalInventory` combining all 27 Bulk Crushing slots with all categorized gem purity tier slots. Patterns can be viewed, added, and extracted directly from the Pattern Access Terminal with automatic categorization routing.
* **Automated GameTest Runner (`AE2ApotheoticTestRunner`):**
  * Automated in-game test runner executed via `/ae2apotheotic test` or automatically with `-Dae2apotheotic.runTests=true`.
  * Fully verifies pattern encoding/decoding, composite terminal inventories, XP math conversion, Jade data serialization, and in-world machine adjacency.
  * Extended with live in-world server-thread execution: gem purity upgrade transactions, safe rollback verification, real gem crushing with purity-scaled yield, liquid XP table infusion crafting, blank pattern programming, and client-server recipe transfer payloads.
* **Multiplayer & LAN Socket Network Verification:**
  * Added automated dual-process integration testing with integrated LAN server publishing and remote Netty TCP client connection.
  * Verified client-to-server custom payload dispatch over real TCP socket with 100% test pass rate.

### Fixed
* **Recipe Transfer Security & Correctness:**
  * `TransferRecipePayload` is now server-authoritative: the sample must be valid for the current encoder slot/mode and, outside creative mode, must exist in the player's inventory (one item is consumed). The previous sample is returned to the player instead of being lost.
  * The client can no longer inject arbitrary items into the encoder, and mode, purity and stat values are clamped server-side.
  * Infusion recipe selection is resolved on the server from the clicked result and minimum stat values, so the encoder always picks the recipe the player clicked.
  * JEI transfer now reports a clear error when the sample is missing or not owned, and rejects `BasicGemCuttingRecipe` (only purity upgrades are encodable).
* **Encoder Output Safety:**
  * The Encode button now requires an empty output slot and a blank pattern; it never overwrites a pattern that is already in the output slot.
  * The status bar explains when the output slot has to be emptied first.
* **Gem Pattern Provider:**
  * Crushing now uses the yield encoded in the pattern, fixing over-yield for `Any — <Purity>` and `Any gem` patterns.
  * Inputs with mixed materials in a single slot are rejected instead of being silently merged.
  * Gem category list is cached, and the provider's AE2 node flags are reset when the block is removed or its chunk unloads.
* **Pattern Validation:**
  * Decoded gem upgrade patterns must produce the next purity of the same gem; exact crushing patterns must match their encoded purity; infusion patterns reject non-positive output counts and out-of-range stats; pattern inputs require a positive multiplier.
* **Localization & Documentation:**
  * All Jade tooltips are localized in English and Russian, including problem states, encoder mode/sample and XP values.
  * The guide and README now correctly state that the Gem Pattern Provider **is** visible in the ME Pattern Access Terminal, that the encoder never overwrites output patterns, and that the default XP buffer is 1,000,000 points.
* **Build & Repository Hygiene:**
  * Added missing `placebo`, `apothic_attributes`, `guideme`, `jei` and `jade` dependency declarations to `neoforge.mods.toml`.
  * Added the MIT `LICENSE` file and removed the stale duplicate `alpha/` source tree and old guide tree from version control.
  * Test runner no longer hardcodes a machine-specific multiplayer directory.
* **Gem Case Transaction Safety & Rollback:**
  * Tracked exact slot indices and amounts during upgrade material insertion into adjacent Gem Cases.
  * If a recipe upgrade fails, rollback now extracts only the exact items and slots inserted during that craft, completely protecting any pre-existing player items in the Gem Case from being altered or extracted.
  * Added multi-item capacity tracking to prevent uncommitted transaction collisions.
* **GuideME MDX Parsing & Navigation:**
  * Fixed unescaped `<Purity>` and `<Чистота>` tags causing MDX parser exceptions in `patterns.md` and `pattern_encoder.md`.
  * Fixed cyclic root navigation reference and parent references in `ae2apotheotic:guide`.

---

## [2.1.1] - 2026-10-28

### Changed
* **New encoded pattern sprites** in the shape of the AE2 patterns, but with a strong color per type so they are easy to tell apart: sapphire with a gold up-arrow (Gem Upgrade), amber with a shatter mark (Gem Crushing), magenta with an enchanting ring and an XP core (Infusion).

### Added
* **Mod logo**: the three Apotheotic blocks in inventory-style isometry with patterns and gems, and a vanilla Minecraft style stone title. Shown in the NeoForge mods list and the README.
* `art/GenArt.java` regenerates the pattern sprites and the logo.

---

## [2.1.0] - 2026-10-20

### Changed
* **Gem Pattern Provider rebuilt:**
  * Patterns are now stored by **gem id** instead of the position of the gem in the sorted gem list. Adding or removing gems (datapacks, addons) no longer moves patterns into wrong categories, and there is no limit of 63 gems any more.
  * New GUI: search box, "All / In use" filter, scrollable 9×3 gem grid with fill bars, ghost previews in empty tier slots, crossed-out tiers below a gem's minimum purity, compact status indicators.
  * **Bulk Crushing** category now has **27** slots (was 6) for any crushing pattern; each gem keeps its own Dust slot for "this gem" crushing patterns.
  * The provider is no longer listed in the ME Pattern Access Terminal (its patterns are sorted by gem); the block tooltip and the GUI explain this.
  * Old saves are migrated automatically on the first tick (patterns that do not fit anywhere are dropped next to the block).
* **Pattern Encoder GUI redesigned:** icon tabs, a dark terminal-style display, clickable purity chips, `input + A + B ⇒ result` recipe line, segmented crushing-mode selector, Eterna / Quanta / Arcana bars with the accepted range highlighted (click the bar to set a value), colored status bar.
* Long texts in all GUIs are shrunk to fit and long tooltips are word-wrapped.

### Fixed
* Infusion Pattern Provider could lose experience taken from the ME network when the adjacent tanks could not cover the rest of the cost. Network experience now goes through the internal buffer first.
* The guide screenshot tool (`/ae2apotheotic capture`, which edits the world and clears the inventory) was active for every player. It is now only enabled with `-Dae2apotheotic.devTools=true`.

---

## [2.0.0] - 2026-10-18

### Added
* **Integrated GuideME In-Game Guidebook:**
  * Added complete, comprehensive in-game guidebook documentation powered by **GuideME** (the official AE2 guidebook engine).
  * Seamlessly integrated into the AE2 Guidebook (`ae2:guide`) with a dedicated top-level **"Apotheotic Automation"** chapter and cross-listings in the standard **Machines** category.
  * **Full English and Russian Localizations:** Every guide page is natively available in both English (`en_us`) and Russian (`ru_ru`), dynamically selected according to player language settings.
  * **Interactive 3D Block Models & Visual Illustrations:**
    * Live interactive 3D block model previews rendered on each page (`<BlockImage ... />`).
    * Clear isometric 3D render illustrations showing proper block placement, machine adjacencies, ME cable hookups, and automation pipelines.
    * Full crafting recipe previews (`<RecipeFor ... />`) and item tag links (`<ItemLink ... />`, `<ItemImage ... />`).
  * **Dedicated In-Game Guide Pages:**
    * **Overview (`index.md`):** Architecture, features, and quick navigation.
    * **Apotheotic Pattern Encoder (`pattern_encoder.md`):** Complete walkthrough of all 3 encoding modes (Gem Upgrades, Gem Crushing, Table Infusion), Shift+Encode chain generation, and infusion stat calculator.
    * **Apotheotic Gem Pattern Provider (`gem_pattern_provider.md`):** Physical setup with the Gem Case, the new categorized UI, purity tier slots, Category 0, and smart shift-click routing.
    * **Apotheotic Infusion Pattern Provider (`infusion_pattern_provider.md`):** Setup with Raven's vs standard tables, 3-tier liquid XP extraction priority (ME Network fluid storage -> Internal buffer -> Adjacent tanks), and atomic transactions.
    * **Specialized Patterns (`patterns.md`):** Deep dive into the three pattern cards, data payloads, clearing, and reuse.
  * **Interactive `?` Help Buttons in GUIs:**
    * Added a dedicated `?` button to the top-right corner of all machine screens (Encoder and Providers).
    * Clicking `?` opens the exact GuideME manual page for that machine directly.
    * Pressing the GuideME hotkey (`G`) while hovering over any block or pattern in inventories or JEI/REI immediately navigates to its guide page.

### Fixed
* **GuideME Image Format & Real In-Game Visuals:**
  * Fixed guide illustrations displaying as purple/black missing-texture placeholders caused by JPEG format incompatibility in Minecraft/NeoForge's `NativeImage` loader (which strictly requires PNG).
  * Replaced all conceptual art with real, authentic in-game screenshots captured via an automated test client run showing actual blocks, cables, tables, and lighting in working functional configurations.
  * Optimized all screenshot assets to lightweight high-resolution PNGs (~130–190 KB each), significantly reducing the compiled JAR file size while preserving crystal-clear pixel art quality.

---

## [1.2.0] - 2026-10-18

### Added
* **Categorized Gem Pattern Provider Interface:**
  * Replaced the flat pattern grid with an interactive categorized architecture organized by gem type.
  * **Top Gem Selector Strip:** Paginated scrollable strip displaying 8 gem icons per page with navigation arrows (`<`, `>`), page counter, and active gem highlight with progress indicator badges.
  * **Selected Gem Category View:** Dedicated header showing the current gem's icon, localized name, installed tier count, and prev/next cycling arrows.
  * **Purity Tier Slots (I to V + Dust):**
    * Tier I: Cracked → Chipped
    * Tier II: Chipped → Flawed
    * Tier III: Flawed → Normal
    * Tier IV: Normal → Flawless
    * Tier V: Flawless → Perfect
    * Tier VI (Dust): Dedicated slot for crushing this specific gem into Gem Dust.
  * **General Crushing Category:** Dedicated category 0 for general or purity-based gem crushing patterns.
  * **Slot-Level Validation:** Enforces strict pattern placement matching category gem and upgrade purity, both via GUI interactions and the ME Pattern Access Terminal.
  * **Smart Pattern Auto-Routing (Shift-Click):** Shift-clicking any encoded pattern from the player inventory automatically inspects its gem and tier, routes it into the exact designated slot, and instantly switches the category view to that gem.
* **Direct ME Network Experience (XP) Pulling for Infusion Provider:**
  * The **Apotheotic Infusion Pattern Provider** now prioritizes extracting liquid experience (`c:experience` / `neoforge:experience`) directly from the connected ME network's fluid storage first.
  * Strict 3-tier priority execution:
    1. **ME Network Storage (Primary):** Extracted directly using ME grid power and storage services.
    2. **Internal XP Buffer:** Fallback to the provider's internal buffer.
    3. **Adjacent Fluid Tanks:** Fallback to physical tanks (e.g. Just Dire Things Experience Holder) in an atomic transaction with zero XP leakage.
  * GUI status label and tooltips updated to display external XP (`XP external: %s`) and explain the network-first extraction priority.

---

## [1.1.0] - 2026-10-16

### Added
* **AE2-Style Industrial Block Textures & Concept Arts:**
  * Redesigned all machine textures to adhere strictly to the classic Applied Energistics 2 industrial aesthetic:
    * Standard brushed slate-steel chassis (`#4E5462`), authentic AE2 beveled metallic borders, and riveted corner chamfers.
    * **Apotheotic Pattern Encoder:** High-contrast cyan ME CRT terminal display, 3x3 pattern matrix, bottom pattern card slot with glowing insertion guide, and protected side Fluix cooling tubes with violet illumination.
    * **Apotheotic Gem Pattern Provider:** Standard AE2 machine casing, 5x5 glowing cyan ME pattern matrix, and 4 corner brass brackets with inlaid Apotheosis gems (ruby, sapphire, emerald, amethyst).
    * **Apotheotic Infusion Pattern Provider:** Standard AE2 3x3 glowing cyan pattern aperture, subtle violet runic inlays on steel bevels, and an inset vertical glass containment cylinder displaying luminous liquid experience (Liquid XP).
  * Distinctive item sprites for pattern cards:
    * `Encoded Gem Upgrade Pattern`: AE2 data card with circuit traces, sapphire gem, and golden purity upgrade chevrons (`>>`).
    * `Encoded Gem Crushing Pattern`: Titanium card chassis with a shattering crystal and rainbow Gem Dust sparkles.
    * `Encoded Infusion Pattern`: Purpur tech card with glowing magenta enchanting seal and luminous liquid XP essence droplet.
* **Expanded Gem Provider Capacity (27 Slots):**
  * Increased pattern storage in the **Gem Pattern Provider** from 9 to **27 slots** (arranged in a standard 9x3 inventory grid).
  * Fully integrated with ME Pattern Access Terminal, block drops, and NBT serialization.
* **Guaranteed Minimum Threshold for Gem Crushing:**
  * Automated crushing through the ME network now yields the guaranteed minimum threshold matching `min_count` from Apotheosis salvaging recipes (`apotheosis:salvaging/gem_dust`), ensuring autocrafting is never more profitable than manual salvaging at the Salvaging Table:
    * **Cracked:** 1 Gem Dust
    * **Chipped:** 1 Gem Dust
    * **Flawed:** 2 Gem Dust
    * **Normal:** 3 Gem Dust
    * **Flawless:** 4 Gem Dust
    * **Perfect:** 5 Gem Dust
  * Autocrafting patterns (`GemCrushPattern`), `GemProviderBlockEntity`, and `EncoderLogic` preview reflect and output these exact values.
  * Preview ratio text dynamically updates (`1 gem = 4 dust`).

### Fixed & Improved
* **Widened 210px Pattern Encoder Window & Restored Arrow:**
  * Widened the encoder interface from 176px to **210px** to provide ample horizontal space for long localized names and multi-step craft displays without text clipping.
  * Restored the full purity upgrade transition text with arrow: **`from → to`** (e.g. `Flawless → Perfect`), centered cleanly on the header row.
  * Repositioned navigation buttons (`<` at `x = 30`, `>` at `x = 186`) to guarantee a 4px margin from the sample slot and 7px padding from the text label.
  * In Infusion Mode, relocated the `Auto` button to `(x = 94, y = 90)` between XP cost and max Eterna, completely eliminating the 6px overlap with the preview result slot.
* **GUI Layout & Text Overlaps Across All Screens:**
  * Standardized GUI screen titles (`Pattern Encoder`, `Gem Pattern Provider`, `Infusion Pattern Provider`).
  * Fixed text collisions in Gem Provider by dedicating separate lines for network status (`y = 17`) and Gem Case connection (`y = 28`), adjusting the 27 pattern slots down to `y = 38..92`.
  * Dedicated a clean row (`y = 94`) for machine alert / problem text, setting the player inventory title to `y = 104`, completely eliminating text overlap in all machine states (connected, offline, missing case, full inventory).
  * Verified all GUI screens with rendered playtest screenshots.

---

## [1.0.0] - 2026-10-15

### Added
* Initial release of **AE2 Apotheotic Automation** for Minecraft 26.1.2 on NeoForge.
* **Apotheotic Pattern Encoder:**
  * Dedicated encoder for creating Apotheotic autocrafting patterns.
  * Gem Upgrade Mode: 2x gems + materials to produce the next purity tier. Supports Shift+Encode chain generation up to Perfect purity.
  * Gem Crushing Mode: Crush gems into dust (supports exact gem, same purity, or any gem).
  * Infusion Mode: Automates table infusion recipes with Eterna, Quanta, Arcana tuning and liquid XP handling.
* **Apotheotic Pattern Provider (Gems):**
  * Connects directly to adjacent Apotheosis Gem Cases to execute automated purity upgrades and crushing.
* **Apotheotic Pattern Provider (Infusion):**
  * Interfaces directly with adjacent Enchanting Tables (including Enchanting Table of the Raven) to execute infusion crafting.
  * Built-in experience buffer with support for pipe input and pulling liquid experience from neighboring tanks (such as Just Dire Things Experience Holder).
* Full English (`en_us`) and Russian (`ru_ru`) localization.
