package com.youtubeclone.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.youtubeclone.app.data.Store
import com.youtubeclone.app.data.VideoItem

/** "Save" dabane par: pehle se bani playlist chuno (tick) ya nayi playlist banao. */
@Composable
fun SaveToPlaylistDialog(video: VideoItem, onDismiss: () -> Unit) {
    var creating by remember { mutableStateOf(Store.playlists.isEmpty()) }
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Playlist mein save karo") },
        text = {
            Column {
                if (Store.playlists.isNotEmpty()) {
                    LazyColumn(Modifier.heightIn(max = 260.dp)) {
                        items(Store.playlists.toList()) { pl ->
                            val has = Store.inPlaylist(pl, video.url)
                            Row(
                                Modifier.fillMaxWidth().clickable { Store.togglePlaylistVideo(pl, video) }.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = has, onCheckedChange = { Store.togglePlaylistVideo(pl, video) })
                                Spacer(Modifier.width(4.dp))
                                Text(pl.name)
                            }
                        }
                    }
                }
                if (creating) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nayi playlist ka naam") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                } else {
                    TextButton(onClick = { creating = true }) { Text("+ Nayi playlist banao") }
                }
            }
        },
        confirmButton = {
            if (creating) {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        Store.createPlaylist(newName)?.let { pl ->
                            if (!Store.inPlaylist(pl, video.url)) Store.togglePlaylistVideo(pl, video)
                        }
                        onDismiss()
                    },
                ) { Text("Banao aur save karo") }
            } else {
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        },
        dismissButton = { if (creating) TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
