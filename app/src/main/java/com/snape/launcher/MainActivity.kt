package com.snape.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

val EmeraldGlow = Color(0xFF3DD68C)
val EmeraldDark = Color(0xFF0A1914)
val ObsidianGlass = Color(0xD907100D)
val SilverFiligree = Color(0xFFA8B8B2)

data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

data class QuickShortcut(
    val title: String,
    val drawableName: String,
    val fallbackIcon: ImageVector,
    val action: (Context, List<AppEntry>) -> Unit
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SnapeLauncherScreen()
        }
    }
}

@Composable
fun SnapeLauncherScreen() {
    val context = LocalContext.current
    var showAllApps by remember { mutableStateOf(false) }
    var showPotionPanel by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var currentTime by remember { mutableStateOf("") }
    var currentDate by remember { mutableStateOf("") }
    var isLumosOn by remember { mutableStateOf(false) }

    val installedApps = remember { loadInstalledApps(context) }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale("tr", "TR"))
        val dateFmt = SimpleDateFormat("d MMMM EEEE", Locale("tr", "TR"))
        while (true) {
            val now = Date()
            currentTime = timeFmt.format(now)
            currentDate = dateFmt.format(now)
            delay(1000L)
        }
    }

    BackHandler(enabled = showAllApps || showPotionPanel) {
        showAllApps = false
        showPotionPanel = false
        searchQuery = ""
    }

    val shortcuts = remember {
        listOf(
            QuickShortcut("Telefon", "ic_mirror", Icons.Rounded.AutoAwesome) { ctx, _ ->
                ctx.startActivity(Intent(Intent.ACTION_DIAL))
            },
            QuickShortcut("Mesajlar", "ic_scroll", Icons.Rounded.HistoryEdu) { ctx, apps ->
                launchMatchingApp(ctx, apps, listOf("mms", "messaging", "messages"))
            },
            QuickShortcut("WhatsApp", "ic_potion_chat", Icons.Rounded.Science) { ctx, apps ->
                launchMatchingApp(ctx, apps, listOf("com.whatsapp"))
            },
            QuickShortcut("Kamera", "ic_camera", Icons.Rounded.CameraAlt) { ctx, _ ->
                try {
                    ctx.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                } catch (_: Exception) {
                    Toast.makeText(ctx, "Kamera açılamadı", Toast.LENGTH_SHORT).show()
                }
            },
            QuickShortcut("Galeri", "ic_patronus", Icons.Rounded.PhotoLibrary) { ctx, apps ->
                launchMatchingApp(ctx, apps, listOf("gallery", "photos", "miui.gallery"))
            },
            QuickShortcut("Ayarlar", "ic_settings", Icons.Rounded.Settings) { ctx, _ ->
                ctx.startActivity(Intent(Settings.ACTION_SETTINGS))
            },
            QuickShortcut("Tarayıcı", "ic_compass", Icons.Rounded.Explore) { ctx, apps ->
                launchMatchingApp(ctx, apps, listOf("chrome", "browser", "opera", "firefox"))
            },
            QuickShortcut("Müzik", "ic_gramophone", Icons.Rounded.MusicNote) { ctx, apps ->
                launchMatchingApp(ctx, apps, listOf("music", "youtube.music", "spotify"))
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040A08), Color(0xFF0B1C16), Color(0xFF040907))
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -35f) {
                        showAllApps = true
                        showPotionPanel = false
                    } else if (dragAmount > 35f && !showAllApps) {
                        showPotionPanel = true
                    }
                }
            }
    ) {
        val bgResId = remember {
            context.resources.getIdentifier("bg_dungeon", "drawable", context.packageName)
        }
        if (bgResId != 0) {
            Image(
                painter = painterResource(id = bgResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x55040B09))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = currentTime,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    color = Color(0xFFE6F0EC),
                    letterSpacing = 3.sp
                )
                Text(
                    text = currentDate,
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Serif,
                    color = SilverFiligree
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = ObsidianGlass,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "“After all this time? Always.”",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        color = EmeraldGlow
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(shortcuts) { item ->
                        SnapeIconTile(item = item) {
                            item.action(context, installedApps)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianGlass, RoundedCornerShape(24.dp))
                    .border(1.dp, SilverFiligree.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showPotionPanel = !showPotionPanel }) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = EmeraldGlow)
                    Spacer(Modifier.width(6.dp))
                    Text("İksir Paneli", color = Color.White, fontFamily = FontFamily.Serif)
                }

                IconButton(
                    onClick = { showAllApps = true },
                    modifier = Modifier
                        .size(46.dp)
                        .background(EmeraldDark, CircleShape)
                        .border(1.5.dp, EmeraldGlow, CircleShape)
                ) {
                    Icon(
                        Icons.Rounded.Apps,
                        contentDescription = "Tüm Uygulamalar",
                        tint = EmeraldGlow
                    )
                }

                TextButton(onClick = {
                    isLumosOn = toggleFlashlight(context, !isLumosOn)
                }) {
                    Icon(
                        Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = if (isLumosOn) Color(0xFFFFF59D) else SilverFiligree
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isLumosOn) "Nox" else "Lumos",
                        color = Color.White,
                        fontFamily = FontFamily.Serif
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showPotionPanel,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            PotionControlOverlay(
                isLumosOn = isLumosOn,
                onToggleLumos = { isLumosOn = toggleFlashlight(context, !isLumosOn) },
                onClose = { showPotionPanel = false }
            )
        }

        AnimatedVisibility(
            visible = showAllApps,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            AllAppsDrawer(
                apps = installedApps,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onClose = {
                    showAllApps = false
                    searchQuery = ""
                }
            )
        }
    }
}

