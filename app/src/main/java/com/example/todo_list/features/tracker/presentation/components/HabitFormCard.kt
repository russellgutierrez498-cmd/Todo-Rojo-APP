package com.example.todo_list.features.tracker.presentation.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.todo_list.R
import com.example.todo_list.features.tracker.domain.model.HabitActivity
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.domain.model.HabitPriority
import com.example.todo_list.features.tracker.presentation.state.labelResId
import com.example.todo_list.ui.theme.TodoRojoTheme

/**
 * Formulario modular 100% stateless con State Hoisting completo.
 * Integra OutlinedTextField, FilterChip, Slider y Button adaptados al estado.
 */
@Composable
fun HabitFormCard(
    isExpanded: Boolean,
    draftName: String,
    selectedCategory: HabitCategory,
    selectedPriority: HabitPriority,
    targetDays: Int,
    maxTargetDays: Int,
    @StringRes nameErrorResId: Int?,
    onToggleExpanded: () -> Unit,
    onNameChange: (String) -> Unit,
    onCategorySelect: (HabitCategory) -> Unit,
    onPrioritySelect: (HabitPriority) -> Unit,
    onTargetDaysChange: (Float) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeMaxDays = maxTargetDays.coerceAtLeast(HabitActivity.MIN_TARGET_DAYS + 1)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.form_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onToggleExpanded) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = stringResource(R.string.form_expand_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = draftName,
                        onValueChange = onNameChange,
                        label = { Text(stringResource(R.string.form_habit_name_label)) },
                        placeholder = { Text(stringResource(R.string.form_habit_name_placeholder)) },
                        isError = nameErrorResId != null,
                        supportingText = if (nameErrorResId != null) {
                            { Text(text = stringResource(nameErrorResId)) }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.form_category_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = HabitCategory.entries,
                            key = { it.name }
                        ) { category ->
                            val isSelected = category == selectedCategory
                            FilterChip(
                                selected = isSelected,
                                onClick = { onCategorySelect(category) },
                                label = {
                                    Text(
                                        text = stringResource(category.labelResId),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else {
                                    null
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.form_priority_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HabitPriority.entries.forEach { priority ->
                            val isSelected = priority == selectedPriority
                            FilterChip(
                                selected = isSelected,
                                onClick = { onPrioritySelect(priority) },
                                label = {
                                    Text(
                                        text = stringResource(priority.labelResId),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.form_target_days_label, targetDays),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = targetDays.coerceIn(HabitActivity.MIN_TARGET_DAYS, safeMaxDays).toFloat(),
                        onValueChange = onTargetDaysChange,
                        valueRange = HabitActivity.MIN_TARGET_DAYS.toFloat()..safeMaxDays.toFloat(),
                        steps = (safeMaxDays - HabitActivity.MIN_TARGET_DAYS - 1).coerceAtLeast(0),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onSubmit,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.form_add_button))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HabitFormCardPreview() {
    TodoRojoTheme {
        HabitFormCard(
            isExpanded = true,
            draftName = "Practicar Compose",
            selectedCategory = HabitCategory.STUDY,
            selectedPriority = HabitPriority.HIGH,
            targetDays = 20,
            maxTargetDays = 31,
            nameErrorResId = null,
            onToggleExpanded = {},
            onNameChange = {},
            onCategorySelect = {},
            onPrioritySelect = {},
            onTargetDaysChange = {},
            onSubmit = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
