package com.github.tier940.legacycraft.mixins.betterquesting;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import betterquesting.api.api.QuestingAPI;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.party.IParty;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api2.storage.DBEntry;
import betterquesting.network.handlers.NetBulkSync;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.party.PartyManager;

/**
 * Party members who are offline when a quest completes never get the quest-level completion, only the task progress.
 * Merge the completions of the other members into the player before the full sync (login, /bq_user refresh).
 */
@Mixin(value = NetBulkSync.class, remap = false)
public class MixinPartyProgressSync {

    @Inject(method = "sendSync", at = @At("HEAD"))
    private static void legacycraft$mergePartyProgress(EntityPlayerMP player, CallbackInfo ci) {
        UUID playerID = QuestingAPI.getQuestingUUID(player);
        DBEntry<IParty> partyEntry = PartyManager.INSTANCE.getParty(playerID);
        if (partyEntry == null) return;

        for (DBEntry<IQuest> questEntry : QuestDatabase.INSTANCE.getEntries()) {
            IQuest quest = questEntry.getValue();
            if (quest.isComplete(playerID)) continue;

            long completionTime = 0;
            UUID source = null;
            for (UUID memberID : partyEntry.getValue().getMembers()) {
                if (memberID.equals(playerID)) continue;
                NBTTagCompound info = quest.getCompletionInfo(memberID);
                if (info != null && info.getLong("timestamp") > completionTime) {
                    completionTime = info.getLong("timestamp");
                    source = memberID;
                }
            }
            // Timestamp 0 is a repeatable quest that has been reset
            if (source == null) continue;

            for (DBEntry<ITask> task : quest.getTasks().getEntries()) {
                if (task.getValue().isComplete(source)) task.getValue().setComplete(playerID);
            }
            quest.setComplete(playerID, completionTime);
        }
        QuestDatabase.INSTANCE.invalidateBulkCache(playerID);
    }
}
