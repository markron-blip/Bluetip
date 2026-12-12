package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AvatarStyle
import com.example.data.model.PulseTopics
import com.example.ui.components.CreatorAvatar
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingProfileScreen(
    suggestedName: String,
    suggestedEmail: String?,
    isSubmitting: Boolean,
    onSubmitProfile: (
        handle: String,
        displayName: String,
        bio: String,
        avatarKey: String,
        interests: List<String>
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val defaultHandle = remember(suggestedName, suggestedEmail) {
        val base = (suggestedEmail?.substringBefore("@") ?: suggestedName)
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
        if (base.length >= 3) base.take(18) else "creator_${(100..999).random()}"
    }

    var handle by remember { mutableStateOf(defaultHandle) }
    var displayName by remember { mutableStateOf(suggestedName.ifBlank { "Pulse Creator" }) }
    var bio by remember { mutableStateOf("Sharing visuals & vibes on Bluetip") }
    var selectedAvatar by remember { mutableStateOf(AvatarStyle.CORAL) }
    val selectedInterests = remember { mutableStateListOf("Photography", "Music") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 560.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Finish Sign Up",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onSignOut) {
                        Text("Switch account", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = "Set your creator identity and choose at least 2 interests so the feed ranks content you love.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Avatar Style Selector
                Text(
                    text = "Pick your creator aura",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AvatarStyle.entries.forEach { style ->
                        val isSelected = style == selectedAvatar
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) NeonCyan else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedAvatar = style }
                                .padding(4.dp)
                                .testTag("onboarding_avatar_${style.key}")
                        ) {
                            CreatorAvatar(
                                avatarKey = style.key,
                                displayName = displayName,
                                size = 48.dp,
                                showStoryRing = isSelected
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(40); validationError = null },
                    label = { Text("Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_display_name_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = handle,
                    onValueChange = {
                        handle = it.lowercase().replace(Regex("[^a-z0-9_]"), "").take(24)
                        validationError = null
                    },
                    label = { Text("Creator Handle") },
                    prefix = { Text("@") },
                    supportingText = { Text("3–24 lowercase letters, numbers, or underscores") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_handle_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(160) },
                    label = { Text("Bio") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_bio_input")
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Your Feed Interests (${selectedInterests.size} selected)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PulseTopics.allCategories.forEach { topic ->
                        val selected = topic in selectedInterests
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) {
                                    selectedInterests.remove(topic)
                                } else if (selectedInterests.size < 10) {
                                    selectedInterests.add(topic)
                                }
                                validationError = null
                            },
                            label = { Text(topic) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PulseCoral.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = PulseCoral
                            ),
                            modifier = Modifier.testTag("onboarding_interest_${topic.lowercase()}")
                        )
                    }
                }

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        when {
                            displayName.trim().isEmpty() ->
                                validationError = "Please enter a display name."
                            handle.length < 3 ->
                                validationError = "Handle must be at least 3 characters."
                            selectedInterests.size < 2 ->
                                validationError = "Pick at least 2 interests to calibrate your For You feed."
                            else -> onSubmitProfile(
                                handle,
                                displayName.trim(),
                                bio.trim(),
                                selectedAvatar.key,
                                selectedInterests.toList()
                            )
                        }
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PulseCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_submit_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Enter PulseReel", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
