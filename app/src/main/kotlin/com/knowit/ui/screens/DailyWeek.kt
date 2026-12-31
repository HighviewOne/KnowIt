package com.knowit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.knowit.R
import com.knowit.ui.theme.CorrectGreen
import com.knowit.ui.theme.CorrectGreenLight
import com.knowit.ui.theme.KnowItSecondary
import com.knowit.viewmodel.DailyResult

/** One circle per day, oldest first: the number right, or a dash for a day without a finished challenge. */
@Composable
fun DailyWeek(week: List<DailyResult?>, modifier: Modifier = Modifier) {
    val missed = stringResource(R.string.daily_week_missed)
    val description = stringResource(
        R.string.daily_week_description,
        week.joinToString(", ") { it?.correct?.toString() ?: missed }
    )
    // Grows with the text size setting, but only as far as "10" still fits its circle
    val numberSize = with(LocalDensity.current) { minOf(13.sp.toDp(), 18.dp).toSp() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description }
    ) {
        week.forEachIndexed { index, result ->
            val isToday = index == week.lastIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .background(
                        color = if (result != null) CorrectGreen.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                        shape = CircleShape
                    )
                    .border(
                        width = if (isToday) 2.dp else 1.dp,
                        color = if (isToday) KnowItSecondary else Color.White.copy(alpha = 0.15f),
                        shape = CircleShape
                    )
            ) {
                Text(
                    text = result?.correct?.toString() ?: "–",
                    fontSize = numberSize,
                    lineHeight = numberSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    color = if (result != null) CorrectGreenLight else Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}
