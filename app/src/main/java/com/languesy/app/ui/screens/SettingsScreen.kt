package com.languesy.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.languesy.app.data.AppLanguage
import com.languesy.app.data.AppThemeMode
import com.languesy.app.data.entity.LanguagePackEntity
import com.languesy.app.domain.pack.LanguagePackCatalog
import com.languesy.app.ui.components.AccentChip
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiLanguage: AppLanguage,
    themeMode: AppThemeMode,
    l1Language: String,
    l2Language: String,
    activePackId: String,
    packs: List<LanguagePackEntity>,
    morningRecordDefault: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onL1Change: (String) -> Unit,
    onL2Change: (String) -> Unit,
    onPackChange: (String) -> Unit,
    onMorningRecordChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = strings.settings,
                subtitle = strings.appName,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Theme selector
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.themeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentChip(
                            label = strings.themeSmokedGlass,
                            selected = themeMode == AppThemeMode.SMOKED_GLASS,
                            onClick = { onThemeChange(AppThemeMode.SMOKED_GLASS) }
                        )
                        AccentChip(
                            label = strings.themeClassicWarm,
                            selected = themeMode == AppThemeMode.CLASSIC_WARM,
                            onClick = { onThemeChange(AppThemeMode.CLASSIC_WARM) }
                        )
                    }
                }

                // UI Language selector
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.selectUiLang,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            AccentChip(
                                label = lang.displayName,
                                selected = uiLanguage == lang,
                                accent = colors.accentTeal,
                                onClick = { onLanguageChange(lang) }
                            )
                        }
                    }
                }

                // L1 / L2 Profile
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.profileTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.selectL1, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguagePackCatalog.supportedL1Options.forEach { l1 ->
                            AccentChip(
                                label = l1,
                                selected = l1Language == l1,
                                onClick = { onL1Change(l1) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.selectL2, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguagePackCatalog.optionalL2Options.forEach { l2 ->
                            AccentChip(
                                label = l2,
                                selected = l2Language == l2,
                                accent = colors.accentTeal,
                                onClick = { onL2Change(l2) }
                            )
                        }
                    }
                }

                // Target LanguagePack selector
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.selectTargetPack,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        packs.forEach { pack ->
                            AccentChip(
                                label = if (pack.isAvailable) "${pack.displayName} (${strings.activePack})" else "${pack.displayName} (${strings.comingSoon})",
                                selected = activePackId == pack.packId,
                                accent = if (pack.isAvailable) colors.accentBrass else colors.textMuted,
                                onClick = {
                                    if (pack.isAvailable) onPackChange(pack.packId)
                                }
                            )
                        }
                    }
                }

                // Default Morning Recording toggle
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.defaultRecordTitle,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                        Switch(
                            checked = morningRecordDefault,
                            onCheckedChange = onMorningRecordChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.accentBrass)
                        )
                    }
                }

                // About
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true
                ) {
                    Text(
                        text = strings.aboutTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accentBrass,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.aboutBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
