package com.villagermanager.client;

import com.villagermanager.storage.SavedVillager;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class VillagerDetailScreen extends Screen {

    private static final int TRADES_PER_PAGE =
            8;

    private static final ItemStack EMERALD_STACK =
            new ItemStack(
                    Items.EMERALD
            );

    private final List<SavedVillager> allVillagers;

    private final SavedVillager villager;

    private Button previousButton;
    private Button nextButton;

    private int page =
            0;

    public VillagerDetailScreen(
            List<SavedVillager> allVillagers,
            SavedVillager villager
    ) {

        super(
                Component.literal(
                        "Villager Details"
                )
        );

        this.allVillagers =
                allVillagers;

        this.villager =
                villager;
    }

    @Override
    protected void init() {

        int centerX =
                this.width / 2;

        this.addRenderableWidget(
                Button.builder(
                                Component.literal(
                                        "< Back"
                                ),
                                button ->
                                        this.minecraft
                                                .setScreenAndShow(
                                                        new VillagerJournalScreen(
                                                                allVillagers
                                                        )
                                                )
                        )
                        .bounds(
                                centerX - 180,
                                this.height - 32,
                                70,
                                20
                        )
                        .build()
        );

        previousButton =
                Button.builder(
                                Component.literal(
                                        "<"
                                ),
                                button -> {

                                    if (page > 0) {

                                        page--;

                                        updatePageButtons();
                                    }
                                }
                        )
                        .bounds(
                                centerX - 95,
                                this.height - 32,
                                30,
                                20
                        )
                        .build();

        this.addRenderableWidget(
                previousButton
        );

        nextButton =
                Button.builder(
                                Component.literal(
                                        ">"
                                ),
                                button -> {

                                    if (page < getMaxPage()) {

                                        page++;

                                        updatePageButtons();
                                    }
                                }
                        )
                        .bounds(
                                centerX - 55,
                                this.height - 32,
                                30,
                                20
                        )
                        .build();

        this.addRenderableWidget(
                nextButton
        );

        this.addRenderableWidget(
                Button.builder(
                                Component.literal(
                                        "Rename"
                                ),
                                button ->
                                        this.minecraft
                                                .setScreenAndShow(
                                                        new VillagerRenameScreen(
                                                                allVillagers,
                                                                villager
                                                        )
                                                )
                        )
                        .bounds(
                                centerX + 10,
                                this.height - 32,
                                75,
                                20
                        )
                        .build()
        );

        this.addRenderableWidget(
                Button.builder(
                                Component.literal(
                                        "Remove"
                                ),
                                button ->
                                        this.minecraft
                                                .setScreenAndShow(
                                                        new VillagerRemoveScreen(
                                                                allVillagers,
                                                                villager
                                                        )
                                                )
                        )
                        .bounds(
                                centerX + 95,
                                this.height - 32,
                                75,
                                20
                        )
                        .build()
        );

        updatePageButtons();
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

        String profession =
                VillagerJournalScreen.prettyName(
                        villager.profession
                );

        String displayName =
                getDisplayName();

        graphics.text(
                this.font,
                displayName,
                centerX
                        - this.font.width(displayName) / 2,
                8,
                0xFFFFFFFF,
                true
        );

        int infoY =
                28;

        if (!displayName.equalsIgnoreCase(
                profession
        )) {

            graphics.text(
                    this.font,
                    "Profession: "
                            + profession,
                    centerX - 150,
                    infoY,
                    0xFFAAAAAA,
                    false
            );

            infoY +=
                    12;
        }

        graphics.text(
                this.font,
                "Position: "
                        + villager.x
                        + " "
                        + villager.y
                        + " "
                        + villager.z,
                centerX - 150,
                infoY,
                0xFFE0E0E0,
                false
        );

        infoY +=
                12;

        graphics.text(
                this.font,
                "Dimension: "
                        + VillagerJournalScreen.prettyName(
                        villager.dimension
                ),
                centerX - 150,
                infoY,
                0xFFAAAAAA,
                false
        );

        infoY +=
                12;

        graphics.text(
                this.font,
                "UUID: "
                        + villager.uuid,
                centerX - 150,
                infoY,
                0xFF777777,
                false
        );

        int separatorY =
                infoY + 16;

        graphics.fill(
                centerX - 150,
                separatorY,
                centerX + 150,
                separatorY + 1,
                0xFF555555
        );

        int titleY =
                separatorY + 8;

        graphics.text(
                this.font,
                "Max Level Trades",
                centerX - 150,
                titleY,
                0xFFFFFFFF,
                true
        );

        List<MaxTrade> maxLevelTrades =
                getMaxLevelTrades();

        if (maxLevelTrades.isEmpty()) {

            graphics.text(
                    this.font,
                    "No max-level enchanted book trades saved.",
                    centerX - 150,
                    titleY + 18,
                    0xFFAAAAAA,
                    false
            );

            return;
        }

        int maxPage =
                getMaxPage();

        if (page > maxPage) {

            page =
                    maxPage;

            updatePageButtons();
        }

        int start =
                page
                        * TRADES_PER_PAGE;

        int end =
                Math.min(
                        start + TRADES_PER_PAGE,
                        maxLevelTrades.size()
                );

        int y =
                titleY + 18;

        for (int i = start;
             i < end;
             i++) {

            MaxTrade trade =
                    maxLevelTrades.get(i);

            renderTrade(
                    graphics,
                    trade,
                    centerX - 150,
                    y
            );

            y +=
                    28;
        }

        String pageText =
                "Page "
                        + (page + 1)
                        + " / "
                        + (maxPage + 1)
                        + "   •   "
                        + maxLevelTrades.size()
                        + " max-level trades";

        graphics.text(
                this.font,
                pageText,
                centerX
                        - this.font.width(pageText) / 2,
                this.height - 48,
                0xFFAAAAAA,
                false
        );
    }

    private String getDisplayName() {

        if (villager.name == null
                || villager.name.isBlank()) {

            return VillagerJournalScreen.prettyName(
                    villager.profession
            );
        }

        return villager.name;
    }

    private void renderTrade(
            GuiGraphicsExtractor graphics,
            MaxTrade trade,
            int x,
            int y
    ) {

        int width =
                304;

        graphics.fill(
                x - 4,
                y - 3,
                x + width,
                y + 21,
                0xAA202020
        );

        String enchantmentText =
                trade.enchantmentName
                        + " "
                        + trade.level;

        graphics.text(
                this.font,
                enchantmentText,
                x + 5,
                y + 4,
                0xFFFFD700,
                true
        );

        String priceText =
                Integer.toString(
                        trade.emeraldPrice
                );

        int emeraldX =
                x
                        + width
                        - 20;

        int priceX =
                emeraldX
                        - this.font.width(
                        priceText
                )
                        - 4;

        graphics.text(
                this.font,
                priceText,
                priceX,
                y + 4,
                0xFFFFFFFF,
                false
        );

        graphics.item(
                EMERALD_STACK,
                emeraldX,
                y
        );
    }

    private List<MaxTrade> getMaxLevelTrades() {

        List<MaxTrade> result =
                new ArrayList<>();

        if (villager.trades == null) {

            return result;
        }

        /*
         * Keep the original MerchantOffer order.
         *
         * No alphabetical sorting.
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
                        VillagerJournalScreen.prettyName(
                                enchantment.id
                        );

                String level =
                        VillagerJournalScreen.toRoman(
                                enchantment.level
                        );

                int emeraldPrice =
                        getEmeraldPrice(
                                trade
                        );

                result.add(
                        new MaxTrade(
                                enchantmentName,
                                level,
                                emeraldPrice
                        )
                );
            }
        }

        return result;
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

    private int getMaxPage() {

        int amount =
                getMaxLevelTrades()
                        .size();

        if (amount <= 0) {

            return 0;
        }

        return (amount - 1)
                / TRADES_PER_PAGE;
    }

    private record MaxTrade(
            String enchantmentName,
            String level,
            int emeraldPrice
    ) {
    }
}