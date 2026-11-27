package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.RoutineCategory
import com.example.data.model.RoutineItem
import com.example.data.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.CosmicAbyss
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MagentaAura
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineScreen(
    routinesState: UiState<List<RoutineItem>>,
    isMutating: Boolean,
    onAddRoutine: (title: String, hour: Int, minute: Int, category: RoutineCategory) -> Unit,
    onUpdateRoutine: (id: String, title: String, hour: Int, minute: Int, enabled: Boolean, category: RoutineCategory) -> Unit,
    onToggleRoutine: (RoutineItem, Boolean) -> Unit,
    onDeleteRoutine: (RoutineItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val defaultCal = remember {
        Calendar.getInstance().apply { add(Calendar.MINUTE, 5) }
    }
    var titleInput by remember { mutableStateOf("") }
    var selectedHour by remember { mutableIntStateOf(defaultCal.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(defaultCal.get(Calendar.MINUTE)) }
    var selectedCategory by remember { mutableStateOf(RoutineCategory.STUDY) }
    var editingRoutine by remember { mutableStateOf<RoutineItem?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }

    val formattedPickedTime = remember(selectedHour, selectedMinute) {
        val period = if (selectedHour >= 12) "PM" else "AM"
        val h12 = when {
            selectedHour == 0 -> 12
            selectedHour > 12 -> selectedHour - 12
            else -> selectedHour
        }
        "%02d:%02d %s".format(h12, selectedMinute, period)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = GlassBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedVisibility(visible = editingRoutine != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "রুটিন সম্পাদনা",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanGlow
                            )
                            IconButton(
                                onClick = {
                                    editingRoutine = null
                                    titleInput = ""
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "সম্পাদনা বাতিল",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { if (it.length <= 100) titleInput = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.routine_title_hint),
                                color = TextMuted
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routine_title_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanGlow,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = MidnightNavy.copy(alpha = 0.7f),
                            unfocusedContainerColor = MidnightNavy.copy(alpha = 0.55f),
                            cursorColor = CyanGlow
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(50.dp)
                                .testTag("pick_time_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = stringResource(R.string.routine_pick_time),
                                tint = CyanGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formattedPickedTime,
                                style = TextStyle(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = TextPrimary
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoutineCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategory = category },
                                label = {
                                    Text(
                                        text = category.labelBn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanGlow.copy(alpha = 0.22f),
                                    selectedLabelColor = CyanGlow,
                                    containerColor = MidnightNavy.copy(alpha = 0.5f),
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassBorder,
                                    selectedBorderColor = CyanGlow
                                )
                            )
                        }
                    }

                    GradientActionButton(
                        text = if (editingRoutine != null) {
                            stringResource(R.string.routine_update_button)
                        } else {
                            stringResource(R.string.routine_add_button)
                        },
                        enabled = !isMutating,
                        onClick = {
                            val currentEdit = editingRoutine
                            if (currentEdit != null) {
                                onUpdateRoutine(
                                    currentEdit.id,
                                    titleInput,
                                    selectedHour,
                                    selectedMinute,
                                    currentEdit.enabled,
                                    selectedCategory
                                )
                                editingRoutine = null
                                titleInput = ""
                            } else {
                                onAddRoutine(titleInput, selectedHour, selectedMinute, selectedCategory)
                                if (titleInput.isNotBlank()) {
                                    titleInput = ""
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_routine_button")
                    )
                }
            }
        }

        when (routinesState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CyanGlow)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = CrimsonAlert.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = routinesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonAlert,
                            modifier = Modifier.padding(18.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is UiState.Success -> {
                val routines = routinesState.data
                if (routines.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EventNote,
                                    contentDescription = null,
                                    tint = CyanGlow,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.routine_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.routine_empty_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(items = routines, key = { it.id }) { item ->
                        RoutineCardItem(
                            item = item,
                            onToggle = { checked -> onToggleRoutine(item, checked) },
                            onEdit = {
                                editingRoutine = item
                                titleInput = item.title
                                selectedHour = item.hour.toInt().coerceIn(0, 23)
                                selectedMinute = item.minute.toInt().coerceIn(0, 59)
                                selectedCategory = item.categoryEnum()
                            },
                            onDelete = { onDeleteRoutine(item) }
                        )
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MidnightNavy,
            titleContentColor = TextPrimary,
            title = {
                Text(
                    text = stringResource(R.string.routine_pick_time),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = CosmicAbyss,
                            selectorColor = CyanGlow,
                            clockDialSelectedContentColor = MidnightNavy,
                            clockDialUnselectedContentColor = TextPrimary,
                            periodSelectorSelectedContainerColor = CyanGlow.copy(alpha = 0.25f),
                            periodSelectorSelectedContentColor = CyanGlow,
                            periodSelectorUnselectedContentColor = TextSecondary,
                            timeSelectorSelectedContainerColor = CyanGlow.copy(alpha = 0.22f),
                            timeSelectorSelectedContentColor = CyanGlow,
                            timeSelectorUnselectedContainerColor = CosmicAbyss,
                            timeSelectorUnselectedContentColor = TextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text("ঠিক আছে", color = CyanGlow, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("বাতিল", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RoutineCardItem(
    item: RoutineItem,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("routine_card_${item.id}"),
        cornerRadius = 20.dp,
        borderColor = if (item.enabled) CyanGlow.copy(alpha = 0.35f) else GlassBorder,
        backgroundColor = GlassSurfaceElevated
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElectricBlue.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = item.categoryEnum().labelBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    if (!item.enabled) {
                        Icon(
                            imageVector = Icons.Filled.AlarmOff,
                            contentDescription = "অ্যালার্ম বন্ধ",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.enabled) TextPrimary else TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = item.formattedTime12h(),
                    style = TextStyle(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (item.enabled) CyanGlow else TextMuted
                    )
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = item.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MidnightNavy,
                        checkedTrackColor = CyanGlow,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = MidnightNavy
                    )
                )

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "সম্পাদনা",
                        tint = MagentaAura
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "মুছুন",
                        tint = CrimsonAlert
                    )
                }
            }
        }
    }
}
