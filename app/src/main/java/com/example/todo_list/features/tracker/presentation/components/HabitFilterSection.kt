package com.example.todo_list.features.tracker.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.todo_list.R
import com.example.todo_list.features.tracker.domain.model.HabitCategory
import com.example.todo_list.features.tracker.presentation.state.labelResId
import com.example.todo_list.ui.theme.TodoRojoTheme

/**
 * Barra reutilizable y 100% stateless de búsqueda y filtrado por categoría.
 */
@Composable
fun HabitFilterSection(
    searchQuery: String,
    selectedCategoryFilter: HabitCategory?,
    visibleCount: Int,
    totalCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterSelect: (HabitCategory?) -> Unit,
    modifier: Modifier = Modifier,
    showSearchField: Boolean = true
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (showSearchField) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.clear_search_cd)
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "ALL_CATEGORIES") {
                FilterChip(
                    selected = selectedCategoryFilter == null,
                    onClick = { onCategoryFilterSelect(null) },
                    label = { Text(stringResource(R.string.category_all)) }
                )
            }
            items(
                items = HabitCategory.entries,
                key = { it.name }
            ) { category ->
                FilterChip(
                    selected = selectedCategoryFilter == category,
                    onClick = { onCategoryFilterSelect(category) },
                    label = { Text(stringResource(category.labelResId)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.filter_results_summary, visibleCount, totalCount),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HabitFilterSectionPreview() {
    TodoRojoTheme {
        HabitFilterSection(
            searchQuery = "",
            selectedCategoryFilter = HabitCategory.STUDY,
            visibleCount = 2,
            totalCount = 4,
            onSearchQueryChange = {},
            onCategoryFilterSelect = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
