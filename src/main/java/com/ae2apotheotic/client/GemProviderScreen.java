package com.ae2apotheotic.client;

import com.ae2apotheotic.blockentity.GemProviderBlockEntity;
import com.ae2apotheotic.blockentity.ProviderProblem;
import com.ae2apotheotic.menu.GemProviderMenu;
import com.ae2apotheotic.registry.ModRegistry;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.client.PipelinedRenderer;
import dev.shadowsoffire.apotheosis.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.socket.gem.GemItem;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Gem Pattern Provider GUI: searchable gem category grid with unobstructed sprites, crisp AE2-style status icon badges,
 * and a recessed arcane tier panel for the selected gem.
 */
public class GemProviderScreen extends FlatScreen<GemProviderMenu> {
    private static final int ACCENT = 0xFF4AA8C8;
    private static final int GOLD = 0xFFD4A43A;
    private static final int EMERALD = 0xFF4CD868;

    private static final int COLS = 9;
    private static final int ROWS = 3;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 34;
    private static final int SCROLL_X = 173;
    private static final int HEADER_Y = 91;
    private static final int BADGE_Y = 18;
    private static final int BADGE_NET_X = 143;
    private static final int BADGE_CASE_X = 156;
    private static final int BADGE_INFO_X = 169;
    private static final int BADGE_SIZE = 12;
    private static final String[] TIER_LABELS = { "I", "II", "III", "IV", "V" };

    // 8x8 crisp pixel icons for toolbar status badges
    private static final String[] ICON_NETWORK = {
        "   ##   ",
        "   ##   ",
        "  #++#  ",
        "###++###",
        "###++###",
        "  #++#  ",
        "   ##   ",
        "   ##   "
    };

    private static final String[] ICON_GEM_CASE = {
        " ###### ",
        "########",
        "###++###",
        "#  ++  #",
        "########",
        "#      #",
        "# #### #",
        " ###### "
    };

    private static final String[] ICON_TERMINAL = {
        "########",
        "#      #",
        "# ++++ #",
        "#      #",
        "# +++  #",
        "#      #",
        "########",
        "  ####  "
    };

    private final List<ItemStack> icons = new ArrayList<>();
    private final List<Component> names = new ArrayList<>();
    private final List<String> searchKeys = new ArrayList<>();
    private final List<Integer> visible = new ArrayList<>();
    private @Nullable EditBox search;
    private boolean onlyUsed;
    private int scrollRow;
    private boolean draggingScroll;
    private int lastSelected = -1;

