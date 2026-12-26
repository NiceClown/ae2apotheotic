package com.ae2apotheotic.client;

import appeng.client.gui.style.Blitter;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.AE2Button;
import appeng.client.gui.widgets.TabButton;
import appeng.items.tools.GuideItem;
import appeng.util.Icon;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** AE2's provider frame, palette and controls, with vanilla menu and slot synchronization. */
abstract class FlatScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected static final int BODY = 176;
    protected static final int WITH_TABS = 195;
    protected static final int GOOD = 0xFF245E41;
    protected static final int WARNING = 0xFF84500B;
    private static final String PROVIDER = "guis/pattern_provider.png";
    protected final ScreenStyle style = StyleManager.loadStyleDoc("/screens/pattern_provider.json");
    protected final int text = style.getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB();
    protected final int error = style.getColor(PaletteColor.ERROR).toARGB();
    protected final int selection = style.getColor(PaletteColor.SELECTION_COLOR).toARGB();

    protected FlatScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
        inventoryLabelX = 8;
        inventoryLabelY = height - 95;
    }

    protected static Component tr(String key, Object... args) {
        return Component.translatable("gui.ae2apotheotic." + key, args);
    }

    protected void sendButton(int id) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    protected void clickSound() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    protected AE2Button button(int x, int y, int w, int h, Component label, Component tip, Runnable action) {
        var button = new AE2Button(leftPos + x, topPos + y, w, h, label, b -> action.run());
        button.setTooltip(Tooltip.create(tip));
        return addRenderableWidget(button);
    }

    protected TabButton tab(TabButton tab, int y, Component tip) {
        tab.setStyle(TabButton.Style.HORIZONTAL);
        tab.setPosition(leftPos + BODY - 3, topPos + y);
        tab.setTooltip(Tooltip.create(tip));
        return addRenderableWidget(tab);
    }

    protected void addGuideButton(String page, int y) {
        var tip = tr("guide.tooltip");
        var guide = new TabButton(Icon.HELP, tip, b -> {
            if (minecraft.player != null && menu.getCarried().isEmpty()) {
                GuidesCommon.openGuide(minecraft.player, GuideItem.GUIDE_ID,
                    PageAnchor.page(Identifier.fromNamespaceAndPath("ae2", "ae2apotheotic/" + page + ".md")));
            }
        });
        if (imageWidth == WITH_TABS) {
            tab(guide, y, tip);
        } else {
            guide.setPosition(leftPos + BODY - 25, topPos + y);
            guide.setWidth(20);
            guide.setHeight(20);
            guide.setTooltip(Tooltip.create(tip));
            addRenderableWidget(guide);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        // Keep the original top and inventory insets at 1:1. Only the plain centre strip changes height.
        int bottom = imageHeight - 98;
        Blitter.texture(PROVIDER).src(0, 0, BODY, 17).dest(leftPos, topPos).blit(g);
        Blitter.texture(PROVIDER).src(0, 17, BODY, 1).dest(leftPos, topPos + 17, BODY, bottom - 17).blit(g);
        Blitter.texture(PROVIDER).src(0, 117, BODY, 98).dest(leftPos, topPos + bottom).blit(g);
    }

    protected static void slots(GuiGraphicsExtractor g, int x, int y, int cols, int rows) {
        Blitter.texture(PROVIDER).src(7, 130, cols * 18, rows * 18).dest(x - 1, y - 1).blit(g);
    }

    protected static void icon(GuiGraphicsExtractor g, Icon icon, int x, int y) {
        Blitter.icon(icon).dest(x, y).blit(g);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        label(g, title, 8, 6, titleWidth(), text, mouseX, mouseY);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, text, false);
    }

    protected int titleWidth() {
        return imageWidth == WITH_TABS ? 160 : 140;
    }

    /** Keep font pixels aligned, including in languages with long item names. */
    protected void label(GuiGraphicsExtractor g, Component value, int x, int y, int width, int color, int mx, int my) {
        if (font.width(value) <= width) {
            g.text(font, value, x, y, color, false);
        } else {
            String shortText = font.plainSubstrByWidth(value.getString(), width - font.width("…")) + "…";
            g.text(font, shortText, x, y, color, false);
            if (inside(x, y - 1, width, 11, mx, my)) {
                tooltip(g, value, mx, my);
            }
        }
    }

    protected void centered(GuiGraphicsExtractor g, Component value, int cx, int y, int width, int color, int mx, int my) {
        label(g, value, cx - Math.min(width, font.width(value)) / 2, y, width, color, mx, my);
    }

    protected void tooltip(GuiGraphicsExtractor g, Component value, int mouseX, int mouseY) {
        g.setTooltipForNextFrame(font, font.split(value, Math.min(210, width - 24)), mouseX, mouseY);
    }

    protected boolean inside(int x, int y, int w, int h, double mouseX, double mouseY) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + w && mouseY >= topPos + y && mouseY < topPos + y + h;
    }
}
