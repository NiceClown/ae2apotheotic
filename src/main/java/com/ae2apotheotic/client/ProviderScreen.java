package com.ae2apotheotic.client;

import appeng.client.gui.widgets.AE2Button;
import appeng.util.Icon;
import com.ae2apotheotic.blockentity.InfusionProviderBlockEntity;
import com.ae2apotheotic.blockentity.ProviderProblem;
import com.ae2apotheotic.menu.ProviderMenu;
import com.ae2apotheotic.util.XpHelper;
import dev.shadowsoffire.apothic_enchanting.Ench;
import java.text.NumberFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ProviderScreen extends FlatScreen<ProviderMenu> {
    private final ItemStack raven = new ItemStack(Ench.Items.RAVEN_ENCHANTING_TABLE.value());
    private final ItemStack table = new ItemStack(Items.ENCHANTING_TABLE);
    private AE2Button level;
    private AE2Button deposit;
    private AE2Button withdraw;
    private NumberFormat numbers;

    public ProviderScreen(ProviderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, tr("title.infusion_provider"), BODY, ProviderMenu.HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        numbers = NumberFormat.getIntegerInstance(minecraft.getLanguageManager().getJavaLocale());
        addGuideButton("infusion_pattern_provider", 1);
        level = xpButton(7, "deposit_level", ProviderMenu.BUTTON_DEPOSIT_LEVEL);
        deposit = xpButton(62, "deposit_all", ProviderMenu.BUTTON_DEPOSIT_ALL);
        withdraw = xpButton(117, "withdraw", ProviderMenu.BUTTON_WITHDRAW_ALL);
    }

    private AE2Button xpButton(int x, String key, int action) {
        return button(x, 99, 52, 17, tr("xp." + key), tr("xp." + key + ".tooltip"), () -> sendButton(action));
    }

    @Override
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        boolean space = menu.storedXp() < menu.xpCapacity() && minecraft.player != null;
        level.active = space && XpHelper.pointsForOneLevel(minecraft.player) > 0;
        deposit.active = space && XpHelper.totalExperience(minecraft.player) > 0;
        withdraw.active = menu.storedXp() > 0;
        super.extractContents(g, mouseX, mouseY, partial);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        slots(g, leftPos + 8, topPos + 45, menu.getPatternSlots(), 1);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        boolean online = menu.isOnline();
        label(g, tr(online ? "online" : "offline"), 8, 20, 81, online ? GOOD : error, mx, my);
        int flags = menu.machineFlags();
        boolean hasRaven = (flags & InfusionProviderBlockEntity.FLAG_RAVEN) != 0;
        boolean hasTable = hasRaven || (flags & InfusionProviderBlockEntity.FLAG_TABLE) != 0;
        var machine = tr(hasRaven ? "table.raven_short" : hasTable ? "table.shelves_short" : "table.missing_short");
        if (hasTable) {
            g.fakeItem(hasRaven ? raven : table, 91, 16);
        }
        label(g, machine, hasTable ? 110 : 92, 20, hasTable ? 58 : 76, hasRaven ? GOOD : hasTable ? WARNING : error, mx, my);
        label(g, tr("category.patterns", menu.patternCount(), menu.getPatternSlots()), 8, 34, 160, text, mx, my);
        for (int i = 0; i < menu.getPatternSlots(); i++) {
            var slot = menu.getSlot(i);
            if (!slot.hasItem()) {
                icon(g, Icon.BACKGROUND_ENCODED_PATTERN, slot.x, slot.y);
            }
        }

        int stored = menu.storedXp();
        int capacity = menu.xpCapacity();
        String amount = numbers.format(stored) + " / " + numbers.format(capacity);
        String external = numbers.format(menu.nearbyXp());
        if (font.width(tr("xp.stored", amount)) > 160) {
            amount = stored + " / " + capacity;
        }
        label(g, tr("xp.stored", amount), 8, 66, 160, text, mx, my);
        int fill = (int) Math.clamp(160L * stored / Math.max(1, capacity), 0, 160);
        g.fill(7, 77, 169, 85, text);
        g.fill(8, 78, 168, 84, 0xFF696F88);
        if (stored > 0) {
            int end = 8 + Math.max(1, fill);
            g.fill(8, 78, end, 84, 0xFF6DC04E);
            g.fill(8, 78, end, 79, 0xFFB5F28B);
        }
        label(g, tr("xp.nearby", external), 8, 88, 160, text, mx, my);
        if (menu.problem() != ProviderProblem.NONE) {
            label(g, menu.problem().text(), 8, 118, 160, error, mx, my);
        }
        if (inside(7, 64, 162, 33, mx, my)) {
            tooltip(g, Component.empty().append(tr("xp.stored", amount)).append("\n")
                .append(tr("xp.nearby", external)).append("\n")
                .append(Component.translatable("gui.ae2apotheotic.xp.tooltip").withStyle(ChatFormatting.GRAY)), mx, my);
        } else if (inside(91, 17, 77, 16, mx, my)) {
            tooltip(g, tr(hasRaven ? "table.raven" : hasTable ? "table.shelves" : "table.missing"), mx, my);
        }
    }
}
