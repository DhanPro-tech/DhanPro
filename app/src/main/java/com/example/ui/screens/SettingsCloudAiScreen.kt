package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.cloud.ConnectionTestResult
import com.example.data.model.AiProviderMode
import com.example.data.model.StorageMode
import com.example.data.preferences.WorkspaceSettings
import com.example.ui.components.BentoCard
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SecondaryActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DhanProTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TabularMonoSmall
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsCloudAiScreen(
    userEmail: String,
    userName: String,
    settings: WorkspaceSettings,
    aiTestResult: ConnectionTestResult?,
    isTestingAi: Boolean,
    supabaseTestResult: ConnectionTestResult?,
    isTestingSupabase: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetStorageMode: (StorageMode) -> Unit,
    onSaveSupabaseConfig: (String, String) -> Unit,
    onTestSupabaseConnection: (String, String) -> Unit,
    onSetAiProviderMode: (AiProviderMode) -> Unit,
    onSavePersonalGeminiKey: (String) -> Unit,
    onTestAiConnection: (AiProviderMode, String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var supabaseUrl by remember(settings.supabaseUrl) { mutableStateOf(settings.supabaseUrl) }
    var supabaseAnonKey by remember(settings.supabaseAnonKey) { mutableStateOf(settings.supabaseAnonKey) }
    var geminiKey by remember(settings.personalGeminiApiKey) { mutableStateOf(settings.personalGeminiApiKey) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Pengaturan Cloud & AI",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Kelola sinkronisasi data, kunci Gemini AI, dan tema workspace",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DhanProTheme.colors.textSecondary
                )
            }
        }

        // 1. Account Card
        item {
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = userName.ifBlank { "Akun Personal" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = userEmail.ifBlank { "Terautentikasi via Google" },
                                style = TabularMonoSmall,
                                color = DhanProTheme.colors.textSecondary
                            )
                        }
                    }
                    SecondaryActionButton(
                        text = "Keluar",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        onClick = onSignOut,
                        modifier = Modifier.testTag("settings_sign_out_button")
                    )
                }
            }
        }

        // 2. Cloud Storage Mode (Firebase / Supabase / Local Offline)
        item {
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.CloudQueue, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Mode Penyimpanan Cloud", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Firebase Firestore aktif otomatis sebagai cloud utama dengan cache offline. Anda juga dapat menghubungkan proyek Supabase pribadi atau beralih ke Mode Lokal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DhanProTheme.colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StorageMode.entries.forEach { mode ->
                        val active = settings.storageMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSetStorageMode(mode) }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("storage_mode_${mode.name.lowercase()}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            StatusBadge(
                                text = mode.badgeText,
                                containerColor = if (active) MaterialTheme.colorScheme.surface else DhanProTheme.colors.subtleSurface,
                                contentColor = if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.textSecondary
                            )
                        }
                    }
                }

                // Supabase Credentials Form
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Konfigurasi Supabase (Opsional — skema tersedia di supabase/schema.sql)",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = supabaseUrl,
                    onValueChange = { supabaseUrl = it },
                    label = { Text("Supabase Project URL") },
                    placeholder = { Text("https://xxxx.supabase.co") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = supabaseAnonKey,
                    onValueChange = { supabaseAnonKey = it },
                    label = { Text("Supabase Anon Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecondaryActionButton(
                        text = "Simpan Supabase",
                        onClick = { onSaveSupabaseConfig(supabaseUrl, supabaseAnonKey) },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = if (isTestingSupabase) "Menguji..." else "Tes Supabase",
                        enabled = !isTestingSupabase,
                        onClick = { onTestSupabaseConnection(supabaseUrl, supabaseAnonKey) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_supabase_button")
                    )
                }

                supabaseTestResult?.let { res ->
                    Spacer(Modifier.height(10.dp))
                    ConnectionTestBanner(res)
                }
            }
        }

        // 3. Gemini AI Settings + Real-Time "Tes Koneksi"
        item {
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Integrasi Google Gemini AI", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Secara default, DhanPro menggunakan Firebase AI Logic yang langsung siap pakai tanpa perlu API Key. Anda juga dapat memilih mode Gemini API Key pribadi jika ingin memakai kunci Anda sendiri.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DhanProTheme.colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProviderMode.entries.forEach { mode ->
                        val active = settings.aiProviderMode == mode
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSetAiProviderMode(mode) }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("ai_mode_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (settings.aiProviderMode == AiProviderMode.CUSTOM_GEMINI_KEY) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = geminiKey,
                        onValueChange = { geminiKey = it },
                        label = { Text("Gemini API Key Pribadi (Opsional)") },
                        placeholder = { Text("AIza...") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_gemini_key_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    SecondaryActionButton(
                        text = "Simpan API Key",
                        onClick = { onSavePersonalGeminiKey(geminiKey) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(12.dp))
                PrimaryActionButton(
                    text = if (isTestingAi) "Menguji Koneksi..." else "Tes Koneksi Gemini",
                    icon = Icons.Outlined.VerifiedUser,
                    enabled = !isTestingAi,
                    onClick = { onTestAiConnection(settings.aiProviderMode, geminiKey) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_gemini_connection_button")
                )

                if (isTestingAi) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Memverifikasi koneksi secara real-time...",
                            style = MaterialTheme.typography.bodySmall,
                            color = DhanProTheme.colors.textSecondary
                        )
                    }
                }

                aiTestResult?.let { res ->
                    Spacer(Modifier.height(10.dp))
                    ConnectionTestBanner(res)
                }
            }
        }

        // 4. Theme Selector (Terang default / Gelap / Sistem)
        item {
            BentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Tampilan Tema", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val active = settings.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else DhanProTheme.colors.subtleSurface)
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else DhanProTheme.colors.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSetThemeMode(mode) }
                                .padding(vertical = 10.dp)
                                .testTag("theme_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 5. Developer Contact Footer
        item {
            DeveloperFooter(modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        }
    }
}

@Composable
private fun ConnectionTestBanner(result: ConnectionTestResult) {
    val bg = if (result.success) DhanProTheme.colors.successContainer else MaterialTheme.colorScheme.errorContainer
    val fg = if (result.success) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
    val borderColor = if (result.success) EmeraldSuccess.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(
            text = result.message,
            style = MaterialTheme.typography.bodySmall,
            color = fg
        )
    }
}
