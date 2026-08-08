package com.villagermanager.client;

import com.villagermanager.storage.SavedVillager;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class VillagerJournalScreen extends Screen {

    private static final int ENCHANTMENTS_PER_VILLAGER = 4;

    private static final int LIST_START_Y = 62;

    private static final int MAX_CARD_WIDTH = 350;

    private static final int SIDE_MARGIN = 30;

    private static final int CARD_HEIGHT = 56;

    private static final int CARD_SPACING = 4;

    private static final int CARD_STEP =
            CARD_HEIGHT + CARD_SPACING;

    private static final int BOTTOM_RESERVED = 62;

    private static final int TRADE_SPACING = 12;

    private static final int TRADE_ROW_HEIGHT = 17;

    private static final ItemStack EMERALD_STACK =
            new ItemStack(
                    Items.EMERALD
            );

    private final List<SavedVillager> villagers;

    private EditBox searchBox;

    private Button previousButton;
    private Button nextButton;

    private int page = 0;

    public VillagerJournalScreen(
            List<SavedVillager> villagers
    ) {

        super(
                Component.literal(
                        "Villager Manager"
                )
        );

        this.villagers = villagers;
    }

    @Override
    protected void init() {

        int centerX =
                this.width / 2;

        searchBox =
                new EditBox(
                        this.font,
                        centerX - 150,
                        28,
                        300,
                        20,
                        Component.literal(
                                "Search"
                        )
                );

        searchBox.setHint(
                Component.literal(
                        "Search name, profession or enchantment..."
                )
        );

        searchBox.setResponder(
                value -> {

                    page = 0;

                    updatePageButtons();
                }
        );

        this.addRenderableWidget(
                searchBox
        );

        previousButton =
                Button.builder(
                                Component.literal(
                                        "< Previous"
                                ),
                                button -> {

                                    if (page > 0) {

                                        page--;

                                        updatePageButtons();
                                    }
                                }
                        )
                        .bounds(
                                centerX - 120,
                                this.height - 28,
                                100,
                                20
                        )
                        .build();

        this.addRenderableWidget(
                previousButton
        );

        nextButton =
                Button.builder(
                                Component.literal(
                                        "Next >"
                                ),
                                button -> {

                                    if (page < getMaxPage()) {

                                        page++;

                                        updatePageButtons();
                                    }
                                }
                        )
                        .bounds(
                                centerX + 20,
                                this.height - 28,
                                100,
                                20
                        )
                        .build();

        this.addRenderableWidget(
                nextButton
        );

        updatePageButtons();
    }

    private int getCardWidth() {

        return Math.min(
                MAX_CARD_WIDTH,
                this.width - (SIDE_MARGIN * 2)
        );
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float delta
    ) {

        graphics.fill(
                0,
                0,
                this.width,
                this.height,
                0xE0101010
        );

        super.extractRenderState(
                graphics,
                mouseX,
                mouseY,
                delta
        );

        int centerX =
                this.width / 2;

        String title =
                "Villager Manager";

        graphics.text(
                this.font,
                title,
                centerX
                        - this.font.width(title) / 2,
                7,
                0xFFFFFFFF,
                true
        );

        List<SavedVillager> filtered =
                getFilteredVillagers();

        if (filtered.isEmpty()) {

            String emptyText =
                    "No saved villagers found.";

            graphics.text(
                    this.font,
                    emptyText,
                    centerX
                            - this.font.width(emptyText) / 2,
                    75,
                    0xFFAAAAAA,
                    false
            );

            return;
        }

        int maxPage =
                getMaxPage();

        if (page > maxPage) {

            page = maxPage;

            updatePageButtons();
        }

        int villagersPerPage =
                getVillagersPerPage();

        int start =
                page * villagersPerPage;

        int end =
                Math.min(
                        start + villagersPerPage,
                        filtered.size()
                );

        int cardWidth =
                getCardWidth();

        int cardX =
                centerX - cardWidth / 2;

        int y =
                LIST_START_Y;

        for (int i = start;
             i < end;
             i++) {

            renderVillager(
                    graphics,
                    filtered.get(i),
                    cardX,
                    y,
                    cardWidth,
                    mouseX,
                    mouseY
            );

            y += CARD_STEP;
        }

        String pageText =
                "Page "
                        + (page + 1)
                        + " / "
                        + (maxPage + 1)
                        + "   •   "
                        + filtered.size()
                        + " villagers";

        graphics.text(
                this.font,
                pageText,
                centerX
                        - this.font.width(pageText) / 2,
                this.height - 43,
                0xFFAAAAAA,
                false
        );
    }

    private void renderVillager(
            GuiGraphicsExtractor graphics,
            SavedVillager villager,
            int x,
            int y,
            int cardWidth,
            int mouseX,
            int mouseY
    ) {

        boolean hovered =
                mouseX >= x
                        && mouseX <= x + cardWidth
                        && mouseY >= y
                        && mouseY <= y + CARD_HEIGHT;

        graphics.fill(
                x,
                y,
                x + cardWidth,
                y + CARD_HEIGHT,
                hovered
                        ? 0xDD303030
                        : 0xBB202020
        );

        if (hovered) {

            graphics.fill(
                    x,
                    y,
                    x + cardWidth,
                    y + 1,
                    0xFFFFFF88
            );

            graphics.fill(
                    x,
                    y + CARD_HEIGHT - 1,
                    x + cardWidth,
                    y + CARD_HEIGHT,
                    0xFFFFFF88
            );

            graphics.fill(
                    x,
                    y,
                    x + 1,
                    y + CARD_HEIGHT,
                    0xFFFFFF88
            );

            graphics.fill(
                    x + cardWidth - 1,
                    y,
                    x + cardWidth,
                    y + CARD_HEIGHT,
                    0xFFFFFF88
            );
        }

        String profession =
                prettyName(
                        villager.profession
                );

        String displayName =
                getDisplayName(
                        villager
                );

        graphics.text(
                this.font,
                displayName,
                x + 7,
                y + 4,
                hovered
                        ? 0xFFFFFFAA
                        : 0xFFFFFFFF,
                true
        );

        String infoText;

        if (displayName.equalsIgnoreCase(
                profession
        )) {

            infoText =
                    villager.x
                            + " "
                            + villager.y
                            + " "
                            + villager.z;

        } else {

            infoText =
                    profession
                            + "  •  "
                            + villager.x
                            + " "
                            + villager.y
                            + " "
                            + villager.z;
        }

        graphics.text(
                this.font,
                infoText,
                x + 7,
                y + 15,
                0xFF999999,
                false
        );

        List<EnchantmentLine> enchantments =
                getEnchantmentLines(
                        villager
                );

        if (enchantments.isEmpty()) {

            graphics.text(
                    this.font,
                    "No max-level enchanted book trades",
                    x + 7,
                    y + 31,
                    0xFF777777,
                    false
            );

            return;
        }

        int startX =
                x + 7;

        int tradeX =
                startX;

        int tradeY =
                y + 28;

        int shown =
                0;

        for (EnchantmentLine line :
                enchantments) {

            if (shown >= ENCHANTMENTS_PER_VILLAGER) {
                break;
            }

            int tradeWidth =
                    getTradeWidth(
                            line
                    );

            if (tradeX != startX
                    && tradeX + tradeWidth
                    > x + cardWidth - 7) {

                tradeX =
                        startX;

                tradeY +=
                        TRADE_ROW_HEIGHT;
            }

            if (tradeX + tradeWidth
                    > x + cardWidth - 7) {

                break;
            }

            tradeX =
                    renderEnchantmentPrice(
                            graphics,
                            line,
                            tradeX,
                            tradeY
                    );

            tradeX +=
                    TRADE_SPACING;

            shown++;
        }

        if (enchantments.size() > shown) {

            int more =
                    enchantments.size() - shown;

            String moreText =
                    "+"
                            + more
                            + " more";

            graphics.text(
                    this.font,
                    moreText,
                    x + cardWidth
                            - this.font.width(moreText)
                            - 5,
                    y + CARD_HEIGHT - 10,
                    0xFF888888,
                    false
            );
        }
    }

    private int getTradeWidth(
            EnchantmentLine line
    ) {

        String text =
                line.name
                        + " "
                        + line.level
                        + " - "
                        + line.price;

        return this.font.width(
                text
        )
                + 2
                + 16;
    }

    private int renderEnchantmentPrice(
            GuiGraphicsExtractor graphics,
            EnchantmentLine line,
            int x,
            int y
    ) {

        String enchantmentText =
                line.name
                        + " "
                        + line.level
                        + " - "
                        + line.price;

        graphics.text(
                this.font,
                enchantmentText,
                x,
                y,
                0xFFFFD700,
                true
        );

        int emeraldX =
                x
                        + this.font.width(
                        enchantmentText
                )
                        + 2;

        graphics.item(
                EMERALD_STACK,
                emeraldX,
                y - 4
        );

        return emeraldX + 16;
    }

    @Override
    public boolean mouseClicked(
            MouseButtonEvent event,
            boolean doubleClick
    ) {

        if (super.mouseClicked(
                event,
                doubleClick
        )) {

            return true;
        }

        if (event.button() != 0) {

            return false;
        }

        double mouseX =
                event.x();

        double mouseY =
                event.y();

        List<SavedVillager> filtered =
                getFilteredVillagers();

        int villagersPerPage =
                getVillagersPerPage();

        int start =
                page * villagersPerPage;

        int end =
                Math.min(
                        start + villagersPerPage,
                        filtered.size()
                );

        int cardWidth =
                getCardWidth();

        int x =
                this.width / 2
                        - cardWidth / 2;

        int y =
                LIST_START_Y;

        for (int i = start;
             i < end;
             i++) {

            boolean inside =
                    mouseX >= x
                            && mouseX <= x + cardWidth
                            && mouseY >= y
                            && mouseY <= y + CARD_HEIGHT;

            if (inside) {

                this.minecraft
                        .setScreenAndShow(
                                new VillagerDetailScreen(
                                        villagers,
                                        filtered.get(i)
                                )
                        );

                return true;
            }

            y += CARD_STEP;
        }

        return false;
    }

    private int getVillagersPerPage() {

        int availableHeight =
                this.height
                        - LIST_START_Y
                        - BOTTOM_RESERVED;

        int amount =
                availableHeight
                        / CARD_STEP;

        return Math.max(
                1,
                amount
        );
    }

    private String getDisplayName(
            SavedVillager villager
    ) {

        if (villager.name != null
                && !villager.name.isBlank()) {

            return villager.name;
        }

        return prettyName(
                villager.profession
        );
    }

    private void updatePageButtons() {

        if (previousButton != null) {

            previousButton.active =
                    page > 0;
        }

        if (nextButton != null) {

            nextButton.active =
                    page < getMaxPage();
        }
    }

    private List<EnchantmentLine> getEnchantmentLines(
            SavedVillager villager
    ) {

        List<EnchantmentLine> lines =
                new ArrayList<>();

        if (villager.trades == null) {

            return lines;
        }

        /*
         * IMPORTANT:
         *
         * Do NOT sort these.
         *
         * villager.trades is already stored in the
         * same order as the villager's MerchantOffers.
         *
         * This makes the journal match the actual
         * trade order in the villager GUI.
         */
        for (SavedVillager.SavedTrade trade :
                villager.trades) {

            if (trade.enchantments == null
                    || trade.enchantments.isEmpty()) {

                continue;
            }

            for (SavedVillager.SavedEnchantment enchantment :
                    trade.enchantments) {

                if (!enchantment.max) {

                    continue;
                }

                String enchantmentName =
                        prettyName(
                                enchantment.id
                        );

                String level =
                        toRoman(
                                enchantment.level
                        );

                int emeraldPrice =
                        getEmeraldPrice(
                                trade
                        );

                lines.add(
                        new EnchantmentLine(
                                enchantmentName,
                                level,
                                emeraldPrice
                        )
                );
            }
        }

        return lines;
    }

    private int getEmeraldPrice(
            SavedVillager.SavedTrade trade
    ) {

        if ("minecraft:emerald".equals(
                trade.costAItem
        )) {

            return trade.costACount;
        }

        if ("minecraft:emerald".equals(
                trade.costBItem
        )) {

            return trade.costBCount;
        }

        return 0;
    }

    private List<SavedVillager> getFilteredVillagers() {

        String search =
                searchBox == null
                        ? ""
                        : searchBox
                        .getValue()
                        .trim()
                        .toLowerCase(
                                Locale.ROOT
                        );

        List<SavedVillager> filtered =
                new ArrayList<>();

        for (SavedVillager villager :
                villagers) {

            if (search.isBlank()
                    || matchesSearch(
                    villager,
                    search
            )) {

                filtered.add(
                        villager
                );
            }
        }

        /*
         * We still sort the VILLAGERS by name.
         *
         * Only the trade order is preserved.
         */
        filtered.sort(
                Comparator
                        .comparing(
                                (
                                        SavedVillager villager
                                ) ->
                                        getDisplayName(
                                                villager
                                        )
                                                .toLowerCase(
                                                        Locale.ROOT
                                                )
                        )
                        .thenComparingInt(
                                villager ->
                                        villager.x
                        )
                        .thenComparingInt(
                                villager ->
                                        villager.z
                        )
        );

        return filtered;
    }

    private boolean matchesSearch(
            SavedVillager villager,
            String search
    ) {

        if (villager.name != null
                && villager.name
                .toLowerCase(
                        Locale.ROOT
                )
                .contains(
                        search
                )) {

            return true;
        }

        if (villager.profession != null
                && prettyName(
                villager.profession
        )
                .toLowerCase(
                        Locale.ROOT
                )
                .contains(
                        search
                )) {

            return true;
        }

        String coordinates =
                villager.x
                        + " "
                        + villager.y
                        + " "
                        + villager.z;

        if (coordinates.contains(
                search
        )) {

            return true;
        }

        if (villager.trades == null) {

            return false;
        }

        for (SavedVillager.SavedTrade trade :
                villager.trades) {

            if (trade.resultItem != null
                    && prettyName(
                    trade.resultItem
            )
                    .toLowerCase(
                            Locale.ROOT
                    )
                    .contains(
                            search
                    )) {

                return true;
            }

            if (trade.enchantments == null) {

                continue;
            }

            for (SavedVillager.SavedEnchantment enchantment :
                    trade.enchantments) {

                if (enchantment.id == null) {

                    continue;
                }

                String enchantmentName =
                        prettyName(
                                enchantment.id
                        )
                                .toLowerCase(
                                        Locale.ROOT
                                );

                if (enchantmentName.contains(
                        search
                )) {

                    return true;
                }
            }
        }

        return false;
    }

    private int getMaxPage() {

        int amount =
                getFilteredVillagers()
                        .size();

        if (amount <= 0) {

            return 0;
        }

        int villagersPerPage =
                getVillagersPerPage();

        return (amount - 1)
                / villagersPerPage;
    }

    public static String prettyName(
            String id
    ) {

        if (id == null
                || id.isBlank()) {

            return "Unknown";
        }

        String value =
                id;

        int colon =
                value.indexOf(
                        ':'
                );

        if (colon >= 0
                && colon < value.length() - 1) {

            value =
                    value.substring(
                            colon + 1
                    );
        }

        value =
                value.replace(
                        '_',
                        ' '
                );

        String[] words =
                value.split(
                        " "
                );

        StringBuilder result =
                new StringBuilder();

        for (String word :
                words) {

            if (word.isBlank()) {

                continue;
            }

            if (!result.isEmpty()) {

                result.append(' ');
            }

            result.append(
                    Character.toUpperCase(
                            word.charAt(0)
                    )
            );

            if (word.length() > 1) {

                result.append(
                        word.substring(1)
                );
            }
        }

        return result.toString();
    }

    public static String toRoman(
            int level
    ) {

        return switch (level) {

            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";

            default ->
                    Integer.toString(
                            level
                    );
        };
    }

    private record EnchantmentLine(
            String name,
            String level,
            int price
    ) {
    }
}