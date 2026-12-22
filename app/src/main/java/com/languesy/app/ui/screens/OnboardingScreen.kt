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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.languesy.app.data.AppLanguage
import com.languesy.app.data.entity.LanguagePackEntity
import com.languesy.app.domain.pack.LanguagePackCatalog
import com.languesy.app.ui.components.AccentChip
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    packs: List<LanguagePackEntity>,
    initialLanguage: AppLanguage,
    initialL1: String,
    initialL2: String,
    onLanguagePreview: (AppLanguage) -> Unit,
    onComplete: (l1: String, l2: String, uiLang: AppLanguage, packId: String) -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current

    var selectedL1 by remember { mutableStateOf(initialL1) }
    var selectedL2 by remember { mutableStateOf(initialL2) }
    var selectedLang by remember { mutableStateOf(initialLanguage) }
    var selectedPackId by remember { mutableStateOf(LanguagePackCatalog.ENGLISH_PACK_ID) }

    val contrast = remember(selectedL1, selectedL2) {
        LanguagePackCatalog.getContrastProfile(selectedL1, selectedL2)
    }

    LanguesyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displaySmall,
                color = colors.accentBrass,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.onboardingTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Text(
                text = strings.onboardingSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            // UI Language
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
                            selected = selectedLang == lang,
                            onClick = {
                                selectedLang = lang
                                onLanguagePreview(lang)
                            }
                        )
                    }
                }
            }

            // L1 Selection
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.selectL1,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LanguagePackCatalog.supportedL1Options.forEach { l1 ->
                        AccentChip(
                            label = l1,
                            selected = selectedL1 == l1,
                            onClick = { selectedL1 = l1 }
                        )
                    }
                }
            }

            // Optional L2 Selection
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.selectL2,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LanguagePackCatalog.optionalL2Options.forEach { l2 ->
                        AccentChip(
                            label = l2,
                            selected = selectedL2 == l2,
                            accent = colors.accentTeal,
                            onClick = { selectedL2 = l2 }
                        )
                    }
                }
            }

            // Target Pack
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
                            label = if (pack.isAvailable) pack.displayName else "${pack.displayName} (${strings.comingSoon})",
                            selected = selectedPackId == pack.packId,
                            accent = if (pack.isAvailable) colors.accentBrass else colors.textMuted,
                            onClick = {
                                if (pack.isAvailable) selectedPackId = pack.packId
                            }
                        )
                    }
                }
            }

            // Live tailored tip preview
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
                borderColor = colors.accentTeal.copy(alpha = 0.45f)
            ) {
                Text(
                    text = if (selectedLang == AppLanguage.PERSIAN) contrast.antiTranslationTipFa else contrast.antiTranslationTipEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (selectedLang == AppLanguage.PERSIAN) contrast.rhythmTipFa else contrast.rhythmTipEn,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentTeal
                )
            }

            Button(
                onClick = { onComplete(selectedL1, selectedL2, selectedLang, selectedPackId) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBrass,
                    contentColor = colors.backgroundBottom
                )
            ) {
                Text(
                    text = strings.getStarted,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
