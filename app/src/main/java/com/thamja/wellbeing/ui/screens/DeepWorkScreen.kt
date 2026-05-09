package com.thamja.wellbeing.ui.screens

import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.thamja.wellbeing.data.model.DeepWorkSettings
import com.thamja.wellbeing.data.model.MediaType
import com.thamja.wellbeing.ui.components.ScreenHeader
import com.thamja.wellbeing.ui.components.ThamjaCard
import com.thamja.wellbeing.ui.theme.ThamjaTokens
import com.thamja.wellbeing.ui.viewmodel.BlockingViewModel

/**
 * "Focus" settings screen.
 *
 * Sections
 *   1. Enable/disable Deep Work mode toggle
 *   2. Media picker — choose image or video that plays during the 5-min focus ritual
 *   3. Focus apps — select which apps trigger the ritual
 *   4. Customisation — overlay duration, break interval, reminder text
 */
@Composable
fun DeepWorkScreen(viewModel: BlockingViewModel) {
    val settings by viewModel.deepWorkSettings.collectAsState()
    val deepWorkPkgs by viewModel.deepWorkPackages.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader(title = "Deep Work", subtitle = "Focus rituals and break reminders") }

        // ---- Enable toggle ----
        item {
            ThamjaCard(elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Deep Work Mode",
                            color = ThamjaTokens.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Show a focus overlay when you open a selected app",
                            color = ThamjaTokens.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { viewModel.saveDeepWorkSettings(settings.copy(enabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ThamjaTokens.IndigoPrimary,
                            uncheckedThumbColor = ThamjaTokens.TextSecondary,
                            uncheckedTrackColor = ThamjaTokens.Surface,
                        ),
                    )
                }
            }
        }

        // ---- Media picker ----
        item {
            Text(
                text = "FOCUS MEDIA",
                color = ThamjaTokens.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        item {
            MediaPickerCard(
                settings = settings,
                onSettingsChange = { viewModel.saveDeepWorkSettings(it) },
            )
        }

        // ---- Focus apps ----
        item {
            Text(
                text = "FOCUS APPS",
                color = ThamjaTokens.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        if (installedApps.isEmpty()) {
            item {
                ThamjaCard {
                    Text(
                        text = "Loading apps…",
                        color = ThamjaTokens.TextSecondary,
                        fontSize = 14.sp,
                    )
                }
            }
        } else {
            items(installedApps, key = { it.packageName }) { app ->
                val selected = app.packageName in deepWorkPkgs
                ThamjaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                color = ThamjaTokens.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        SelectionChip(
                            selected = selected,
                            onClick = { viewModel.setDeepWorkPackage(app.packageName, !selected) },
                        )
                    }
                }
            }
        }

        // ---- Customisation ----
        item {
            Text(
                text = "CUSTOMISE",
                color = ThamjaTokens.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        item { CustomisationCard(settings = settings, onSettingsChange = { viewModel.saveDeepWorkSettings(it) }) }
    }
}

// ---- Media Picker ----

@Composable
private fun MediaPickerCard(
    settings: DeepWorkSettings,
    onSettingsChange: (DeepWorkSettings) -> Unit,
) {
    val imageMime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) "image/*" else "image/*"
    val videoMime = "video/*"

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onSettingsChange(settings.copy(mediaUri = uri.toString(), mediaType = MediaType.IMAGE))
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onSettingsChange(settings.copy(mediaUri = uri.toString(), mediaType = MediaType.VIDEO))
    }

    ThamjaCard(elevated = true) {
        Column {
            // Preview area
            if (settings.mediaUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black),
                ) {
                    when (settings.mediaType) {
                        MediaType.IMAGE -> AsyncImage(
                            model = settings.mediaUri,
                            contentDescription = "Focus media preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        MediaType.VIDEO -> AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(Uri.parse(settings.mediaUri))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Type badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (settings.mediaType == MediaType.IMAGE) "IMAGE" else "VIDEO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MediaButton(
                    label = "Pick image",
                    icon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = { imagePicker.launch(imageMime) },
                    modifier = Modifier.weight(1f),
                )
                MediaButton(
                    label = "Pick video",
                    icon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = { videoPicker.launch(videoMime) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MediaButton(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, ThamjaTokens.Border, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icon()
        Spacer(Modifier.width(6.dp))
        Text(text = label, color = ThamjaTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ---- Customisation ----

@Composable
private fun CustomisationCard(
    settings: DeepWorkSettings,
    onSettingsChange: (DeepWorkSettings) -> Unit,
) {
    var overlayDuration by rememberSaveable { mutableStateOf(settings.overlayDurationSeconds.toString()) }
    var breakInterval by rememberSaveable { mutableStateOf(settings.breakIntervalMinutes.toString()) }
    var reminderText by rememberSaveable { mutableStateOf(settings.reminderText) }

    ThamjaCard(elevated = true) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Overlay duration
            LabeledField(
                label = "Overlay duration (seconds)",
                hint = "Default 300 (5 minutes)",
            ) {
                ThamjaTextField(
                    value = overlayDuration,
                    onValueChange = { v ->
                        overlayDuration = v
                        v.toIntOrNull()?.let { sec ->
                            if (sec in 10..3600) onSettingsChange(settings.copy(overlayDurationSeconds = sec))
                        }
                    },
                    keyboardType = KeyboardType.Number,
                )
            }

            // Break interval
            LabeledField(
                label = "Break reminder interval (minutes)",
                hint = "Default 30",
            ) {
                ThamjaTextField(
                    value = breakInterval,
                    onValueChange = { v ->
                        breakInterval = v
                        v.toIntOrNull()?.let { min ->
                            if (min in 1..240) onSettingsChange(settings.copy(breakIntervalMinutes = min))
                        }
                    },
                    keyboardType = KeyboardType.Number,
                )
            }

            // Reminder text
            LabeledField(
                label = "Break reminder message",
                hint = "Shown on the reminder overlay",
            ) {
                ThamjaTextField(
                    value = reminderText,
                    onValueChange = { v ->
                        reminderText = v
                        if (v.isNotBlank()) onSettingsChange(settings.copy(reminderText = v))
                    },
                )
            }
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    hint: String,
    field: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, color = ThamjaTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(text = hint, color = ThamjaTokens.TextSecondary, fontSize = 12.sp)
        field()
    }
}

@Composable
private fun ThamjaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ThamjaTokens.IndigoPrimary,
            unfocusedBorderColor = ThamjaTokens.Border,
            focusedTextColor = ThamjaTokens.TextPrimary,
            unfocusedTextColor = ThamjaTokens.TextPrimary,
            cursorColor = ThamjaTokens.IndigoPrimary,
        ),
    )
}

// ---- Shared ----

@Composable
private fun SelectionChip(selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) ThamjaTokens.IndigoPrimary
                else ThamjaTokens.Surface,
            )
            .border(
                1.dp,
                if (selected) Color.Transparent else ThamjaTokens.Border,
                RoundedCornerShape(10.dp),
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add",
                tint = ThamjaTokens.TextSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
