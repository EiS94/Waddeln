package com.schaubeck.waddeln.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.schaubeck.waddeln.resources.*
import com.schaubeck.waddeln.game.Difficulty
import com.schaubeck.waddeln.game.GameSpeed
import com.schaubeck.waddeln.game.Gender
import com.schaubeck.waddeln.game.Settings
import com.schaubeck.waddeln.game.TableStyle

/** Settings are applied and stored immediately. */
@Composable
fun SettingsScreen(
    settings: Settings,
    onChange: (Settings) -> Unit,
    onBack: () -> Unit,
    defaultServerUrl: String = Settings.DEFAULT_SERVER_URL,
) {
    WoodBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(BarGreen).padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) { Text(stringResource(Res.string.common_back), color = Color.White, fontSize = 16.sp) }
                Text(stringResource(Res.string.settings_title), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Section(stringResource(Res.string.settings_speed)) {
                    GameSpeed.entries.forEach { speed ->
                        Choice(stringResource(speed.label), null, speed == settings.speed) { onChange(settings.copy(speed = speed)) }
                    }
                }
                Section(stringResource(Res.string.settings_difficulty)) {
                    Difficulty.entries.forEach { d ->
                        Choice(stringResource(d.label), stringResource(d.description), d == settings.difficulty) { onChange(settings.copy(difficulty = d)) }
                    }
                    Text(stringResource(Res.string.settings_partner_full_strength), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                }
                Section(stringResource(Res.string.settings_table)) {
                    TableStyle.entries.forEach { t ->
                        Choice(stringResource(t.label), null, t == settings.table) { onChange(settings.copy(table = t)) }
                    }
                    Toggle(stringResource(Res.string.settings_self_cut), stringResource(Res.string.settings_self_cut_description), settings.selfCut) {
                        onChange(settings.copy(selfCut = it))
                    }
                    Toggle(stringResource(Res.string.settings_trick_advice), stringResource(Res.string.settings_trick_advice_description), settings.trickAdvice) {
                        onChange(settings.copy(trickAdvice = it))
                    }
                }
                Section(stringResource(Res.string.settings_sound)) {
                    Toggle(stringResource(Res.string.settings_sound_effects), stringResource(Res.string.settings_sound_effects_description), settings.soundEffects) {
                        onChange(settings.copy(soundEffects = it))
                    }
                    Toggle(stringResource(Res.string.settings_voices), stringResource(Res.string.settings_voices_description), settings.voices) {
                        onChange(settings.copy(voices = it))
                    }
                }
                Section(stringResource(Res.string.settings_names)) {
                    val labels = listOf(Res.string.settings_name_you, Res.string.settings_name_left, Res.string.settings_name_partner, Res.string.settings_name_right)
                    for (seat in listOf(0, 2, 1, 3)) {
                        NameField(stringResource(labels[seat]), settings.names[seat], stringResource(Settings.DEFAULT_NAMES[seat])) { name ->
                            onChange(settings.copy(names = settings.names.toMutableList().also { it[seat] = name }))
                        }
                        // Only the bots talk about each other and speak aloud.
                        if (seat != 0) {
                            GenderChoice(settings.genders[seat]) { gender ->
                                onChange(settings.copy(genders = settings.genders.toMutableList().also { it[seat] = gender }))
                            }
                        }
                    }
                }
                Section(stringResource(Res.string.settings_online)) {
                    TextSetting(
                        label = stringResource(Res.string.settings_server_url),
                        value = settings.serverUrl,
                        placeholder = defaultServerUrl,
                        keyboardType = KeyboardType.Uri,
                        maxLength = 200,
                    ) { onChange(settings.copy(serverUrl = it)) }
                    TextButton(onClick = { onChange(settings.copy(serverUrl = defaultServerUrl)) }) {
                        Text(stringResource(Res.string.settings_server_reset), color = Highlight)
                    }
                }
                Section(stringResource(Res.string.settings_privacy)) {
                    Text(
                        stringResource(Res.string.settings_privacy_text),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                    )
                    val uriHandler = LocalUriHandler.current
                    TextButton(onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) }) {
                        Text(stringResource(Res.string.settings_privacy_open), color = Highlight)
                    }
                }
            }
        }
    }
}

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, color = Highlight, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
fun Choice(label: String, description: String?, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(if (selected) 1.5.dp else 0.dp, if (selected) Highlight else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable(onClick = onSelect)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(selectedColor = Highlight, unselectedColor = Color.White),
        )
        Column {
            Text(label, color = Color.White, fontSize = 16.sp)
            description?.let { Text(it, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp) }
        }
    }
}

@Composable
fun Toggle(label: String, description: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = 16.sp)
            description?.let { Text(it, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp) }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Highlight, checkedThumbColor = Color.White),
        )
    }
}

@Composable
private fun GenderChoice(selected: Gender, onSelect: (Gender) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.settings_gender), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.weight(1f))
        Gender.entries.forEach { gender ->
            val chosen = gender == selected
            Text(
                stringResource(gender.label),
                color = if (chosen) Color.Black else Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(if (chosen) Highlight else Color.Transparent, RoundedCornerShape(8.dp))
                    .border(1.dp, if (chosen) Highlight else Color.White.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .clickable { onSelect(gender) }
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun NameField(label: String, value: String, placeholder: String, onValueChange: (String) -> Unit) =
    TextSetting(label, value, placeholder, onValueChange = onValueChange)

@Composable
fun TextSetting(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    maxLength: Int = MAX_NAME_LENGTH,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(maxLength).let { t -> if (t.lastOrNull()?.isHighSurrogate() == true) t.dropLast(1) else t }) },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            keyboardType = keyboardType,
            imeAction = ImeAction.Next,
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Highlight,
            unfocusedBorderColor = Color.White.copy(alpha = 0.6f),
            focusedLabelColor = Highlight,
            unfocusedLabelColor = Color.White.copy(alpha = 0.8f),
            cursorColor = Highlight,
            focusedPlaceholderColor = Color.White.copy(alpha = 0.4f),
            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.4f),
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

private const val MAX_NAME_LENGTH = 12

private const val PRIVACY_POLICY_URL = "https://github.com/EiS94/Waddeln/blob/main/PRIVACY.md"
