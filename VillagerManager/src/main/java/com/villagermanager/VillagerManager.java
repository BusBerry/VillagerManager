package com.villagermanager;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.villagermanager.mixin.MerchantMenuAccessor;
import com.villagermanager.network.VillagerJournalPayload;
import com.villagermanager.storage.SavedVillager;
import com.villagermanager.storage.VillagerStorage;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class VillagerManager implements ModInitializer {

    public static final String MOD_ID =
            "villagermanager";

    public static final Logger LOGGER =
            LoggerFactory.getLogger(
                    MOD_ID
            );

    private static final double SEARCH_DISTANCE =
            20.0;

    private static final double MIN_LOOK_DOT =
            0.96;

    private static final double LINKED_VILLAGER_SEARCH_RADIUS =
            128.0;

    /*
     * ============================================================
     * INITIALIZATION
     * ============================================================
     */

    @Override
    public void onInitialize() {

        /*
         * Journal-data från server -> client.
         */
        PayloadTypeRegistry
                .clientboundPlay()
                .register(
                        VillagerJournalPayload.TYPE,
                        VillagerJournalPayload.CODEC
                );

        CommandRegistrationCallback.EVENT.register(
                (
                        dispatcher,
                        registryAccess,
                        environment
                ) -> {

                    /*
                     * G = Find Workstation
                     */
                    dispatcher.register(
                            Commands.literal(
                                            "findworkstation"
                                    )
                                    .executes(
                                            context ->
                                                    findWorkstation(
                                                            context
                                                                    .getSource()
                                                                    .getPlayerOrException()
                                                    )
                                    )
                    );

                    /*
                     * Manuell Save Villager.
                     *
                     * Sparar även villagers som inte
                     * redan finns i journalen.
                     */
                    dispatcher.register(
                            Commands.literal(
                                            "savevillager"
                                    )
                                    .executes(
                                            context ->
                                                    saveVillager(
                                                            context
                                                                    .getSource()
                                                                    .getPlayerOrException()
                                                    )
                                    )
                    );

                    /*
                     * Automatisk update.
                     *
                     * Detta kommando kör klienten
                     * automatiskt när ett trading-GUI öppnas.
                     *
                     * Det uppdaterar ENDAST villagern
                     * om UUID redan finns sparat.
                     */
                    dispatcher.register(
                            Commands.literal(
                                            "updatevillager"
                                    )
                                    .executes(
                                            context ->
                                                    updateVillagerIfSaved(
                                                            context
                                                                    .getSource()
                                                                    .getPlayerOrException()
                                                    )
                                    )
                    );

                    /*
                     * L = Villager Journal.
                     */
                    dispatcher.register(
                            Commands.literal(
                                            "villagerjournal"
                                    )
                                    .executes(
                                            context ->
                                                    sendVillagerJournal(
                                                            context
                                                                    .getSource()
                                                                    .getPlayerOrException()
                                                    )
                                    )
                    );

                    /*
                     * Rename.
                     */
                    dispatcher.register(
                            Commands.literal(
                                            "villagerrename"
                                    )
                                    .then(
                                            Commands.argument(
                                                            "uuid",
                                                            StringArgumentType.word()
                                                    )
                                                    .then(
                                                            Commands.argument(
                                                                            "name",
                                                                            StringArgumentType.greedyString()
                                                                    )
                                                                    .executes(
                                                                            context ->
                                                                                    renameVillager(
                                                                                            context
                                                                                                    .getSource()
                                                                                                    .getPlayerOrException(),

                                                                                            StringArgumentType.getString(
                                                                                                    context,
                                                                                                    "uuid"
                                                                                            ),

                                                                                            StringArgumentType.getString(
                                                                                                    context,
                                                                                                    "name"
                                                                                            )
                                                                                    )
                                                                    )
                                                    )
                                    )
                    );

                    /*
                     * Remove.
                     */
                    dispatcher.register(
                            Commands.literal(
                                            "villagerremove"
                                    )
                                    .then(
                                            Commands.argument(
                                                            "uuid",
                                                            StringArgumentType.word()
                                                    )
                                                    .executes(
                                                            context ->
                                                                    removeVillager(
                                                                            context
                                                                                    .getSource()
                                                                                    .getPlayerOrException(),

                                                                            StringArgumentType.getString(
                                                                                    context,
                                                                                    "uuid"
                                                                            )
                                                                    )
                                                    )
                                    )
                    );
                }
        );

        LOGGER.info(
                "Villager Manager loaded!"
        );
    }

    /*
     * ============================================================
     * SEND JOURNAL
     * ============================================================
     */

    private static int sendVillagerJournal(
            ServerPlayer player
    ) {

        List<SavedVillager> villagers =
                VillagerStorage.load(
                        player
                                .level()
                                .getServer()
                );

        String json =
                VillagerStorage.toJson(
                        villagers
                );

        ServerPlayNetworking.send(
                player,
                new VillagerJournalPayload(
                        json
                )
        );

        return 1;
    }

    /*
     * ============================================================
     * MANUAL SAVE
     * ============================================================
     */

    private static int saveVillager(
            ServerPlayer player
    ) {

        Villager villager =
                getOpenTradingVillager(
                        player
                );

        if (villager == null) {

            player.sendSystemMessage(
                    Component.literal(
                            "No villager trading screen is open."
                    )
            );

            return 0;
        }

        /*
         * Leta efter ett redan sparat namn.
         *
         * Om villagern har blivit Rename:ad i journalen
         * ska det namnet INTE försvinna när vi uppdaterar den.
         */
        String existingCustomName =
                getExistingSavedName(
                        player,
                        villager.getUUID().toString()
                );

        SavedVillager saved =
                createSavedVillager(
                        player,
                        villager,
                        existingCustomName
                );

        if (saved == null) {

            player.sendSystemMessage(
                    Component.literal(
                            "Could not save villager trades."
                    )
            );

            return 0;
        }

        VillagerStorage.saveOrUpdate(
                player
                        .level()
                        .getServer(),
                saved
        );

        player.sendSystemMessage(
                Component.literal(
                        "Villager saved!"
                                + "\nProfession: "
                                + saved.profession
                                + "\nPosition: "
                                + saved.x
                                + " "
                                + saved.y
                                + " "
                                + saved.z
                                + "\nTrades: "
                                + saved.trades.size()
                )
        );

        LOGGER.info(
                "Saved villager {} with {} trades",
                saved.uuid,
                saved.trades.size()
        );

        return 1;
    }

    /*
     * ============================================================
     * AUTO UPDATE
     * ============================================================
     */

    private static int updateVillagerIfSaved(
            ServerPlayer player
    ) {

        Villager villager =
                getOpenTradingVillager(
                        player
                );

        /*
         * Ingen villager öppen.
         *
         * Skriv inget i chatten eftersom detta
         * är ett automatiskt kommando.
         */
        if (villager == null) {

            return 0;
        }

        String uuid =
                villager
                        .getUUID()
                        .toString();

        List<SavedVillager> savedVillagers =
                VillagerStorage.load(
                        player
                                .level()
                                .getServer()
                );

        SavedVillager existing =
                null;

        for (SavedVillager saved :
                savedVillagers) {

            if (saved.uuid != null
                    && saved.uuid.equals(
                    uuid
            )) {

                existing =
                        saved;

                break;
            }
        }

        /*
         * Villagern finns inte i journalen.
         *
         * Gör ingenting.
         *
         * Användaren måste själv trycka
         * Save Villager för att lägga till den.
         */
        if (existing == null) {

            return 0;
        }

        /*
         * Behåll det sparade/custom namnet.
         */
        String savedName =
                existing.name;

        SavedVillager updated =
                createSavedVillager(
                        player,
                        villager,
                        savedName
                );

        if (updated == null) {

            return 0;
        }

        VillagerStorage.saveOrUpdate(
                player
                        .level()
                        .getServer(),
                updated
        );

        /*
         * Ingen chat-message.
         *
         * Auto-update ska ske tyst.
         */
        LOGGER.debug(
                "Auto-updated villager {} with {} trades",
                updated.uuid,
                updated.trades.size()
        );

        return 1;
    }

    /*
     * ============================================================
     * GET OPEN TRADING VILLAGER
     * ============================================================
     */

    private static Villager getOpenTradingVillager(
            ServerPlayer player
    ) {

        if (!(player.containerMenu
                instanceof MerchantMenu merchantMenu)) {

            return null;
        }

        Merchant trader =
                ((MerchantMenuAccessor) merchantMenu)
                        .villagermanager$getTrader();

        if (!(trader instanceof Villager villager)) {

            return null;
        }

        return villager;
    }

    /*
     * ============================================================
     * GET EXISTING SAVED NAME
     * ============================================================
     */

    private static String getExistingSavedName(
            ServerPlayer player,
            String uuid
    ) {

        List<SavedVillager> savedVillagers =
                VillagerStorage.load(
                        player
                                .level()
                                .getServer()
                );

        for (SavedVillager saved :
                savedVillagers) {

            if (saved.uuid == null) {

                continue;
            }

            if (!saved.uuid.equals(
                    uuid
            )) {

                continue;
            }

            if (saved.name != null
                    && !saved.name.isBlank()) {

                return saved.name;
            }
        }

        return null;
    }

    /*
     * ============================================================
     * CREATE SAVED VILLAGER DATA
     *
     * Den här metoden används av både:
     *
     * - Save Villager
     * - Auto Update
     *
     * Då slipper vi ha två olika versioner av
     * trade/enchantment-koden.
     * ============================================================
     */

    private static SavedVillager createSavedVillager(
            ServerPlayer player,
            Villager villager,
            String existingSavedName
    ) {

        if (!(player.containerMenu
                instanceof MerchantMenu merchantMenu)) {

            return null;
        }

        SavedVillager saved =
                new SavedVillager();

        /*
         * ========================================================
         * UUID
         * ========================================================
         */

        saved.uuid =
                villager
                        .getUUID()
                        .toString();

        /*
         * ========================================================
         * NAME
         * ========================================================
         *
         * Finns ett tidigare sparat namn behåller vi det.
         *
         * Annars används vanilla-namnet.
         */

        if (existingSavedName != null
                && !existingSavedName.isBlank()) {

            saved.name =
                    existingSavedName;

        } else {

            saved.name =
                    villager
                            .getName()
                            .getString();
        }

        /*
         * ========================================================
         * POSITION
         * ========================================================
         */

        BlockPos position =
                villager.blockPosition();

        saved.x =
                position.getX();

        saved.y =
                position.getY();

        saved.z =
                position.getZ();

        /*
         * ========================================================
         * DIMENSION
         * ========================================================
         */

        saved.dimension =
                villager
                        .level()
                        .dimension()
                        .identifier()
                        .toString();

        /*
         * ========================================================
         * PROFESSION
         * ========================================================
         */

        saved.profession =
                villager
                        .getVillagerData()
                        .profession()
                        .unwrapKey()
                        .map(
                                key ->
                                        key
                                                .identifier()
                                                .toString()
                        )
                        .orElse(
                                "unknown"
                        );

        /*
         * ========================================================
         * TRADES
         * ========================================================
         */

        for (MerchantOffer offer :
                merchantMenu.getOffers()) {

            SavedVillager.SavedTrade trade =
                    new SavedVillager.SavedTrade();

            /*
             * getCostA() ger det aktuella priset
             * som visas i trading-GUI:t.
             */
            ItemStack costA =
                    offer.getCostA();

            ItemStack costB =
                    offer.getCostB();

            ItemStack result =
                    offer.getResult();

            /*
             * Cost A
             */
            trade.costAItem =
                    getItemId(
                            costA
                    );

            trade.costACount =
                    costA.getCount();

            /*
             * Cost B
             */
            if (costB.isEmpty()) {

                trade.costBItem =
                        "";

                trade.costBCount =
                        0;

            } else {

                trade.costBItem =
                        getItemId(
                                costB
                        );

                trade.costBCount =
                        costB.getCount();
            }

            /*
             * Result
             */
            trade.resultItem =
                    getItemId(
                            result
                    );

            trade.resultCount =
                    result.getCount();

            /*
             * ====================================================
             * ENCHANTMENTS
             * ====================================================
             */

            ItemEnchantments enchantments =
                    EnchantmentHelper
                            .getEnchantmentsForCrafting(
                                    result
                            );

            for (var enchantmentEntry :
                    enchantments.entrySet()) {

                Holder<Enchantment> holder =
                        enchantmentEntry.getKey();

                Enchantment enchantment =
                        holder.value();

                int enchantmentLevel =
                        enchantmentEntry
                                .getIntValue();

                SavedVillager.SavedEnchantment savedEnchantment =
                        new SavedVillager.SavedEnchantment();

                savedEnchantment.id =
                        holder
                                .unwrapKey()
                                .map(
                                        key ->
                                                key
                                                        .identifier()
                                                        .toString()
                                )
                                .orElse(
                                        "unknown"
                                );

                savedEnchantment.level =
                        enchantmentLevel;

                savedEnchantment.maxLevel =
                        enchantment
                                .getMaxLevel();

                savedEnchantment.max =
                        enchantmentLevel
                                >= enchantment.getMaxLevel();

                trade.enchantments.add(
                        savedEnchantment
                );
            }

            saved.trades.add(
                    trade
            );
        }

        return saved;
    }

    /*
     * ============================================================
     * RENAME
     * ============================================================
     */

    private static int renameVillager(
            ServerPlayer player,
            String uuid,
            String newName
    ) {

        String cleanedName =
                newName.trim();

        if (cleanedName.isEmpty()) {

            player.sendSystemMessage(
                    Component.literal(
                            "Villager name cannot be empty."
                    )
            );

            return 0;
        }

        if (cleanedName.length() > 40) {

            cleanedName =
                    cleanedName.substring(
                            0,
                            40
                    );
        }

        boolean success =
                VillagerStorage.rename(
                        player
                                .level()
                                .getServer(),
                        uuid,
                        cleanedName
                );

        if (!success) {

            player.sendSystemMessage(
                    Component.literal(
                            "Saved villager could not be found."
                    )
            );

            return 0;
        }

        player.sendSystemMessage(
                Component.literal(
                        "Villager renamed to "
                                + cleanedName
                                + "."
                )
        );

        /*
         * Refresh journal.
         */
        sendVillagerJournal(
                player
        );

        return 1;
    }

    /*
     * ============================================================
     * REMOVE
     * ============================================================
     */

    private static int removeVillager(
            ServerPlayer player,
            String uuid
    ) {

        boolean success =
                VillagerStorage.remove(
                        player
                                .level()
                                .getServer(),
                        uuid
                );

        if (!success) {

            player.sendSystemMessage(
                    Component.literal(
                            "Saved villager could not be found."
                    )
            );

            return 0;
        }

        player.sendSystemMessage(
                Component.literal(
                        "Villager removed from Villager Manager."
                )
        );

        /*
         * Refresh journal.
         */
        sendVillagerJournal(
                player
        );

        return 1;
    }

    /*
     * ============================================================
     * ITEM ID
     * ============================================================
     */

    private static String getItemId(
            ItemStack stack
    ) {

        if (stack == null
                || stack.isEmpty()) {

            return "";
        }

        return BuiltInRegistries.ITEM
                .getKey(
                        stack.getItem()
                )
                .toString();
    }

    /*
     * ============================================================
     * WORKSTATION FINDER
     * ============================================================
     */

    private static int findWorkstation(
            ServerPlayer player
    ) {

        Villager selectedVillager =
                getLookedAtVillager(
                        player
                );

        if (selectedVillager == null) {

            player.sendSystemMessage(
                    Component.literal(
                            "No villager found. Look directly at a villager within 20 blocks."
                    )
            );

            return 0;
        }

        Optional<GlobalPos> jobSite =
                selectedVillager
                        .getBrain()
                        .getMemory(
                                MemoryModuleType.JOB_SITE
                        );

        if (jobSite.isEmpty()) {

            player.sendSystemMessage(
                    Component.literal(
                            "This villager has no linked workstation."
                    )
            );

            return 0;
        }

        GlobalPos workstationGlobalPos =
                jobSite.get();

        if (!workstationGlobalPos
                .dimension()
                .equals(
                        player
                                .level()
                                .dimension()
                )) {

            player.sendSystemMessage(
                    Component.literal(
                            "The villager's remembered workstation is in another dimension."
                    )
            );

            return 0;
        }

        ServerLevel level =
                (ServerLevel) player.level();

        BlockPos workstationPos =
                workstationGlobalPos.pos();

        BlockState blockState =
                level.getBlockState(
                        workstationPos
                );

        String workstationName =
                blockState
                        .getBlock()
                        .getName()
                        .getString();

        List<Villager> linkedVillagers =
                findLinkedVillagers(
                        level,
                        workstationGlobalPos
                );

        StringBuilder message =
                new StringBuilder();

        message.append(
                        "Villager: "
                )
                .append(
                        selectedVillager
                                .getName()
                                .getString()
                )
                .append(
                        "\nWorkstation: "
                )
                .append(
                        workstationName
                )
                .append(
                        "\nCoordinates: "
                )
                .append(
                        workstationPos.getX()
                )
                .append(
                        " "
                )
                .append(
                        workstationPos.getY()
                )
                .append(
                        " "
                )
                .append(
                        workstationPos.getZ()
                );

        if (linkedVillagers.size() > 1) {

            message.append(
                            "\n\nLinked villagers: "
                    )
                    .append(
                            linkedVillagers.size()
                    );

            for (int index = 0;
                 index < linkedVillagers.size();
                 index++) {

                Villager linkedVillager =
                        linkedVillagers.get(
                                index
                        );

                BlockPos villagerPos =
                        linkedVillager.blockPosition();

                message.append(
                                "\n"
                        )
                        .append(
                                index + 1
                        )
                        .append(
                                ". "
                        )
                        .append(
                                linkedVillager
                                        .getName()
                                        .getString()
                        )
                        .append(
                                " at "
                        )
                        .append(
                                villagerPos.getX()
                        )
                        .append(
                                " "
                        )
                        .append(
                                villagerPos.getY()
                        )
                        .append(
                                " "
                        )
                        .append(
                                villagerPos.getZ()
                        );
            }
        }

        player.sendSystemMessage(
                Component.literal(
                        message.toString()
                )
        );

        spawnMarker(
                level,
                workstationPos
        );

        return 1;
    }

    /*
     * ============================================================
     * LINKED VILLAGERS
     * ============================================================
     */

    private static List<Villager> findLinkedVillagers(
            ServerLevel level,
            GlobalPos workstationGlobalPos
    ) {

        BlockPos workstationPos =
                workstationGlobalPos.pos();

        AABB searchBox =
                new AABB(
                        workstationPos.getX()
                                - LINKED_VILLAGER_SEARCH_RADIUS,

                        workstationPos.getY()
                                - LINKED_VILLAGER_SEARCH_RADIUS,

                        workstationPos.getZ()
                                - LINKED_VILLAGER_SEARCH_RADIUS,

                        workstationPos.getX()
                                + LINKED_VILLAGER_SEARCH_RADIUS,

                        workstationPos.getY()
                                + LINKED_VILLAGER_SEARCH_RADIUS,

                        workstationPos.getZ()
                                + LINKED_VILLAGER_SEARCH_RADIUS
                );

        List<Villager> nearbyVillagers =
                level.getEntitiesOfClass(
                        Villager.class,
                        searchBox,
                        Entity::isAlive
                );

        return nearbyVillagers
                .stream()
                .filter(
                        villager -> {

                            Optional<GlobalPos> otherJobSite =
                                    villager
                                            .getBrain()
                                            .getMemory(
                                                    MemoryModuleType.JOB_SITE
                                            );

                            return otherJobSite.isPresent()
                                    && otherJobSite
                                    .get()
                                    .equals(
                                            workstationGlobalPos
                                    );
                        }
                )
                .sorted(
                        Comparator.comparingDouble(
                                villager ->
                                        villager.distanceToSqr(
                                                workstationPos.getX()
                                                        + 0.5,

                                                workstationPos.getY()
                                                        + 0.5,

                                                workstationPos.getZ()
                                                        + 0.5
                                        )
                        )
                )
                .toList();
    }

    /*
     * ============================================================
     * PARTICLE MARKER
     * ============================================================
     */

    private static void spawnMarker(
            ServerLevel level,
            BlockPos blockPos
    ) {

        double x =
                blockPos.getX()
                        + 0.5;

        double z =
                blockPos.getZ()
                        + 0.5;

        for (double height = 0.5;
             height <= 12.0;
             height += 0.5) {

            level.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    x,
                    blockPos.getY()
                            + height,
                    z,
                    3,
                    0.12,
                    0.12,
                    0.12,
                    0.0
            );
        }
    }

    /*
     * ============================================================
     * LOOKED-AT VILLAGER
     * ============================================================
     */

    private static Villager getLookedAtVillager(
            ServerPlayer player
    ) {

        Vec3 eyePosition =
                player.getEyePosition();

        Vec3 lookDirection =
                player.getLookAngle();

        AABB searchBox =
                player
                        .getBoundingBox()
                        .expandTowards(
                                lookDirection.scale(
                                        SEARCH_DISTANCE
                                )
                        )
                        .inflate(
                                1.5
                        );

        List<Villager> villagers =
                player
                        .level()
                        .getEntitiesOfClass(
                                Villager.class,
                                searchBox,
                                Entity::isAlive
                        );

        return villagers
                .stream()
                .filter(
                        player::hasLineOfSight
                )
                .filter(
                        villager -> {

                            Vec3 directionToVillager =
                                    villager
                                            .getBoundingBox()
                                            .getCenter()
                                            .subtract(
                                                    eyePosition
                                            )
                                            .normalize();

                            return lookDirection.dot(
                                    directionToVillager
                            ) >= MIN_LOOK_DOT;
                        }
                )
                .min(
                        Comparator.comparingDouble(
                                player::distanceToSqr
                        )
                )
                .orElse(
                        null
                );
    }
}