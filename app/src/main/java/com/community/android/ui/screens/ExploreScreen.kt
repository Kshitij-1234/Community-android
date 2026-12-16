package com.community.android.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.community.android.R
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.ui.components.CategoryChipRow
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.ExperienceCard
import com.community.android.ui.components.ExperienceShimmerCard
import com.community.android.ui.components.GlassSurface
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.toReadableMessage
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen(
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

    fun loadExperiences() {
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

    LaunchedEffect(Unit) { loadExperiences() }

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

    val isDefaultFeed = searchQuery.isBlank() && selectedCategory.equals("All", ignoreCase = true)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    GlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_compass),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Local experiences",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Hosted by neighborhood guides",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = {
                    feedback?.click()
                    loadExperiences()
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filtered.size} ${if (filtered.size == 1) "experience" else "experiences"} available",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isDefaultFeed) {
                    TextButton(onClick = {
                        feedback?.click()
                        searchQuery = ""
                        selectedCategory = "All"
                    }) {
                        Text("Reset filters")
                    }
                }
            }
        }

        if (errorMessage != null) {
            item { ErrorBanner(errorMessage!!) }
        }

        if (isLoading) {
            items(3) {
                ExperienceShimmerCard()
            }
        } else if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No matching experiences",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Try another city or clear your category filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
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
            itemsIndexed(filtered, key = { _, item -> item.id }) { index, experience ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ExperienceCard(
                        experience = experience,
                        featured = isDefaultFeed && index == 0,
                        onClick = { onOpenExperience(experience.id) }
                    )
                    if (index < filtered.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}
