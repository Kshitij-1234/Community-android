package com.community.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.ui.components.CategoryChipRow
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.ExperienceCard
import com.community.android.ui.components.ExperienceShimmerCard
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.toReadableMessage
import kotlinx.coroutines.launch

/** Dedicated Search & Category Exploration tab. */
@Composable
fun SearchScreen(
    repository: CommunityRepository,
    onOpenExperience: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalUiFeedback.current
    var allExperiences by remember { mutableStateOf<List<Experience>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                allExperiences = repository.fetchExperiences()
            } catch (e: Exception) {
                errorMessage = e.toReadableMessage("Failed to load experiences.")
            } finally {
                isLoading = false
            }
        }
    }

    val filtered = remember(allExperiences, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        allExperiences.filter { exp ->
            val categoryMatch = selectedCategory.equals("All", ignoreCase = true) ||
                exp.category.equals(selectedCategory, ignoreCase = true)
            val queryMatch = q.isEmpty() ||
                exp.title.lowercase().contains(q) ||
                exp.location.lowercase().contains(q) ||
                exp.category.lowercase().contains(q) ||
                exp.hostName.lowercase().contains(q) ||
                (exp.description?.lowercase()?.contains(q) == true)
            categoryMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Search", style = MaterialTheme.typography.headlineLarge)
                if (searchQuery.isNotBlank() || selectedCategory != "All") {
                    TextButton(onClick = {
                        feedback?.click()
                        searchQuery = ""
                        selectedCategory = "All"
                    }) {
                        Text("Reset")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search city, trek, food trail, or host") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            feedback?.click()
                            searchQuery = ""
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            CategoryChipRow(
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it }
            )
        }

        item {
            Text(
                text = "${filtered.size} ${if (filtered.size == 1) "result" else "results"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (errorMessage != null) {
            item { ErrorBanner(errorMessage!!) }
        }

        if (isLoading) {
            items(3) { ExperienceShimmerCard() }
        } else if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No matching experiences", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        feedback?.click()
                        searchQuery = ""
                        selectedCategory = "All"
                    }) {
                        Text("Clear filters")
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, item -> item.id }) { index, exp ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExperienceCard(
                        experience = exp,
                        onClick = { onOpenExperience(exp.id) }
                    )
                    if (index < filtered.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}
