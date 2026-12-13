package com.example.doomscroller.feature.discovery.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.style.contentPaddingHorizontal
import androidx.compose.foundation.style.contentPaddingVertical
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.doomscroller.feature.discovery.domain.ContentItem
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveSelectableCard
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.shapes

@Composable
fun IntentionModal(
    item: ContentItem,
    onConfirm: (durationMinutes: Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMinutes by remember { mutableIntStateOf(10) }

    Dialog(onDismissRequest = onDismiss) {
        IntentionModalContent(
            item = item,
            selectedMinutes = selectedMinutes,
            onSelectMinutes = { selectedMinutes = it },
            onConfirm = { onConfirm(selectedMinutes) },
            onDismiss = onDismiss,
            modifier = modifier
        )
    }
}

@Composable
fun IntentionModalContent(
    item: ContentItem,
    selectedMinutes: Int,
    onSelectMinutes: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeOptions = listOf(5, 10, 15, 25)

    ExpressiveCard(
        variant = ExpressiveCardVariant.Standard,
        style = Style {
            shape(shapes.largeIncreased)
            background(colors.surfaceContainerHigh)
            contentPadding(22.dp)
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Intention gate",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            ExpressiveStatusBadge(
                text = "Time commitment",
                tone = ExpressiveBadgeTone.Primary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Target content",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "${item.platform.displayName} · By ${item.creator}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        ExpressiveCard(
            variant = ExpressiveCardVariant.Tonal,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Before entering the external platform, choose your intended time commitment. When this duration ends, return to protect your focus.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Select session intention",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            timeOptions.forEach { minutes ->
                val isSelected = selectedMinutes == minutes
                ExpressiveSelectableCard(
                    selected = isSelected,
                    onClick = { onSelectMinutes(minutes) },
                    style = Style {
                        contentPaddingHorizontal(8.dp)
                        contentPaddingVertical(12.dp)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        ExpressiveText(text = "${minutes}m")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveButton(
                onClick = onDismiss,
                variant = ExpressiveButtonVariant.Outlined,
                modifier = Modifier.weight(0.4f)
            ) {
                ExpressiveText(text = "Cancel")
            }

            ExpressiveButton(
                onClick = onConfirm,
                variant = ExpressiveButtonVariant.Primary,
                modifier = Modifier.weight(0.6f)
            ) {
                ExpressiveText(text = "Proceed (${selectedMinutes}m)")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
