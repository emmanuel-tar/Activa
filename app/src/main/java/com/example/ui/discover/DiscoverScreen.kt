package com.example.ui.discover

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GoalCategory
import com.example.model.ResourceItem
import com.example.model.ResourceKind
import com.example.model.UserProfile
import com.example.ui.components.CategoryPill
import com.example.ui.components.EmptyStateCard

@Composable
fun DiscoverScreen(
    userProfile: UserProfile?,
    resources: List<ResourceItem>,
    onToggleSave: (ResourceItem) -> Unit,
    onResourceClicked: (ResourceItem) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val savedIds = remember(userProfile) { userProfile?.savedResourceIds?.toSet() ?: emptySet() }

    var selectedKindFilter by remember { mutableStateOf("ALL") } // ALL, RESOURCE, OPPORTUNITY, SAVED
    var selectedCategory by remember { mutableStateOf<GoalCategory?>(null) }
    var selectedLocation by remember { mutableStateOf("ALL") } // ALL, Lagos, Online

    val filteredResources = remember(resources, selectedKindFilter, selectedCategory, selectedLocation, savedIds) {
        resources.filter { item ->
            val kindMatch = when (selectedKindFilter) {
                "RESOURCE" -> item.kindEnum() == ResourceKind.RESOURCE
                "OPPORTUNITY" -> item.kindEnum() == ResourceKind.OPPORTUNITY
                "SAVED" -> item.id in savedIds
                else -> true
            }
            val categoryMatch = selectedCategory == null || item.category == selectedCategory?.name
            val locationMatch = selectedLocation == "ALL" ||
                item.locationRelevance.contains(selectedLocation, ignoreCase = true)
            kindMatch && categoryMatch && locationMatch
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Discover", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = "Curated guides, events, fellowships, and roles aligned with your goals.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(
                        "ALL" to "All",
                        "RESOURCE" to "Resources",
                        "OPPORTUNITY" to "Opportunities",
                        "SAVED" to "My Resources (${savedIds.size})"
                    )
                    items(tabs) { (key, label) ->
                        FilterChip(
                            selected = selectedKindFilter == key,
                            onClick = { selectedKindFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("discover_tab_${key.lowercase()}")
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All Categories") }
                        )
                    }
                    items(GoalCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("ALL" to "Any Location", "Online" to "Online", "Lagos" to "Lagos")) { (loc, label) ->
                        FilterChip(
                            selected = selectedLocation == loc,
                            onClick = { selectedLocation = loc },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filteredResources.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Explore,
                        title = "No matching resources",
                        subtitle = "Try clearing a category or location filter to browse the full curated library."
                    )
                }
            } else {
                items(filteredResources, key = { it.id }) { item ->
                    val isSaved = item.id in savedIds
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CategoryPill(item.categoryEnum().label)
                                    Surface(
                                        color = if (item.kindEnum() == ResourceKind.OPPORTUNITY) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = "${item.resourceType} · ${item.locationRelevance}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleSave(item) },
                                    modifier = Modifier.testTag("save_resource_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = if (isSaved) "Remove from My Resources" else "Save to My Resources",
                                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(item.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    onResourceClicked(item)
                                    val url = item.link.trim()
                                    if (url.startsWith("https://") || url.startsWith("http://")) {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        } catch (_: Exception) {
                                            onShowMessage("No browser found to open $url")
                                        }
                                    } else {
                                        onShowMessage("Invalid resource link")
                                    }
                                },
                                modifier = Modifier.testTag("open_resource_${item.id}")
                            ) {
                                Text("Open ${item.kindEnum().label}")
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