    public GemProviderScreen(GemProviderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("gui.ae2apotheotic.title.gem_provider"), 188, 266, ACCENT);
        this.inventoryLabelX = 13;
        this.inventoryLabelY = 173;
        for (int cat = 0; cat < menu.categoryCount(); cat++) {
            ItemStack icon;
            Component name;
            if (cat == GemProviderMenu.BULK) {
                icon = new ItemStack(Apoth.Items.GEM_DUST.value());
                name = Component.translatable("gui.ae2apotheotic.category.bulk");
            } else {
                Gem gem = menu.categoryGem(cat);
                Identifier id = menu.categoryId(cat);
                if (gem != null) {
                    icon = GemItem.createStack(gem, Purity.PERFECT, 1);
                    name = Component.translatable(((GemItem) icon.getItem()).getGemDescriptionId(icon));
                } else {
                    icon = new ItemStack(ModRegistry.GEM_UPGRADE_PATTERN.get());
                    name = Component.literal(String.valueOf(id)).withStyle(ChatFormatting.RED);
                }
            }
            icons.add(icon);
            names.add(name);
            searchKeys.add((name.getString() + " " + menu.categoryId(cat)).toLowerCase(Locale.ROOT));
        }
    }

    @Override
    protected void init() {
        super.init();
        addGuideButton("ae2apotheotic/gem_pattern_provider.md");
        search = new EditBox(font, leftPos + 11, topPos + 20, 84, 10, search, Component.translatable("gui.ae2apotheotic.search"));
        search.setBordered(false);
        search.setTextColor(TEXT_LIGHT);
        search.setMaxLength(40);
        search.setHint(Component.translatable("gui.ae2apotheotic.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setResponder(s -> scrollRow = 0);
        addRenderableWidget(search);
        rebuildVisible();
        ensureSelectedVisible();
    }

    @Override
    protected boolean isDarkSlot(Slot slot) {
        return slot.index < GemProviderMenu.GEM_SLOTS;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Category list

    private void rebuildVisible() {
        visible.clear();
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        for (int cat = 0; cat < menu.categoryCount(); cat++) {
            if (cat != GemProviderMenu.BULK) {
                if (onlyUsed && menu.mask(cat) == 0) {
                    continue;
                }
                if (!query.isEmpty() && !searchKeys.get(cat).contains(query)) {
                    continue;
                }
            }
            visible.add(cat);
        }
        scrollRow = Mth.clamp(scrollRow, 0, maxScroll());
    }

    private int maxScroll() {
        int rows = (visible.size() + COLS - 1) / COLS;
        return Math.max(0, rows - ROWS);
    }

    private void ensureSelectedVisible() {
        int index = visible.indexOf(menu.selected());
        if (index >= 0) {
            int row = index / COLS;
            if (row < scrollRow) {
                scrollRow = row;
            } else if (row >= scrollRow + ROWS) {
                scrollRow = row - ROWS + 1;
            }
        }
    }

    /** Category under the mouse in the grid, or -1. */
    private int cellAt(double mouseX, double mouseY) {
        double rx = mouseX - leftPos - GRID_X;
        double ry = mouseY - topPos - GRID_Y;
        if (rx < 0 || ry < 0 || rx >= COLS * 18 || ry >= ROWS * 18) {
            return -1;
        }
        int index = (scrollRow + (int) (ry / 18)) * COLS + (int) (rx / 18);
        return index < visible.size() ? visible.get(index) : -1;
    }

    private int filled(int cat) {
        return cat == GemProviderMenu.BULK ? menu.bulkCount() : Integer.bitCount(menu.mask(cat));
    }

    private int capacity(int cat) {
        if (cat == GemProviderMenu.BULK) {
            return GemProviderMenu.BULK_SLOTS;
        }
        Gem gem = menu.categoryGem(cat);
        int count = 0;
        for (int tier = 0; tier < GemProviderMenu.GEM_SLOTS; tier++) {
            if (GemProviderBlockEntity.tierExists(gem, tier)) {
                count++;
            }
        }
        return count;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        rebuildVisible();
        if (menu.selected() != lastSelected) {
            lastSelected = menu.selected();
            ensureSelectedVisible();
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Drawing

    @Override
    protected void extractPanel(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        // Search box inset (accent rim when focused)
        drawInset(g, x + 8, y + 17, x + 98, y + 31);
        if (search != null && search.isFocused()) {
            g.fill(x + 8, y + 17, x + 98, y + 18, ACCENT);
            g.fill(x + 8, y + 30, x + 98, y + 31, ACCENT);
        }

        // Category grid inset
        drawInset(g, x + GRID_X - 1, y + GRID_Y - 1, x + GRID_X + COLS * 18 + 1, y + GRID_Y + ROWS * 18 + 1);

        // Scrollbar track + beveled knob
        drawInset(g, x + SCROLL_X, y + GRID_Y - 1, x + SCROLL_X + 8, y + GRID_Y + ROWS * 18 + 1);
        int max = maxScroll();
        int track = ROWS * 18 - 15;
        int knobY = y + GRID_Y + (max == 0 ? 0 : Math.round(track * (scrollRow / (float) max)));
        boolean scrollHover = max > 0 && (draggingScroll || inside(SCROLL_X, GRID_Y, 8, ROWS * 18, mouseX, mouseY));
        int knobFill = max == 0 ? 0xFF3E434E : scrollHover ? 0xFFC2CAD8 : 0xFF9EA6B8;
        g.fill(x + SCROLL_X + 1, knobY, x + SCROLL_X + 7, knobY + 15, knobFill);
        if (max > 0) {
            g.fill(x + SCROLL_X + 1, knobY, x + SCROLL_X + 7, knobY + 1, 0x55FFFFFF);
            g.fill(x + SCROLL_X + 1, knobY + 14, x + SCROLL_X + 7, knobY + 15, 0x45000000);
        }

        // Selected category header bar
        drawInset(g, x + 7, y + HEADER_Y, x + imageWidth - 7, y + HEADER_Y + 17);
        g.fill(x + 8, y + HEADER_Y + 2, x + 10, y + HEADER_Y + 15, menu.selected() == GemProviderMenu.BULK ? GOLD : ACCENT);

        if (menu.selected() == GemProviderMenu.BULK) {
            // Subtle steel tray around the 9x3 bulk crushing slots
            drawSlotTray(g, x + GemProviderMenu.BULK_X - 2, y + GemProviderMenu.BULK_Y - 2,
                x + GemProviderMenu.BULK_X + 9 * 18, y + GemProviderMenu.BULK_Y + 3 * 18);
        } else {
            // Recessed dark slate sub-panel housing the 5 purity upgrade tiers + delineated Crush section on the right
            drawInset(g, x + 7, y + 111, x + imageWidth - 7, y + 148);
            // Warm slate tint & gold hairline delineating the Crush section on the right
            g.fill(x + 147, y + 112, x + imageWidth - 8, y + 147, 0xFF28252E);
            g.fill(x + 147, y + 112, x + imageWidth - 8, y + 113, 0x99D4A43A);
            // Etched vertical divider between upgrade chain (I-V) and Crush slot
            g.fill(x + 145, y + 113, x + 146, y + 146, 0xFF12131A);
            g.fill(x + 146, y + 113, x + 147, y + 146, 0xFF42485A);

            // Locked / nonexistent tier slots drawn as dim recessed disabled squares
            for (int tier = 0; tier < GemProviderMenu.GEM_SLOTS; tier++) {
                if (!menu.tierExists(tier)) {
                    int sx = x + GemProviderMenu.GEM_SLOT_X[tier] - 1;
                    int sy = y + GemProviderMenu.GEM_SLOT_Y - 1;
                    g.fill(sx, sy, sx + 18, sy + 18, 0xFF15171E);
                    g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF1B1E28);
                }
            }

            if (menu.problem() != ProviderProblem.NONE) {
                drawBanner(g, x + 7, y + 151, x + imageWidth - 7, y + 163, 0xFF9E343B, 0xFF471E22);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        drawToolbar(g, mouseX, mouseY);
        drawGrid(g, mouseX, mouseY);
        drawHeader(g);
        if (menu.selected() == GemProviderMenu.BULK) {
            ProviderProblem problem = menu.problem();
            if (problem != ProviderProblem.NONE) {
                centeredFit(g, problem.text(), imageWidth / 2, 165, imageWidth - 16, TEXT_RED);
            }
            return;
        }
        Gem gem = menu.categoryGem(menu.selected());
        for (int tier = 0; tier < GemProviderMenu.GEM_SLOTS; tier++) {
            int sx = GemProviderMenu.GEM_SLOT_X[tier];
            int sy = GemProviderMenu.GEM_SLOT_Y;
            boolean exists = menu.tierExists(tier);
            if (tier < GemProviderBlockEntity.CRUSH_TIER) {
                Purity target = Purity.values()[tier + 1];
                int color = exists ? 0xFF000000 | target.getColor().getValue() : 0xFF565D6E;
                centeredText(g, Component.literal(TIER_LABELS[tier]), sx + 8, sy - 11, color);
                if (tier < GemProviderBlockEntity.CRUSH_TIER - 1) {
                    boolean activeLink = exists && menu.tierExists(tier + 1);
                    drawSmallArrowRight(g, sx + 18, sy + 8, activeLink ? 0xFF8C96AC : 0xFF3E4352);
                }
            } else {
                centeredFit(g, Component.translatable("gui.ae2apotheotic.tier.dust_short"), sx + 8, sy - 11, 30, 0xFFE6BE5C);
            }
            if (!exists) {
                drawCross(g, sx + 8, sy + 8, 0xFF4D5466);
            } else if (gem != null && !menu.getSlot(tier).hasItem()) {
                ItemStack ghost = tier == GemProviderBlockEntity.CRUSH_TIER
                    ? new ItemStack(Apoth.Items.GEM_DUST.value())
                    : GemItem.createStack(gem, Purity.values()[tier + 1], 1);
                PipelinedRenderer.ghostFakeItem(g, ghost, sx, sy);
            }
        }
        ProviderProblem problem = menu.problem();
        if (problem != ProviderProblem.NONE) {
            centeredFit(g, problem.text(), imageWidth / 2, 153, imageWidth - 20, 0xFFFFB2B6);
        } else {
            centeredFit(g, Component.translatable("gui.ae2apotheotic.gem_provider.hint"), imageWidth / 2, 154, imageWidth - 16, TEXT_GRAY);
        }
    }

    private void drawToolbar(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        boolean hover = inside(101, 18, 40, 13, mouseX, mouseY);
        drawFlatButton(g, 101, 18, 40, 13,
            Component.translatable(onlyUsed ? "gui.ae2apotheotic.filter.used" : "gui.ae2apotheotic.filter.all"), hover, true, onlyUsed);

        // Crisp 12x12 AE2-style status icon badges (replacing crude letter boxes)
        boolean online = menu.isOnline();
        drawBadge(g, BADGE_NET_X, BADGE_Y, mouseX, mouseY, ICON_NETWORK,
            online ? EMERALD : 0xFFD84848, online ? 0xFFA8FFB8 : 0xFFFF9090);

        boolean hasCase = menu.hasGemCase();
        drawBadge(g, BADGE_CASE_X, BADGE_Y, mouseX, mouseY, ICON_GEM_CASE,
            hasCase ? EMERALD : GOLD, hasCase ? 0xFFFFE078 : 0xFFFFDA80);

        drawBadge(g, BADGE_INFO_X, BADGE_Y, mouseX, mouseY, ICON_TERMINAL, ACCENT, 0xFF9EE8FF);
    }

    private void drawBadge(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY, String[] icon, int main, int bright) {
        boolean hover = inside(x, y, BADGE_SIZE, BADGE_SIZE, mouseX, mouseY);
        g.fill(x, y, x + BADGE_SIZE, y + BADGE_SIZE, hover ? 0xFF96A0B4 : 0xFF1A1D24);
        g.fill(x + 1, y + 1, x + BADGE_SIZE - 1, y + BADGE_SIZE - 1, hover ? 0xFF2D3342 : 0xFF222630);
        g.fill(x + 1, y + 1, x + BADGE_SIZE - 1, y + 2, 0xFF141720);
        g.fill(x + 1, y + 1, x + 2, y + BADGE_SIZE - 1, 0xFF141720);
        drawBitmap(g, x + 2, y + 2, icon, main, bright);
    }

    private void drawGrid(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int hovered = cellAt(mouseX, mouseY);
        for (int slot = 0; slot < COLS * ROWS; slot++) {
            int index = scrollRow * COLS + slot;
            if (index >= visible.size()) {
                break;
            }
            int cat = visible.get(index);
            int cx = GRID_X + (slot % COLS) * 18;
            int cy = GRID_Y + (slot / COLS) * 18;
            boolean selected = cat == menu.selected();
            int border = selected ? ACCENT : cat == hovered ? 0xFF8B94A8 : 0xFF191C24;
            int fill = selected ? 0xFF24424E : cat == hovered ? 0xFF393F4F : 0xFF2A2E3A;
            g.fill(cx, cy, cx + 18, cy + 18, border);
            g.fill(cx + 1, cy + 1, cx + 17, cy + 17, fill);
            if (selected) {
                g.fill(cx + 1, cy + 1, cx + 17, cy + 2, 0x40A4EEFF);
            }
            // Unobstructed 16x16 gem icon
            g.fakeItem(icons.get(cat), cx + 1, cy + 1);
            // Completion indicator strictly along the bottom 1px border + tiny 2x2 top-right corner pip
            int filled = filled(cat);
            if (filled > 0) {
                int cap = Math.max(1, capacity(cat));
                boolean full = filled >= cap;
                int indicatorColor = full ? EMERALD : GOLD;
                int width = Math.max(2, Math.round(16 * Math.min(1F, filled / (float) cap)));
                g.fill(cx + 1, cy + 17, cx + 17, cy + 18, 0xFF12141A);
                g.fill(cx + 1, cy + 17, cx + 1 + width, cy + 18, indicatorColor);
                g.fill(cx + 15, cy + 1, cx + 17, cy + 3, indicatorColor);
            }
        }
        // Only show "Nothing found" when a non-blank search query yields zero gem matches (Bulk stays visible).
        boolean hasQuery = search != null && !search.getValue().trim().isEmpty();
        if (hasQuery && visible.size() <= 1) {
            centeredFit(g, Component.translatable("gui.ae2apotheotic.search.none"), GRID_X + COLS * 9, GRID_Y + 32, COLS * 18 - 8, TEXT_DIM);
        }
    }

    private void drawHeader(GuiGraphicsExtractor g) {
        int cat = menu.selected();
        g.fakeItem(icons.get(cat), 12, HEADER_Y + 1);
        int filled = filled(cat);
        int cap = capacity(cat);
        String count = filled + "/" + cap;
        int countWidth = font.width(count);
        fitText(g, names.get(cat), 31, HEADER_Y + 5, imageWidth - 49 - countWidth, TEXT_LIGHT);
        int countColor = filled >= cap && cap > 0 ? EMERALD : filled > 0 ? GOLD : TEXT_DIM;
        g.text(font, count, imageWidth - 11 - countWidth, HEADER_Y + 5, countColor, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractTooltip(g, mouseX, mouseY);
        int cell = cellAt(mouseX, mouseY);
        if (cell >= 0) {
            Component line = Component.translatable("gui.ae2apotheotic.category.patterns", filled(cell), capacity(cell)).withStyle(ChatFormatting.GRAY);
            g.setComponentTooltipForNextFrame(font, List.of(names.get(cell), line), mouseX, mouseY);
            return;
        }
        if (inside(BADGE_NET_X, BADGE_Y, BADGE_SIZE, BADGE_SIZE, mouseX, mouseY)) {
            tooltip(g, Component.translatable(menu.isOnline() ? "gui.ae2apotheotic.online" : "gui.ae2apotheotic.offline"), mouseX, mouseY);
        } else if (inside(BADGE_CASE_X, BADGE_Y, BADGE_SIZE, BADGE_SIZE, mouseX, mouseY)) {
            tooltip(g, Component.translatable(menu.hasGemCase() ? "gui.ae2apotheotic.gem_case.found" : "gui.ae2apotheotic.gem_case.missing.tooltip"),
                mouseX, mouseY);
        } else if (inside(BADGE_INFO_X, BADGE_Y, BADGE_SIZE, BADGE_SIZE, mouseX, mouseY)) {
            tooltip(g, Component.translatable("gui.ae2apotheotic.gem_provider.terminal_info"), mouseX, mouseY);
        } else if (inside(101, 18, 40, 13, mouseX, mouseY)) {
            tooltip(g, Component.translatable("gui.ae2apotheotic.filter.tooltip"), mouseX, mouseY);
        } else if (menu.selected() != GemProviderMenu.BULK) {
            for (int tier = 0; tier < GemProviderMenu.GEM_SLOTS; tier++) {
                if (inside(GemProviderMenu.GEM_SLOT_X[tier], GemProviderMenu.GEM_SLOT_Y, 16, 16, mouseX, mouseY)
                    && !menu.getSlot(tier).hasItem()) {
                    Component text;
                    if (!menu.tierExists(tier)) {
                        Gem gem = menu.categoryGem(menu.selected());
                        text = Component.translatable("gui.ae2apotheotic.tier.locked", gem == null ? "?" : gem.getMinPurity().toComponent());
                    } else {
                        text = Component.translatable(tier == GemProviderBlockEntity.CRUSH_TIER ? "gui.ae2apotheotic.tier.crush" : "gui.ae2apotheotic.tier." + (tier + 1));
                    }
                    tooltip(g, text, mouseX, mouseY);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Input

    private void select(int cat) {
        if (cat != menu.selected()) {
            clickSound();
            menu.selectLocally(cat);
            sendButton(GemProviderMenu.BTN_SELECT + cat);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int cell = cellAt(event.x(), event.y());
            if (cell >= 0) {
                select(cell);
                return true;
            }
            if (inside(101, 18, 40, 13, event.x(), event.y())) {
                clickSound();
                onlyUsed = !onlyUsed;
                rebuildVisible();
                return true;
            }
            if (inside(SCROLL_X, GRID_Y, 8, ROWS * 18, event.x(), event.y())) {
                draggingScroll = true;
                scrollTo(event.y());
                return true;
            }
        }
        if (event.button() == 1 && search != null && inside(8, 17, 90, 14, event.x(), event.y())) {
            search.setValue("");
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void scrollTo(double mouseY) {
        float t = (float) (mouseY - topPos - GRID_Y - 7) / (ROWS * 18 - 15);
        scrollRow = Mth.clamp(Math.round(t * maxScroll()), 0, maxScroll());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingScroll) {
            scrollTo(event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingScroll = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inside(GRID_X, GRID_Y, COLS * 18 + 12, ROWS * 18, mouseX, mouseY)) {
            scrollRow = Mth.clamp(scrollRow - (int) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // While typing in the search box, letters must not close the screen or swap hotbar slots.
        if (search != null && search.isFocused() && !event.isEscape()) {
            search.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }
}
