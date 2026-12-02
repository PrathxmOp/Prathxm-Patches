/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 *
 * Ported into Noam's chess.com patches (GPL-3.0).
 */

package app.prathxm.chess.patches.botunlock

import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.util.smali.ExternalLabel
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.fieldForLabel
import app.prathxm.chess.patches.shared.filterStores
import app.prathxm.chess.patches.shared.markFeaturePatched

private const val BOT_UNLOCK = "${Constants.EXTENSION_PACKAGE}/botunlock/BotUnlock;"
private const val PERSONALITY_BOT = "Lcom/chess/features/versusbots/Bot\$PersonalityBot;"

@Suppress("unused")
val botUnlockPatch = patch(
    name = "Unlock all bots",
    description = "Every bot in Versus Bots can be played, including ones only Premium members may play.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("botUnlockPatched")

        // Bot.PersonalityBot's canPlay and requires-account-activation flags: its fields are read
        // directly (no getters), so they are set as its constructor stores them.
        mutableClassDefBy(PERSONALITY_BOT).apply {
            filterStores(fieldForLabel(", canPlay=", "Z"), "$BOT_UNLOCK->canPlay(Z)Z")
            filterStores(
                fieldForLabel(", isAssociatedWithCampaignThatRequiresAccountActivation=", "Z"),
                "$BOT_UNLOCK->requiresActivation(Z)Z",
            )
        }

        // BotPersonality (proto).getCan_play() -> Boolean (boxed)
        ProtoBotPersonalityGetCanPlayFingerprint.method.apply {
            addInstructionsWithLabels(
                0,
                """
                    invoke-static { }, $BOT_UNLOCK->enabled()Z
                    move-result v0
                    if-eqz v0, :original
                    sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
                    return-object v0
                """,
                ExternalLabel("original", getInstruction(0)),
            )
        }

        // BotPersonality (proto).getEnabled() -> boolean
        ProtoBotPersonalityGetEnabledFingerprint.method.apply {
            addInstructionsWithLabels(
                0,
                """
                    invoke-static { }, $BOT_UNLOCK->enabled()Z
                    move-result v0
                    if-eqz v0, :original
                    const/4 v0, 0x1
                    return v0
                """,
                ExternalLabel("original", getInstruction(0)),
            )
        }

        // BotPersonality (proto).getPremium() -> Boolean (boxed)
        ProtoBotPersonalityGetPremiumFingerprint.method.apply {
            addInstructionsWithLabels(
                0,
                """
                    invoke-static { }, $BOT_UNLOCK->enabled()Z
                    move-result v0
                    if-eqz v0, :original
                    sget-object v0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;
                    return-object v0
                """,
                ExternalLabel("original", getInstruction(0)),
            )
        }

        // The bots screen's locked-bot check: a(Bot) -> isLocked
        LockedBotsCheckFingerprint.method.apply {
            addInstructionsWithLabels(
                0,
                """
                    invoke-static { }, $BOT_UNLOCK->enabled()Z
                    move-result v0
                    if-eqz v0, :original
                    const/4 v0, 0x0
                    return v0
                """,
                ExternalLabel("original", getInstruction(0)),
            )
        }
    }
}
