package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ToolCatalog
import com.example.model.ToolCategory
import com.example.ui.components.EmptyState
import com.example.ui.components.SearchBar
import com.example.ui.components.ToolCard

@Composable
fun ExploreScreen(
    selectedCategory: ToolCategory?,
    favoriteToolIds: Set<String>,
    onSelectCategory: (ToolCategory?) -> Unit,
    onOpenTool: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }

    val filteredTools = remember(query, selectedCategory) {
        ToolCatalog.search(query, selectedCategory)
    }

    val groupedByCategory = remember(filteredTools) {
        ToolCategory.entries.mapNotNull { cat ->
            val tools = filteredTools.filter { it.category == cat }
            if (tools.isEmpty()) null else cat to tools
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("explore_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Explore Tools",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            SearchBar(
                query = query,
                onQueryChange = { query = it },
                testTagName = "explore_search_bar"
            )
        }

        // Horizontally scrollable category filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All (${ToolCatalog.allTools.size})") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("filter_chip_all"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
            items(ToolCategory.entries, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        onSelectCategory(if (selectedCategory == cat) null else cat)
                    },
                    label = { Text(cat.title) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("filter_chip_${cat.id}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (groupedByCategory.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.SearchOff,
                title = "No tools match \"$query\"",
                message = "Try clearing the search query or selecting a different category.",
                actionLabel = "Reset Filters",
                onAction = {
                    query = ""
                    onSelectCategory(null)
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedByCategory.forEach { (category, tools) ->
                    item(key = "header_${category.id}") {
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(tools, key = { it.id }) { tool ->
                        ToolCard(
                            tool = tool,
                            isFavorite = tool.id in favoriteToolIds,
                            onClick = { onOpenTool(tool.id) },
                            onToggleFavorite = { onToggleFavorite(tool.id) }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}