@Composable
fun SnapeIconTile(item: QuickShortcut, onClick: () -> Unit) {
    val context = LocalContext.current
    val resId = remember(item.drawableName) {
        context.resources.getIdentifier(item.drawableName, "drawable", context.packageName)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(EmeraldDark)
                .border(1.5.dp, SilverFiligree.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (resId != 0) {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = item.fallbackIcon,
                    contentDescription = item.title,
                    tint = EmeraldGlow,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            fontSize = 12.sp,
            fontFamily = FontFamily.Serif,
            color = Color(0xFFE3ECE8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PotionControlOverlay(
    isLumosOn: Boolean,
    onToggleLumos: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    var currentVol by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA020605))
            .clickable { onClose() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
                .background(Color(0xF2081410), RoundedCornerShape(24.dp))
                .border(1.5.dp, SilverFiligree.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Slytherin Kontrol Paneli",
                    color = EmeraldGlow,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = SilverFiligree)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PotionToggleChip("Wi-Fi", Icons.Rounded.Wifi) {
                    context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                }
                PotionToggleChip("Bluetooth", Icons.Rounded.Bluetooth) {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }
                PotionToggleChip(
                    if (isLumosOn) "Lumos Açık" else "Lumos",
                    Icons.Rounded.FlashlightOn,
                    active = isLumosOn,
                    onClick = onToggleLumos
                )
                PotionToggleChip("Ayarlar", Icons.Rounded.Settings) {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text("Medya Sesi", color = SilverFiligree, fontSize = 13.sp, fontFamily = FontFamily.Serif)
            Slider(
                value = currentVol,
                onValueChange = {
                    currentVol = it
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0)
                },
                valueRange = 0f..maxVol.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = EmeraldGlow,
                    activeTrackColor = EmeraldGlow,
                    inactiveTrackColor = Color(0xFF1F332C)
                )
            )
        }
    }
}

@Composable
fun PotionToggleChip(
    label: String,
    icon: ImageVector,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (active) EmeraldGlow.copy(alpha = 0.28f) else EmeraldDark)
                .border(1.5.dp, if (active) EmeraldGlow else SilverFiligree.copy(alpha = 0.4f), CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = if (active) EmeraldGlow else Color.White)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Serif)
    }
}

@Composable
fun AllAppsDrawer(
    apps: List<AppEntry>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val filtered = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5050C0A))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("İksir dolabında ara...", color = SilverFiligree) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldGlow,
                    unfocusedBorderColor = SilverFiligree.copy(alpha = 0.4f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Kapat", tint = EmeraldGlow)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spac
