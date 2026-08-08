package com.villagermanager.storage;

import java.util.ArrayList;
import java.util.List;

public class SavedVillager {

    public String uuid;
    public String name;

    public int x;
    public int y;
    public int z;

    public String dimension;
    public String profession;

    public List<SavedTrade> trades = new ArrayList<>();

    public static class SavedTrade {

        public String costAItem;
        public int costACount;

        public String costBItem;
        public int costBCount;

        public String resultItem;
        public int resultCount;

        public List<SavedEnchantment> enchantments = new ArrayList<>();
    }

    public static class SavedEnchantment {

        public String id;
        public int level;
        public int maxLevel;
        public boolean max;
    }
}