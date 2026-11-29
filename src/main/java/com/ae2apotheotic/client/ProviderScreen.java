package com.ae2apotheotic.client;

import com.ae2apotheotic.blockentity.InfusionProviderBlockEntity;
import com.ae2apotheotic.blockentity.ProviderProblem;
import com.ae2apotheotic.menu.ProviderMenu;
import dev.shadowsoffire.apotheosis.client.PipelinedRenderer;
import dev.shadowsoffire.apothic_enchanting.Ench;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** GUI of the Infusion Pattern Provider: 3x3 pattern bay, arcane status card, vertical liquid XP tank, and XP controls. */
public class ProviderScreen extends FlatScreen<ProviderMenu> {
    private static final int ACCENT = 0xFFB84D9E;
    private static final int XP_BRIGHT = 0xFF70D44B;
    private static final int XP_DARK = 0xFF3B8A2A;
    private static final int XP_MENISCUS = 0xFFA8F57A;

    private static final int CARD_X0 = 65;
    private static final int CARD_Y0 = 18;
    private static final int CARD_X1 = 145;
    private static final int CARD_Y1 = 74;

    private static final int TANK_X0 = 148;
    private static final int TANK_Y0 = 18;
    private static final int TANK_X1 = 169;
    private static final int TANK_Y1 = 74;

    private static final int BTN_Y = 76;
    private static final int BTN_H = 13;
    private static final int[] BTN_X = { 65, 101, 136 };
    private static final int[] BTN_W = { 34, 33, 33 };
    private static final int[] BTN_IDS = {
        ProviderMenu.BUTTON_DEPOSIT_LEVEL,
        ProviderMenu.BUTTON_DEPOSIT_ALL,
        ProviderMenu.BUTTON_WITHDRAW_ALL
    };
    private static final String[] BTN_KEYS = {
        "gui.ae2apotheotic.xp.deposit_level",
        "gui.ae2apotheotic.xp.deposit_all",
        "gui.ae2apotheotic.xp.withdraw"
    };

    private static final String[] ICON_XP_ORB = {
        " ### ",
        "#+###",
        "#####",
        "#####",
        " ### "
    };

    private static final String[] ICON_EXT_ARROW = {
        "  +  ",
        " +++ ",
        "#####",
        "  #  ",
        " ### "
    };

    private final ItemStack ravenTableIcon = new ItemStack(Ench.Items.RAVEN_ENCHANTING_TABLE.value());
    private final ItemStack vanillaTableIcon = new ItemStack(Items.ENCHANTING_TABLE);
    private int animTick;

