package com.ae2apotheotic.client;

import appeng.client.Point;
import appeng.client.gui.style.Blitter;
import appeng.client.gui.widgets.AETextField;
import appeng.client.gui.widgets.Scrollbar;
import appeng.client.gui.widgets.TabButton;
import appeng.util.Icon;
import com.ae2apotheotic.blockentity.GemProviderBlockEntity;
import com.ae2apotheotic.blockentity.ProviderProblem;
import com.ae2apotheotic.menu.GemProviderMenu;
import com.ae2apotheotic.registry.ModRegistry;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.client.PipelinedRenderer;
import dev.shadowsoffire.apotheosis.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.socket.gem.GemItem;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** The terminal grid selects a category. Only the lower set of slots holds patterns. */
public class GemProviderScreen extends FlatScreen<GemProviderMenu> {
    private static final int COLS = 9;
    private static final int ROWS = 3;
    private static final int GRID_X = 7;
    private static final int GRID_Y = 17;
    private static final String[] TIERS = { "I", "II", "III", "IV", "V" };

    private record Category(Component name, ItemStack icon, String searchKey, int capacity) {}

    private final List<Category> categories = new ArrayList<>();
    private final List<Integer> visible = new ArrayList<>();
    private final ItemStack[] ghosts = new ItemStack[GemProviderMenu.GEM_SLOTS];
    private final Scrollbar scrollbar = new Scrollbar().setHeight(52);
    private List<FormattedCharSequence> heading = List.of();
    private AETextField search;
    private TabButton filter;
    private boolean onlyUsed;
    private int lastSelected = -1;
    private final boolean[] installed;

