package com.villagermanager.client;

import com.villagermanager.storage.SavedVillager;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class VillagerRenameScreen extends Screen {

    private final List<SavedVillager> allVillagers;

    private final SavedVillager villager;

    private EditBox nameBox;

    public VillagerRenameScreen(
            List<SavedVillager> allVillagers,
            SavedVillager villager
    ) {

        super(
                Component.literal(
                        "Rename Villager"
                )
        );

        this.allVillagers =
                allVillagers;

        this.villager =
                villager;
    }

    /*
     * ============================================================
     * INIT
     * ============================================================
     */

    @Override
    protected void init() {

        int centerX =
                this.width / 2;

        /*
         * Name field.
         */
        nameBox =
                new EditBox(
                        this.font,
                        centerX - 120,
                        85,
                        240,
                        20,
                        Component.literal(
                                "Villager Name"
                        )
                );

        nameBox.setMaxLength(
                40
        );

        if (villager.name != null) {

            nameBox.setValue(
                    villager.name
            );
        }

        this.addRenderableWidget(
                nameBox
        );

        /*
         * Save.
         */
        this.addRenderableWidget(
                Button.builder(
                                Component.literal(
                                        "Save"
                                ),
                                button ->
                                        saveName()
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
         * Cancel.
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
     * SAVE
     * ============================================================
     */

    private void saveName() {

        String name =
                nameBox
                        .getValue()
                        .trim();

        if (name.isEmpty()) {

            return;
        }

        if (this.minecraft.player == null
                || this.minecraft.player.connection == null) {

            return;
        }

        this.minecraft
                .player
                .connection
                .sendCommand(
                        "villagerrename "
                                + villager.uuid
                                + " "
                                + name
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

        String title =
                "Rename Villager";

        graphics.text(
                this.font,
                title,
                centerX
                        - this.font.width(
                        title
                ) / 2,
                35,
                0xFFFFFFFF,
                true
        );

        String profession =
                VillagerJournalScreen.prettyName(
                        villager.profession
                );

        graphics.text(
                this.font,
                profession
                        + " at "
                        + villager.x
                        + " "
                        + villager.y
                        + " "
                        + villager.z,
                centerX
                        - this.font.width(
                        profession
                                + " at "
                                + villager.x
                                + " "
                                + villager.y
                                + " "
                                + villager.z
                ) / 2,
                55,
                0xFFAAAAAA,
                false
        );

        graphics.text(
                this.font,
                "Name:",
                centerX - 120,
                73,
                0xFFE0E0E0,
                false
        );
    }
}