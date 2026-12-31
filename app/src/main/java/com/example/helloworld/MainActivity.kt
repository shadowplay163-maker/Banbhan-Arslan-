package com.example.auramedia // Replace with your actual package name

import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

// --- Modern Obsidian & Neon Accent Color Palette ---
val BgObsidian = Color(0xFF0A0A0F)
val SurfaceGlass = Color(0xB3181822)
val AccentCyan = Color(0xFF00F0FF)
val AccentViolet = Color(0xFF7B61FF)
val TextPrimary = Color(0xFFF5F5FA)
val TextSecondary = Color(0xFF9A9AA8)

data class MediaEntry(val id: Long, val uri: Uri, val isVideo: Boolean, val name: String)

enum class AppScreen { GALLERY, PLAYER, STUDIO }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = BgObsidian, primary = AccentCyan)) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgObsidian) {
                    AuraMediaApp(activity = this)
                }
            }
        }
    }
}

@Composable
fun AuraMediaApp(activity: ComponentActivity) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf(AppScreen.GALLERY) }
    var mediaList by remember { mutableStateOf(loadSampleOrDeviceMedia(context)) }
    var currentIndex by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize().background(BgObsidian)) {
        when (currentScreen) {
            AppScreen.GALLERY -> ModernGalleryScreen(
                mediaList = mediaList,
                onMediaClick = { index ->
                    currentIndex = index
                    currentScreen = AppScreen.PLAYER
                }
            )
            AppScreen.PLAYER -> GestureVideoPlayerScreen(
                activity = activity,
                mediaList = mediaList,
                currentIndex = currentIndex,
                onIndexChange = { currentIndex = it },
                onOpenStudio = { currentScreen = AppScreen.STUDIO },
                onBack = { currentScreen = AppScreen.GALLERY }
            )
            AppScreen.STUDIO -> CapCutStyleStudioScreen(
                mediaName = mediaList.getOrNull(currentIndex)?.name ?: "Untitled Clip",
                onBack = { currentScreen = AppScreen.PLAYER }
            )
        }

        // Hide Floating Dock when inside the full-screen Player or Studio
        if (currentScreen == AppScreen.GALLERY) {
            FloatingGlassDock(
                selected = currentScreen,
                onSelect = { currentScreen = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
            )
        }
    }
}

