package com.villagermanager.client;

import com.villagermanager.storage.SavedVillager;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class VillagerRemoveScreen extends Screen {

    private final List<SavedVillager> allVillagers;
    private final SavedVillager villager;

    public VillagerRemoveScreen(
            List<SavedVillager> allVillagers,
            SavedVillager villager
    ) {

        super(
                Component.literal(
                        "Remove Villager"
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

        /*
         * ========================================================
         * YES, REMOVE
         * ========================================================
         */

        this.addRenderableWidget(
                Button.builder(
                                Component.literal(
                                        "Yes, Remove"
                                ),
                                button ->
                                        removeVillager()
                        )
                        .bounds(
                                centerX - 105,
                                120,
                                100,
                                20
                        )
                        .build()
        );

        /*
         * ========================================================
         * CANCEL
         * ========================================================
         */

        this.addRenderableWidget(
                Button.builder(
                                Component.literal(
                                        "Cancel"
                                ),
                                button ->
                                        this.minecraft
                                                .setScreenAndShow(
                                                        new VillagerDetailScreen(
                                                                allVillagers,
                                                                villager
                                                        )
                                                )
                        )
                        .bounds(
                                centerX + 5,
                                120,
                                100,
                                20
                        )
                        .build()
        );
    }

    /*
     * ============================================================
     * REMOVE
     * ============================================================
     */

    private void removeVillager() {

        if (this.minecraft.player == null
                || this.minecraft.player.connection == null) {

            return;
        }

        this.minecraft
                .player
                .connection
                .sendCommand(
                        "villagerremove "
                                + villager.uuid
                );
    }

    /*
     * ============================================================
     * RENDER
     * ============================================================
     */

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

        /*
         * Titel
         */
        String title =
                "Remove Villager?";

        graphics.text(
                this.font,
                title,
                centerX
                        - this.font.width(title) / 2,
                40,
                0xFFFF7777,
                true
        );

        /*
         * Villager name
         */
        String name =
                villager.name;

        if (name == null
                || name.isBlank()) {

            name =
                    VillagerJournalScreen.prettyName(
                            villager.profession
                    );
        }

        graphics.text(
                this.font,
                name,
                centerX
                        - this.font.width(name) / 2,
                65,
                0xFFFFFFFF,
                true
        );

        /*
         * Coordinates
         */
        String coordinates =
                villager.x
                        + " "
                        + villager.y
                        + " "
                        + villager.z;

        graphics.text(
                this.font,
                coordinates,
                centerX
                        - this.font.width(coordinates) / 2,
                80,
                0xFFAAAAAA,
                false
        );

        /*
         * Warning
         */
        String warning =
                "This only removes it from Villager Manager.";

        graphics.text(
                this.font,
                warning,
                centerX
                        - this.font.width(warning) / 2,
                98,
                0xFF999999,
                false
        );
    }
}