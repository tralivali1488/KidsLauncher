package ru.kidslauncher

import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private val Sky = Color(0xFFEAF7FF)
private val Ink = Color(0xFF24324A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(234, 247, 255)
        window.navigationBarColor = android.graphics.Color.rgb(234, 247, 255)
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Sky) {
                    KidsHome(
                        pinHash = { getSharedPreferences("parent", MODE_PRIVATE).getString("pin_hash", null) },
                        savePin = { pin ->
                            getSharedPreferences("parent", MODE_PRIVATE).edit()
                                .putString("pin_hash", pin.sha256()).apply()
                        },
                        isPinCorrect = { pin ->
                            getSharedPreferences("parent", MODE_PRIVATE)
                                .getString("pin_hash", null) == pin.sha256()
                        },
                    )
                }
            }
        }
    }
}

private fun String.sha256(): String = MessageDigest.getInstance("SHA-256")
    .digest(toByteArray())
    .joinToString("") { "%02x".format(it) }

private data class LauncherSection(val title: String, val emoji: String, val color: Color)

private val sections = listOf(
    LauncherSection("Мультфильмы", "🎬", Color(0xFFFFD166)),
    LauncherSection("Развивающие игры", "🧩", Color(0xFF95E1D3)),
    LauncherSection("Обучение", "📚", Color(0xFFA8D8FF)),
    LauncherSection("Сказки и музыка", "🎵", Color(0xFFFFB7C5)),
    LauncherSection("Избранное", "⭐", Color(0xFFD5C2FF)),
    LauncherSection("Родителям", "🔒", Color(0xFFFFC58A)),
)

@Composable
private fun KidsHome(
    pinHash: () -> String?,
    savePin: (String) -> Unit,
    isPinCorrect: (String) -> Boolean,
) {
    var selectedSection by remember { mutableStateOf<LauncherSection?>(null) }
    var showParentDialog by rememberSaveable { mutableStateOf(false) }
    var parentUnlocked by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = selectedSection != null) { selectedSection = null }

    if (selectedSection == null) {
        HomeScreen(onSectionClick = { section ->
            if (section.title == "Родителям") showParentDialog = true
            else selectedSection = section
        })
    } else {
        SectionScreen(section = selectedSection!!, onBack = { selectedSection = null })
    }

    if (showParentDialog) {
        ParentPinDialog(
            hasPin = pinHash() != null,
            unlocked = parentUnlocked,
            isPinCorrect = isPinCorrect,
            onSavePin = savePin,
            onUnlock = { parentUnlocked = true },
            onDismiss = {
                showParentDialog = false
                parentUnlocked = false
            },
        )
    }
}

@Composable
private fun HomeScreen(onSectionClick: (LauncherSection) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Привет, исследователь! 👋", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Куда отправимся сегодня?", color = Color(0xFF68768B), fontSize = 16.sp)
            }
            Text("🌈", fontSize = 42.sp)
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sections.chunked(3).forEach { rowSections ->
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowSections.forEach { section ->
                        SectionCard(
                            section = section,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            onClick = { onSectionClick(section) },
                        )
                    }
                }
            }
        }

        Text(
            "Нажми на большую карточку, чтобы начать!",
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF7C8AA0),
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun SectionScreen(section: LauncherSection, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Button(onClick = onBack, shape = RoundedCornerShape(18.dp)) {
                Text("←  На главную", fontSize = 18.sp)
            }
            Text("${section.emoji}  ${section.title}", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }

        when (section.title) {
            "Мультфильмы" -> VideoGallery()
            "Развивающие игры" -> EmptySection(
                emoji = "🧩",
                message = "Здесь появятся развивающие игры. Их можно будет добавить на следующем этапе.",
            )
            "Обучение" -> EmptySection(emoji = "📚", message = "Здесь появятся обучающие материалы и занятия.")
            "Сказки и музыка" -> EmptySection(emoji = "🎵", message = "Здесь будут сказки и музыка для прослушивания.")
            "Избранное" -> EmptySection(
                emoji = "⭐",
                message = "Пока здесь пусто. Добавленные в избранное материалы появятся в этом разделе.",
            )
        }
    }
}