// --- 1. GOOGLE PHOTOS / SAMSUNG GALLERY INSPIRED UI ---
@Composable
fun ModernGalleryScreen(mediaList: List<MediaEntry>, onMediaClick: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Spacer(modifier = Modifier.height(52.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Aura Media", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Photos • Videos • Studio", color = TextSecondary, fontSize = 13.sp)
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(AccentCyan, AccentViolet))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BgObsidian)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            itemsIndexed(mediaList) { index, item ->
                Box(
                    modifier = Modifier
                        .aspectRatio(0.85f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1B1B26))
                        .clickable { onMediaClick(index) }
                ) {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (item.isVideo) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Video",
                                tint = AccentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 2. MX PLAYER / VLC STYLE GESTURE VIDEO PLAYER ---
@Composable
fun GestureVideoPlayerScreen(
    activity: ComponentActivity,
    mediaList: List<MediaEntry>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onOpenStudio: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val currentItem = mediaList.getOrNull(currentIndex)

    // Gesture Feedback Overlay States
    var hudText by remember { mutableStateOf("") }
    var hudIcon by remember { mutableStateOf<ImageVector?>(null) }
    var showHud by remember { mutableStateOf(false) }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    LaunchedEffect(currentItem) {
        currentItem?.let {
            exoPlayer.setMediaItem(MediaItem.fromUri(it.uri))
            exoPlayer.prepare()
        }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    LaunchedEffect(showHud) {
        if (showHud) {
            delay(900)
            showHud = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            // Double-Tap Forward / Backward
            .pointerInput(currentIndex) {
                detectTapGestures(
                    onDoubleTap = { offset ->
                        if (offset.x > size.width / 2) {
                            exoPlayer.seekTo(exoPlayer.currentPosition + 10_000)
                            hudText = "+10s"
                            hudIcon = Icons.Rounded.FastForward
                        } else {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000).coerceAtLeast(0))
                            hudText = "-10s"
                            hudIcon = Icons.Rounded.FastRewind
                        }
                        showHud = true
                    }
                )
            }
            // Swipe Up/Down (Left = Brightness, Right = Volume) & Swipe Left/Right (Next/Prev)
            .pointerInput(currentIndex) {
                var totalDragX = 0f
                detectDragGestures(
                    onDragStart = { totalDragX = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDragX += dragAmount.x
                        if (kotlin.math.abs(dragAmount.y) > kotlin.math.abs(dragAmount.x)) {
                            val isRightSide = change.position.x > size.width / 2
                            if (isRightSide) {
                                // Volume Control
                                val direction = if (dragAmount.y < 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
                                val vol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                hudText = "Vol ${(vol * 100) / max}%"
                                hudIcon = Icons.Rounded.VolumeUp
                            } else {
                                // Brightness Control
                                val params = activity.window.attributes
                                val currentBright = if (params.screenBrightness < 0f) 0.5f else params.screenBrightness
                                val newBright = (currentBright - dragAmount.y / 800f).coerceIn(0.05f, 1f)
                                params.screenBrightness = newBright
                                activity.window.attributes = params
                                hudText = "Bright ${(newBright * 100).toInt()}%"
                                hudIcon = Icons.Rounded.Brightness6
                            }
                            showHud = true
                        }
                    },
                    onDragEnd = {
                        // Swipe Left = Next, Swipe Right = Previous
                        if (totalDragX < -180f && currentIndex < mediaList.lastIndex) {
                            onIndexChange(currentIndex + 1)
                            hudText = "Next Video"
                            hudIcon = Icons.Rounded.SkipNext
                            showHud = true
                        } else if (totalDragX > 180f && currentIndex > 0) {
                            onIndexChange(currentIndex - 1)
                            hudText = "Previous Video"
                            hudIcon = Icons.Rounded.SkipPrevious
                            showHud = true
                        }
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false // Custom gestures handle playback
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.clip(CircleShape).background(SurfaceGlass)
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text(
                currentItem?.name ?: "Media",
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            // Direct Launch into CapCut Studio
            Button(
                onClick = onOpenStudio,
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = BgObsidian),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Edit", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Center Floating Gesture HUD
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceGlass)
                    .border(1.dp, AccentCyan.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 28.dp, vertical = 18.dp)
            ) {
                hudIcon?.let { Icon(it, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(34.dp)) }
                Spacer(Modifier.height(6.dp))
                Text(hudText, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// --- 3. CAPCUT-STYLE VIDEO EDITING STUDIO ---
@Composable
fun CapCutStyleStudioScreen(mediaName: String, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(BgObsidian)) {
        // Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextPrimary)
            }
            Text("Aura Studio", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Button(
                onClick = { /* Trigger FFmpeg / Media3 Transformer Export */ },
                colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Export", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // Video Preview Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(20.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF14141F))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(54.dp))
                Spacer(Modifier.height(8.dp))
                Text(mediaName, color = TextSecondary, fontSize = 14.sp)
            }
        }

        // Multi-Track Timeline Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF11111A))
                .padding(vertical = 18.dp, horizontal = 16.dp)
        ) {
            // Video Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.horizontalGradient(listOf(AccentCyan.copy(0.3f), AccentViolet.copy(0.3f))))
                    .border(1.5.dp, AccentCyan, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                Text("  Main Video Track • 00:00 - 00:45", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(10.dp))
            // Audio Track
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF232336)),
                contentAlignment = Alignment.CenterStart
            ) {
                Text("  + Add Audio / Beat", color = TextSecondary, fontSize = 11.sp)
            }
        }

        // CapCut Bottom Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BgObsidian)
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            StudioToolItem(Icons.Rounded.ContentCut, "Split")
            StudioToolItem(Icons.Rounded.Speed, "Speed")
            StudioToolItem(Icons.Rounded.MusicNote, "Audio")
            StudioToolItem(Icons.Rounded.TextFields, "Text")
            StudioToolItem(Icons.Rounded.AutoFixHigh, "Effects")
        }
    }
}

@Composable
fun StudioToolItem(icon: ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { }) {
        Icon(icon, contentDescription = label, tint = TextPrimary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = TextSecondary, fontSize = 11.sp)
    }
}

// --- UNIQUE FLOATING GLASS DOCK ---
@Composable
fun FloatingGlassDock(selected: AppScreen, onSelect: (AppScreen) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(36.dp))
            .background(SurfaceGlass)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(36.dp))
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onSelect(AppScreen.GALLERY) }) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Gallery", tint = if (selected == AppScreen.GALLERY) AccentCyan else TextSecondary)
        }
        IconButton(onClick = { onSelect(AppScreen.PLAYER) }) {
            Icon(Icons.Rounded.PlayCircle, contentDescription = "Player", tint = if (selected == AppScreen.PLAYER) AccentCyan else TextSecondary)
        }
        IconButton(onClick = { onSelect(AppScreen.STUDIO) }) {
            Icon(Icons.Rounded.MovieEdit, contentDescription = "Studio", tint = if (selected == AppScreen.STUDIO) AccentCyan else TextSecondary)
        }
    }
}

// --- DEVICE MEDIA LOADER (with Storage Permission in Manifest) ---
fun loadSampleOrDeviceMedia(context: Context): List<MediaEntry> {
    val list = mutableListOf<MediaEntry>()
    val projection = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.Files.FileColumns.DISPLAY_NAME)
    val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
    val selectionArgs = arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(), MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())

    context.contentResolver.query(
        MediaStore.Files.getContentUri("external"),
        projection,
        selection,
        selectionArgs,
        "${MediaStore.Files.FileColumns.DATE_ADDED} DESC"
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
        val typeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)

        while (cursor.moveToNext() && list.size < 30) {
            val id = cursor.getLong(idCol)
            val isVideo = cursor.getInt(typeCol) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
            val name = cursor.getString(nameCol) ?: "Media"
            val contentUri = if (isVideo) Uri.withAppendedPath(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "$id")
            else Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "$id")
            list.add(MediaEntry(id, contentUri, isVideo, name))
        }
    }
    return list
}
