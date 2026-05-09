package com.thamja.wellbeing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thamja.wellbeing.ui.components.AppRow
import com.thamja.wellbeing.ui.components.ThamjaSearchBar
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import com.thamja.wellbeing.ui.viewmodel.BlockingViewModel

/**
 * App selection / management screen.
 *
 * Default view shows only blocked apps with ability to disable them.
 * "Add app" button opens add mode where user can search and add new apps.
 * Each row toggles the blocked state immediately (persisted via DataStore).
 */
@Composable
fun AppSelectionScreen(viewModel: BlockingViewModel) {
    val query by viewModel.searchQuery.collectAsState()
    val apps by viewModel.filteredApps.collectAsState()
    val blocked by viewModel.blockedPackages.collectAsState()
    val loading by viewModel.appsLoading.collectAsState()
    val failed by viewModel.appsLoadFailed.collectAsState()
    val isAddingApp by viewModel.isAddingApp.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(24.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isAddingApp) "Add apps" else "Blocked apps",
                    color = ThamjaTokens.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isAddingApp) "Search and select apps to block" else "Manage apps blocked during focus window",
                    color = ThamjaTokens.TextSecondary,
                    fontSize = 14.sp,
                )
            }
            if (blocked.isNotEmpty() && !isAddingApp) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ThamjaTokens.IndigoPrimary)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "${blocked.size}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Search bar (visible in add mode)
        if (isAddingApp) {
            ThamjaSearchBar(
                value = query,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = "Search apps...",
            )
            Spacer(Modifier.height(8.dp))
        }

        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = ThamjaTokens.IndigoPrimary)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Loading apps…",
                            color = ThamjaTokens.TextSecondary,
                            fontSize = 14.sp,
                        )
                    }
                }
            }

            failed -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Couldn't load installed apps.",
                            color = ThamjaTokens.TextSecondary,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(ThamjaTokens.IndigoPrimary)
                                .clickable { viewModel.refreshInstalledApps() }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = "Retry",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            !isAddingApp && blocked.isEmpty() -> {
                Spacer(Modifier.height(40.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No apps blocked yet",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(16.dp))
                    // Add app button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(ThamjaTokens.IndigoPrimary)
                            .clickable { viewModel.toggleAddingApp(true) }
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = "Add app",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            isAddingApp && apps.isEmpty() -> {
                Spacer(Modifier.height(40.dp))
                Text(
                    text = if (query.isBlank()) "No apps available to add." else "No matches for \"$query\"",
                    color = ThamjaTokens.TextSecondary,
                    fontSize = 14.sp,
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (!isAddingApp) {
                        // ── Blocked apps section (default view) ──────────────
                        val blockedApps = apps.filter { it.packageName in blocked }
                        if (blockedApps.isNotEmpty()) {
                            item { SectionLabel("Blocked (${blockedApps.size})") }
                            items(blockedApps, key = { it.packageName }) { app ->
                                AppRow(
                                    name = app.label,
                                    packageName = app.packageName,
                                    icon = app.icon,
                                    blocked = true,
                                    onToggle = { checked ->
                                        viewModel.setBlocked(app.packageName, checked)
                                    },
                                )
                            }
                            item { Spacer(Modifier.height(12.dp)) }
                        }

                        // ── Add app button ─────────────────────────────────
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ThamjaTokens.IndigoSoft)
                                    .clickable { viewModel.toggleAddingApp(true) }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add",
                                        tint = ThamjaTokens.IndigoPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        text = "Add app",
                                        color = ThamjaTokens.IndigoPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    } else {
                        // ── Add mode: show categorized available apps ──────
                        val categories = if (query.isBlank()) {
                            apps.groupBy { it.category }.toSortedMap()
                        } else {
                            mapOf("Search Results" to apps)
                        }

                        // Back button
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.toggleAddingApp(false) }
                                    .padding(vertical = 12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    @Suppress("DEPRECATION")
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = ThamjaTokens.IndigoPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        text = "Back",
                                        color = ThamjaTokens.IndigoPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                        item { Spacer(Modifier.height(8.dp)) }

                        categories.forEach { (category, categoryApps) ->
                            item { SectionLabel(category) }
                            items(categoryApps, key = { it.packageName }) { app ->
                                AppRow(
                                    name = app.label,
                                    packageName = app.packageName,
                                    icon = app.icon,
                                    blocked = app.packageName in blocked,
                                    onToggle = { checked ->
                                        viewModel.setBlocked(app.packageName, checked)
                                        // Auto-exit add mode after selection
                                        if (checked) {
                                            viewModel.toggleAddingApp(false)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = ThamjaTokens.TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.6.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}
