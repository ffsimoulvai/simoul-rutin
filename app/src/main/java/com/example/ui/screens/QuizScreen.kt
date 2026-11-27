package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.QuizCategory
import com.example.data.model.QuizResult
import com.example.data.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CosmicAbyss
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MagentaAura
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun QuizScreen(
    quizState: com.example.ui.viewmodel.QuizUiState,
    quizResultsState: UiState<List<QuizResult>>,
    onSelectCategory: (QuizCategory) -> Unit,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRestartQuiz: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuizCategory.entries.forEach { category ->
                    val selected = quizState.selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        label = {
                            Text(
                                text = category.labelBn,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MagentaAura.copy(alpha = 0.22f),
                            selectedLabelColor = MagentaAura,
                            containerColor = MidnightNavy.copy(alpha = 0.6f),
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = GlassBorder,
                            selectedBorderColor = MagentaAura
                        )
                    )
                }
            }
        }

        if (quizState.isFinished) {
            item {
                val total = quizState.questions.size.coerceAtLeast(1)
                val accuracy = (quizState.score * 100) / total
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    borderColor = EmeraldMint.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.quiz_completed_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${quizState.score} / $total ($accuracy%)",
                            style = TextStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp,
                                color = CyanGlow
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "সর্বোচ্চ স্ট্রিক: ${quizState.bestStreak}টি টানা সঠিক উত্তর",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagentaAura
                        )

                        if (quizState.isSavingResult) {
                            Spacer(modifier = Modifier.height(12.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = CyanGlow,
                                strokeWidth = 2.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        GradientActionButton(
                            text = stringResource(R.string.quiz_play_again),
                            onClick = onRestartQuiz,
                            colors = listOf(EmeraldMint, ElectricBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_restart_button")
                        )
                    }
                }
            }
        } else {
            val question = quizState.currentQuestion
            if (question != null) {
                item {
                    val total = quizState.questions.size.coerceAtLeast(1)
                    val progress = (quizState.currentIndex + 1).toFloat() / total.toFloat()

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        borderColor = ElectricBlue.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "প্রশ্ন ${quizState.currentIndex + 1} / $total",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanGlow
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = EmeraldMint.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "স্কোর: ${quizState.score}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldMint,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AmberGold.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = AmberGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "${quizState.currentStreak}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberGold
                                            )
                                        }
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = CyanGlow,
                                trackColor = CosmicAbyss
                            )

                            Text(
                                text = question.questionBn,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                question.optionsBn.forEachIndexed { index, optionText ->
                                    val selectedIdx = quizState.selectedOptionIndex
                                    val hasAnswered = selectedIdx != null
                                    val isCorrectOption = index == question.correctIndex
                                    val isSelectedOption = index == selectedIdx

                                    val bgColor = when {
                                        hasAnswered && isCorrectOption -> EmeraldMint.copy(alpha = 0.25f)
                                        hasAnswered && isSelectedOption && !isCorrectOption -> CrimsonAlert.copy(alpha = 0.25f)
                                        else -> Color(0x14FFFFFF)
                                    }
                                    val borderColor = when {
                                        hasAnswered && isCorrectOption -> EmeraldMint
                                        hasAnswered && isSelectedOption && !isCorrectOption -> CrimsonAlert
                                        else -> GlassBorder
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(bgColor)
                                            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                                            .clickable(enabled = !hasAnswered) {
                                                onSelectOption(index)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 14.dp)
                                            .testTag("quiz_option_$index"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = optionText,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hasAnswered && isCorrectOption) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "সঠিক উত্তর",
                                                tint = EmeraldMint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else if (hasAnswered && isSelectedOption && !isCorrectOption) {
                                            Icon(
                                                imageVector = Icons.Filled.Cancel,
                                                contentDescription = "ভুল উত্তর",
                                                tint = CrimsonAlert,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = quizState.selectedOptionIndex != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = CosmicAbyss.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "ব্যাখ্যা: ${question.explanationBn}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }

                                    GradientActionButton(
                                        text = if (quizState.currentIndex + 1 < quizState.questions.size) {
                                            stringResource(R.string.quiz_next)
                                        } else {
                                            stringResource(R.string.quiz_finish)
                                        },
                                        onClick = onNextQuestion,
                                        colors = listOf(CyanGlow, ElectricBlue),
                                        contentColor = MidnightNavy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_next_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved Quiz History from Firestore
        if (quizResultsState is UiState.Success && quizResultsState.data.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "সাম্প্রতিক কুইজ রেকর্ড",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyanGlow
                    )
                    if (!quizState.isFinished) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onRestartQuiz)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay,
                                    contentDescription = "রিসেট",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "নতুন করে",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            items(items = quizResultsState.data.take(5), key = { it.id }) { result ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = result.categoryEnum().labelBn,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "সেরা স্ট্রিক: ${result.bestStreak}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = "${result.score} / ${result.totalQuestions}",
                            style = TextStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = EmeraldMint
                            )
                        )
                    }
                }
            }
        }
    }
}
