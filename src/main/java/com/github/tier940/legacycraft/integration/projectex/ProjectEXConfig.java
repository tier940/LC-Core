package com.github.tier940.legacycraft.integration.projectex;

import net.minecraftforge.common.config.Config;

import com.github.tier940.legacycraft.api.ModValues;

@Config(modid = ModValues.MODID, name = ModValues.MODID + "/projectex")
public class ProjectEXConfig {

    @Config.Comment({ "Removes the EMC of projectex:final_star, so it cannot be learned (Tome of Knowledge included),",
            "transmuted, condensed or burned.",
            "Restart the game or server after editing this file." })
    public static boolean disableEmcFinalStar = false;

    @Config.Comment({
            "Also remove Final Star that online players have already learned, on every EMC remap (only while disableEmcFinalStar is true).",
            "Tome of Knowledge users need no removal. ProjectE itself drops items without EMC on login." })
    public static boolean removeLearnedKnowledgeFinalStar = false;
}
