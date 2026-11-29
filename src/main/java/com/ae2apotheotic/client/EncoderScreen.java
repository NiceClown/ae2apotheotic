package com.ae2apotheotic.client;

import appeng.core.definitions.AEItems;
import com.ae2apotheotic.blockentity.EncoderBlockEntity;
import com.ae2apotheotic.encoder.EncoderLogic;
import com.ae2apotheotic.encoder.EncoderStatus;
import com.ae2apotheotic.menu.EncoderMenu;
import com.ae2apotheotic.pattern.GemCrushEncoding;
import com.ae2apotheotic.pattern.GemKeys;
import com.ae2apotheotic.registry.ModRegistry;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.client.PipelinedRenderer;
import dev.shadowsoffire.apotheosis.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.socket.gem.GemItem;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apothic_enchanting.Ench;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Pattern Encoder GUI: seamless arcane mode tabs, recessed dark recipe display with slot ghost hints, faceted purity
 * chips, emblem stat bars for the Raven table, status banner, and tactile Encode button with confirmation flash.
 */
public class EncoderScreen extends FlatScreen<EncoderMenu> {
    private static final int ACCENT = 0xFF8F6CE8;
    private static final int ACCENT_HOVER = 0xFFA584F7;
    private static final int ACCENT_DARK = 0xFF3E2978;
    private static final int CHAIN_GOLD = 0xFFD4A43A;
    private static final int CHAIN_HOVER = 0xFFE8BC58;
    private static final int CHAIN_DARK = 0xFF5C4212;

    private static final int PANEL_X0 = 7;
    private static final int PANEL_Y0 = 33;
    private static final int PANEL_X1 = 203;
    private static final int PANEL_Y1 = 114;
    private static final int CONTENT_X = 41;
    private static final int[] STAT_ROWS = { 60, 74, 88 };
    private static final String[] STAT_KEYS = { "eterna", "quanta", "arcana" };
    private static final int[] STAT_COLORS = { 0xFF5AD662, 0xFFE85A5A, 0xFFB578F5 };
    private static final int[] STAT_BRIGHT = { 0xFFA6F8AC, 0xFFFFA8A8, 0xFFDEC2FF };
    private static final int BAR_X = 80;
    private static final int BAR_W = 73;
    private static final String[] MODES = { "upgrade", "crush", "infusion" };
    private static final int FLASH_TICKS = 10;

    private static final String[][] STAT_EMBLEMS = {
        // Eterna: 5x5 star/rune
        {
            "  +  ",
            " #+# ",
            "+###+",
            " #+# ",
            "  #  "
        },
        // Quanta: 5x5 spark/bolt
        {
            "  ++ ",
            " ++  ",
            "+###+",
            "  ## ",
            " ##  "
        },
        // Arcana: 5x5 crystal/orb
        {
            "  +  ",
            " +#  ",
            "+### ",
            " ###+",
            "  ## "
        }
    };

    private static final String[] ICON_XP = {
        " ### ",
        "#+###",
        "#####",
        "#####",
        " ### "
    };

    /** Clickable / hoverable areas, rebuilt every frame while drawing. */
    private record Zone(int x, int y, int w, int h, @Nullable Component tooltip, @Nullable ClickAction action) {}

    @FunctionalInterface
    private interface ClickAction {
        /** @param relX click position inside the zone, 0..1 */
        void click(double relX);
    }

    private final List<Zone> zones = new ArrayList<>();
    private final ItemStack[] tabIcons = new ItemStack[3];
    private final ItemStack ghostBlank;
    private final ItemStack ghostInfusionSample;
    private final ItemStack[] ghostOutputs = new ItemStack[3];
    private int encodeFlashTicks;

