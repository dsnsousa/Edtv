package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.domain.model.PlaybackQualityPref
import com.example.ui.components.PinEntryDialog
import com.example.ui.components.SaimoTopBar
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.LiveCrimson
import com.example.ui.viewmodel.ProfilesViewModel
import com.example.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    onManageLists: () -> Unit,
    onManageProfiles: () -> Unit,
    onAllDataDeleted: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    profilesViewModel: ProfilesViewModel = hiltViewModel()
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val feedback by settingsViewModel.feedback.collectAsStateWithLifecycle()
    val activeProfile by profilesViewModel.activeProfile.collectAsStateWithLifecycle()
    val profileMessage by profilesViewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showAppInfoDialog by remember { mutableStateOf(false) }

    // Kids Mode parental lock gate
    var kidsUnlocked by remember(activeProfile?.id) { mutableStateOf(activeProfile?.isKids != true) }
    var pinError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback!!)
            settingsViewModel.clearFeedback()
        }
    }

    LaunchedEffect(profileMessage) {
        if (profileMessage == "PIN incorreto.") {
            pinError = profileMessage
            profilesViewModel.clearMessage()
        }
    }

    if (!kidsUnlocked && activeProfile?.isKids == true) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = LiveCrimson)
                Text("Configurações bloqueadas no Modo Infantil", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Informe o PIN de 4 dígitos para acessar os ajustes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PinEntryDialog(
                title = "Controle Parental",
                subtitle = "Digite o PIN de 4 dígitos para desbloquear os ajustes.",
                errorText = pinError,
                onDismiss = { },
                onConfirm = { pin ->
                    profilesViewModel.verifyPinForSettings(activeProfile!!.id, pin) {
                        kidsUnlocked = true
                    }
                }
            )
        }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SaimoTopBar(
                    title = "Ajustes",
                    subtitle = "Preferências locais e privacidade"
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Filled.List,
                    title = "Gerenciar Listas",
                    subtitle = "Adicionar, renomear, ativar ou remover listas M3U e Xtream",
                    onClick = onManageLists
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Filled.Person,
                    title = "Perfis e Controle Parental",
                    subtitle = "Perfil ativo: ${activeProfile?.name ?: "Principal"} • Até 10 perfis locais",
                    onClick = onManageProfiles
                )
            }

            item {
                SettingsToggleCard(
                    title = "Atualização automática (12h)",
                    subtitle = "Sincroniza listas ativas e EPG via WorkManager",
                    checked = settings.autoRefreshEnabled,
                    onCheckedChange = settingsViewModel::setAutoRefresh
                )
            }

            item {
                SettingsToggleCard(
                    title = "Tema escuro (Grafite)",
                    subtitle = "Interface otimizada para telas AMOLED e ambientes escuros",
                    checked = settings.darkTheme,
                    onCheckedChange = settingsViewModel::setDarkTheme
                )
            }

            item {
                Box {
                    SettingsActionCard(
                        icon = Icons.Filled.Info,
                        title = "Qualidade de reprodução",
                        subtitle = settings.playbackQuality.label,
                        onClick = { showQualityMenu = true }
                    )
                    DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }) {
                        PlaybackQualityPref.entries.forEach { pref ->
                            DropdownMenuItem(
                                text = { Text(pref.label) },
                                onClick = {
                                    settingsViewModel.setPlaybackQuality(pref)
                                    showQualityMenu = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                Box {
                    SettingsActionCard(
                        icon = Icons.Filled.Info,
                        title = "Idioma da interface",
                        subtitle = if (settings.languageCode == "pt-BR") "Português (Brasil)" else settings.languageCode,
                        onClick = { showLanguageMenu = true }
                    )
                    DropdownMenu(expanded = showLanguageMenu, onDismissRequest = { showLanguageMenu = false }) {
                        listOf("pt-BR" to "Português (Brasil)", "en" to "English", "es" to "Español").forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    settingsViewModel.setLanguage(code)
                                    showLanguageMenu = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                SettingsToggleCard(
                    title = "Legendas ativadas por padrão",
                    subtitle = "Idioma preferencial: ${settings.preferredSubtitleLang.uppercase()}",
                    checked = settings.subtitlesEnabledByDefault,
                    onCheckedChange = settingsViewModel::setSubtitlesDefault
                )
            }

            item {
                SettingsToggleCard(
                    title = "Rotação horizontal automática no player",
                    subtitle = "Alterna automaticamente para paisagem ao abrir filmes e séries",
                    checked = settings.autoLandscapePlayer,
                    onCheckedChange = settingsViewModel::setAutoLandscape
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Filled.CleaningServices,
                    title = "Limpar cache",
                    subtitle = "Remove miniaturas e arquivos temporários",
                    onClick = { settingsViewModel.clearCache() }
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Filled.Policy,
                    title = "Política de Privacidade",
                    subtitle = "Sem anúncios, sem cadastro e zero envio de listas para terceiros",
                    onClick = { showPrivacyDialog = true }
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Filled.Info,
                    title = "Informações do aplicativo",
                    subtitle = "SaimoPlay v${BuildConfig.VERSION_NAME}",
                    onClick = { showAppInfoDialog = true }
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDeleteAllDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LiveCrimson.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = LiveCrimson)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Excluir todos os dados", style = MaterialTheme.typography.titleMedium, color = LiveCrimson)
                            Text("Apaga listas, credenciais, perfis, downloads e histórico", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = GraphiteCard,
            title = { Text("Política de Privacidade — SaimoPlay") },
            text = {
                Text(
                    "O SaimoPlay é exclusivamente um reprodutor multimídia local. " +
                        "Não coletamos dados pessoais, não exibimos anúncios, não exigimos cadastro e " +
                        "não enviamos suas listas ou credenciais para servidores próprios. " +
                        "Senhas e URLs de provedores são armazenadas criptografadas no Android Keystore apenas no seu dispositivo."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Entendi") }
            }
        )
    }

    if (showAppInfoDialog) {
        AlertDialog(
            onDismissRequest = { showAppInfoDialog = false },
            containerColor = GraphiteCard,
            title = { Text("Sobre o SaimoPlay") },
            text = {
                Text(
                    "SaimoPlay v${BuildConfig.VERSION_NAME}\n" +
                        "Motor de mídia: AndroidX Media3 / ExoPlayer\n" +
                        "Banco local: Room + DataStore + Android Keystore\n" +
                        "O aplicativo não fornece nem distribui canais ou conteúdos."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAppInfoDialog = false }) { Text("Fechar") }
            }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            containerColor = GraphiteCard,
            title = { Text("Excluir todos os dados?") },
            text = { Text("Essa ação apagará todas as listas, perfis, favoritos, histórico e downloads locais de forma permanente.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                    onClick = {
                        showDeleteAllDialog = false
                        settingsViewModel.deleteAllData(onAllDataDeleted)
                    }
                ) { Text("Excluir tudo") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteOutline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SettingsToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteOutline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
