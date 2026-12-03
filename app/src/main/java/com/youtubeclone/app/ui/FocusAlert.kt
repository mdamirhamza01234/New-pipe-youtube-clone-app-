package com.youtubeclone.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youtubeclone.app.player.PlayerController

/** Padhai ke bahar ka video 15 minute chal gaya: laal chetavani. */
@Composable
fun FocusAlert() {
    PlayerController.focusBlock?.let { msg ->
        AlertDialog(
            onDismissRequest = {},
            containerColor = Color(0xFFB71C1C),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("🚫 Ye video abhi band hai", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
            text = { Text(msg, fontSize = 15.sp) },
            confirmButton = {
                Button(
                    onClick = { PlayerController.dismissFocusBlock() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFB71C1C)),
                ) { Text("Theek hai") }
            },
        )
        return
    }
    if (!PlayerController.focusAlert) return
    AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFFB71C1C),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text("⚠️ 15 minute barbaad!", fontWeight = FontWeight.Bold, fontSize = 22.sp) },
        text = {
            Column {
                Text(
                    "Tumne 15 minute aisa video dekha jo NEET / medical / padhai se juda nahi hai.",
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Apna time waste kar diya — MBBS se utne hi door ja rahe ho. Ab 4 ghante tak aise video band rahenge.",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    PlayerController.dismissFocusAlert()
                    PlayerController.exo.pause()
                    PlayerController.expanded = false
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFB71C1C)),
            ) { Text("Padhai par wapas") }
        },
    )
}
