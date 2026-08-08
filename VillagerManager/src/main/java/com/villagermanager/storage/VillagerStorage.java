package com.villagermanager.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.villagermanager.VillagerManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class VillagerStorage {

    private static final Gson GSON =
            new GsonBuilder()
                    .setPrettyPrinting()
                    .create();

    /*
     * ============================================================
     * STORAGE FILE
     * ============================================================
     */

    private static Path getFile(
            MinecraftServer server
    ) {

        Path folder =
                server
                        .getWorldPath(LevelResource.ROOT)
                        .resolve("villagermanager");

        try {

            Files.createDirectories(
                    folder
            );

        } catch (IOException exception) {

            VillagerManager.LOGGER.error(
                    "Could not create Villager Manager storage folder",
                    exception
            );
        }

        return folder.resolve(
                "villagers.json"
        );
    }

    /*
     * ============================================================
     * LOAD
     * ============================================================
     */

    public static List<SavedVillager> load(
            MinecraftServer server
    ) {

        Path file =
                getFile(
                        server
                );

        if (!Files.exists(file)) {

            return new ArrayList<>();
        }

        try (Reader reader =
                     Files.newBufferedReader(file)) {

            SavedVillager[] villagers =
                    GSON.fromJson(
                            reader,
                            SavedVillager[].class
                    );

            if (villagers == null) {

                return new ArrayList<>();
            }

            return new ArrayList<>(
                    Arrays.asList(
                            villagers
                    )
            );

        } catch (Exception exception) {

            VillagerManager.LOGGER.error(
                    "Could not load villagers.json",
                    exception
            );

            return new ArrayList<>();
        }
    }

    /*
     * ============================================================
     * SAVE OR UPDATE
     * ============================================================
     */

    public static void saveOrUpdate(
            MinecraftServer server,
            SavedVillager villager
    ) {

        List<SavedVillager> villagers =
                load(
                        server
                );

        boolean updated =
                false;

        for (int i = 0;
             i < villagers.size();
             i++) {

            SavedVillager existing =
                    villagers.get(i);

            if (existing.uuid != null
                    && existing.uuid.equals(
                    villager.uuid
            )) {

                villagers.set(
                        i,
                        villager
                );

                updated =
                        true;

                break;
            }
        }

        if (!updated) {

            villagers.add(
                    villager
            );
        }

        saveAll(
                server,
                villagers
        );
    }

    /*
     * ============================================================
     * RENAME
     * ============================================================
     */

    public static boolean rename(
            MinecraftServer server,
            String uuid,
            String newName
    ) {

        List<SavedVillager> villagers =
                load(
                        server
                );

        for (SavedVillager villager :
                villagers) {

            if (villager.uuid == null) {
                continue;
            }

            if (!villager.uuid.equals(
                    uuid
            )) {

                continue;
            }

            villager.name =
                    newName;

            saveAll(
                    server,
                    villagers
            );

            return true;
        }

        return false;
    }

    /*
     * ============================================================
     * REMOVE
     * ============================================================
     */

    public static boolean remove(
            MinecraftServer server,
            String uuid
    ) {

        List<SavedVillager> villagers =
                load(
                        server
                );

        boolean removed =
                villagers.removeIf(
                        villager ->
                                villager.uuid != null
                                        && villager.uuid.equals(
                                        uuid
                                )
                );

        if (removed) {

            saveAll(
                    server,
                    villagers
            );
        }

        return removed;
    }

    /*
     * ============================================================
     * SAVE ALL
     * ============================================================
     */

    private static void saveAll(
            MinecraftServer server,
            List<SavedVillager> villagers
    ) {

        Path file =
                getFile(
                        server
                );

        try (Writer writer =
                     Files.newBufferedWriter(file)) {

            GSON.toJson(
                    villagers,
                    writer
            );

        } catch (IOException exception) {

            VillagerManager.LOGGER.error(
                    "Could not save villagers.json",
                    exception
            );
        }
    }

    /*
     * ============================================================
     * JSON
     * ============================================================
     */

    public static String toJson(
            List<SavedVillager> villagers
    ) {

        return GSON.toJson(
                villagers
        );
    }

    public static List<SavedVillager> fromJson(
            String json
    ) {

        try {

            SavedVillager[] villagers =
                    GSON.fromJson(
                            json,
                            SavedVillager[].class
                    );

            if (villagers == null) {

                return new ArrayList<>();
            }

            return new ArrayList<>(
                    Arrays.asList(
                            villagers
                    )
            );

        } catch (Exception exception) {

            VillagerManager.LOGGER.error(
                    "Could not parse villager journal JSON",
                    exception
            );

            return new ArrayList<>();
        }
    }
}