package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Participant
import com.example.domain.DigitalConsentEvaluator
import com.example.domain.DigitalMediaRequirement
import com.example.R
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.SoundHook
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SoftText
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Computes the normalized spin angle [0f, 360f) so that slice [winnerIndex] lands centered
 * directly beneath the single top-center pointer (270 degrees in Canvas coordinates).
 */
fun computeTopPointerSpinAngleNorm(winnerIndex: Int, participantCount: Int): Float {
    val safeCount = participantCount.coerceAtLeast(1)
    val safeIdx = ((winnerIndex % safeCount) + safeCount) % safeCount
    val sliceDegrees = 360f / safeCount
    return ((270f - (safeIdx + 0.5f) * sliceDegrees) % 360f + 360f) % 360f
}

/**
 * Resolves which participant slice currently sits directly under the single top-center
 * pointer (270 degrees in Canvas coordinates) for a given [spinAngle].
 */
fun resolveTopPointerWinnerIndex(spinAngle: Float, participantCount: Int): Int {
    val safeCount = participantCount.coerceAtLeast(1)
    val sliceDegrees = 360f / safeCount
    val rawNormalized = (270f - spinAngle) % 360f
    val posNormalized = if (rawNormalized < 0f) rawNormalized + 360f else rawNormalized
    return ((posNormalized / sliceDegrees).toInt()) % safeCount
}

/**
 * Selects ONLY the next active player for the single-pointer roulette.
 * - Avoids repeating [lastSelectedPlayerId] whenever there are 2+ participants.
 * - Weights selection inversely by [participationMap] so every participant plays fairly.
 */
fun selectNextActivePlayer(
    participants: List<Participant>,
    lastSelectedPlayerId: String?,
    participationMap: Map<String, Int>,
    random: Random = Random.Default
): Participant {
    if (participants.isEmpty()) {
        return Participant("1", "Jogador 1", "#FF4081")
    }
    if (participants.size == 1) {
        return participants.first()
    }

    val candidates = participants.filter { it.id != lastSelectedPlayerId }
        .ifEmpty { participants }

    val scored = candidates.map { participant ->
        val count = participationMap[participant.id] ?: 0
        val weight = 1.0 / (count * 2.0 + 1.0)
        participant to weight
    }

    val totalWeight = scored.sumOf { it.second }
    var roll = random.nextDouble() * totalWeight
    for ((participant, weight) in scored) {
        roll -= weight
        if (roll <= 0.0) return participant
    }
    return scored.last().first
}

/**
 * Dynamically selects an eligible target participant AFTER the active player chooses Truth/Dare/Chaos.
 * - Never returns [activePlayer].
 * - In 2-player sessions, returns the other participant directly.
 * - In 3+ player groups, applies anti-repetition ([lastTargetPlayerId]), fair target rotation
 *   ([targetParticipationMap]), and prioritizes bilateral physical (in-person) or digital (remote)
 *   consent compatibility when [playerConfigs] are available.
 */
fun selectDynamicTargetPlayer(
    activePlayer: Participant,
    participants: List<Participant>,
    lastTargetPlayerId: String?,
    targetParticipationMap: Map<String, Int>,
    playerConfigs: List<PlayerConfig> = emptyList(),
    isRemoteSession: Boolean = false,
    random: Random = Random.Default
): Participant? {
    val others = participants.filter { it.id != activePlayer.id }
    if (others.isEmpty()) return null
    if (others.size == 1) return others.first()

    val configById = playerConfigs.associateBy { it.id }
    val activeConfig = configById[activePlayer.id]

    fun isTargetConsentCompatible(candidate: Participant): Boolean {
        if (activeConfig == null) return true
        val targetConfig = configById[candidate.id] ?: return true
        return if (isRemoteSession) {
            DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
                actor = activeConfig.digitalPreferences,
                target = targetConfig.digitalPreferences,
                mediaRequirement = DigitalMediaRequirement.TEXT,
                isVirtualAdultCard = false
            ) || DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
                actor = activeConfig.digitalPreferences,
                target = targetConfig.digitalPreferences,
                mediaRequirement = DigitalMediaRequirement.NONE,
                isVirtualAdultCard = false
            )
        } else {
            ContentDirectorAI.InteractionConsentEvaluator.evaluateBilateralPhysicalConsent(
                activeConfig,
                targetConfig
            )
        }
    }

    // Tier 1: anti-repetition (avoid targeting the exact same person twice in a row)
    var candidates = others.filter { it.id != lastTargetPlayerId }.ifEmpty { others }

    // Prioritize mutually compatible consent pairs when available, without ever deadlocking
    if (activeConfig != null && !isRemoteSession) {
        val compatible = candidates.filter { isTargetConsentCompatible(it) }
        if (compatible.isNotEmpty()) {
            candidates = compatible
        } else {
            val anyCompatible = others.filter { isTargetConsentCompatible(it) }
            if (anyCompatible.isNotEmpty()) {
                candidates = anyCompatible
            }
        }
    }

    val scored = candidates.map { candidate ->
        val count = targetParticipationMap[candidate.id] ?: 0
        val weight = 1.0 / (count * 2.0 + 1.0)
        candidate to weight
    }

    val totalWeight = scored.sumOf { it.second }
    var roll = random.nextDouble() * totalWeight
    for ((candidate, weight) in scored) {
        roll -= weight
        if (roll <= 0.0) return candidate
    }
    return scored.last().first
}

