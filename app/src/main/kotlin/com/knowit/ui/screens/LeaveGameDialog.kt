package com.knowit.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.knowit.R
import com.knowit.ui.theme.KnowItCard
import com.knowit.ui.theme.KnowItSecondary
import com.knowit.ui.theme.WrongRedLight

/** Asks before Back throws away a classic game in progress. */
@Composable
fun LeaveGameDialog(onLeave: () -> Unit, onStay: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(R.string.leave_title)) },
        text = { Text(stringResource(R.string.leave_message)) },
        confirmButton = {
            TextButton(onClick = onStay) { Text(stringResource(R.string.leave_stay), color = KnowItSecondary) }
        },
        dismissButton = {
            TextButton(onClick = onLeave) { Text(stringResource(R.string.leave_confirm), color = WrongRedLight) }
        },
        containerColor = KnowItCard,
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(alpha = 0.7f)
    )
}