@Composable
private fun VideoGallery() {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(hasVideoPermission(context)) }
    var videos by remember { mutableStateOf<List<DeviceVideo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedVideo by remember { mutableStateOf<DeviceVideo?>(null) }
    var playbackError by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedVideo != null) {
        selectedVideo = null
        playbackError = false
    }

    val permissionsToRequest = remember {
        when {
            Build.VERSION.SDK_INT >= 34 -> arrayOf(
                android.Manifest.permission.READ_MEDIA_VIDEO,
                android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= 33 -> arrayOf(android.Manifest.permission.READ_MEDIA_VIDEO)
            else -> arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasPermission = hasVideoPermission(context)
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            isLoading = true
            videos = withContext(Dispatchers.IO) { queryDeviceVideos(context) }
            isLoading = false
        } else {
            videos = emptyList()
        }
    }

    if (selectedVideo != null) {
        VideoPlayerScreen(video = selectedVideo!!, onBack = {
            selectedVideo = null
            playbackError = false
        })
    } else if (!hasPermission) {
        EmptySection(
            emoji = "🔐",
            message = "Разрешите доступ к видео, чтобы показать мультфильмы, сохранённые на устройстве.",
            action = { permissionLauncher.launch(permissionsToRequest) },
            actionLabel = "Показать видео",
        )
    } else if (isLoading) {
        EmptySection(emoji = "🔎", message = "Ищем видео на устройстве…")
    } else if (videos.isEmpty()) {
        EmptySection(emoji = "🎞️", message = "Видео не найдены. Добавьте видеофайлы на устройство — они появятся здесь.")
    } else {
        if (playbackError) {
            Text("Не удалось воспроизвести это видео.", color = MaterialTheme.colorScheme.error)
        }
        Text("Найдено видео: ${videos.size}", color = Color(0xFF68768B), fontSize = 15.sp)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 220.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(videos, key = { it.id }) { video ->
                VideoCard(video = video) {
                    playbackError = false
                    selectedVideo = video
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerScreen(video: DeviceVideo, onBack: () -> Unit) {
    val context = LocalContext.current
    val player = remember(video.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(video.uri))
            prepare()
            playWhenReady = true
        }
    }
    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var volume by remember { mutableFloatStateOf(1f) }
    var isSeeking by remember { mutableStateOf(false) }
    var playbackFailed by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                duration = player.duration.coerceAtLeast(0L)
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playbackFailed = true
                controlsVisible = true
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player, isSeeking) {
        while (true) {
            if (!isSeeking) {
                position = player.currentPosition.coerceAtLeast(0L)
                duration = player.duration.coerceAtLeast(0L)
            }
            delay(400)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    this.player = player
                }
            },
            update = { it.player = player },
        )

        Box(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures(onTap = { controlsVisible = !controlsVisible })
            },
        )

        if (controlsVisible) {
            Column(
                modifier = Modifier.fillMaxSize().background(Color(0x55000000)).padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Button(onClick = onBack, shape = RoundedCornerShape(16.dp)) {
                        Text("←  Назад к мультфильмам", fontSize = 17.sp)
                    }
                    Text(
                        video.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playbackFailed) {
                        Text("Не удалось открыть этот видеофайл.", color = Color.White, fontSize = 16.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(formatDuration(position), color = Color.White, fontSize = 14.sp)
                        Slider(
                            value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
                            onValueChange = { value -> isSeeking = true; position = value.toLong() },
                            onValueChangeFinished = { player.seekTo(position); isSeeking = false },
                            valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                            modifier = Modifier.weight(1f),
                            enabled = duration > 0,
                        )
                        Text(formatDuration(duration), color = Color.White, fontSize = 14.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Button(
                            onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) },
                            shape = CircleShape,
                        ) { Text("−10 сек", fontSize = 16.sp) }
                        Spacer(Modifier.size(18.dp))
                        Button(
                            onClick = {
                                if (player.isPlaying) player.pause() else player.play()
                            },
                            modifier = Modifier.size(72.dp),
                            shape = CircleShape,
                        ) { Text(if (isPlaying) "Ⅱ" else "▶", fontSize = 26.sp) }
                        Spacer(Modifier.size(18.dp))
                        Button(
                            onClick = { player.seekTo((player.currentPosition + 10_000L).coerceAtMost(duration)) },
                            shape = CircleShape,
                        ) { Text("+10 сек", fontSize = 16.sp) }
                        Spacer(Modifier.size(24.dp))
                        Text("🔈", color = Color.White, fontSize = 22.sp)
                        Slider(
                            value = volume,
                            onValueChange = { volume = it; player.volume = it },
                            modifier = Modifier.size(width = 140.dp, height = 48.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun hasVideoPermission(context: android.content.Context): Boolean {
    val permissions = when {
        Build.VERSION.SDK_INT >= 34 -> listOf(
            android.Manifest.permission.READ_MEDIA_VIDEO,
            android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= 33 -> listOf(android.Manifest.permission.READ_MEDIA_VIDEO)
        else -> listOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    return permissions.any { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}

private data class DeviceVideo(val id: Long, val name: String, val durationMs: Long, val uri: Uri)

private fun queryDeviceVideos(context: android.content.Context): List<DeviceVideo> {
    val videos = mutableListOf<DeviceVideo>()
    val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.DURATION,
    )

    context.contentResolver.query(
        collection,
        projection,
        null,
        null,
        "${MediaStore.Video.Media.DISPLAY_NAME} COLLATE NOCASE ASC",
    )?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
        val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
        val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idColumn)
            val name = cursor.getString(nameColumn)?.takeIf(String::isNotBlank) ?: "Видео"
            val duration = cursor.getLong(durationColumn)
            videos += DeviceVideo(id, name, duration, ContentUris.withAppendedId(collection, id))
        }
    }
    return videos
}

@Composable
private fun VideoCard(video: DeviceVideo, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(205.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).background(Color(0xFFFFE7A8)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.size(58.dp).background(Color.White.copy(alpha = 0.88f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("▶", color = Color(0xFFEF8E38), fontSize = 27.sp) }
                if (video.durationMs > 0) {
                    Text(
                        formatDuration(video.durationMs),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                            .background(Color(0x99000000), RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Text(
                video.name,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                color = Ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs.coerceAtLeast(0L) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(minutes, seconds)
}

@Composable
private fun EmptySection(
    emoji: String,
    message: String,
    actionLabel: String? = null,
    action: (() -> Unit)? = null,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.fillMaxWidth(0.82f),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(emoji, fontSize = 54.sp)
                Text(message, color = Ink, fontSize = 19.sp, textAlign = TextAlign.Center)
                if (action != null && actionLabel != null) {
                    Button(onClick = action, shape = RoundedCornerShape(18.dp)) { Text(actionLabel, fontSize = 18.sp) }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(section: LauncherSection, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = section.color),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(58.dp).background(Color.White.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(section.emoji, fontSize = 31.sp) }
            Spacer(Modifier.height(8.dp))
            Text(
                section.title,
                color = Ink,
                fontSize = 17.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ParentPinDialog(
    hasPin: Boolean,
    unlocked: Boolean,
    isPinCorrect: (String) -> Boolean,
    onSavePin: (String) -> Unit,
    onUnlock: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var configured by rememberSaveable { mutableStateOf(hasPin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (unlocked) "Родительский раздел 🔓" else if (configured) "Введите PIN-код" else "Создать PIN-код") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (unlocked) {
                    Text("Доступ открыт. Настройки родительского контроля появятся здесь.")
                } else {
                    Text(if (configured) "Введите четырёхзначный код для доступа." else "Придумайте код из 4 цифр. Он будет нужен для входа в этот раздел.")
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { value -> pin = value.filter(Char::isDigit).take(4); error = null },
                        label = { Text("PIN-код") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                    if (!configured) {
                        OutlinedTextField(
                            value = confirmation,
                            onValueChange = { value -> confirmation = value.filter(Char::isDigit).take(4); error = null },
                            label = { Text("Повторите PIN-код") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        )
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    unlocked -> onDismiss()
                    pin.length != 4 -> error = "Введите все 4 цифры."
                    configured && !isPinCorrect(pin) -> { error = "Неверный PIN-код."; pin = "" }
                    configured -> onUnlock()
                    confirmation != pin -> { error = "Коды не совпадают."; confirmation = "" }
                    else -> { onSavePin(pin); configured = true; pin = ""; confirmation = ""; onUnlock() }
                }
            }) { Text(if (unlocked) "Готово" else if (configured) "Войти" else "Сохранить") }
        },
        dismissButton = { if (!unlocked) TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = Color.White,
    )
}