    public EncoderScreen(EncoderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("gui.ae2apotheotic.title.encoder"), 210, 248, ACCENT);
        this.inventoryLabelX = 24;
        this.inventoryLabelY = 156;
        List<Gem> gems = GemKeys.sortedGems();
        tabIcons[0] = gems.isEmpty() ? new ItemStack(Apoth.Items.GEM.value()) : GemItem.createStack(gems.getFirst(), Purity.FLAWLESS, 1);
        tabIcons[1] = new ItemStack(Apoth.Items.GEM_DUST.value());
        tabIcons[2] = new ItemStack(Ench.Items.RAVEN_ENCHANTING_TABLE.value());
        this.ghostBlank = new ItemStack(AEItems.BLANK_PATTERN.asItem());
        this.ghostInfusionSample = new ItemStack(Items.BOOK);
        this.ghostOutputs[0] = new ItemStack(ModRegistry.GEM_UPGRADE_PATTERN.get());
        this.ghostOutputs[1] = new ItemStack(ModRegistry.GEM_CRUSH_PATTERN.get());
        this.ghostOutputs[2] = new ItemStack(ModRegistry.INFUSION_PATTERN.get());
    }

    @Override
    protected void init() {
        super.init();
        addGuideButton("ae2apotheotic/pattern_encoder.md");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (encodeFlashTicks > 0) {
            encodeFlashTicks--;
        }
    }

    @Override
    protected boolean isDarkSlot(Slot slot) {
        return slot.y >= PANEL_Y0 && slot.y < PANEL_Y1;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Background

    @Override
    protected void extractPanel(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        drawInset(g, x + PANEL_X0, y + PANEL_Y0, x + PANEL_X1, y + PANEL_Y1);
        // Subtle etched vertical divider separating the sample column from the recipe view
        g.fill(x + 36, y + PANEL_Y0 + 4, x + 37, y + PANEL_Y1 - 4, 0xFF14161E);
        g.fill(x + 37, y + PANEL_Y0 + 4, x + 38, y + PANEL_Y1 - 4, 0xFF323646);

        // Mode tabs seamlessly joining into the dark display panel
        int mode = menu.mode();
        for (int i = 0; i < 3; i++) {
            int tx = x + 8 + i * 66;
            int ty = y + 17;
            if (i == mode) {
                // 1px notched top border seamlessly opening into the dark display inset
                g.fill(tx + 1, ty, tx + 61, ty + 1, INSET_FRAME);
                g.fill(tx, ty + 1, tx + 1, y + PANEL_Y0 + 1, INSET_FRAME);
                g.fill(tx + 61, ty + 1, tx + 62, y + PANEL_Y0 + 1, INSET_FRAME);
                // Continuous dark slate fill covering the inset's top rim underneath the active tab
                g.fill(tx + 1, ty + 1, tx + 61, y + PANEL_Y0 + 2, INSET_BG);
                // Top Arcane Fluix accent glow strip
                g.fill(tx + 2, ty + 1, tx + 60, ty + 3, ACCENT);
                g.fill(tx + 2, ty + 1, tx + 60, ty + 2, 0x45FFFFFF);
            } else {
                boolean hover = inside(8 + i * 66, 17, 62, 16, mouseX, mouseY);
                int border = hover ? 0xFF565E70 : 0xFF454B5A;
                int fill = hover ? 0xFFB6BDCB : 0xFFA2A9B8;
                int topBevel = hover ? 0xFFE2E6F0 : 0xFFCDD3DF;
                g.fill(tx + 1, ty + 2, tx + 61, ty + 3, border);
                g.fill(tx, ty + 3, tx + 1, y + PANEL_Y0, border);
                g.fill(tx + 61, ty + 3, tx + 62, y + PANEL_Y0, border);
                g.fill(tx + 1, ty + 3, tx + 61, y + PANEL_Y0, fill);
                g.fill(tx + 1, ty + 3, tx + 61, ty + 4, topBevel);
                if (hover) {
                    g.fill(tx + 2, ty + 3, tx + 60, ty + 4, blendColor(topBevel, ACCENT, 0.35F));
                }
            }
        }

        // Status banner
        int[] colors = statusColors();
        drawBanner(g, x + PANEL_X0, y + 117, x + PANEL_X1, y + 129, colors[2], colors[0]);
    }

    /** {background, text, border} of the status banner. */
    private int[] statusColors() {
        EncoderStatus status = menu.status();
        if (!status.isOk()) {
            return new int[] { 0xFF441F24, 0xFFFFA8AC, 0xFF8C363C };
        }
        if (!menu.canEncode()) {
            return new int[] { 0xFF42381E, 0xFFF4DC8C, 0xFF8A722E };
        }
        return new int[] { 0xFF1F3E28, 0xFF98F2A6, 0xFF387E48 };
    }

    // ------------------------------------------------------------------------------------------------------------
    // Foreground

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        zones.clear();
        drawTabs(g, mouseX, mouseY);
        drawGhostHints(g);
        centeredFit(g, Component.translatable("gui.ae2apotheotic.sample"), 22, 60, 28, TEXT_DIM);
        switch (menu.mode()) {
            case EncoderBlockEntity.MODE_UPGRADE -> drawUpgrade(g, mouseX, mouseY);
            case EncoderBlockEntity.MODE_CRUSH -> drawCrush(g, mouseX, mouseY);
            default -> drawInfusion(g, mouseX, mouseY);
        }
        drawStatus(g);
        drawEncodeButton(g, mouseX, mouseY);
    }

    private void drawGhostHints(GuiGraphicsExtractor g) {
        int mode = Mth.clamp(menu.mode(), 0, 2);
        if (!menu.getSlot(EncoderMenu.SLOT_SAMPLE).hasItem()) {
            ItemStack sampleGhost = mode == EncoderBlockEntity.MODE_INFUSION ? ghostInfusionSample : tabIcons[0];
            PipelinedRenderer.ghostFakeItem(g, sampleGhost, 14, 40);
        }
        if (!menu.getSlot(EncoderMenu.SLOT_BLANK).hasItem()) {
            PipelinedRenderer.ghostFakeItem(g, ghostBlank, 24, 133);
        }
        if (!menu.getSlot(EncoderMenu.SLOT_OUTPUT).hasItem()) {
            PipelinedRenderer.ghostFakeItem(g, ghostOutputs[mode], 168, 133);
        }
    }

    private void drawTabs(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int mode = menu.mode();
        for (int i = 0; i < 3; i++) {
            int tx = 8 + i * 66;
            boolean active = i == mode;
            boolean hover = !active && inside(tx, 17, 62, 16, mouseX, mouseY);
            int iy = active ? 17 : 18;
            g.fakeItem(tabIcons[i], tx + 2, iy);
            int color = active ? TEXT_LIGHT : hover ? 0xFF1A1E28 : TEXT;
            fitText(g, Component.translatable("gui.ae2apotheotic.mode." + MODES[i]), tx + 19, iy + 5, 41, color);
            int target = i;
            zones.add(new Zone(tx, 17, 62, 16, Component.translatable("gui.ae2apotheotic.mode." + MODES[i] + ".tooltip"),
                active ? null : rel -> sendButton(EncoderMenu.BTN_MODE + target)));
        }
    }

    // ---- upgrade ----

    private void drawUpgrade(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int ordinal = menu.get(EncoderMenu.D_PURITY);
        if (ordinal >= 0) {
            drawPurityChips(g, mouseX, mouseY, ordinal, true);
            if (ordinal < Purity.values().length - 1) {
                Purity from = Purity.values()[ordinal];
                Component left = from.toComponent();
                Component right = from.next().toComponent();
                int lw = font.width(left);
                int rw = font.width(right);
                int total = lw + 16 + rw;
                if (total <= 156) {
                    int startX = 121 - total / 2;
                    g.text(font, left, startX, 51, TEXT_LIGHT, false);
                    drawSmallArrowRight(g, startX + lw + 5, 54, TEXT_DIM);
                    g.text(font, right, startX + lw + 16, 51, TEXT_LIGHT, false);
                } else {
                    MutableComponent text = from.toComponent()
                        .append(Component.literal(" -> ").withStyle(ChatFormatting.GRAY))
                        .append(from.next().toComponent());
                    centeredFit(g, text, 121, 51, 156, TEXT_LIGHT);
                }
            }
        }
        drawPlus(g, 69, 74, TEXT_DIM);
        drawPlus(g, 103, 74, TEXT_DIM);
        drawArrowRight(g, 134, 170, 74, 0xFFA4ACC0);
        drawSelector(g, mouseX, mouseY, 78, EncoderMenu.D_LEFT_INDEX, EncoderMenu.D_LEFT_COUNT,
            EncoderMenu.BTN_LEFT_PREV, EncoderMenu.BTN_LEFT_NEXT, "gui.ae2apotheotic.material.left");
        drawSelector(g, mouseX, mouseY, 112, EncoderMenu.D_RIGHT_INDEX, EncoderMenu.D_RIGHT_COUNT,
            EncoderMenu.BTN_RIGHT_PREV, EncoderMenu.BTN_RIGHT_NEXT, "gui.ae2apotheotic.material.right");
        drawSelector(g, mouseX, mouseY, 176, EncoderMenu.D_RECIPE_INDEX, EncoderMenu.D_RECIPE_COUNT,
            EncoderMenu.BTN_RECIPE_PREV, EncoderMenu.BTN_RECIPE_NEXT, "gui.ae2apotheotic.recipe.next");
        boolean selectors = menu.get(EncoderMenu.D_LEFT_COUNT) > 1 || menu.get(EncoderMenu.D_RIGHT_COUNT) > 1 || menu.get(EncoderMenu.D_RECIPE_COUNT) > 1;
        if (menu.get(EncoderMenu.D_PURITY) >= 0 && !selectors) {
            fitText(g, Component.translatable("gui.ae2apotheotic.chain_hint"), CONTENT_X, 104, 160, 0xFF82899C);
        }
    }

    /** Under a preview slot at x: crisp pixel prev/next chevrons and "i/n" counter. */
    private void drawSelector(GuiGraphicsExtractor g, int mouseX, int mouseY, int slotX, int indexData, int countData, int prevBtn,
        int nextBtn, String tooltipKey) {
        int count = menu.get(countData);
        if (count <= 1) {
            return;
        }
        Component tooltip = Component.translatable(tooltipKey);
        iconZone(g, mouseX, mouseY, slotX - 2, 86, 9, 10, tooltip, rel -> sendButton(prevBtn), false,
            (cx, cy, col) -> drawChevronLeft(g, cx, cy, col));
        iconZone(g, mouseX, mouseY, slotX + 9, 86, 9, 10, tooltip, rel -> sendButton(nextBtn), false,
            (cx, cy, col) -> drawChevronRight(g, cx, cy, col));
        centeredText(g, Component.literal((menu.get(indexData) + 1) + "/" + count), slotX + 8, 98, TEXT_DIM);
    }

    private void drawPurityChips(GuiGraphicsExtractor g, int mouseX, int mouseY, int selected, boolean upgrade) {
        int min = menu.get(EncoderMenu.D_PURITY_MIN);
        int max = menu.get(EncoderMenu.D_PURITY_MAX);
        Purity[] purities = Purity.values();
        for (int i = 0; i < purities.length; i++) {
            int cx = CONTENT_X + 3 + i * 26;
            int cy = 38;
            boolean enabled = i >= min && i <= max;
            boolean isFrom = i == selected;
            boolean isTo = upgrade && i == selected + 1;
            boolean hover = enabled && inside(cx, cy, 22, 10, mouseX, mouseY);

            int gemColor = 0xFF000000 | purities[i].getColor().getValue();
            int border = isFrom ? 0xFFFFFFFF : isTo ? ACCENT_HOVER : hover ? 0xFFC2CAD8 : enabled ? 0xFF141720 : 0xFF282C38;

            // 1px notched faceted gemstone badge
            g.fill(cx + 1, cy, cx + 21, cy + 10, border);
            g.fill(cx, cy + 1, cx + 22, cy + 9, border);
            g.fill(cx + 1, cy + 1, cx + 21, cy + 9, gemColor);
            // Faceted bevel highlight & shade
            g.fill(cx + 2, cy + 1, cx + 20, cy + 3, 0x3CFFFFFF);
            g.fill(cx + 2, cy + 7, cx + 20, cy + 9, 0x3C000000);
            if (!enabled && !isTo) {
                g.fill(cx + 1, cy + 1, cx + 21, cy + 9, 0xB8181A22);
            } else {
                // Crisp gem facet glint
                g.fill(cx + 3, cy + 2, cx + 6, cy + 3, 0x70FFFFFF);
            }
            if (isFrom || isTo) {
                g.fill(cx + 1, cy + 8, cx + 21, cy + 9, isFrom ? 0xFFFFFFFF : ACCENT_HOVER);
            }
            // Crisp tiny chevron between from -> to chips in upgrade mode
            if (isFrom && upgrade && i + 1 < purities.length) {
                drawChevronRight(g, cx + 24, cy + 5, 0xFFE4E8F5);
            }
            int target = i;
            zones.add(new Zone(cx, cy, 22, 10, purities[i].toComponent(), enabled ? rel -> sendButton(EncoderMenu.BTN_PURITY_SET + target) : null));
        }
    }

    // ---- crush ----

    private void drawCrush(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int ordinal = menu.get(EncoderMenu.D_PURITY);
        int yield;
        if (ordinal >= 0 && ordinal < Purity.values().length) {
            drawPurityChips(g, mouseX, mouseY, ordinal, false);
            centeredFit(g, Purity.values()[ordinal].toComponent(), 121, 51, 156, TEXT_LIGHT);
            yield = GemCrushEncoding.dustYield(Purity.values()[ordinal]);
        } else {
            centeredFit(g, Component.translatable("gui.ae2apotheotic.crush_mode.any"), 121, 44, 156, TEXT_LIGHT);
            yield = GemCrushEncoding.dustYield(Purity.CRACKED);
        }
        Component ratio = yield == 1
            ? Component.translatable("gui.ae2apotheotic.crush.ratio.one")
            : Component.translatable("gui.ae2apotheotic.crush.ratio.many", yield);
        centeredFit(g, ratio, 117, 63, 100, TEXT_DIM);
        drawArrowRight(g, 66, 170, 74, 0xFFA4ACC0);

        GemCrushEncoding.CrushMode current = GemCrushEncoding.CrushMode.byId(menu.get(EncoderMenu.D_CRUSH_MODE));
        String[] keys = { "exact", "same_purity", "any" };
        for (int i = 0; i < 3; i++) {
            GemCrushEncoding.CrushMode mode = GemCrushEncoding.CrushMode.byId(i);
            Component full = switch (mode) {
                case EXACT -> Component.translatable("gui.ae2apotheotic.crush_mode.exact");
                case SAME_PURITY -> Component.translatable("gui.ae2apotheotic.crush_mode.same_purity", purityName());
                case ANY -> Component.translatable("gui.ae2apotheotic.crush_mode.any");
            };
            Component tooltip = Component.empty().append(full).append("\n")
                .append(Component.translatable("gui.ae2apotheotic.crush_mode.tooltip").withStyle(ChatFormatting.GRAY));
            int target = i;
            flatZone(g, mouseX, mouseY, CONTENT_X + 3 + i * 52, 92, 50, 14,
                Component.translatable("gui.ae2apotheotic.crush_mode.short." + keys[i]), tooltip,
                rel -> sendButton(EncoderMenu.BTN_CRUSH_SET + target), mode == current);
        }
    }

    private Component purityName() {
        int ordinal = menu.get(EncoderMenu.D_PURITY);
        return ordinal >= 0 && ordinal < Purity.values().length ? Purity.values()[ordinal].toComponent() : Component.literal("?");
    }

    // ---- infusion ----

    private void drawInfusion(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int count = menu.get(EncoderMenu.D_RECIPE_COUNT);
        if (count > 1) {
            iconZone(g, mouseX, mouseY, CONTENT_X, 41, 11, 12, Component.translatable("gui.ae2apotheotic.recipe.prev"),
                rel -> sendButton(EncoderMenu.BTN_RECIPE_PREV), false, (cx, cy, col) -> drawChevronLeft(g, cx, cy, col));
            iconZone(g, mouseX, mouseY, 141, 41, 11, 12, Component.translatable("gui.ae2apotheotic.recipe.next"),
                rel -> sendButton(EncoderMenu.BTN_RECIPE_NEXT), false, (cx, cy, col) -> drawChevronRight(g, cx, cy, col));
        }
        if (count > 0) {
            centeredFit(g, Component.translatable("gui.ae2apotheotic.recipe.counter", menu.get(EncoderMenu.D_RECIPE_INDEX) + 1, count),
                96, 43, 84, TEXT_LIGHT);
        } else {
            centeredFit(g, Component.translatable("gui.ae2apotheotic.infusion.hint"), 96, 43, 110, TEXT_DIM);
            return;
        }
        drawSmallArrowRight(g, 175, 48, 0xFFA4ACC0);

        int[] values = { menu.get(EncoderMenu.D_ETERNA), menu.get(EncoderMenu.D_QUANTA), menu.get(EncoderMenu.D_ARCANA) };
        int[] mins = { menu.get(EncoderMenu.D_REQ_ETERNA), menu.get(EncoderMenu.D_REQ_QUANTA), menu.get(EncoderMenu.D_REQ_ARCANA) };
        int[] maxs = { menu.get(EncoderMenu.D_MAX_ETERNA), menu.get(EncoderMenu.D_MAX_QUANTA), menu.get(EncoderMenu.D_MAX_ARCANA) };
        for (int stat = 0; stat < 3; stat++) {
            drawStatBar(g, mouseX, mouseY, stat, values[stat], mins[stat], maxs[stat]);
        }
        drawBitmap(g, CONTENT_X, 103, ICON_XP, 0xFF70D44B, 0xFFA8F57A);
        fitText(g, Component.translatable("gui.ae2apotheotic.xp_cost", menu.xpCost()), CONTENT_X + 7, 102, 108, 0xFFE8D068);
        flatZone(g, mouseX, mouseY, 158, 100, 42, 12, Component.translatable("gui.ae2apotheotic.auto"),
            Component.translatable("gui.ae2apotheotic.auto.tooltip"), rel -> sendButton(EncoderMenu.BTN_AUTO_STATS), false);
    }

    private void drawStatBar(GuiGraphicsExtractor g, int mouseX, int mouseY, int stat, int value, int min10, int max10) {
        int y = STAT_ROWS[stat];
        int color = STAT_COLORS[stat];
        drawBitmap(g, CONTENT_X, y + 1, STAT_EMBLEMS[stat], color, STAT_BRIGHT[stat]);
        fitText(g, Component.translatable("gui.ae2apotheotic." + STAT_KEYS[stat]), CONTENT_X + 7, y, 31, color);

        boolean barHover = inside(BAR_X, y - 1, BAR_W, 9, mouseX, mouseY);
        // Bar frame + recessed slate track
        g.fill(BAR_X - 1, y - 1, BAR_X + BAR_W + 1, y + 8, barHover ? 0xFF565E72 : 0xFF0E1016);
        g.fill(BAR_X, y, BAR_X + BAR_W, y + 7, 0xFF161820);

        // Recipe target acceptance range + boundary ticks
        int lo = min10 == EncoderLogic.NO_VALUE ? 0 : min10;
        int hi = max10 == EncoderLogic.NO_VALUE ? 1000 : max10;
        int zx0 = BAR_X + Math.round(BAR_W * Math.min(lo, 1000) / 1000F);
        int zx1 = BAR_X + Math.round(BAR_W * Math.min(hi, 1000) / 1000F);
        if (zx1 > zx0) {
            g.fill(zx0, y, zx1, y + 7, 0x3A46D86E);
            g.fill(zx0, y + 6, zx1, y + 7, 0xFF42C868);
            if (zx0 > BAR_X) {
                g.fill(zx0, y - 1, zx0 + 1, y + 8, 0xCC6AE88A);
            }
            if (zx1 < BAR_X + BAR_W) {
                g.fill(zx1 - 1, y - 1, zx1, y + 8, 0xCC6AE88A);
            }
        }

        // Smooth layered stat value fill
        int vx = BAR_X + Math.round(BAR_W * value / 100F);
        if (vx > BAR_X) {
            g.fill(BAR_X, y + 1, vx, y + 3, (STAT_BRIGHT[stat] & 0x00FFFFFF) | 0xCC000000);
            g.fill(BAR_X, y + 3, vx, y + 6, (color & 0x00FFFFFF) | 0xA8000000);
        }

        // Player max Eterna cap marker
        if (stat == 0) {
            int maxEterna = menu.get(EncoderMenu.D_PLAYER_MAX_ETERNA);
            if (maxEterna < 100) {
                int mx = BAR_X + Math.round(BAR_W * maxEterna / 100F);
                g.fill(mx, y - 1, mx + 1, y + 8, 0xFFFF4A4A);
                g.fill(mx - 1, y - 2, mx + 2, y - 1, 0xFFFF7070);
            }
        }

        // Value thumb indicator
        int thumbX = Math.min(vx, BAR_X + BAR_W - 1);
        g.fill(thumbX, y - 1, thumbX + 1, y + 8, 0xFFFFFFFF);
        if (barHover) {
            g.fill(Math.max(BAR_X, thumbX - 1), y - 2, Math.min(BAR_X + BAR_W, thumbX + 2), y - 1, 0xFFFFFFFF);
            g.fill(Math.max(BAR_X, thumbX - 1), y + 8, Math.min(BAR_X + BAR_W, thumbX + 2), y + 9, 0xFFFFFFFF);
        }

        boolean inRange = value * 10 >= lo && value * 10 <= hi;
        Component tooltip = Component.translatable("gui.ae2apotheotic.stat.bar", Component.translatable("gui.ae2apotheotic." + STAT_KEYS[stat]),
            rangeText(min10, max10));
        zones.add(new Zone(BAR_X, y - 1, BAR_W, 9, tooltip,
            rel -> sendButton(EncoderMenu.BTN_STAT_SET + stat * 101 + Math.round((float) Math.clamp(rel, 0, 1) * 100))));

        String text = String.valueOf(value);
        g.text(font, text, 173 - font.width(text), y, inRange ? TEXT_LIGHT : 0xFFFF7474, false);
        Component stepTip = Component.translatable("gui.ae2apotheotic.stat.tooltip");
        iconZone(g, mouseX, mouseY, 175, y - 2, 12, 11, stepTip,
            rel -> sendButton(EncoderMenu.BTN_STAT + stat * 4 + (shiftDown() ? 2 : 0)), false,
            (cx, cy, col) -> drawMinus(g, cx, cy, col));
        iconZone(g, mouseX, mouseY, 188, y - 2, 12, 11, stepTip,
            rel -> sendButton(EncoderMenu.BTN_STAT + stat * 4 + (shiftDown() ? 3 : 1)), false,
            (cx, cy, col) -> drawPlus(g, cx, cy, col));
    }

    private static String fmt(int tenths) {
        return tenths % 10 == 0 ? String.valueOf(tenths / 10) : String.format("%.1f", tenths / 10.0F);
    }

    private static String rangeText(int min10, int max10) {
        String min = min10 == EncoderLogic.NO_VALUE ? "0" : fmt(min10);
        return max10 == EncoderLogic.NO_VALUE ? "≥ " + min : min + " – " + fmt(max10);
    }

    // ---- status and encode ----

    private void drawStatus(GuiGraphicsExtractor g) {
        EncoderStatus status = menu.status();
        Component text = status.isOk() && !menu.canEncode()
            ? Component.translatable(menu.getSlot(EncoderMenu.SLOT_OUTPUT).hasItem()
                ? "gui.ae2apotheotic.status.output_full"
                : "gui.ae2apotheotic.status.need_blank")
            : status.text();
        centeredFit(g, text, imageWidth / 2, 119, PANEL_X1 - PANEL_X0 - 10, statusColors()[1]);
    }

    private void drawEncodeButton(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int x = 48;
        int y = 131;
        int w = 112;
        int h = 20;
        boolean enabled = menu.canEncode();
        boolean hover = enabled && inside(x, y, w, h, mouseX, mouseY);
        boolean chain = shiftDown() && menu.mode() == EncoderBlockEntity.MODE_UPGRADE;
        float flash = encodeFlashTicks / (float) FLASH_TICKS;

        int base = chain ? CHAIN_GOLD : ACCENT;
        int hov = chain ? CHAIN_HOVER : ACCENT_HOVER;
        int border = chain ? CHAIN_DARK : ACCENT_DARK;
        // Keep the button visibly glowing during the brief confirmation flash even right after blank/output updates
        drawAccentButton(g, x, y, w, h, base, hov, border, hover, enabled || encodeFlashTicks > 0, flash);

        Component label = Component.translatable(chain ? "gui.ae2apotheotic.encode.chain" : "gui.ae2apotheotic.encode");
        int textColor = (enabled || encodeFlashTicks > 0) ? 0xFFFFFFFF : 0xFFA4ABB8;
        int lw = font.width(label);
        if (lw + 16 <= w - 8) {
            int startX = x + (w - (lw + 10)) / 2;
            if (encodeFlashTicks > 0) {
                drawCheckmark(g, startX, y + 7, 0xFFFFFFFF);
            } else {
                drawSmallArrowRight(g, startX, y + 9, textColor);
            }
            g.text(font, label, startX + 10, y + 6, textColor, false);
        } else {
            centeredFit(g, label, x + w / 2, y + 6, w - 8, textColor);
        }

        // Crisp pixel chevrons flowing from Blank Pattern -> Encode -> Encoded Output
        int chevronCol = enabled ? (chain ? CHAIN_GOLD : ACCENT) : TEXT_GRAY;
        drawChevronRight(g, 44, 141, chevronCol);
        drawChevronRight(g, 163, 141, chevronCol);

        zones.add(new Zone(x, y, w, h, Component.translatable("gui.ae2apotheotic.encode.tooltip"),
            enabled ? rel -> {
                encodeFlashTicks = FLASH_TICKS;
                sendButton(chain ? EncoderMenu.BTN_ENCODE_CHAIN : EncoderMenu.BTN_ENCODE);
            } : null));
    }

    /** Draws a flat beveled text button and registers it as a zone. */
    private void flatZone(GuiGraphicsExtractor g, int mouseX, int mouseY, int x, int y, int w, int h, Component label, @Nullable Component tooltip,
        ClickAction action, boolean selected) {
        drawFlatButton(g, x, y, w, h, label, inside(x, y, w, h, mouseX, mouseY), true, selected);
        zones.add(new Zone(x, y, w, h, tooltip, selected ? null : action));
    }

    @FunctionalInterface
    private interface IconPainter {
        void paint(int centerX, int centerY, int color);
    }

    /** Draws a unified beveled button with a crisp pixel-art glyph centered inside. */
    private void iconZone(GuiGraphicsExtractor g, int mouseX, int mouseY, int x, int y, int w, int h, @Nullable Component tooltip,
        ClickAction action, boolean selected, IconPainter painter) {
        boolean hover = inside(x, y, w, h, mouseX, mouseY);
        drawIconButton(g, x, y, w, h, hover, true, selected);
        painter.paint(x + w / 2, y + h / 2, hover ? 0xFFFFFFFF : TEXT_LIGHT);
        zones.add(new Zone(x, y, w, h, tooltip, selected ? null : action));
    }

    // ------------------------------------------------------------------------------------------------------------
    // Input and tooltips

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Zone zone : zones) {
                if (zone.action() != null && inside(zone.x(), zone.y(), zone.w(), zone.h(), event.x(), event.y())) {
                    clickSound();
                    double rel = (event.x() - leftPos - zone.x()) / Math.max(1, zone.w());
                    zone.action().click(rel);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            return;
        }
        for (Zone zone : zones) {
            if (zone.tooltip() != null && inside(zone.x(), zone.y(), zone.w(), zone.h(), mouseX, mouseY)) {
                tooltip(g, zone.tooltip(), mouseX, mouseY);
                return;
            }
        }
        if (inside(14, 40, 16, 16, mouseX, mouseY) && menu.getSlot(EncoderMenu.SLOT_SAMPLE).getItem().isEmpty()) {
            tooltip(g, Component.translatable("gui.ae2apotheotic.sample.tooltip"), mouseX, mouseY);
        } else if (inside(24, 133, 16, 16, mouseX, mouseY) && menu.getSlot(EncoderMenu.SLOT_BLANK).getItem().isEmpty()) {
            tooltip(g, Component.translatable("gui.ae2apotheotic.blank.tooltip"), mouseX, mouseY);
        }
    }
}
