package com.example.doomscroller.feature.discovery.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doomscroller.feature.discovery.domain.ContentItem
import com.example.doomscroller.feature.discovery.domain.ContentPlatform
import com.example.doomscroller.feature.discovery.ui.components.ContentItemCard
import com.example.doomscroller.feature.discovery.ui.components.IntentionModal
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveFilterChip
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.theme.PillShape

@Composable
fun DiscoveryScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiscoveryViewModel = viewModel(factory = DiscoveryViewModel.factory(LocalContext.current))
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    DiscoveryContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onTabSelect = { viewModel.onTabSelect(it) },
        onQueryChange = { viewModel.onQueryChange(it) },
        onTopicPillClick = { viewModel.onTopicPillClick(it) },
        onPlatformSelect = { viewModel.onPlatformSelect(it) },
        onOpenItemClick = { viewModel.onOpenItemClick(it) },
        onToggleSaveClick = { viewModel.onToggleSave(it) },
        onConfirmIntention = { item, minutes ->
            viewModel.onDismissIntention()
            openContentIntent(context, item, minutes)
        },
        onDismissIntention = { viewModel.onDismissIntention() },
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoveryContent(
    uiState: DiscoveryUiState,
    onBackClick: () -> Unit,
    onTabSelect: (Int) -> Unit,
    onQueryChange: (String) -> Unit,
    onTopicPillClick: (String) -> Unit,
    onPlatformSelect: (ContentPlatform) -> Unit,
    onOpenItemClick: (ContentItem) -> Unit,
    onToggleSaveClick: (ContentItem) -> Unit,
    onConfirmIntention: (ContentItem, Int) -> Unit,
    onDismissIntention: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExpressiveIconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Topic discovery",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                ExpressiveStatusBadge(
                    text = "Intentional",
                    tone = ExpressiveBadgeTone.Primary
                )
            }

            SecondaryTabRow(
                selectedTabIndex = uiState.activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier
                            .tabIndicatorOffset(uiState.activeTab)
                            .clip(PillShape),
                        height = 3.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                divider = {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            ) {
                Tab(
                    selected = uiState.activeTab == 0,
                    onClick = { onTabSelect(0) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    text = {
                        Text(
                            text = "Discover topics",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
                Tab(
                    selected = uiState.activeTab == 1,
                    onClick = { onTabSelect(1) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    text = {
                        Text(
                            text = "Saved (${uiState.savedItems.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.activeTab == 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            OutlinedTextField(
                                value = uiState.query,
                                onValueChange = onQueryChange,
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null
                                    )
                                },
                                placeholder = {
                                    Text("Search educational topic (e.g., System Design)…")
                                },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.suggestedTopics.forEach { topic ->
                                    val isSelected = uiState.query.equals(topic, ignoreCase = true)
                                    ExpressiveFilterChip(
                                        selected = isSelected,
                                        onClick = { onTopicPillClick(topic) },
                                        label = topic
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ContentPlatform.entries.forEach { platform ->
                                    val isSelected = uiState.selectedPlatform == platform
                                    ExpressiveFilterChip(
                                        selected = isSelected,
                                        onClick = { onPlatformSelect(platform) },
                                        label = platform.displayName,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = !uiState.sourceNotice.isNullOrBlank(),
                                enter = fadeIn(animationSpec = effectsSpec) + expandVertically(animationSpec = spatialSizeSpec),
                                exit = fadeOut(animationSpec = effectsSpec) + shrinkVertically(animationSpec = spatialSizeSpec)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    ExpressiveCard(
                                        variant = ExpressiveCardVariant.Tonal,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = uiState.sourceNotice.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = !uiState.errorMessage.isNullOrBlank(),
                                enter = fadeIn(animationSpec = effectsSpec) + expandVertically(animationSpec = spatialSizeSpec),
                                exit = fadeOut(animationSpec = effectsSpec) + shrinkVertically(animationSpec = spatialSizeSpec)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    ExpressiveCard(
                                        variant = ExpressiveCardVariant.Alert,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = uiState.errorMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }

                    if (uiState.isLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Finding intentional resources…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else if (uiState.results.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ExpressiveCard(
                                variant = ExpressiveCardVariant.Standard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (uiState.query.isBlank()) {
                                        "Enter a topic or pick a suggested subject above to discover educational resources."
                                    } else {
                                        "No intentional content found for \"${uiState.query}\". Try another educational topic."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(uiState.results, key = { it.id }) { item ->
                            ContentItemCard(
                                item = item,
                                onOpenClick = onOpenItemClick,
                                onToggleSaveClick = onToggleSaveClick
                            )
                        }
                    }
                } else {
                    if (uiState.savedItems.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ExpressiveCard(
                                variant = ExpressiveCardVariant.Tonal,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No saved items yet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Bookmark videos and creators from the Discover tab for intentional study.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.savedItems, key = { it.id }) { item ->
                            ContentItemCard(
                                item = item,
                                onOpenClick = onOpenItemClick,
                                onToggleSaveClick = onToggleSaveClick
                            )
                        }
                    }
                }
            }
        }

        uiState.selectedItemForIntention?.let { item ->
            IntentionModal(
                item = item,
                onConfirm = { minutes -> onConfirmIntention(item, minutes) },
                onDismiss = onDismissIntention
            )
        }
    }
}

private fun openContentIntent(context: Context, item: ContentItem, minutes: Int) {
    Toast.makeText(
        context,
        "Session commitment: $minutes min. Focus intentionally!",
        Toast.LENGTH_SHORT
    ).show()

    val parsedUri = Uri.parse(item.url)
    val intent = Intent(Intent.ACTION_VIEW, parsedUri).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No app found to open this link.", Toast.LENGTH_SHORT).show()
    }
}
