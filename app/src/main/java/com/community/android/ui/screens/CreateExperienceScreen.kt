package com.community.android.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.community.android.data.CommunityRepository
import com.community.android.data.EXPERIENCE_CATEGORIES
import com.community.android.data.PRESET_HOST_IMAGES
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.GlassSurface
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.toReadableMessage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateExperienceScreen(
    repository: CommunityRepository,
    isAuthenticated: Boolean,
    onRequireAuth: () -> Unit,
    onCreated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isAuthenticated) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Become a Community Host",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Sign in to publish local treks, workshops, or food experiences.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRequireAuth,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Sign In to Host")
            }
        }
        return
    }

    val hostCategories = remember { EXPERIENCE_CATEGORIES.filter { it != "All" } }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(hostCategories.first()) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf("") }
    var hostName by remember { mutableStateOf(repository.currentUserDisplayName()) }
    var priceText by remember { mutableStateOf("") }
    var maxGuestsText by remember { mutableStateOf("10") }
    var imageUrl by remember { mutableStateOf(PRESET_HOST_IMAGES.first().second) }
    var description by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val feedback = LocalUiFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Become a Host",
            style = MaterialTheme.typography.headlineLarge
        )
        Text(
            text = "Publish a new experience directly to the live Community marketplace.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        errorMessage?.let { ErrorBanner(it) }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Experience Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(
            expanded = categoryExpanded,
            onExpandedChange = { categoryExpanded = !categoryExpanded }
        ) {
            OutlinedTextField(
                value = category,
                onValueChange = {},
                readOnly = true,
                label = { Text("Category") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = categoryExpanded,
                onDismissRequest = { categoryExpanded = false }
            ) {
                hostCategories.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item) },
                        onClick = {
                            category = item
                            categoryExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text("Location (e.g., Manali, Himachal Pradesh)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = hostName,
            onValueChange = { hostName = it },
            label = { Text("Host Display Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = priceText,
            onValueChange = { input -> priceText = input.filter { it.isDigit() } },
            label = { Text("Price Per Person (₹)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = maxGuestsText,
            onValueChange = { input -> maxGuestsText = input.filter { it.isDigit() }.take(2) },
            label = { Text("Max Spots Per Day (1–50)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Quick Cover Image Presets",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PRESET_HOST_IMAGES.forEach { (label, url) ->
                AssistChip(
                    onClick = {
                        feedback?.click()
                        imageUrl = url
                    },
                    label = { Text(label) }
                )
            }
        }

        if (imageUrl.isNotBlank()) {
            GlassSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "Cover preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
                )
            }
        }

        OutlinedTextField(
            value = imageUrl,
            onValueChange = { imageUrl = it },
            label = { Text("Cover Image URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                errorMessage = null
                val price = priceText.toIntOrNull()
                val maxGuests = maxGuestsText.toIntOrNull()
                if (title.isBlank() || location.isBlank() || hostName.isBlank() || imageUrl.isBlank()) {
                    errorMessage = "Fill in title, location, host name, and image URL."
                    return@Button
                }
                if (price == null || price <= 0) {
                    errorMessage = "Enter a valid whole-number price per person."
                    return@Button
                }
                if (maxGuests == null || maxGuests < 1 || maxGuests > 50) {
                    errorMessage = "Max spots per day must be between 1 and 50."
                    return@Button
                }
                isSubmitting = true
                scope.launch {
                    try {
                        val created = repository.createExperience(
                            title = title,
                            category = category,
                            location = location,
                            hostName = hostName,
                            pricePerPerson = price,
                            imageUrl = imageUrl,
                            description = description,
                            maxGuests = maxGuests
                        )
                        feedback?.success()
                        onCreated(created.id)
                    } catch (e: Exception) {
                        errorMessage = e.toReadableMessage("Failed to publish experience.")
                    } finally {
                        isSubmitting = false
                    }
                }
            },
            enabled = !isSubmitting,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Publish Experience")
            }
        }
    }
}
