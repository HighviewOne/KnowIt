package com.knowit.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.knowit.R
import com.knowit.model.Difficulty
import com.knowit.model.QuestionType
import com.knowit.ui.theme.*
import com.knowit.viewmodel.AnswerStatus
import com.knowit.viewmodel.GameMode
import com.knowit.viewmodel.GameState
import kotlin.random.Random

data class ConfettiParticle(
    val x: Float,
    val y: Float,
    val color: Color,
    val rotation: Float,
    val width: Float,
    val height: Float,
    val speedY: Float,
    val speedX: Float
)

@Composable
fun GameScreen(
    state: GameState,
    onMultipleChoiceAnswer: (String) -> Unit,
    onTypeInTextChange: (String) -> Unit,
    onTypeInSubmit: () -> Unit,
    onFiftyFifty: () -> Unit,
    onNext: () -> Unit
) {
    val isDaily = state.mode == GameMode.DAILY
    val currentQuestion = state.questions.getOrNull(state.currentQuestionIndex) ?: return
    val questionNumber = state.currentQuestionIndex + 1
    val totalQuestions = state.questions.size

    // Animated score counter
    val animatedScore by animateIntAsState(
        targetValue = state.score,
        animationSpec = tween(600, easing = EaseOutCubic),
        label = "scoreAnim"
    )

    // Progress bar animation
    val progress = questionNumber.toFloat() / totalQuestions.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(500, easing = EaseOutCubic),
        label = "progressAnim"
    )

    val shakeAnim = remember { Animatable(0f) }

    // Green glow for correct
    val glowAlpha by animateFloatAsState(
        targetValue = if (state.answerStatus == AnswerStatus.CORRECT) 0.35f else 0f,
        animationSpec = tween(400),
        label = "glowAlpha"
    )

    // Confetti particles state
    var confettiParticles by remember { mutableStateOf<List<ConfettiParticle>>(emptyList()) }
    var confettiActive by remember { mutableStateOf(false) }
    val confettiDuration = 1500L
    val confettiColors = listOf(
        CorrectGreen, KnowItPrimary, StreakGold, WrongRedLight, KnowItSecondary
    )

    // Question whose answer already got its animation, so rotating the phone doesn't replay it.
    var animatedIndex by rememberSaveable { mutableIntStateOf(-1) }

    // Confetti for a right answer, a shake for a wrong one
    LaunchedEffect(state.answerStatus) {
        val alreadyShown = animatedIndex == state.currentQuestionIndex
        if (state.answerStatus != AnswerStatus.NONE) animatedIndex = state.currentQuestionIndex

        if (state.answerStatus == AnswerStatus.CORRECT && !alreadyShown) {
            confettiParticles = List(30) {
                ConfettiParticle(
                    x = Random.nextFloat(),
                    y = Random.nextFloat() * 0.3f,
                    color = confettiColors[Random.nextInt(confettiColors.size)],
                    rotation = Random.nextFloat() * 360f,
                    width = Random.nextFloat() * 12f + 6f,
                    height = Random.nextFloat() * 8f + 4f,
                    speedY = Random.nextFloat() * 0.0004f + 0.0002f,
                    speedX = (Random.nextFloat() - 0.5f) * 0.0002f
                )
            }
            confettiActive = true
        } else if (state.answerStatus == AnswerStatus.NONE) {
            confettiActive = false
            confettiParticles = emptyList()
        }

        if (state.answerStatus == AnswerStatus.WRONG && !alreadyShown) {
            repeat(4) {
                shakeAnim.animateTo(
                    targetValue = if (it % 2 == 0) 12f else -12f,
                    animationSpec = tween(80, easing = LinearEasing)
                )
            }
            shakeAnim.animateTo(0f, animationSpec = tween(80))
        } else {
            // Tapping Next mid-shake cancels the animation above, so put the card back.
            shakeAnim.snapTo(0f)
        }
    }

    // Animate confetti
    var confettiTime by remember { mutableStateOf(0f) }
    LaunchedEffect(confettiActive) {
        if (confettiActive) {
            // Frame times use the Choreographer clock, not wall-clock time, so the
            // start must come from the first frame rather than System.currentTimeMillis().
            val startMs = withFrameMillis { it }
            confettiTime = 0f
            while (confettiActive && confettiTime < confettiDuration) {
                withFrameMillis { frameTimeMs ->
                    confettiTime = (frameTimeMs - startMs).toFloat()
                }
            }
            confettiActive = false
        }
    }

    val categoryColor = currentQuestion.category.color

    Box(
        modifier = Modifier
            .fillMaxSize()
            .screenBackground()
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Question counter
                Text(
                    text = stringResource(R.string.game_progress, questionNumber, totalQuestions),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold
                )

                // Streak indicator
                if (state.streak >= 2) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🔥", fontSize = 20.sp)
                        Text(
                            text = stringResource(R.string.game_streak_badge, state.streak),
                            style = MaterialTheme.typography.titleMedium,
                            color = StreakGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Animated score
                Text(
                    text = stringResource(R.string.points, animatedScore),
                    style = MaterialTheme.typography.titleMedium,
                    color = KnowItSecondary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Category pill + progress bar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Wraps the daily number onto its own line when large text leaves no room for it
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currentQuestion.category.emoji,
                            fontSize = 14.sp
                        )
                        Text(
                            text = stringResource(currentQuestion.category.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = categoryColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isDaily) {
                            Text(
                                text = "· " + stringResource(
                                    when (currentQuestion.difficulty) {
                                        Difficulty.EASY -> R.string.difficulty_easy
                                        Difficulty.MEDIUM -> R.string.difficulty_medium
                                        Difficulty.HARD -> R.string.difficulty_hard
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                    if (isDaily) {
                        Text(
                            text = stringResource(R.string.game_daily_label, state.dailyNumber),
                            style = MaterialTheme.typography.labelLarge,
                            color = KnowItSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(categoryColor.copy(alpha = 0.7f), categoryColor)
                                )
                            )
                    )
                }
            }

            // Question card with shake + glow effects
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = shakeAnim.value }
            ) {
                // Green glow overlay
                if (glowAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        CorrectGreen.copy(alpha = glowAlpha),
                                        Color.Transparent
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = KnowItCard),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Question type badge
                        Surface(
                            color = categoryColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (currentQuestion.type == QuestionType.MULTIPLE_CHOICE)
                                        R.string.game_type_multiple_choice
                                    else
                                        R.string.game_type_type_in
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = categoryColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = currentQuestion.questionText,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            lineHeight = 28.sp
                        )
                    }
                }
            }

            // Answer section
            when (currentQuestion.type) {
                QuestionType.MULTIPLE_CHOICE -> {
                    MultipleChoiceSection(
                        options = state.shuffledOptions,
                        correctAnswer = currentQuestion.correctAnswer,
                        selectedOption = state.selectedOption,
                        answerStatus = state.answerStatus,
                        hiddenOptions = state.hiddenOptions,
                        onOptionSelected = onMultipleChoiceAnswer
                    )
                    if (isDaily && state.fiftyFiftyAvailable && state.answerStatus == AnswerStatus.NONE) {
                        val fiftyDescription = stringResource(R.string.game_fifty_fifty_description)
                        OutlinedButton(
                            onClick = onFiftyFifty,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .semantics { contentDescription = fiftyDescription },
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, StreakGold)
                        ) {
                            Text(
                                text = stringResource(R.string.game_fifty_fifty),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StreakGold
                            )
                        }
                    }
                }
                QuestionType.TYPE_IN -> {
                    TypeInSection(
                        text = state.typeInText,
                        onTextChange = onTypeInTextChange,
                        onSubmit = onTypeInSubmit,
                        isSubmitted = state.answerStatus != AnswerStatus.NONE
                    )
                }
            }

            // Feedback row
            if (state.answerStatus != AnswerStatus.NONE) {
                FeedbackRow(
                    answerStatus = state.answerStatus,
                    correctAnswer = currentQuestion.correctAnswer,
                    pointsAwarded = state.lastPointsAwarded,
                    streak = state.streak,
                    onNext = onNext
                )
            }
        }

        // Confetti overlay
        if (confettiActive && confettiParticles.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val elapsedFraction = (confettiTime / confettiDuration).coerceIn(0f, 1f)
                confettiParticles.forEach { particle ->
                    val currentY = particle.y + particle.speedY * confettiTime
                    val currentX = particle.x + particle.speedX * confettiTime
                    val alpha = (1f - elapsedFraction * 1.2f).coerceIn(0f, 1f)

                    if (alpha > 0f) {
                        val screenX = currentX * size.width
                        val screenY = currentY * size.height
                        rotate(
                            degrees = particle.rotation + elapsedFraction * 180f,
                            pivot = Offset(screenX, screenY)
                        ) {
                            drawRect(
                                color = particle.color.copy(alpha = alpha),
                                topLeft = Offset(
                                    screenX - particle.width / 2,
                                    screenY - particle.height / 2
                                ),
                                size = androidx.compose.ui.geometry.Size(
                                    particle.width,
                                    particle.height
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultipleChoiceSection(
    options: List<String>,
    correctAnswer: String,
    selectedOption: String?,
    answerStatus: AnswerStatus,
    hiddenOptions: Set<String>,
    onOptionSelected: (String) -> Unit
) {
    val revealed = answerStatus != AnswerStatus.NONE
    val correctDescription = stringResource(R.string.game_option_correct)
    val wrongDescription = stringResource(R.string.game_option_wrong)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 2×2 grid
        val chunked = options.chunked(2)
        chunked.forEach { rowOptions ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                // Buttons grow with long text at large font sizes; a row's buttons stay the same height.
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            ) {
                rowOptions.forEach { option ->
                    val isCorrect = option == correctAnswer
                    val isSelected = option == selectedOption
                    val isHidden = option in hiddenOptions && !(revealed && isCorrect)

                    val containerColor by animateColorAsState(
                        targetValue = when {
                            isHidden -> KnowItCard.copy(alpha = 0.3f)
                            !revealed -> KnowItCard
                            isCorrect -> CorrectGreen.copy(alpha = 0.25f)
                            isSelected && !isCorrect -> WrongRed.copy(alpha = 0.25f)
                            else -> KnowItCard.copy(alpha = 0.5f)
                        },
                        animationSpec = tween(300),
                        label = "optionBg_$option"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            isHidden -> Color.White.copy(alpha = 0.05f)
                            !revealed -> Color.White.copy(alpha = 0.15f)
                            isCorrect -> CorrectGreen
                            isSelected && !isCorrect -> WrongRed
                            else -> Color.White.copy(alpha = 0.08f)
                        },
                        animationSpec = tween(300),
                        label = "optionBorder_$option"
                    )
                    val textColor by animateColorAsState(
                        targetValue = when {
                            isHidden -> Color.White.copy(alpha = 0.15f)
                            !revealed -> Color.White
                            isCorrect -> CorrectGreenLight
                            isSelected && !isCorrect -> WrongRedLight
                            else -> Color.White.copy(alpha = 0.4f)
                        },
                        animationSpec = tween(300),
                        label = "optionText_$option"
                    )

                    Button(
                        onClick = { if (!revealed && !isHidden) onOptionSelected(option) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 72.dp)
                            .semantics {
                                if (revealed && isCorrect) stateDescription = correctDescription
                                else if (revealed && isSelected) stateDescription = wrongDescription
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = containerColor,
                            disabledContainerColor = containerColor
                        ),
                        enabled = !revealed && !isHidden,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (revealed && (isCorrect || isSelected)) 2.dp else 1.dp,
                            color = borderColor
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Text(
                            // A mark as well as a color, for players who can't tell the colors apart
                            text = when {
                                revealed && isCorrect -> "✓ $option"
                                revealed && isSelected -> "✗ $option"
                                else -> option
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
                // Fill empty slot if odd number
                if (rowOptions.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TypeInSection(
    text: String,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    isSubmitted: Boolean
) {
    // Hide the keyboard on submit, or it can cover the result and the Next button.
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        if (!isSubmitted && text.isNotBlank()) {
            keyboard?.hide()
            onSubmit()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { if (!isSubmitted) onTextChange(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.game_answer_label)) },
            readOnly = isSubmitted,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = KnowItPrimary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                focusedLabelColor = KnowItSecondary,
                unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = KnowItSecondary,
                disabledTextColor = Color.White.copy(alpha = 0.6f)
            ),
            shape = RoundedCornerShape(14.dp)
        )

        if (!isSubmitted) {
            Button(
                onClick = submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KnowItPrimary),
                enabled = text.isNotBlank()
            ) {
                Text(
                    text = stringResource(R.string.game_submit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun FeedbackRow(
    answerStatus: AnswerStatus,
    correctAnswer: String,
    pointsAwarded: Int,
    streak: Int,
    onNext: () -> Unit
) {
    val isCorrect = answerStatus == AnswerStatus.CORRECT
    val isClose = answerStatus == AnswerStatus.CLOSE

    Card(
        colors = CardDefaults.cardColors(
            containerColor = when {
                isCorrect -> CorrectGreen.copy(alpha = 0.15f)
                isClose -> StreakGold.copy(alpha = 0.15f)
                else -> WrongRed.copy(alpha = 0.15f)
            }
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            ) {
                if (isCorrect) {
                    Text(
                        text = stringResource(
                            if (streak >= 2) R.string.game_points_awarded_streak else R.string.game_points_awarded,
                            pointsAwarded
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = CorrectGreenLight,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (streak >= 2) {
                        Text(
                            text = stringResource(R.string.game_streak, streak),
                            style = MaterialTheme.typography.bodyMedium,
                            color = StreakGold
                        )
                    }
                } else {
                    Text(
                        text = if (isClose) stringResource(R.string.game_close, pointsAwarded)
                        else stringResource(R.string.game_wrong),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isClose) StreakGold else WrongRedLight,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = stringResource(R.string.game_correct_answer, correctAnswer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Button(
                onClick = onNext,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCorrect) CorrectGreen else NeutralGray
                )
            ) {
                Text(
                    text = stringResource(R.string.game_next),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    // White on this green is too faint (2.5:1)
                    color = if (isCorrect) KnowItBackground else Color.White
                )
            }
        }
    }
}
