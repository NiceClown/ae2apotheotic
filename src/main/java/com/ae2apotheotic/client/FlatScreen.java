package com.ae2apotheotic.client;

import appeng.items.tools.GuideItem;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/**
 * Container screen in a cohesive "AE2 cool steel x Apotheotic arcane slate" style, drawn procedurally with crisp
 * pixel chrome, unified beveled buttons, dark display insets, and an external AE2-style GuideME side tab.
 */
abstract class FlatScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    // ---- AE2 cool silver-steel window chrome ----
    protected static final int WIN_BORDER = 0xFF1F232B;
    protected static final int WIN_HIGHLIGHT = 0xFFE4E8F0;
    protected static final int WIN_SHADOW = 0xFF6D7380;
    protected static final int WIN_CORNER_MID = 0xFFA4ABB8;
    protected static final int WIN_BG = 0xFFC6CBD4;

    // ---- Recessed steel & dark-display slot frames ----
    protected static final int SLOT_SHADOW = 0xFF4A505E;
    protected static final int SLOT_HIGHLIGHT = 0xFFE2E6EE;
    protected static final int SLOT_BG = 0xFF8E95A3;
    protected static final int DARK_SLOT_SHADOW = 0xFF101218;
    protected static final int DARK_SLOT_EDGE = 0xFF3A3F4E;
    protected static final int DARK_SLOT_BG = 0xFF282B36;

    // ---- Apotheotic dark slate display inset ----
    protected static final int INSET_FRAME = 0xFF3E4352;
    protected static final int INSET_SHADOW = 0xFF12131A;
    protected static final int INSET_BG = 0xFF20222B;

    // ---- Unified text palette ----
    protected static final int TEXT = 0xFF2B2F3A;
    protected static final int TEXT_GREEN = 0xFF1E7A2E;
    protected static final int TEXT_RED = 0xFFC02A2A;
    protected static final int TEXT_YELLOW = 0xFF9E7410;
    protected static final int TEXT_GRAY = 0xFF5D6474;
    protected static final int TEXT_LIGHT = 0xFFEAEEF5;
    protected static final int TEXT_DIM = 0xFF939AA8;
    /** Width of tooltips that are wrapped by {@link #tooltip}. */
    protected static final int TOOLTIP_WIDTH = 200;

    private static final int GUIDE_TAB_Y = 6;
    private static final int GUIDE_TAB_W = 19;
    private static final int GUIDE_TAB_H = 19;

    private static final String[] GLYPH_QUESTION = {
        " +++ ",
        "+   +",
        "   ++",
        "  ++ ",
        "  +  ",
        "     ",
        "  +  "
    };

    private static final String[] GLYPH_CHECK = {
        "     +",
        "    ++",
        "+  ++ ",
        "++++  ",
        " ++   "
    };

    protected final int accent;
    private @Nullable String guidePage;

    protected FlatScreen(T menu, Inventory inventory, Component title, int width, int height, int accent) {
        super(menu, inventory, title, width, height);
        this.accent = accent;
    }

    protected void sendButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    protected void clickSound() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    protected boolean shiftDown() {
        return minecraft != null && minecraft.hasShiftDown();
    }

    protected void addGuideButton(String page) {
        this.guidePage = page;
    }

    private void openGuide() {
        if (guidePage == null) {
            return;
        }
        try {
            if (minecraft != null && minecraft.player != null) {
                GuidesCommon.openGuide(
                    minecraft.player,
                    GuideItem.GUIDE_ID,
                    PageAnchor.page(Identifier.fromNamespaceAndPath("ae2", guidePage))
                );
            }
        } catch (Throwable ignored) {}
    }

    protected boolean insideGuideTab(double mouseX, double mouseY) {
        return guidePage != null && inside(imageWidth, GUIDE_TAB_Y + 1, GUIDE_TAB_W - 2, GUIDE_TAB_H - 2, mouseX, mouseY);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop) {
        if (insideGuideTab(mouseX, mouseY)) {
            return false;
        }
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && insideGuideTab(event.x(), event.y())) {
            clickSound();
            openGuide();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Override to render specific slots (inside dark display panels) with dark-slate recessed borders. */
    protected boolean isDarkSlot(Slot slot) {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        int x = leftPos;
        int y = topPos;
        drawWindow(g, x, y, imageWidth, imageHeight, accent);
        if (guidePage != null) {
            drawGuideSideTab(g, x, y, insideGuideTab(mouseX, mouseY));
        }
        extractPanel(g, x, y, mouseX, mouseY);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                if (isDarkSlot(slot)) {
                    drawDarkSlot(g, x + slot.x - 1, y + slot.y - 1);
                } else {
                    drawSlot(g, x + slot.x - 1, y + slot.y - 1);
                }
            }
        }
    }

    /** Extra background decoration, in absolute screen coordinates. */
    protected void extractPanel(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {}

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        // Guide button sits on an external side tab, freeing the entire header for full EN/RU titles.
        fitText(g, title, titleLabelX, titleLabelY, imageWidth - titleLabelX - 8, TEXT);
        fitText(g, playerInventoryTitle, inventoryLabelX, inventoryLabelY, imageWidth - inventoryLabelX - 8, TEXT);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractTooltip(g, mouseX, mouseY);
        if (insideGuideTab(mouseX, mouseY)) {
            tooltip(g, Component.translatable("gui.ae2apotheotic.guide.tooltip"), mouseX, mouseY);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Window & panel chrome

    /** 1px notched cool silver-steel AE2 window with anodized top accent trim. */
    protected static void drawWindow(GuiGraphicsExtractor g, int x, int y, int w, int h, int accentColor) {
        // Outer notched 1px outline (4 outer corner pixels omitted for crisp chamfered corners)
        g.fill(x + 1, y, x + w - 1, y + h, WIN_BORDER);
        g.fill(x, y + 1, x + w, y + h - 1, WIN_BORDER);
        // Main cool silver-steel face
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, WIN_BG);
        // Crisp 1px top/left highlight and bottom/right shadow bevels
        g.fill(x + 1, y + 1, x + w - 2, y + 2, WIN_HIGHLIGHT);
        g.fill(x + 1, y + 1, x + 2, y + h - 2, WIN_HIGHLIGHT);
        g.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, WIN_SHADOW);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, WIN_SHADOW);
        // Soften diagonal corners where highlight and shadow meet
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, WIN_CORNER_MID);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, WIN_CORNER_MID);
        // Anodized top accent bar distinguishing each block
        g.fill(x + 2, y + 2, x + w - 2, y + 4, accentColor);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, 0x36FFFFFF);
    }

    /** External AE2-style side tab attached cleanly to the top-right edge of the window. */
    private void drawGuideSideTab(GuiGraphicsExtractor g, int x, int y, boolean hovered) {
        int tx = x + imageWidth - 2;
        int ty = y + GUIDE_TAB_Y;
        int tw = GUIDE_TAB_W + 1;
        int th = GUIDE_TAB_H;
        // Outer notched right-side silhouette
        g.fill(tx + 1, ty, tx + tw - 1, ty + th, WIN_BORDER);
        g.fill(tx + 1, ty + 1, tx + tw, ty + th - 1, WIN_BORDER);
        // Seamless steel face joining into main window
        g.fill(tx, ty + 1, tx + tw - 1, ty + th - 1, WIN_BG);
        // Matching bevels on outer edges
        g.fill(tx + 1, ty + 1, tx + tw - 2, ty + 2, WIN_HIGHLIGHT);
        g.fill(tx + 1, ty + th - 2, tx + tw - 1, ty + th - 1, WIN_SHADOW);
        g.fill(tx + tw - 2, ty + 2, tx + tw - 1, ty + th - 1, WIN_SHADOW);
        g.fill(tx + tw - 2, ty + 1, tx + tw - 1, ty + 2, WIN_CORNER_MID);
        // Seamless joint: top highlight stops cleanly at the window seam; bottom bevel meets window shadow
        g.fill(tx, ty + th - 2, tx + 1, ty + th - 1, WIN_SHADOW);

        // Sleek 13x13 beveled button nestled inside the side tab
        int bx = tx + 3;
        int by = ty + 3;
        drawIconButton(g, bx, by, 13, 13, hovered, true, false);
        if (hovered) {
            g.fill(bx + 1, by + 1, bx + 12, by + 2, accent);
        }
        drawBitmap(g, bx + 4, by + 3, GLYPH_QUESTION, TEXT_LIGHT, hovered ? 0xFFFFFFFF : TEXT_LIGHT);
    }

    /** Recessed cool-steel slot frame on the silver-steel chassis. */
    protected static void drawSlot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, SLOT_SHADOW);
        g.fill(x + 1, y + 1, x + 18, y + 18, SLOT_HIGHLIGHT);
        g.fill(x + 17, y, x + 18, y + 1, SLOT_BG);
        g.fill(x, y + 17, x + 1, y + 18, SLOT_BG);
        g.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
    }

    /** Recessed dark-slate slot frame for slots nestled inside dark display insets. */
    protected static void drawDarkSlot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, DARK_SLOT_SHADOW);
        g.fill(x + 1, y + 1, x + 18, y + 18, DARK_SLOT_EDGE);
        g.fill(x + 17, y, x + 18, y + 1, DARK_SLOT_BG);
        g.fill(x, y + 17, x + 1, y + 18, DARK_SLOT_BG);
        g.fill(x + 1, y + 1, x + 17, y + 17, DARK_SLOT_BG);
    }

    /** Subtle recessed steel bay framing a grid of slots (e.g. 3x3 pattern matrix). */
    protected static void drawSlotTray(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, 0xFF7B8291);
        g.fill(x0 + 1, y0 + 1, x1, y1, 0xFFD9DEE8);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFFB4BAC6);
    }

    /** Sunken Apotheotic dark slate display panel (no harsh white highlight). */
    protected static void drawInset(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, INSET_FRAME);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, INSET_BG);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, INSET_SHADOW);
        g.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, INSET_SHADOW);
    }

    /** Compact recessed status or alert banner. */
    protected static void drawBanner(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int border, int bg) {
        g.fill(x0, y0, x1, y1, border);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, bg);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, 0x1EFFFFFF);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Unified beveled buttons

    /** Draws unified beveled button chrome (no label), for crisp pixel-icon buttons. */
    protected void drawIconButton(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hovered, boolean enabled, boolean selected) {
        int border = selected ? accent : hovered && enabled ? 0xFF9EA6B8 : 0xFF1A1D24;
        int topFill;
        int botFill;
        if (!enabled) {
            topFill = 0xFF3E434E;
            botFill = 0xFF363A44;
        } else if (selected) {
            topFill = blendColor(0xFF2B2E3A, accent, 0.24F);
            botFill = blendColor(0xFF222530, accent, 0.16F);
        } else if (hovered) {
            topFill = 0xFF5D6578;
            botFill = 0xFF4C5363;
        } else {
            topFill = 0xFF4B5161;
            botFill = 0xFF3D4250;
        }
        g.fill(x, y, x + w, y + h, border);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, topFill, botFill);
        if (enabled) {
            if (selected) {
                g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x38000000);
                g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, accent);
            } else {
                g.fill(x + 1, y + 1, x + w - 1, y + 2, hovered ? 0x55FFFFFF : 0x38FFFFFF);
                g.fill(x + 1, y + 1, x + 2, y + h - 1, 0x22FFFFFF);
                g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x45000000);
            }
        }
    }

    /** Unified beveled clickable button with centered auto-fitted label. */
    protected void drawFlatButton(GuiGraphicsExtractor g, int x, int y, int w, int h, Component label, boolean hovered, boolean enabled,
        boolean selected) {
        drawIconButton(g, x, y, w, h, hovered, enabled, selected);
        int color = !enabled ? 0xFF7D8492 : selected ? 0xFFFFFFFF : TEXT_LIGHT;
        int maxWidth = w - 4;
        int textWidth = Math.min(font.width(label), maxWidth);
        fitText(g, label, x + (w - textWidth) / 2, y + (h - 7) / 2, maxWidth, color);
    }

    /** Unified beveled accent button (used for primary actions like Encode), supporting subtle flash feedback. */
    protected static void drawAccentButton(GuiGraphicsExtractor g, int x, int y, int w, int h, int baseColor, int hoverColor, int darkBorder,
        boolean hovered, boolean enabled, float flash) {
        if (!enabled) {
            g.fill(x, y, x + w, y + h, 0xFF3A3E48);
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF606674, 0xFF525864);
            g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x24FFFFFF);
            g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x30000000);
            return;
        }
        int body = hovered ? hoverColor : baseColor;
        int top = blendColor(body, 0xFFFFFFFF, 0.14F);
        int bot = blendColor(body, 0xFF000000, 0.18F);
        int border = darkBorder;
        if (flash > 0F) {
            top = blendColor(top, 0xFF8EF59A, flash * 0.65F);
            bot = blendColor(bot, 0xFF42C864, flash * 0.55F);
            border = blendColor(border, 0xFF9CF8A8, flash * 0.85F);
        }
        g.fill(x, y, x + w, y + h, border);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, top, bot);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, hovered ? 0x70FFFFFF : 0x52FFFFFF);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, 0x2AFFFFFF);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x48000000);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Crisp procedural pixel-art helpers

    protected static void drawBitmap(GuiGraphicsExtractor g, int x, int y, String[] rows, int main, int bright) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = 0; c < row.length(); c++) {
                char ch = row.charAt(c);
                if (ch == '#') {
                    g.fill(x + c, y + r, x + c + 1, y + r + 1, main);
                } else if (ch == '+') {
                    g.fill(x + c, y + r, x + c + 1, y + r + 1, bright);
                }
            }
        }
    }

    /** Crisp 3x5 left chevron centered at (cx, cy). */
    protected static void drawChevronLeft(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx + 1, cy - 2, cx + 2, cy - 1, color);
        g.fill(cx, cy - 1, cx + 1, cy, color);
        g.fill(cx - 1, cy, cx, cy + 1, color);
        g.fill(cx, cy + 1, cx + 1, cy + 2, color);
        g.fill(cx + 1, cy + 2, cx + 2, cy + 3, color);
    }

    /** Crisp 3x5 right chevron centered at (cx, cy). */
    protected static void drawChevronRight(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 1, cy - 2, cx, cy - 1, color);
        g.fill(cx, cy - 1, cx + 1, cy, color);
        g.fill(cx + 1, cy, cx + 2, cy + 1, color);
        g.fill(cx, cy + 1, cx + 1, cy + 2, color);
        g.fill(cx - 1, cy + 2, cx, cy + 3, color);
    }

    /** Crisp pixel arrow pointing right from x0 to x1 (tip at x1 - 1) centered vertically at cy. */
    protected static void drawArrowRight(GuiGraphicsExtractor g, int x0, int x1, int cy, int color) {
        int tip = x1 - 1;
        g.fill(x0, cy, tip - 2, cy + 1, color);
        g.fill(tip - 3, cy - 3, tip - 2, cy + 4, color);
        g.fill(tip - 2, cy - 2, tip - 1, cy + 3, color);
        g.fill(tip - 1, cy - 1, tip, cy + 2, color);
        g.fill(tip, cy, tip + 1, cy + 1, color);
    }

    /** Compact 6x5 pixel arrow pointing right, starting at x with center y = cy. */
    protected static void drawSmallArrowRight(GuiGraphicsExtractor g, int x, int cy, int color) {
        g.fill(x, cy, x + 4, cy + 1, color);
        g.fill(x + 3, cy - 2, x + 4, cy + 3, color);
        g.fill(x + 4, cy - 1, x + 5, cy + 2, color);
        g.fill(x + 5, cy, x + 6, cy + 1, color);
    }

    /** Crisp 5x5 pixel '+' centered at (cx, cy). */
    protected static void drawPlus(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 2, cy, cx + 3, cy + 1, color);
        g.fill(cx, cy - 2, cx + 1, cy + 3, color);
    }

    /** Crisp 5x1 pixel '-' centered at (cx, cy). */
    protected static void drawMinus(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 2, cy, cx + 3, cy + 1, color);
    }

    /** Crisp 5x5 pixel 'x' centered at (cx, cy). */
    protected static void drawCross(GuiGraphicsExtractor g, int cx, int cy, int color) {
        for (int i = -2; i <= 2; i++) {
            g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
            g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
        }
    }

    /** Crisp 6x5 checkmark at top-left (x, y). */
    protected static void drawCheckmark(GuiGraphicsExtractor g, int x, int y, int color) {
        drawBitmap(g, x, y, GLYPH_CHECK, color, color);
    }

    /** Crisp 5x5 rounded status LED with dark ring and 1px specular gleam. */
    protected static void drawLed(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x + 1, y, x + 4, y + 5, 0xFF101218);
        g.fill(x, y + 1, x + 5, y + 4, 0xFF101218);
        g.fill(x + 1, y + 1, x + 4, y + 4, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, blendColor(color, 0xFFFFFFFF, 0.55F));
    }

    protected static int blendColor(int a, int b, float t) {
        float clamped = Math.clamp(t, 0F, 1F);
        int aa = (a >>> 24) & 0xFF;
        int ar = (a >>> 16) & 0xFF;
        int ag = (a >>> 8) & 0xFF;
        int ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF;
        int br = (b >>> 16) & 0xFF;
        int bg = (b >>> 8) & 0xFF;
        int bb = b & 0xFF;
        int ra = Math.round(aa + (ba - aa) * clamped);
        int rr = Math.round(ar + (br - ar) * clamped);
        int rg = Math.round(ag + (bg - ag) * clamped);
        int rb = Math.round(ab + (bb - ab) * clamped);
        return (ra << 24) | (rr << 16) | (rg << 8) | rb;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Text & tooltip helpers

    /** Draws text, scaling it down (never below 60 %) and then trimming it so that it fits into {@code maxWidth}. */
    protected void fitText(GuiGraphicsExtractor g, Component text, int x, int y, int maxWidth, int color) {
        int width = font.width(text);
        if (width <= maxWidth || maxWidth <= 0) {
            g.text(font, text, x, y, color, false);
            return;
        }
        float scale = Math.max(0.6F, (float) maxWidth / width);
        g.pose().pushMatrix();
        g.pose().translate(x, y + (1 - scale) * 4);
        g.pose().scale(scale, scale);
        int scaledMax = (int) (maxWidth / scale);
        if (width <= scaledMax) {
            g.text(font, text, 0, 0, color, false);
        } else {
            String trimmed = font.plainSubstrByWidth(text.getString(), scaledMax - font.width("…")) + "…";
            g.text(font, Component.literal(trimmed).withStyle(text.getStyle()), 0, 0, color, false);
        }
        g.pose().popMatrix();
    }

    protected void centeredText(GuiGraphicsExtractor g, Component text, int centerX, int y, int color) {
        g.text(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    /** Centered text that is shrunk to fit into {@code maxWidth}. */
    protected void centeredFit(GuiGraphicsExtractor g, Component text, int centerX, int y, int maxWidth, int color) {
        int width = Math.min(font.width(text), maxWidth);
        fitText(g, text, centerX - width / 2, y, maxWidth, color);
    }

    /** Word-wrapped tooltip. */
    protected void tooltip(GuiGraphicsExtractor g, Component text, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = font.split(text, TOOLTIP_WIDTH);
        g.setTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    /** Hit test in GUI-relative coordinates. */
    protected boolean inside(int x, int y, int w, int h, double mouseX, double mouseY) {
        return isHovering(x, y, w, h, mouseX, mouseY);
    }
}