    public ProviderScreen(ProviderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("gui.ae2apotheotic.title.infusion_provider"), 176, 196, ACCENT);
        this.inventoryLabelY = 104;
    }

    @Override
    protected void init() {
        super.init();
        addGuideButton("ae2apotheotic/infusion_pattern_provider.md");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        animTick++;
    }

    @Override
    protected void extractPanel(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        // Recessed steel bay framing the 3x3 pattern matrix
        drawSlotTray(g, x + 6, y + 18, x + 62, y + 74);
        // Dark slate machine status card
        drawInset(g, x + CARD_X0, y + CARD_Y0, x + CARD_X1, y + CARD_Y1);
        // Subtle amethyst top indicator hairline inside the status card
        g.fill(x + CARD_X0 + 2, y + CARD_Y0 + 1, x + CARD_X1 - 2, y + CARD_Y0 + 2, 0x55B84D9E);
        // Vertical glass liquid XP tank
        drawXpTank(g, x + TANK_X0, y + TANK_Y0, TANK_X1 - TANK_X0, TANK_Y1 - TANK_Y0);
        // Problem banner when an error occurred
        if (menu.problem() != ProviderProblem.NONE) {
            drawBanner(g, x + 7, y + 91, x + imageWidth - 7, y + 102, 0xFF9E343B, 0xFF471E22);
        }
    }

    private void drawXpTank(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        drawInset(g, x, y, x + w, y + h);
        int ix = x + 2;
        int iy = y + 2;
        int iw = w - 4;
        int ih = h - 4;
        // Deep glass chamber backing
        g.fillGradient(ix, iy, ix + iw, iy + ih, 0xFF14181F, 0xFF1B212A);

        int stored = menu.storedXp();
        int cap = Math.max(1, menu.xpCapacity());
        if (stored > 0) {
            float ratio = Mth.clamp(stored / (float) cap, 0F, 1F);
            int fillH = Math.max(3, Math.round(ratio * ih));
            int topY = iy + ih - fillH;
            // Rich liquid XP emerald gradient
            g.fillGradient(ix, topY, ix + iw, iy + ih, XP_BRIGHT, XP_DARK);
            // Bright meniscus rim
            g.fill(ix, topY, ix + iw, topY + 1, XP_MENISCUS);
            // Subtle rising XP shimmer bubbles inside the fluid
            if (fillH >= 6) {
                int span = fillH - 3;
                int b1y = topY + 2 + ((span - (animTick / 4) % span) % span);
                int b2y = topY + 2 + ((span - ((animTick / 5) + span / 2) % span) % span);
                g.fill(ix + 4, b1y, ix + 6, b1y + 1, 0x88D8FFA8);
                g.fill(ix + iw - 5, b2y, ix + iw - 4, b2y + 2, 0x66B8FA8C);
            }
        }

        // Translucent vertical glass specular reflection streak
        g.fill(ix + 2, iy + 1, ix + 4, iy + ih - 1, 0x24FFFFFF);
        g.fill(ix + iw - 2, iy + 1, ix + iw - 1, iy + ih - 1, 0x1A000000);

        // Etched gauge graduation ticks at 25%, 50%, 75%
        for (int q = 1; q <= 3; q++) {
            int ty = iy + Math.round(ih * q / 4F);
            int tickW = q == 2 ? 6 : 4;
            g.fill(ix + iw - tickW, ty, ix + iw, ty + 1, 0x99DCE4F0);
            g.fill(ix + iw - tickW, ty + 1, ix + iw, ty + 2, 0x66101418);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);

        // ---- Row 1: ME Network LED + status ----
        boolean online = menu.isOnline();
        drawLed(g, CARD_X0 + 4, CARD_Y0 + 5, online ? 0xFF4CD868 : 0xFFE04848);
        fitText(g, Component.translatable(online ? "gui.ae2apotheotic.online" : "gui.ae2apotheotic.offline"),
            CARD_X0 + 12, CARD_Y0 + 4, 65, online ? 0xFF6AE07A : 0xFFFF7A7A);

        // Hairline divider
        g.fill(CARD_X0 + 3, CARD_Y0 + 13, CARD_X1 - 3, CARD_Y0 + 14, 0xFF303545);

        // ---- Row 2: Real enchanting table item icon + status + pattern count ----
        int flags = menu.machineFlags();
        int iconX = CARD_X0 + 4;
        int iconY = CARD_Y0 + 16;
        Component machine;
        int machineColor;
        if ((flags & InfusionProviderBlockEntity.FLAG_RAVEN) != 0) {
            g.fakeItem(ravenTableIcon, iconX, iconY);
            machine = Component.translatable("gui.ae2apotheotic.table.raven");
            machineColor = 0xFF6AE07A;
        } else if ((flags & InfusionProviderBlockEntity.FLAG_TABLE) != 0) {
            g.fakeItem(vanillaTableIcon, iconX, iconY);
            machine = Component.translatable("gui.ae2apotheotic.table.shelves");
            machineColor = 0xFFE8C458;
        } else {
            // Dim ghost enchanting table + crisp red X badge when no table is adjacent
            PipelinedRenderer.ghostFakeItem(g, vanillaTableIcon, iconX, iconY);
            g.fill(iconX + 9, iconY + 9, iconX + 16, iconY + 16, 0xCC261014);
            drawCross(g, iconX + 12, iconY + 12, 0xFFFF5A5A);
            machine = Component.translatable("gui.ae2apotheotic.table.missing");
            machineColor = 0xFFFF7A7A;
        }
        fitText(g, machine, CARD_X0 + 23, CARD_Y0 + 16, 54, machineColor);
        fitText(g, Component.translatable("gui.ae2apotheotic.patterns", menu.patternCount()),
            CARD_X0 + 23, CARD_Y0 + 25, 54, TEXT_LIGHT);

        // Hairline divider
        g.fill(CARD_X0 + 3, CARD_Y0 + 34, CARD_X1 - 3, CARD_Y0 + 35, 0xFF303545);

        // ---- Row 3: XP buffer & external XP readouts ----
        drawBitmap(g, CARD_X0 + 4, CARD_Y0 + 37, ICON_XP_ORB, XP_BRIGHT, XP_MENISCUS);
        fitText(g, Component.translatable("gui.ae2apotheotic.xp.stored", menu.storedXp()),
            CARD_X0 + 12, CARD_Y0 + 36, 65, 0xFF96EC72);

        drawBitmap(g, CARD_X0 + 4, CARD_Y0 + 46, ICON_EXT_ARROW, 0xFF56B8A8, 0xFF94ECE0);
        fitText(g, Component.translatable("gui.ae2apotheotic.xp.nearby", menu.nearbyXp()),
            CARD_X0 + 12, CARD_Y0 + 45, 65, 0xFF7AD8B8);

        // ---- Unified compact beveled XP buttons ----
        for (int i = 0; i < 3; i++) {
            boolean enabled = i != 2 || menu.storedXp() > 0;
            boolean hovered = enabled && inside(BTN_X[i], BTN_Y, BTN_W[i], BTN_H, mouseX, mouseY);
            drawFlatButton(g, BTN_X[i], BTN_Y, BTN_W[i], BTN_H, Component.translatable(BTN_KEYS[i]), hovered, enabled, false);
        }

        // ---- Problem banner text ----
        ProviderProblem problem = menu.problem();
        if (problem != ProviderProblem.NONE) {
            centeredFit(g, problem.text(), imageWidth / 2, 93, imageWidth - 20, 0xFFFFB2B6);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int i = 0; i < 3; i++) {
                boolean enabled = i != 2 || menu.storedXp() > 0;
                if (enabled && inside(BTN_X[i], BTN_Y, BTN_W[i], BTN_H, event.x(), event.y())) {
                    clickSound();
                    sendButton(BTN_IDS[i]);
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
        for (int i = 0; i < 3; i++) {
            if (inside(BTN_X[i], BTN_Y, BTN_W[i], BTN_H, mouseX, mouseY)) {
                tooltip(g, Component.translatable(BTN_KEYS[i] + ".tooltip"), mouseX, mouseY);
                return;
            }
        }
        if (inside(TANK_X0, TANK_Y0, TANK_X1 - TANK_X0, TANK_Y1 - TANK_Y0, mouseX, mouseY)
            || inside(CARD_X0, CARD_Y0 + 35, CARD_X1 - CARD_X0, CARD_Y1 - (CARD_Y0 + 35), mouseX, mouseY)) {
            int stored = menu.storedXp();
            int cap = menu.xpCapacity();
            String ratio = cap > 0 ? stored + " / " + cap : String.valueOf(stored);
            List<FormattedCharSequence> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.ae2apotheotic.xp.stored", ratio).withStyle(ChatFormatting.GREEN).getVisualOrderText());
            lines.add(Component.translatable("gui.ae2apotheotic.xp.nearby", menu.nearbyXp()).withStyle(ChatFormatting.AQUA).getVisualOrderText());
            lines.addAll(font.split(Component.translatable("gui.ae2apotheotic.xp.tooltip").withStyle(ChatFormatting.GRAY), TOOLTIP_WIDTH));
            g.setTooltipForNextFrame(font, lines, mouseX, mouseY);
        } else if (inside(CARD_X0 + 3, CARD_Y0 + 15, CARD_X1 - CARD_X0 - 6, 19, mouseX, mouseY)) {
            int flags = menu.machineFlags();
            String key = (flags & InfusionProviderBlockEntity.FLAG_RAVEN) != 0
                ? "gui.ae2apotheotic.table.raven"
                : (flags & InfusionProviderBlockEntity.FLAG_TABLE) != 0
                    ? "gui.ae2apotheotic.table.shelves"
                    : "gui.ae2apotheotic.table.missing";
            tooltip(g, Component.translatable(key), mouseX, mouseY);
        }
    }
}
