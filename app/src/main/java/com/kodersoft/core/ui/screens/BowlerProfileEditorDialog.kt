package com.kodersoft.core.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kodersoft.core.model.AvatarMood
import com.kodersoft.core.model.BowlerLoadout
import com.kodersoft.core.model.CosmeticCatalog
import com.kodersoft.core.model.CosmeticCategory
import com.kodersoft.core.model.Handedness
import com.kodersoft.core.model.PlayerSetupDraft
import com.kodersoft.core.model.WalletUiState
import com.kodersoft.core.ui.components.StylizedBowlerAvatar
import com.kodersoft.core.ui.theme.ArcadeAqua
import com.kodersoft.core.ui.theme.ArcadeCoral
import com.kodersoft.core.ui.theme.ArcadeGold
import com.kodersoft.core.ui.theme.ArcadeMint
import com.kodersoft.core.ui.theme.ArcadeNavy

@Composable
fun BowlerProfileEditorDialog(
    draft: PlayerSetupDraft,
    wallet: WalletUiState,
    onDismiss: () -> Unit,
    onSaveLoadout: (BowlerLoadout) -> Unit,
    onHandednessChange: (Handedness) -> Unit,
    onOpenProShop: () -> Unit,
    onScanPlayer: () -> Unit = {},
    onClearPlayerCalibration: () -> Unit = {}
) {
    var editingLoadout by remember(draft.id, draft.loadout) { mutableStateOf(draft.loadout) }
    val titleName = CosmeticCatalog.byId(editingLoadout.titleId)?.name ?: "Alley Rookie"
    val stats = draft.profileStats

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, draft.ballTheme.primaryColor.copy(alpha = 0.65f)),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${draft.name} • Profile",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Saved Slot #${draft.id} • Persists across restarts",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_editor_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close profile editor"
                        )
                    }
                }

                // Live Avatar + Career Stats Banner
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ArcadeNavy,
                    border = BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        StylizedBowlerAvatar(
                            loadout = editingLoadout,
                            mood = AvatarMood.CHEER,
                            size = 76.dp,
                            ringColor = draft.ballTheme.primaryColor
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ArcadeGold.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = titleName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniProfileStat("BEST", "${stats.highScore}", ArcadeGold, Modifier.weight(1f))
                                MiniProfileStat("AVG", "${stats.averageScore}", ArcadeAqua, Modifier.weight(1f))
                                MiniProfileStat("WINS", "${stats.wins}", ArcadeMint, Modifier.weight(1f))
                            }
                            Text(
                                text = "${stats.matchesPlayed} Games • ${stats.totalStrikes} Strikes • ${stats.totalSpares} Spares",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Scrollable customization controls
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Recognition / Memorized Profile status card
                    val isMemorized = draft.calibration.hasBiometricSignature
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isMemorized) ArcadeMint.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.5.dp,
                            if (isMemorized) ArcadeMint else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (isMemorized) "Body Profile Memorized ✓" else "Not Yet Memorized",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isMemorized) ArcadeMint else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isMemorized) {
                                        "Camera verifies ${draft.name} before accepting throws"
                                    } else {
                                        "Auto-scans on first turn, or scan now"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isMemorized) {
                                    OutlinedButton(
                                        onClick = onClearPlayerCalibration,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("profile_editor_forget_scan_button")
                                    ) {
                                        Text("Forget", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onScanPlayer()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ArcadeNavy,
                                        contentColor = ArcadeAqua
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("profile_editor_scan_bowler_button")
                                ) {
                                    Text(if (isMemorized) "Re-Scan" else "Scan Now", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Handedness row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Throwing Hand",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Handedness.entries.forEach { hand ->
                                val active = draft.handedness == hand
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) ArcadeNavy else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (active) ArcadeAqua else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onHandednessChange(hand) }
                                        .testTag("profile_editor_hand_${hand.name}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = hand.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Skin Tone
                    Text(
                        text = "Skin Tone",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CosmeticCatalog.skinTones.forEachIndexed { idx, color ->
                            val selected = editingLoadout.skinToneIndex == idx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val updated = editingLoadout.copy(skinToneIndex = idx)
                                        editingLoadout = updated
                                        onSaveLoadout(updated)
                                    }
                                    .testTag("profile_editor_skin_$idx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            if (selected) 3.dp else 1.5.dp,
                                            if (selected) ArcadeCoral else MaterialTheme.colorScheme.outline,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }

                    // Hair Color
                    Text(
                        text = "Hair Color",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CosmeticCatalog.hairColors.forEachIndexed { idx, color ->
                            val selected = editingLoadout.hairColorIndex == idx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val updated = editingLoadout.copy(hairColorIndex = idx)
                                        editingLoadout = updated
                                        onSaveLoadout(updated)
                                    }
                                    .testTag("profile_editor_hair_$idx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            if (selected) 3.dp else 1.5.dp,
                                            if (selected) ArcadeGold else MaterialTheme.colorScheme.outline,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }

                    // Unlocked Hats / Costumes / Eyewear / Titles
                    CosmeticCategory.entries.forEach { cat ->
                        val ownedItems = CosmeticCatalog.byCategory(cat).filter { wallet.owns(it.id) }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${cat.label} (${ownedItems.size} unlocked)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                ownedItems.forEach { item ->
                                    val equipped = when (cat) {
                                        CosmeticCategory.HAT -> editingLoadout.hatId == item.id
                                        CosmeticCategory.COSTUME -> editingLoadout.costumeId == item.id
                                        CosmeticCategory.EYEWEAR -> editingLoadout.eyewearId == item.id
                                        CosmeticCategory.TITLE -> editingLoadout.titleId == item.id
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (equipped) ArcadeCoral.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            if (equipped) 2.dp else 1.dp,
                                            if (equipped) ArcadeCoral else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                val updated = when (cat) {
                                                    CosmeticCategory.HAT -> editingLoadout.copy(hatId = item.id)
                                                    CosmeticCategory.COSTUME -> editingLoadout.copy(costumeId = item.id)
                                                    CosmeticCategory.EYEWEAR -> editingLoadout.copy(eyewearId = item.id)
                                                    CosmeticCategory.TITLE -> editingLoadout.copy(titleId = item.id)
                                                }
                                                editingLoadout = updated
                                                onSaveLoadout(updated)
                                            }
                                            .testTag("profile_editor_equip_${item.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(item.primaryColor)
                                                    .border(1.dp, item.secondaryColor, CircleShape)
                                            )
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (equipped) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Equipped",
                                                    tint = ArcadeCoral,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenProShop()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_editor_pro_shop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unlock More")
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcadeCoral,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_editor_done_button")
                    ) {
                        Text("Done", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniProfileStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Black
            )
        }
    }
}
