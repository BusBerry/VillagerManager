package com.villagermanager;

import com.mojang.blaze3d.platform.InputConstants;
import com.villagermanager.client.VillagerJournalScreen;
import com.villagermanager.mixin.client.ScreenAccessor;
import com.villagermanager.network.VillagerJournalPayload;
import com.villagermanager.storage.SavedVillager;
import com.villagermanager.storage.VillagerStorage;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;

import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.util.List;

public class VillagerManagerClient
        implements ClientModInitializer {

    /*
     * ============================================================
     * CATEGORY
     * ============================================================
     */

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(
                    Identifier.fromNamespaceAndPath(
                            VillagerManager.MOD_ID,
                            "controls"
                    )
            );

    /*
     * ============================================================
     * G = FIND WORKSTATION
     * ============================================================
     */

    private static final KeyMapping FIND_WORKSTATION_KEY =
            KeyMappingHelper.registerKeyMapping(
                    new KeyMapping(
                            "key.villagermanager.find_workstation",
                            InputConstants.Type.KEYSYM,
                            GLFW.GLFW_KEY_G,
                            CATEGORY
                    )
            );

    /*
     * ============================================================
     * L = OPEN JOURNAL
     * ============================================================
     */

    private static final KeyMapping OPEN_JOURNAL_KEY =
            KeyMappingHelper.registerKeyMapping(
                    new KeyMapping(
                            "key.villagermanager.open_journal",
                            InputConstants.Type.KEYSYM,
                            GLFW.GLFW_KEY_L,
                            CATEGORY
                    )
            );

    private static Field scrollOffField;

    /*
     * ============================================================
     * INIT
     * ============================================================
     */

    @Override
    public void onInitializeClient() {

        /*
         * ========================================================
         * RECEIVE JOURNAL
         * ========================================================
         */

        ClientPlayNetworking.registerGlobalReceiver(
                VillagerJournalPayload.TYPE,
                (payload, context) -> {

                    List<SavedVillager> villagers =
                            VillagerStorage.fromJson(
                                    payload.json()
                            );

                    context.client()
                            .setScreenAndShow(
                                    new VillagerJournalScreen(
                                            villagers
                                    )
                            );
                }
        );

        /*
         * ========================================================
         * KEYBINDS
         * ========================================================
         */

        ClientTickEvents.END_CLIENT_TICK.register(
                client -> {

                    /*
                     * G
                     */
                    while (FIND_WORKSTATION_KEY.consumeClick()) {

                        if (client.player != null
                                && client.player.connection != null) {

                            client.player
                                    .connection
                                    .sendCommand(
                                            "findworkstation"
                                    );
                        }
                    }

                    /*
                     * L
                     */
                    while (OPEN_JOURNAL_KEY.consumeClick()) {

                        if (client.player != null
                                && client.player.connection != null) {

                            client.player
                                    .connection
                                    .sendCommand(
                                            "villagerjournal"
                                    );
                        }
                    }
                }
        );

        /*
         * ========================================================
         * MERCHANT SCREEN
         * ========================================================
         */

        ScreenEvents.AFTER_INIT.register(
                (
                        client,
                        screen,
                        scaledWidth,
                        scaledHeight
                ) -> {

                    if (!(screen
                            instanceof MerchantScreen merchantScreen)) {

                        return;
                    }

                    /*
                     * =================================================
                     * AUTO UPDATE
                     * =================================================
                     *
                     * Varje gång ett trading-GUI öppnas frågar
                     * klienten servern om villagern redan finns
                     * sparad.
                     *
                     * Finns den:
                     * -> servern uppdaterar den.
                     *
                     * Finns den inte:
                     * -> ingenting händer.
                     */

                    if (client.player != null
                            && client.player.connection != null) {

                        client.player
                                .connection
                                .sendCommand(
                                        "updatevillager"
                                );
                    }

                    /*
                     * =================================================
                     * SAVE BUTTON
                     * =================================================
                     */

                    int guiLeft =
                            (scaledWidth - 276)
                                    / 2;

                    int guiTop =
                            (scaledHeight - 166)
                                    / 2;

                    Button saveButton =
                            Button.builder(
                                            Component.literal(
                                                    "Save Villager"
                                            ),
                                            button -> {

                                                if (client.player != null
                                                        && client.player.connection != null) {

                                                    client.player
                                                            .connection
                                                            .sendCommand(
                                                                    "savevillager"
                                                            );
                                                }
                                            }
                                    )
                                    .bounds(
                                            guiLeft + 280,
                                            guiTop + 5,
                                            90,
                                            20
                                    )
                                    .build();

                    ((ScreenAccessor) screen)
                            .villagermanager$addRenderableWidget(
                                    saveButton
                            );

                    /*
                     * =================================================
                     * MAX-LEVEL HIGHLIGHT
                     * =================================================
                     */

                    ScreenEvents.afterExtract(
                                    screen
                            )
                            .register(
                                    (
                                            currentScreen,
                                            graphics,
                                            mouseX,
                                            mouseY,
                                            tickProgress
                                    ) -> {

                                        var offers =
                                                merchantScreen
                                                        .getMenu()
                                                        .getOffers();

                                        int currentGuiLeft =
                                                (currentScreen.width - 276)
                                                        / 2;

                                        int currentGuiTop =
                                                (currentScreen.height - 166)
                                                        / 2;

                                        int startIndex =
                                                getScrollOffset(
                                                        merchantScreen
                                                );

                                        int visibleTrades =
                                                Math.min(
                                                        7,
                                                        offers.size()
                                                                - startIndex
                                                );

                                        for (int visibleRow = 0;
                                             visibleRow < visibleTrades;
                                             visibleRow++) {

                                            int tradeIndex =
                                                    startIndex
                                                            + visibleRow;

                                            if (tradeIndex < 0
                                                    || tradeIndex >= offers.size()) {

                                                continue;
                                            }

                                            MerchantOffer offer =
                                                    offers.get(
                                                            tradeIndex
                                                    );

                                            ItemStack result =
                                                    offer.getResult();

                                            /*
                                             * Bara enchanted books.
                                             */
                                            if (!result.is(
                                                    Items.ENCHANTED_BOOK
                                            )) {

                                                continue;
                                            }

                                            ItemEnchantments enchantments =
                                                    EnchantmentHelper
                                                            .getEnchantmentsForCrafting(
                                                                    result
                                                            );

                                            /*
                                             * Bara max-level.
                                             */
                                            if (!isMaxLevelBook(
                                                    enchantments
                                            )) {

                                                continue;
                                            }

                                            /*
                                             * Vanilla trade-rutans position.
                                             */
                                            int rowY =
                                                    currentGuiTop
                                                            + 18
                                                            + (
                                                            visibleRow
                                                                    * 20
                                                    );

                                            int left =
                                                    currentGuiLeft
                                                            + 5;

                                            int right =
                                                    currentGuiLeft
                                                            + 93;

                                            int top =
                                                    rowY;

                                            int bottom =
                                                    rowY
                                                            + 20;

                                            /*
                                             * =================================================
                                             * GOLD BORDER
                                             * =================================================
                                             */

                                            graphics.fill(
                                                    left,
                                                    top,
                                                    right,
                                                    top + 1,
                                                    0xFFFFD700
                                            );

                                            graphics.fill(
                                                    left,
                                                    bottom - 1,
                                                    right,
                                                    bottom,
                                                    0xFFFFD700
                                            );

                                            graphics.fill(
                                                    left,
                                                    top,
                                                    left + 1,
                                                    bottom,
                                                    0xFFFFD700
                                            );

                                            graphics.fill(
                                                    right - 1,
                                                    top,
                                                    right,
                                                    bottom,
                                                    0xFFFFD700
                                            );
                                        }
                                    }
                            );
                }
        );
    }

    /*
     * ============================================================
     * MAX LEVEL CHECK
     * ============================================================
     */

    private static boolean isMaxLevelBook(
            ItemEnchantments enchantments
    ) {

        if (enchantments.isEmpty()) {

            return false;
        }

        for (var entry :
                enchantments.entrySet()) {

            Holder<Enchantment> enchantmentHolder =
                    entry.getKey();

            int level =
                    entry.getIntValue();

            Enchantment enchantment =
                    enchantmentHolder.value();

            if (level
                    >= enchantment.getMaxLevel()) {

                return true;
            }
        }

        return false;
    }

    /*
     * ============================================================
     * SCROLL OFFSET
     * ============================================================
     */

    private static int getScrollOffset(
            MerchantScreen merchantScreen
    ) {

        try {

            if (scrollOffField == null) {

                scrollOffField =
                        MerchantScreen.class
                                .getDeclaredField(
                                        "scrollOff"
                                );

                scrollOffField.setAccessible(
                        true
                );
            }

            return scrollOffField.getInt(
                    merchantScreen
            );

        } catch (Exception exception) {

            VillagerManager.LOGGER.error(
                    "Could not read MerchantScreen scroll offset",
                    exception
            );

            return 0;
        }
    }
}