    public GemProviderScreen(GemProviderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, tr("title.gems"), WITH_TABS, GemProviderMenu.HEIGHT);
        installed = new boolean[menu.categoryCount()];
        categories.add(new Category(tr("category.bulk"), new ItemStack(Apoth.Items.GEM_DUST.value()),
            "", GemProviderMenu.BULK_SLOTS));
        for (int cat = 1; cat < menu.categoryCount(); cat++) {
            Gem gem = menu.categoryGem(cat);
            var id = menu.categoryId(cat);
            ItemStack icon = gem == null ? new ItemStack(ModRegistry.GEM_UPGRADE_PATTERN.get())
                : GemItem.createStack(gem, Purity.PERFECT, 1);
            Component name = gem == null ? Component.literal(String.valueOf(id)).withStyle(ChatFormatting.RED)
                : Component.translatable(((GemItem) icon.getItem()).getGemDescriptionId(icon));
            int capacity = 0;
            for (int tier = 0; tier < GemProviderMenu.GEM_SLOTS; tier++) {
                if (GemProviderBlockEntity.tierExists(gem, tier)) {
                    capacity++;
                }
            }
            categories.add(new Category(name, icon, (name.getString() + " " + id).toLowerCase(Locale.ROOT), capacity));
        }
    }

    @Override
    protected void init() {
        super.init();
        String previous = search == null ? "" : search.getValue();
        search = addRenderableWidget(new AETextField(style, font, leftPos + 77, topPos + 3, 111, 12));
        search.setBordered(false);
        search.setMaxLength(40);
        search.setPlaceholder(tr("search"));
        search.setTooltip(Tooltip.create(tr("search.tooltip")));
        search.setTooltipDelay(Duration.ofMillis(750));
        search.setValue(previous);
        search.setResponder(value -> {
            scrollbar.setCurrentScroll(0);
            rebuildVisible();
        });
        scrollbar.setPosition(new Point(175, 18));
        filter = tab(new TabButton(Icon.PATTERN_TERMINAL_VISIBLE, tr("filter.tooltip"), b -> {
            onlyUsed = !onlyUsed;
            updateFilter();
            scrollbar.setCurrentScroll(0);
            rebuildVisible();
            if (!visible.contains(menu.selected())) {
                selectFirstMatch();
            }
        }), 82, tr("filter.tooltip"));
        updateFilter();
        addGuideButton("gem_pattern_provider", 103);
        rebuildVisible();
        updateSelection();
    }

    private void updateFilter() {
        filter.setSelected(onlyUsed);
        filter.setTooltip(Tooltip.create(Component.empty().append(tr(onlyUsed ? "filter.used" : "filter.all"))
            .append("\n").append(tr("filter.tooltip"))));
    }

    private void rebuildVisible() {
        visible.clear();
        // Bulk crushing always remains accessible, including during a search.
        visible.add(GemProviderMenu.BULK);
        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        for (int i = 1; i < categories.size(); i++) {
            installed[i] = menu.mask(i) != 0;
            if ((!onlyUsed || installed[i]) && categories.get(i).searchKey().contains(query)) {
                visible.add(i);
            }
        }
        scrollbar.setRange(0, (visible.size() + COLS - 1) / COLS - ROWS, 1);
    }

    private void selectFirstMatch() {
        select(visible.size() > 1 ? visible.get(1) : GemProviderMenu.BULK);
    }

    private void select(int cat) {
        if (cat != menu.selected()) {
            menu.selectLocally(cat);
            updateSelection();
            sendButton(GemProviderMenu.BTN_SELECT + cat);
        }
    }

    private void updateSelection() {
        lastSelected = menu.selected();
        // Reserve the counter width even if a resource pack changes the digit widths.
        heading = font.split(categories.get(lastSelected).name(), 156 - font.width("6/6"));
        int index = visible.indexOf(lastSelected);
        if (index >= 0) {
            int row = index / COLS;
            scrollbar.setCurrentScroll(Math.clamp(scrollbar.getCurrentScroll(), row - ROWS + 1, row));
        }
        Gem gem = menu.categoryGem(lastSelected);
        for (int tier = 0; tier < GemProviderBlockEntity.CRUSH_TIER; tier++) {
            ghosts[tier] = gem != null && menu.tierExists(tier)
                ? GemItem.createStack(gem, Purity.values()[tier + 1], 1) : ItemStack.EMPTY;
        }
        ghosts[GemProviderBlockEntity.CRUSH_TIER] = categories.getFirst().icon();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        scrollbar.tick();
        if (onlyUsed) {
            // Moving a pattern via the access terminal can change two categories without changing the total.
            for (int i = 1; i < installed.length; i++) {
                if (installed[i] != (menu.mask(i) != 0)) {
                    rebuildVisible();
                    break;
                }
            }
        }
        if (menu.selected() != lastSelected) {
            updateSelection();
        }
    }

    private int filled(int category) {
        return category == GemProviderMenu.BULK ? menu.bulkCount() : Integer.bitCount(menu.mask(category));
    }

    private int cellAt(double mx, double my) {
        if (!inside(GRID_X, GRID_Y, COLS * 18, ROWS * 18, mx, my)) {
            return -1;
        }
        int row = scrollbar.getCurrentScroll() + (int) (my - topPos - GRID_Y) / 18;
        int index = row * COLS + (int) (mx - leftPos - GRID_X) / 18;
        return index < visible.size() ? visible.get(index) : -1;
    }

    @Override
    protected int titleWidth() {
        return 66;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractBackground(g, mx, my, partial);
        Blitter.texture("guis/terminal.png").src(0, 0, WITH_TABS, 80).dest(leftPos, topPos).blit(g);
        if (menu.selected() == GemProviderMenu.BULK) {
            slots(g, leftPos + GemProviderMenu.BULK_X, topPos + GemProviderMenu.BULK_Y, COLS, ROWS);
        } else {
            for (int x : GemProviderMenu.GEM_SLOT_X) {
                slots(g, leftPos + x, topPos + GemProviderMenu.GEM_SLOT_Y, 1, 1);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        drawGrid(g, mx, my);
        int selected = menu.selected();
        Category category = categories.get(selected);
        String count = filled(selected) + "/" + category.capacity();
        int countX = 168 - font.width(count);
        boolean wrapped = selected != GemProviderMenu.BULK && heading.size() == 2;
        if (wrapped) {
            g.text(font, heading.getFirst(), 8, 73, text, false);
            g.text(font, heading.getLast(), 8, 83, text, false);
        } else {
            label(g, category.name(), 8, 75, countX - 12, text, mx, my);
        }
        g.text(font, count, countX, wrapped ? 78 : 75, text, false);
        if (inside(countX - 2, 73, 170 - countX, 14, mx, my)) {
            tooltip(g, Component.empty().append(tr("patterns", menu.patternCount())).append("\n")
                .append(tr("gem_provider.terminal_info")), mx, my);
        }
        if (selected != GemProviderMenu.BULK) {
            drawTiers(g, mx, my);
        }
        drawStatus(g, mx, my);
    }

    private void drawGrid(GuiGraphicsExtractor g, int mx, int my) {
        int hovered = cellAt(mx, my);
        scrollbar.drawForegroundLayer(g, scrollbar.getBounds(), relative(mx, my));
        for (int cell = 0; cell < COLS * ROWS; cell++) {
            int index = scrollbar.getCurrentScroll() * COLS + cell;
            if (index >= visible.size()) {
                break;
            }
            int cat = visible.get(index);
            int x = GRID_X + cell % COLS * 18;
            int y = GRID_Y + cell / COLS * 18;
            var category = categories.get(cat);
            if (cat == menu.selected()) {
                g.fill(x, y, x + 18, y + 18, text);
                g.fill(x + 1, y + 1, x + 17, y + 17, selection);
            } else if (cat == hovered) {
                g.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
            }
            g.fakeItem(category.icon(), x + 1, y + 1);
            int installed = filled(cat);
            if (installed > 0) {
                int w = Math.max(2, 16 * installed / category.capacity());
                g.fill(x + 1, y + 17, x + 1 + w, y + 18, installed == category.capacity() ? GOOD : WARNING);
            }
            if (cat == hovered) {
                var line = Component.translatable("gui.ae2apotheotic.category.patterns", installed, category.capacity())
                    .withStyle(ChatFormatting.GRAY);
                g.setComponentTooltipForNextFrame(font, List.of(category.name(), line), mx, my);
            }
        }
        if (visible.size() == 1 && (onlyUsed || !search.getValue().isBlank())) {
            centered(g, tr("search.none"), 88, 40, 158, text, mx, my);
        }
    }

    private void drawTiers(GuiGraphicsExtractor g, int mx, int my) {
        int y = GemProviderMenu.GEM_SLOT_Y;
        for (int i = 0; i < GemProviderMenu.GEM_SLOTS; i++) {
            boolean crush = i == GemProviderBlockEntity.CRUSH_TIER;
            int x = GemProviderMenu.GEM_SLOT_X[i];
            var caption = crush ? tr("tier.dust_short") : Component.literal(TIERS[i]);
            centered(g, caption, x + 8, y - 12, 26, text, mx, my);
            boolean exists = menu.tierExists(i);
            if (!exists) {
                icon(g, Icon.LOCKED, x, y);
            } else if (!menu.getSlot(i).hasItem()) {
                PipelinedRenderer.ghostFakeItem(g, ghosts[i], x, y);
            }
            if (i < TIERS.length - 1) {
                g.text(font, "›", x + 20, y + 4, text, false);
            }
            if (inside(x - 1, y - 13, 18, 30, mx, my) && (my < topPos + y - 1 || !menu.getSlot(i).hasItem())) {
                if (!exists) {
                    var gem = menu.categoryGem(menu.selected());
                    tooltip(g, tr("tier.locked", gem == null ? "?" : gem.getMinPurity().toComponent()), mx, my);
                } else if (crush) {
                    tooltip(g, tr("tier.crush"), mx, my);
                } else {
                    var from = Purity.values()[i];
                    tooltip(g, tr("tier.upgrade", TIERS[i], from.toComponent(), from.next().toComponent()), mx, my);
                }
            }
        }
        if (menu.problem() == ProviderProblem.NONE) {
            centered(g, tr("gem_provider.hint"), 88, 129, 162, text, mx, my);
        } else {
            centered(g, menu.problem().text(), 88, 129, 162, error, mx, my);
        }
    }

    private void drawStatus(GuiGraphicsExtractor g, int mx, int my) {
        int y = inventoryLabelY;
        int x = Math.max(75, 13 + font.width(playerInventoryTitle));
        if (menu.selected() == GemProviderMenu.BULK && menu.problem() != ProviderProblem.NONE) {
            label(g, menu.problem().text(), x, y, 168 - x, error, mx, my);
        } else {
            label(g, tr(menu.isOnline() ? "network_short" : "network_off"), x, y, 23, menu.isOnline() ? GOOD : error, mx, my);
            label(g, tr(menu.hasGemCase() ? "gem_case.short" : "gem_case.none_short"), x + 26, y, 142 - x,
                menu.hasGemCase() ? GOOD : WARNING, mx, my);
            if (inside(x, y - 1, 25, 10, mx, my)) {
                tooltip(g, tr(menu.isOnline() ? "online" : "offline"), mx, my);
            } else if (inside(x + 25, y - 1, 143 - x, 10, mx, my)) {
                tooltip(g, tr(menu.hasGemCase() ? "gem_case.found" : "gem_case.missing.tooltip"), mx, my);
            }
        }
    }

    private Point relative(double x, double y) {
        return new Point((int) x - leftPos, (int) y - topPos);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 1 && search.isMouseOver(event.x(), event.y())) {
            search.setValue("");
            setFocused(search);
            return true;
        }
        if (event.button() == 0) {
            int cat = cellAt(event.x(), event.y());
            if (cat >= 0) {
                setFocused(null);
                if (cat != menu.selected()) {
                    clickSound();
                    select(cat);
                }
                return true;
            }
            var mouse = relative(event.x(), event.y());
            if (mouse.isIn(scrollbar.getBounds())) {
                return scrollbar.onMouseDown(mouse, event.button());
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return scrollbar.onMouseDrag(relative(event.x(), event.y()), event.button()) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        scrollbar.onMouseUp(relative(event.x(), event.y()), event.button());
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (inside(GRID_X, GRID_Y, 181, ROWS * 18, x, y) && dy != 0) {
            return scrollbar.onMouseWheel(relative(x, y), Math.signum(dy));
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (search.isFocused()) {
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                if (visible.size() > 1) {
                    selectFirstMatch();
                    setFocused(null);
                }
                return true;
            }
            if (search.keyPressed(event)) {
                return true;
            }
        }
        return super.keyPressed(event);
    }
}
