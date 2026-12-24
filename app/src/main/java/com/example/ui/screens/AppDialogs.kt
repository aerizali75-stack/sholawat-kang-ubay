package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.EqualizerUiState
import com.example.data.db.PlaylistWithCount
import com.example.data.db.TrackEntity
import com.example.data.model.TrackCategory
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.formatTimer

@Composable
fun SleepTimerDialog(
    remainingSec: Int,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit
) {
    val options = listOf(10, 15, 30, 45, 60, 90)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
        title = { Text("Sleep Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (remainingSec > 0) {
                        "Timer aktif: berhenti otomatis dalam ${formatTimer(remainingSec)} dengan fade-out lembut."
                    } else {
                        "Atur waktu berhenti otomatis agar baterai tetap hemat saat mendengarkan sholawat malam."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                options.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { mins ->
                            Surface(
                                onClick = {
                                    onSelectMinutes(mins)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (remainingSec > 0) {
                TextButton(onClick = {
                    onSelectMinutes(0)
                    onDismiss()
                }) {
                    Text("Matikan Timer", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
fun EqualizerDialog(
    state: EqualizerUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onBandLevelChange: (Short, Short) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
        title = { Text("Equalizer Audio") },
        text = {
            if (!state.isSupported) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Equalizer perangkat akan aktif otomatis saat sebuah file MP3 sedang diputar atau jika perangkat mendukung efek audio sistem.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = onRefresh) {
                        Text("Periksa Ulang Sesi Audio")
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Aktifkan Equalizer", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = state.isEnabled, onCheckedChange = onToggleEnabled)
                    }

                    if (state.presets.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.presets.indices.toList()) { idx ->
                                FilterChip(
                                    selected = idx == state.currentPresetIndex,
                                    onClick = { onSelectPreset(idx) },
                                    label = { Text(state.presets[idx]) }
                                )
                            }
                        }
                    }

                    state.bands.forEach { band ->
                        val freqLabel = if (band.centerFreqHz >= 1000) {
                            "${band.centerFreqHz / 1000} kHz"
                        } else {
                            "${band.centerFreqHz} Hz"
                        }
                        val minF = band.minLevelMb.toFloat()
                        val maxF = band.maxLevelMb.toFloat()
                        val norm = if (maxF > minF) (band.levelMb - minF) / (maxF - minF) else 0.5f

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(freqLabel, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "${band.levelMb / 100} dB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Slider(
                                value = norm,
                                enabled = state.isEnabled,
                                onValueChange = { frac ->
                                    val level = (minF + frac * (maxF - minF)).toInt().toShort()
                                    onBandLevelChange(band.index, level)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Selesai") }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    track: TrackEntity,
    playlists: List<PlaylistWithCount>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistWithCount) -> Unit,
    onCreatePlaylistAndAdd: (String) -> Unit
) {
    var creatingNew by remember { mutableStateOf(playlists.isEmpty()) }
    var newPlaylistName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
        title = { Text("Simpan ke Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (creatingNew) {
                    Text(
                        text = if (playlists.isEmpty()) {
                            "Belum ada playlist. Buat playlist baru untuk menyimpan lagu ini:"
                        } else {
                            "Nama playlist baru:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("Nama Playlist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (playlists.isNotEmpty() && !creatingNew) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectPlaylist(pl)
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArtwork(
                                    coverUri = pl.coverKey,
                                    contentDescription = pl.name,
                                    modifier = Modifier.size(44.dp),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pl.trackCount} lagu",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    TextButton(
                        onClick = { creatingNew = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buat Playlist Baru")
                    }
                }
            }
        },
        dismissButton = {
            if (creatingNew && playlists.isNotEmpty()) {
                TextButton(onClick = { creatingNew = false }) { Text("Kembali") }
            } else {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        },
        confirmButton = {
            if (creatingNew) {
                Button(
                    onClick = {
                        onCreatePlaylistAndAdd(newPlaylistName.trim())
                        onDismiss()
                    },
                    enabled = newPlaylistName.isNotBlank()
                ) {
                    Text("Buat & Simpan")
                }
            }
        }
    )
}

@Composable
fun EditTrackDialog(
    track: TrackEntity,
    onDismiss: () -> Unit,
    onSave: (title: String, artist: String, album: String, category: TrackCategory, lyrics: String) -> Unit
) {
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var category by remember(track.id) { mutableStateOf(TrackCategory.fromKey(track.category)) }
    var lyrics by remember(track.id) { mutableStateOf(track.lyrics.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Info & Lirik") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Lagu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Penyanyi / Grup") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Album") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TrackCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }
                OutlinedTextField(
                    value = lyrics,
                    onValueChange = { lyrics = it },
                    label = { Text("Lirik / Teks Sholawat") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        confirmButton = {
            Button(onClick = {
                onSave(title, artist, album, category, lyrics)
                onDismiss()
            }) {
                Text("Simpan")
            }
        }
    )
}

@Composable
fun OfflineGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Panduan Menambah MP3 (Developer)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GuideStep(
                    "1. Sumber Tunggal: app/src/main/assets/mp3/",
                    "Aplikasi hanya memuat dan memutar file audio (.mp3, .m4a, .wav, .ogg, .flac, .aac) yang diletakkan developer di dalam folder app/src/main/assets/mp3/ di code editor."
                )
                GuideStep(
                    "2. Format Penamaan & Subfolder",
                    "Gunakan format 'Artis - Judul Lagu.mp3' atau lengkapi tag ID3. Anda juga dapat membuat subfolder kategori seperti Hadroh/, Qasidah/, Sholawat Nabi/, Jawa/, Sunda/."
                )
                GuideStep(
                    "3. Lirik Otomatis (Opsional)",
                    "Taruh file .txt atau .lrc dengan nama yang sama persis di sebelah file MP3 (contoh: sholawat_badar.mp3 & sholawat_badar.txt) agar lirik tampil otomatis."
                )
                GuideStep(
                    "4. Sinkronisasi Otomatis",
                    "Setelah menambah atau menghapus file MP3 di folder tersebut lalu rebuild/jalankan ulang, daftar lagu di aplikasi otomatis mengikuti isi folder."
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Mengerti") }
        }
    )
}

@Composable
private fun GuideStep(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