/**
 * Determines whether a generated Truth/Dare card payload actually addresses the candidate target
 * participant (preventing ghost targets or target shuffles on solo cards).
 */
fun cardPayloadInvolvesTarget(
    payload: ContentDirectorAI.SelectedCardPayload,
    candidateTarget: Participant?
): Boolean {
    if (candidateTarget == null) return false
    if (!payload.targetReferencedInTemplate) return false
    val nickname = candidateTarget.nickname.trim()
    if (nickname.isBlank()) return false
    return payload.cardText.contains(nickname, ignoreCase = true)
}

/**
 * Determines whether a Chaos event explicitly involves a specific pair target rather than
 * a solo or full-table rule.
 */
fun chaosEventInvolvesTarget(event: ChaosEvent): Boolean {
    return event.multiPlayerCount == 2 ||
        event.description.contains("alvo da rodada", ignoreCase = true) ||
        ContentDirectorAI.templateTargetsSecondPlayer(event.description)
}

/**
 * Single source of truth controlling when the ~1.5s name-shuffling suspense reveal runs:
 * - ONLY when the card actually involves another person ([cardInvolvesTarget] == true)
 * - ONLY when a concrete [targetPlayer] was resolved
 * - NEVER in Couple mode ([isCoupleMode] == true) or 2-player matches ([participantCount] <= 2)
 */
fun shouldRunTargetShuffleReveal(
    cardInvolvesTarget: Boolean,
    targetPlayer: Participant?,
    participantCount: Int,
    isCoupleMode: Boolean
): Boolean {
    if (!cardInvolvesTarget || targetPlayer == null) return false
    if (isCoupleMode || participantCount <= 2) return false
    return true
}

/**
 * Builds the decelerating slot step delays totaling ~1500ms:
 * ~1100ms of accelerating-to-decelerating name ticks followed by a ~400ms golden lock-in hold.
 */
internal fun buildTargetShuffleTickDelays(totalDurationMs: Long = 1500L): List<Long> {
    val safeTotal = totalDurationMs.coerceAtLeast(300L)
    val baseTicks = listOf(55L, 60L, 65L, 75L, 85L, 100L, 120L, 145L, 175L, 220L) // sums to 1100ms
    val holdMs = (safeTotal * 0.27f).toLong().coerceAtLeast(120L)
    val spinBudget = (safeTotal - holdMs).coerceAtLeast(180L)
    val baseSum = baseTicks.sum().toFloat()
    return baseTicks.map { ((it / baseSum) * spinBudget).toLong().coerceAtLeast(25L) }
}

/**
 * Short (~1.5s) casino-style slot/name-shuffling suspense card that reveals who the active
 * player's targeted Truth/Dare/Chaos card is directed to before unveiling the card text.
 *
 * Shared by both the Host table and Android Guests in Online/LAN rooms.
 */
