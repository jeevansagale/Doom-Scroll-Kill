package com.example.doomscroller.feature.discovery.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.doomscroller.feature.discovery.domain.ContentItem
import com.example.doomscroller.feature.discovery.domain.ContentPlatform
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText

@Composable
fun ContentItemCard(
    item: ContentItem,
    onOpenClick: (ContentItem) -> Unit,
    onToggleSaveClick: (ContentItem) -> Unit,
    modifier: Modifier = Modifier
) {
    ExpressiveCard(
        variant = ExpressiveCardVariant.Standard,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val platformTone = when (item.platform) {
                ContentPlatform.YOUTUBE -> ExpressiveBadgeTone.Error
                ContentPlatform.INSTAGRAM -> ExpressiveBadgeTone.Primary
                ContentPlatform.ALL -> ExpressiveBadgeTone.Secondary
            }

            ExpressiveStatusBadge(
                text = item.platform.displayName,
                tone = platformTone
            )

            if (item.durationText != null) {
                ExpressiveStatusBadge(
                    text = item.durationText,
                    tone = ExpressiveBadgeTone.Neutral
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "By ${item.creator}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        if (item.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveButton(
                onClick = { onToggleSaveClick(item) },
                variant = if (item.isSaved) {
                    ExpressiveButtonVariant.Tonal
                } else {
                    ExpressiveButtonVariant.Outlined
                },
                modifier = Modifier.weight(0.42f)
            ) {
                Icon(
                    imageVector = if (item.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                ExpressiveText(
                    text = if (item.isSaved) "Saved" else "Save",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ExpressiveButton(
                onClick = { onOpenClick(item) },
                variant = ExpressiveButtonVariant.Primary,
                modifier = Modifier.weight(0.58f)
            ) {
                ExpressiveText(
                    text = "Open intentionally",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
