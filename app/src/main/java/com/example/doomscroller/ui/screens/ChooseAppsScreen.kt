package com.example.doomscroller.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.style.Style
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.doomscroller.ui.AppViewModel
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveSelectableCard
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.typography

private enum class ChooseAppsListState {
    Loading,
    EmptyInstalled,
    EmptySearch,
    Populated
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseAppsScreen(
    viewModel: AppViewModel,
    onAppSelected: (String) -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val installedApps by viewModel.installedApps.collectAsState()
    val isLoadingApps by viewModel.isLoadingApps.collectAsState()
    val rules by viewModel.rules.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    LaunchedEffect(Unit) {
        viewModel.loadApps()
    }

    val selectedPackages = remember(rules) { rules.map { it.packageName }.toSet() }

    val filteredApps = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) {
            installedApps
        } else {
            installedApps.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val listState = when {
        isLoadingApps && installedApps.isEmpty() -> ChooseAppsListState.Loading
        installedApps.isEmpty() -> ChooseAppsListState.EmptyInstalled
        filteredApps.isEmpty() -> ChooseAppsListState.EmptySearch
        else -> ChooseAppsListState.Populated
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column {
                TopAppBar(
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        ExpressiveIconButton(
                            onClick = onBackClick,
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    title = {
                        ExpressiveText(
                            text = "Choose apps",
                            style = Style {
                                textStyle(typography.titleLarge)
                                contentColor(colors.onSurface)
                            }
                        )
                    }
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        placeholder = {
                            Text(
                                text = "Search applications…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = MaterialTheme.shapes.small
                    )
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = listState,
            transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            label = "choose_apps_state"
        ) { state ->
            when (state) {
                ChooseAppsListState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            ExpressiveText(
                                text = "Loading installed applications…",
                                style = Style {
                                    textStyle(typography.bodyMedium)
                                    contentColor(colors.onSurfaceVariant)
                                }
                            )
                        }
                    }
                }

                ChooseAppsListState.EmptyInstalled -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Tonal,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                ExpressiveText(
                                    text = "No launchable applications found",
                                    style = Style {
                                        textStyle(typography.titleMedium)
                                        contentColor(colors.onSurface)
                                    }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                ExpressiveText(
                                    text = "Install an app to add a daily limit.",
                                    style = Style {
                                        textStyle(typography.bodySmall)
                                        contentColor(colors.onSurfaceVariant)
                                    }
                                )
                            }
                        }
                    }
                }

                ChooseAppsListState.EmptySearch -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Tonal,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                ExpressiveText(
                                    text = "No matching applications",
                                    style = Style {
                                        textStyle(typography.titleMedium)
                                        contentColor(colors.onSurface)
                                    }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                ExpressiveText(
                                    text = "Try a different search term.",
                                    style = Style {
                                        textStyle(typography.bodySmall)
                                        contentColor(colors.onSurfaceVariant)
                                    }
                                )
                            }
                        }
                    }
                }

                ChooseAppsListState.Populated -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 300.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = filteredApps,
                            key = { it.packageName },
                            contentType = { "app_item" }
                        ) { app ->
                            val isSelected = selectedPackages.contains(app.packageName)
                            val appBitmap = remember(app.icon) {
                                app.icon?.let { d ->
                                    try {
                                        d.toBitmap(96, 96).asImageBitmap()
                                    } catch (_: Exception) {
                                        null
                                    }
                                }
                            }

                            ExpressiveSelectableCard(
                                selected = isSelected,
                                onClick = { onAppSelected(app.packageName) },
                                role = Role.Checkbox,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (appBitmap != null) {
                                        Image(
                                            bitmap = appBitmap,
                                            contentDescription = app.name,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(MaterialTheme.shapes.small)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(MaterialTheme.shapes.small)
                                                .background(
                                                    if (isSelected) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ExpressiveText(
                                                text = app.name.take(1).uppercase(),
                                                style = Style {
                                                    textStyle(typography.titleMedium)
                                                    contentColor(
                                                        if (isSelected) {
                                                            colors.onPrimaryContainer
                                                        } else {
                                                            colors.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        ExpressiveText(
                                            text = app.name,
                                            style = Style {
                                                textStyle(typography.titleMedium)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ExpressiveText(
                                            text = app.packageName,
                                            style = Style {
                                                textStyle(typography.bodySmall)
                                                contentColor(colors.onSurfaceVariant)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Icon(
                                    imageVector = if (isSelected) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.AddCircleOutline
                                    },
                                    contentDescription = if (isSelected) "Monitored" else "Add limit",
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
