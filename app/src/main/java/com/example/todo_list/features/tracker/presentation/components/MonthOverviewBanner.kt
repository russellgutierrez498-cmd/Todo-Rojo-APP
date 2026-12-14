package com.example.todo_list.features.tracker.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.todo_list.R
import com.example.todo_list.ui.theme.TodoRojoTheme

/**
 * Componente 100% stateless que resume el mes actual, fecha de hoy, hábitos activos,
 * meta global y racha vigente en una cuadrícula 2x2 adaptable sin cortes verticales.
 */
@Composable
fun MonthOverviewBanner(
    monthName: String,
    formattedCurrentDate: String,
    activeHabitsCount: Int,
    formattedGoalPercentage: String,
    currentStreakDays: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = monthName,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BannerPill(
                    icon = Icons.Outlined.TaskAlt,
                    text = stringResource(R.string.header_active_habits_count, activeHabitsCount),
                    modifier = Modifier.weight(1f)
                )
                BannerPill(
                    icon = Icons.Outlined.CheckCircle,
                    text = stringResource(R.string.header_goal_completion, formattedGoalPercentage),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BannerPill(
                    icon = Icons.Outlined.LocalFireDepartment,
                    text = stringResource(R.string.header_current_streak, currentStreakDays),
                    modifier = Modifier.weight(1f)
                )
                BannerPill(
                    icon = Icons.Outlined.CalendarToday,
                    text = stringResource(R.string.header_today_date, formattedCurrentDate),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BannerPill(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MonthOverviewBannerPreview() {
    TodoRojoTheme {
        MonthOverviewBanner(
            monthName = "Diciembre 2026",
            formattedCurrentDate = "14 dic 2026",
            activeHabitsCount = 4,
            formattedGoalPercentage = "26%",
            currentStreakDays = 4,
            modifier = Modifier.padding(16.dp)
        )
    }
}
