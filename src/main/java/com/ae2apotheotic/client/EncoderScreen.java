package com.ae2apotheotic.client;

import static com.ae2apotheotic.blockentity.EncoderBlockEntity.MODE_CRUSH;
import static com.ae2apotheotic.blockentity.EncoderBlockEntity.MODE_INFUSION;
import static com.ae2apotheotic.blockentity.EncoderBlockEntity.MODE_UPGRADE;

import appeng.client.gui.style.Blitter;
import appeng.client.gui.widgets.AE2Button;
import appeng.client.gui.widgets.TabButton;
import appeng.util.Icon;
import com.ae2apotheotic.encoder.EncoderLogic;
import com.ae2apotheotic.encoder.EncoderStatus;
import com.ae2apotheotic.menu.EncoderMenu;
import com.ae2apotheotic.pattern.GemCrushEncoding.CrushMode;
import com.ae2apotheotic.pattern.GemKeys;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.client.PipelinedRenderer;
import dev.shadowsoffire.apotheosis.socket.gem.GemItem;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apothic_enchanting.Ench;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class EncoderScreen extends FlatScreen<EncoderMenu> {
    private static final String[] MODES = { "upgrade", "crush", "infusion" };
    private static final String[] GRADES = { "I", "II", "III", "IV", "V", "VI" };
    private static final Purity[] PURITIES = Purity.values();
    private static final String[] STATS = { "eterna", "quanta", "arcana" };
    private static final int[] STAT_COLORS = { 0xFF69BC61, 0xFFDA6868, 0xFFB486E5 };
    private static final int BAR_X = 49;
    private static final int BAR_WIDTH = 66;
    private static final int FIRST_STAT_Y = 46;

    private final ItemStack[] modes;
    private final ItemStack book = new ItemStack(Items.BOOK);
    private final TabButton[] tabs = new TabButton[3];
    private final ChoiceButton[] purities = new ChoiceButton[PURITIES.length];
    private final ChoiceButton[] crushing = new ChoiceButton[3];
    private final AE2Button[] decrease = new AE2Button[3];
    private final AE2Button[] increase = new AE2Button[3];
    private Selector left;
    private Selector right;
    private Selector recipe;
    private Selector infusion;
    private AE2Button auto;
    private AE2Button encode;

    public EncoderScreen(EncoderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, tr("title.encoder_short"), WITH_TABS, EncoderMenu.HEIGHT);
        var gems = GemKeys.sortedGems();
        modes = new ItemStack[] {
            gems.isEmpty() ? new ItemStack(Apoth.Items.GEM.value()) : GemItem.createStack(gems.getFirst(), Purity.PERFECT, 1),
            new ItemStack(Apoth.Items.GEM_DUST.value()),
            new ItemStack(Ench.Items.RAVEN_ENCHANTING_TABLE.value())
        };
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < modes.length; i++) {
            int id = EncoderMenu.BTN_MODE + i;
            var name = tr("mode." + MODES[i]);
            tabs[i] = tab(new TabButton(modes[i], name, b -> sendButton(id)), 18 + i * 21,
                Component.empty().append(name).append("\n").append(tr("mode." + MODES[i] + ".tooltip")));
        }
        addGuideButton("pattern_encoder", 106);
        for (int i = 0; i < purities.length; i++) {
            int id = EncoderMenu.BTN_PURITY_SET + i;
            purities[i] = addRenderableWidget(new ChoiceButton(32 + i * 23, 21, 21, Component.literal(GRADES[i]),
                PURITIES[i].toComponent(), id));
        }
        for (var mode : CrushMode.values()) {
            int i = mode.ordinal();
            crushing[i] = addRenderableWidget(new ChoiceButton(7 + i * 55, 86, 52,
                tr("crush_mode.short." + mode.getSerializedName()), tr("crush_mode.tip." + mode.getSerializedName()),
                EncoderMenu.BTN_CRUSH_SET + i));
        }

        left = selector(52, 86, EncoderMenu.D_LEFT_INDEX, EncoderMenu.BTN_LEFT_PREV, "material.left", "material.left");
        right = selector(100, 86, EncoderMenu.D_RIGHT_INDEX, EncoderMenu.BTN_RIGHT_PREV, "material.right", "material.right");
        recipe = selector(147, 86, EncoderMenu.D_RECIPE_INDEX, EncoderMenu.BTN_RECIPE_PREV, "recipe.prev", "recipe.next");
        infusion = selector(65, 22, EncoderMenu.D_RECIPE_INDEX, EncoderMenu.BTN_RECIPE_PREV, "recipe.prev", "recipe.next");
        for (int i = 0; i < STATS.length; i++) {
            decrease[i] = statButton(i, false);
            increase[i] = statButton(i, true);
        }
        auto = button(126, 88, 43, 15, tr("auto"), tr("auto.tooltip"), () -> sendButton(EncoderMenu.BTN_AUTO_STATS));
        encode = button(31, 118, 114, 20, tr("encode"), tr("encode.tooltip"),
            () -> sendButton(chain() ? EncoderMenu.BTN_ENCODE_CHAIN : EncoderMenu.BTN_ENCODE));
        updateControls();
    }

    private final class ChoiceButton extends AE2Button {
        private boolean selected;

        ChoiceButton(int x, int y, int w, Component name, Component tip, int id) {
            super(leftPos + x, topPos + y, w, 17, name, b -> sendButton(id));
            setTooltip(Tooltip.create(tip));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
            if (selected) {
                g.blitSprite(RenderPipelines.GUI_TEXTURED, SPRITES.get(true, true), getX(), getY(), width, height);
                renderButtonText(g, font, 2, text, 0);
            } else {
                super.extractContents(g, mx, my, partial);
            }
        }
    }

    private boolean chain() {
        return menu.mode() == MODE_UPGRADE && minecraft.hasShiftDown();
    }

    private boolean hasInfusion() {
        return menu.mode() == MODE_INFUSION && menu.get(EncoderMenu.D_RECIPE_COUNT) > 0;
    }

    private AE2Button statButton(int stat, boolean plus) {
        int id = EncoderMenu.BTN_STAT + stat * 4 + (plus ? 1 : 0);
        return button(plus ? 155 : 140, FIRST_STAT_Y + stat * 15 - 3, 14, 14,
            Component.literal(plus ? "+" : "-"), tr("stat.tooltip"),
            () -> sendButton(id + (minecraft.hasShiftDown() ? 2 : 0)));
    }

    /** Index and count are adjacent in the synced menu, as are the two direction commands. */
    private Selector selector(int cx, int y, int index, int previous, String back, String forward) {
        var prev = button(cx - 22, y, 12, 15, Component.literal("<"), tr(back),
            () -> sendButton(previous));
        var next = button(cx + 10, y, 12, 15, Component.literal(">"), tr(forward),
            () -> sendButton(previous + 1));
        return new Selector(prev, next, index, cx, y);
    }

    private record Selector(AE2Button prev, AE2Button next, int index, int x, int y) {
        void show(boolean visible) {
            prev.visible = next.visible = visible;
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
        updateControls();
        super.extractContents(g, mx, my, partial);
    }

    private void updateControls() {
        int mode = menu.mode();
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].setSelected(mode == i);
        }
        for (int i = 0; i < purities.length; i++) {
            var button = purities[i];
            button.selected = menu.get(EncoderMenu.D_PURITY) == i;
            button.visible = mode != MODE_INFUSION && !(mode == MODE_CRUSH && crushMode() == CrushMode.ANY);
            button.active = menu.get(EncoderMenu.D_PURITY) >= 0 && i >= menu.get(EncoderMenu.D_PURITY_MIN)
                && i <= menu.get(EncoderMenu.D_PURITY_MAX);
        }
        for (int i = 0; i < crushing.length; i++) {
            crushing[i].visible = mode == MODE_CRUSH;
            crushing[i].selected = menu.get(EncoderMenu.D_CRUSH_MODE) == i;
        }
        left.show(mode == MODE_UPGRADE && menu.get(EncoderMenu.D_LEFT_COUNT) > 1);
        right.show(mode == MODE_UPGRADE && menu.get(EncoderMenu.D_RIGHT_COUNT) > 1);
        recipe.show(mode == MODE_UPGRADE && menu.get(EncoderMenu.D_RECIPE_COUNT) > 1);
        infusion.show(mode == MODE_INFUSION && menu.get(EncoderMenu.D_RECIPE_COUNT) > 1);
        auto.visible = hasInfusion();
        for (int i = 0; i < STATS.length; i++) {
            decrease[i].visible = increase[i].visible = auto.visible;
            int value = menu.get(EncoderMenu.D_ETERNA + i);
            decrease[i].active = value > 0;
            increase[i].active = value < 100;
        }
        encode.active = menu.canEncode();
        encode.setMessage(tr(chain() ? "encode.chain" : "encode"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractBackground(g, mx, my, partial);
        for (int i = 0; i <= EncoderMenu.SLOT_OUTPUT; i++) {
            var slot = menu.getSlot(i);
            slots(g, leftPos + slot.x, topPos + slot.y, 1, 1);
        }
        // Read-only ingredient and result wells from AE2's pattern encoding terminal.
        boolean table = menu.mode() == MODE_INFUSION;
        if (!table) {
            Blitter.texture("guis/pattern.png").src(7, 85, 126, 27).dest(leftPos + 7, topPos + 56, 162, 27).blit(g);
            Blitter.texture("guis/pattern.png").src(7, 152, 110, 1).dest(leftPos + 7, topPos + 83, 162, 1).blit(g);
            ingredient(g, 11, 63);
            if (menu.mode() == MODE_UPGRADE) {
                ingredient(g, 44, 63);
                ingredient(g, 92, 63);
            }
            Blitter.texture("guis/pattern_modes.png").src(64, 25, 26, 16).dest(leftPos + 113, topPos + 63).blit(g);
        } else {
            ingredient(g, 110, 22);
        }
        Blitter.texture("guis/pattern_modes.png").src(94, 21, 24, 24)
            .dest(leftPos + (table ? 144 : 142), topPos + (table ? 18 : 59)).blit(g);
    }

    private void ingredient(GuiGraphicsExtractor g, int x, int y) {
        Blitter.texture("guis/pattern_modes.png").src(6, 6, 18, 18).dest(leftPos + x - 1, topPos + y - 1).blit(g);
    }

    @Override
    protected int titleWidth() {
        return 96;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        var name = tr("mode." + MODES[menu.mode()]);
        label(g, name, 168 - Math.min(62, font.width(name)), 6, 62, text, mx, my);
        if (!menu.getSlot(EncoderMenu.SLOT_SAMPLE).hasItem()) {
            PipelinedRenderer.ghostFakeItem(g, menu.mode() == MODE_INFUSION ? book : modes[0], 8, 22);
            if (inside(7, 21, 18, 18, mx, my)) {
                tooltip(g, tr("sample.tooltip"), mx, my);
            }
        }
        if (!menu.getSlot(EncoderMenu.SLOT_BLANK).hasItem()) {
            icon(g, Icon.BACKGROUND_BLANK_PATTERN, 8, 120);
            if (inside(7, 119, 18, 18, mx, my)) {
                tooltip(g, tr("blank.tooltip"), mx, my);
            }
        }
        if (!menu.getSlot(EncoderMenu.SLOT_OUTPUT).hasItem()) {
            icon(g, Icon.BACKGROUND_ENCODED_PATTERN, 152, 120);
        }
        if (menu.mode() == MODE_INFUSION) {
            drawInfusion(g, mx, my);
        } else {
            drawGem(g, mx, my);
        }
        EncoderStatus status = menu.status();
        Component feedback = status.isOk() && !menu.canEncode()
            ? tr(menu.getSlot(EncoderMenu.SLOT_OUTPUT).hasItem() ? "status.output_full" : "status.need_blank")
            : status.text();
        int color = status.isOk() ? (menu.canEncode() ? GOOD : WARNING) : status == EncoderStatus.NO_SAMPLE ? text : error;
        centered(g, feedback, 88, 107, 162, color, mx, my);
    }

    private CrushMode crushMode() {
        return CrushMode.byId(menu.get(EncoderMenu.D_CRUSH_MODE));
    }

    private void drawGem(GuiGraphicsExtractor g, int mx, int my) {
        int selected = menu.get(EncoderMenu.D_PURITY);
        boolean upgrade = menu.mode() == MODE_UPGRADE;
        if (purities[0].visible) {
            for (int i = 0; i < purities.length; i++) {
                int x = 32 + i * 23;
                if (purities[i].active || (upgrade && selected >= 0 && i == selected + 1)) {
                    g.fill(x + 2, 38, x + 19, 40, 0xFF000000 | PURITIES[i].getColor().getValue());
                }
            }
        } else {
            centered(g, tr("crush_mode.any"), 100, 26, 134, WARNING, mx, my);
        }
        if (selected >= 0 && selected < PURITIES.length) {
            var from = PURITIES[selected];
            String desc = from.toComponent().getString();
            if (upgrade && selected + 1 < PURITIES.length) {
                desc += " → " + from.next().toComponent().getString();
            }
            centered(g, Component.literal(desc), 88, 46, 162, text, mx, my);
        } else if (upgrade || crushMode() == CrushMode.EXACT) {
            centered(g, tr("sample.gem"), 88, 46, 162, text, mx, my);
        } else {
            centered(g, tr("crush.any_hint"), 88, 46, 162, WARNING, mx, my);
        }
        if (upgrade) {
            g.text(font, "+", 33, 67, text, false);
            g.text(font, "+", 73, 67, text, false);
            drawCounter(g, left, mx, my);
            drawCounter(g, right, mx, my);
            drawCounter(g, recipe, mx, my);
            if (!left.prev.visible && !right.prev.visible && !recipe.prev.visible) {
                centered(g, tr("chain_hint"), 88, 89, 162, text, mx, my);
            }
        } else if (menu.status().isOk()) {
            int dust = menu.resultCount();
            centered(g, dust == 1 ? tr("crush.ratio.one") : tr("crush.ratio.many", dust), 70, 67, 82, text, mx, my);
        }
    }

    private void drawCounter(GuiGraphicsExtractor g, Selector selector, int mx, int my) {
        if (selector.prev.visible) {
            int value = menu.get(selector.index) + 1;
            String number = value + "/" + menu.get(selector.index + 1);
            boolean compact = font.width(number) > 20;
            centered(g, Component.literal(compact ? String.valueOf(value) : number), selector.x, selector.y + 4, 20, text, mx, my);
            if (compact && inside(selector.x - 10, selector.y, 20, 15, mx, my)) {
                tooltip(g, Component.literal(number), mx, my);
            }
        }
    }

    private void drawInfusion(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, "→", 131, 26, text, false);
        if (!hasInfusion()) {
            centered(g, tr("sample"), 65, 26, 74, text, mx, my);
            var lines = font.split(tr("infusion.hint"), 154);
            for (int i = 0; i < lines.size(); i++) {
                var line = lines.get(i);
                g.text(font, line, 88 - font.width(line) / 2, 60 + i * 10, text, false);
            }
            return;
        }
        if (infusion.prev.visible) {
            drawCounter(g, infusion, mx, my);
        } else {
            centered(g, tr("recipe.counter", 1, 1), 66, 26, 77, text, mx, my);
        }
        for (int i = 0; i < STATS.length; i++) {
            drawStat(g, i, mx, my);
        }
        label(g, tr("xp_cost", menu.xpCost()), 8, 92, 114, GOOD, mx, my);
    }

    private void drawStat(GuiGraphicsExtractor g, int index, int mx, int my) {
        int y = FIRST_STAT_Y + index * 15;
        int value = menu.get(EncoderMenu.D_ETERNA + index);
        int min = Math.max(0, menu.get(EncoderMenu.D_REQ_ETERNA + index));
        int max = menu.get(EncoderMenu.D_MAX_ETERNA + index);
        int upper = max == EncoderLogic.NO_VALUE ? 1000 : max;
        int cap = index == 0 ? menu.get(EncoderMenu.D_PLAYER_MAX_ETERNA) : 100;
        boolean valid = value * 10 >= min && value * 10 <= upper && value <= cap;
        var stat = tr(STATS[index]);
        label(g, stat, 8, y, 39, text, mx, my);
        String amount = String.valueOf(value);
        g.text(font, amount, 137 - font.width(amount), y, valid ? text : error, false);

        boolean hover = inside(BAR_X - 1, y - 2, BAR_WIDTH + 2, 12, mx, my);
        g.fill(BAR_X - 1, y - 1, BAR_X + BAR_WIDTH + 1, y + 8, hover ? selection : text);
        g.fill(BAR_X, y, BAR_X + BAR_WIDTH, y + 7, 0xFF696F88);
        int thumb = barX(value * 10);
        g.fill(BAR_X, y, thumb, y + 7, STAT_COLORS[index]);
        g.fill(barX(min), y + 6, barX(upper) + 1, y + 8, 0xFF26593F);
        if (cap < 100) {
            g.fill(barX(cap * 10), y - 2, barX(cap * 10) + 1, y + 7, error);
        }
        g.fill(thumb, y - 1, thumb + 1, y + 8, 0xFFFFFFFF);
        if (hover) {
            String range = max == EncoderLogic.NO_VALUE ? "≥ " + decimal(min) : decimal(min) + " – " + decimal(max);
            var tip = Component.empty().append(tr("stat.bar", stat, range));
            if (index == 0) {
                tip.append("\n").append(tr("max_eterna", cap));
            }
            tooltip(g, tip, mx, my);
        }
    }

    private static int barX(int tenths) {
        return BAR_X + Math.round((BAR_WIDTH - 1) * Math.clamp(tenths, 0, 1000) / 1000f);
    }

    private static String decimal(int tenths) {
        return tenths % 10 == 0 ? String.valueOf(tenths / 10) : String.format("%.1f", tenths / 10.0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && hasInfusion()) {
            for (int i = 0; i < STATS.length; i++) {
                if (inside(BAR_X - 1, FIRST_STAT_Y + i * 15 - 2, BAR_WIDTH + 2, 12, event.x(), event.y())) {
                    int x = Math.clamp((int) event.x() - leftPos - BAR_X, 0, BAR_WIDTH - 1);
                    int value = Math.round(100f * x / (BAR_WIDTH - 1));
                    sendButton(EncoderMenu.BTN_STAT_SET + i * 101 + value);
                    clickSound();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
