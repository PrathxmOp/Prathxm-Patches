/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.patches.emoji

import app.morphe.patcher.Fingerprint

internal object EmojiToStringFingerprint : Fingerprint(
    name = "toString",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
    strings = listOf("Emoji(drawableRes=", ", premium="),
)

internal object ChatSendViewSetAtLeastGoldFingerprint : Fingerprint(
    definingClass = "Lcom/chess/internal/views/emoji/ChatSendView;",
    name = "setAtLeastGold",
    parameters = listOf("Z"),
    returnType = "V",
)

internal object TileRowsChatToStringFingerprint : Fingerprint(
    name = "toString",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
    strings = listOf("TileRowsChat(dataItems=", ", isAtLeastGold="),
)
