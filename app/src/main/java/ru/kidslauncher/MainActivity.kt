package ru.kidslauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private data class LauncherSection(
    val title: String,
    val emoji: String,
    val color: Color,
)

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

        // The large cards are intentionally arranged in two rows for landscape touch screens.
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sections.chunked(3).forEach { rowSections ->
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowSections.forEach { section ->
                        SectionCard(
                            section = section,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            onClick = {
                                if (section.title == "Родителям") showParentDialog = true
                                else selectedSection = section
                            },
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

    selectedSection?.let { section ->
        AlertDialog(
            onDismissRequest = { selectedSection = null },
            title = { Text("${section.emoji}  ${section.title}") },
            text = {
                Text(
                    if (section.title == "Избранное") "Здесь будут собраны любимые материалы ребёнка."
                    else "Раздел готовится. Скоро здесь появится много интересного!",
                )
            },
            confirmButton = { TextButton(onClick = { selectedSection = null }) { Text("Понятно") } },
            containerColor = Color.White,
        )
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
            ) {
                Text(section.emoji, fontSize = 31.sp)
            }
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
                        onValueChange = { value ->
                            pin = value.filter(Char::isDigit).take(4)
                            error = null
                        },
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
