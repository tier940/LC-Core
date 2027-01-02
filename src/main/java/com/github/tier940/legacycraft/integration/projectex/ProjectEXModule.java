package com.github.tier940.legacycraft.integration.projectex;

import java.util.ArrayList;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.github.tier940.legacycraft.api.ModValues;
import com.github.tier940.legacycraft.api.modules.TModule;
import com.github.tier940.legacycraft.api.util.Mods;
import com.github.tier940.legacycraft.integration.LCIntegrationSubmodule;
import com.github.tier940.legacycraft.modules.Modules;

import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.event.EMCRemapEvent;
import moze_intel.projecte.emc.EMCMapper;

@TModule(
         moduleID = Modules.MODULE_PROJECTEX,
         containerID = ModValues.MODID,
         name = "LegacyCraft ProjectEX Integration",
         description = "Removes the EMC of the ProjectEX Final Star.",
         modDependencies = { Mods.Names.PROJECTE, Mods.Names.PROJECTEX })
public class ProjectEXModule extends LCIntegrationSubmodule {

    private static final ResourceLocation FINAL_STAR = new ResourceLocation("projectex", "final_star");

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

    // Posted by the server after mapping and before the Tome knowledge is cached. Clients receive the result.
    @SubscribeEvent
    public void onEmcRemap(EMCRemapEvent event) {
        if (!ProjectEXConfig.disableEmcFinalStar) return;

        EMCMapper.emc.keySet().removeIf(stack -> FINAL_STAR.equals(stack.id));

        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (ProjectEXConfig.removeLearnedKnowledgeFinalStar && server != null) {
            server.getPlayerList().getPlayers().forEach(ProjectEXModule::forget);
        }
    }

    private static void forget(EntityPlayerMP player) {
        IKnowledgeProvider knowledge = player.getCapability(ProjectEAPI.KNOWLEDGE_CAPABILITY, null);
        if (knowledge == null || knowledge.hasFullKnowledge()) return;

        boolean removed = false;
        for (ItemStack stack : new ArrayList<>(knowledge.getKnowledge())) {
            if (FINAL_STAR.equals(stack.getItem().getRegistryName())) {
                removed |= knowledge.removeKnowledge(stack);
            }
        }
        if (removed) knowledge.sync(player);
    }
}