@Composable
fun TargetShuffleRevealCard(
    revealKey: String,
    activePlayerName: String,
    candidates: List<Participant>,
    selectedTarget: Participant,
    actionLabel: String,
    themeColor: Color,
    onRevealComplete: () -> Unit,
    totalDurationMs: Long = 1500L,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = LocalHapticFeedback.current
    val pool = remember(candidates, selectedTarget.id) {
        val unique = candidates
            .filter { it.nickname.isNotBlank() }
            .distinctBy { it.id }
            .toMutableList()
        if (unique.none { it.id == selectedTarget.id }) {
            unique.add(selectedTarget)
        }
        unique.ifEmpty { listOf(selectedTarget) }
    }

    var currentDisplayIndex by remember(revealKey) { mutableIntStateOf(0) }
    var isLocked by remember(revealKey) { mutableStateOf(false) }
    var hasCompleted by remember(revealKey) { mutableStateOf(false) }

    val displayedParticipant = if (isLocked) {
        selectedTarget
    } else {
        pool[currentDisplayIndex % pool.size]
    }

    val lockScale by animateFloatAsState(
        targetValue = if (isLocked) 1.06f else 0.98f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "targetLockScale"
    )

    LaunchedEffect(revealKey, selectedTarget.id) {
        isLocked = false
        hasCompleted = false
        val tickDelays = buildTargetShuffleTickDelays(totalDurationMs)
        val holdMs = (totalDurationMs - tickDelays.sum()).coerceAtLeast(250L)

        // Start from a non-target index when multiple candidates exist so the reveal feels dynamic
        val startOffset = pool.indexOfFirst { it.id != selectedTarget.id }.coerceAtLeast(0)
        currentDisplayIndex = startOffset

        SoundHook.WheelStart.trigger()
        for (step in tickDelays.indices) {
            delay(tickDelays[step])
            if (hasCompleted) return@LaunchedEffect
            currentDisplayIndex = (currentDisplayIndex + 1) % pool.size
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }

        if (hasCompleted) return@LaunchedEffect
        isLocked = true
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        SoundHook.PlayerSelected.trigger()

        delay(holdMs)
        if (!hasCompleted) {
            hasCompleted = true
            onRevealComplete()
        }
    }

    val borderColor = if (isLocked) GoldAccent else themeColor.copy(alpha = 0.75f)
    val accentColor = if (isLocked) GoldAccent else displayedParticipant.avatarColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp, horizontal = 8.dp)
            .testTag("target_shuffle_card")
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = (if (isLocked) GoldAccent else themeColor).copy(alpha = 0.18f),
            border = BorderStroke(1.2.dp, borderColor)
        ) {
            Text(
                text = if (isLocked) {
                    "🎯 ${stringResource(R.string.target_shuffle_locked_header)}"
                } else {
                    "🎲 ${stringResource(R.string.target_shuffle_header)}"
                },
                color = if (isLocked) GoldAccent else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.8.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        Text(
            text = stringResource(
                R.string.target_shuffle_subtitle_format,
                activePlayerName,
                actionLabel
            ),
            color = SoftText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1A102E),
            border = BorderStroke(if (isLocked) 2.5.dp else 1.5.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp)
                .graphicsLayer {
                    scaleX = lockScale
                    scaleY = lockScale
                }
                .clickable {
                    if (!hasCompleted) {
                        hasCompleted = true
                        isLocked = true
                        onRevealComplete()
                    }
                }
                .testTag("target_shuffle_slot_surface")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isLocked) 0.28f else 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = displayedParticipant,
                    transitionSpec = {
                        (slideInVertically(animationSpec = tween(75)) { it / 2 } + fadeIn(tween(75)))
                            .togetherWith(
                                slideOutVertically(animationSpec = tween(75)) { -it / 2 } + fadeOut(tween(75))
                            )
                    },
                    label = "targetNameSlot"
                ) { participant ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(participant.avatarColor.copy(alpha = 0.22f))
                                .border(2.dp, if (isLocked) GoldAccent else participant.avatarColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = participant.nickname.take(1).uppercase(),
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = participant.nickname.uppercase(),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Black,
                                color = if (isLocked) GoldAccent else Color.White,
                                letterSpacing = 1.2.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag(
                                if (isLocked) "target_shuffle_locked_name" else "target_shuffle_rolling_name"
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.target_shuffle_skip_hint),
            color = SoftText.copy(alpha = 0.72f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Compact badge displayed on the active card ONLY when the card actually targets another player.
 */
@Composable
fun ResolvedTargetBadge(
    targetName: String,
    modifier: Modifier = Modifier
) {
    if (targetName.isBlank()) return
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF2E1C0C),
        border = BorderStroke(1.2.dp, GoldAccent),
        modifier = modifier.testTag("resolved_target_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.target_card_badge_format, targetName),
                color = GoldAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        }
    }
}
