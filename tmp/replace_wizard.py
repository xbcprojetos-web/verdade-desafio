import sys

filepath = 'app/src/main/java/com/example/ui/screens/PerguntasScreen.kt'

with open(filepath, 'r') as f:
    lines = f.readlines()

# Verify correct boundaries
assert lines[3050].strip().startswith("AnimatedContent("), f"Expected AnimatedContent at 3050, got: {lines[3050]}"
assert lines[4250].strip() == "}", f"Expected closing brace at 4250, got: {lines[4250]}"

replacement_code = """                                AnimatedContent(
                                    targetState = configStep,
                                    transitionSpec = {
                                        if (targetState > initialState) {
                                            (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                                                slideOutHorizontally { width -> -width } + fadeOut()
                                            )
                                        } else {
                                            (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                                                slideOutHorizontally { width -> width } + fadeOut()
                                            )
                                        }.using(
                                            SizeTransform(clip = false)
                                        )
                                    },
                                    label = "StepAnimation"
                                ) { currentStep ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        when (currentStep) {
                                            1 -> StepQuemVaiJogar(
                                                configQuemVaiJogar = configQuemVaiJogar,
                                                onConfigQuemVaiJogarChanged = { configQuemVaiJogar = it },
                                                onConfigPlayerCountChanged = { configPlayerCount = it },
                                                onSelectedGameplayModeChanged = { selectedGameplayMode = it }
                                            )
                                            2 -> StepClimaDaNoite(
                                                configClimaDaNoite = configClimaDaNoite,
                                                onConfigClimaDaNoiteChanged = { configClimaDaNoite = it },
                                                onSelectedSessionProfileChanged = { selectedSessionProfile = it }
                                            )
                                            3 -> StepIntensidade(
                                                selectedBaseIntensity = selectedBaseIntensity,
                                                onSelectedBaseIntensityChanged = { selectedBaseIntensity = it }
                                            )
                                            4 -> StepEscolhaExperiencia(
                                                selectedContentPacks = selectedContentPacks,
                                                configQuemVaiJogar = configQuemVaiJogar,
                                                configClimaDaNoite = configClimaDaNoite
                                            )
                                            5 -> StepConsentimentos(
                                                selectedContentPacks = selectedContentPacks,
                                                acceptedConsents = acceptedConsents
                                            )
                                            6 -> StepResumoSessao(
                                                configQuemVaiJogar = configQuemVaiJogar,
                                                configClimaDaNoite = configClimaDaNoite,
                                                selectedBaseIntensity = selectedBaseIntensity,
                                                selectedContentPacks = selectedContentPacks,
                                                acceptedConsents = acceptedConsents,
                                                configPlayers = configPlayers,
                                                configStartingPlayerId = configStartingPlayerId,
                                                onConfigStartingPlayerIdChanged = { configStartingPlayerId = it },
                                                penaltiesEnabled = penaltiesEnabled,
                                                onPenaltiesEnabledChanged = { penaltiesEnabled = it },
                                                rewardsEnabled = rewardsEnabled,
                                                onRewardsEnabledChanged = { rewardsEnabled = it },
                                                onStartGame = {
                                                    val sessionConfig = GameSessionConfig(
                                                        players = configPlayers.toList(),
                                                        playerOrder = configPlayers.map { it.id },
                                                        whoStarts = configStartingPlayerId.ifEmpty { configPlayers.firstOrNull()?.id ?: "" },
                                                        rounds = matchRoundsLimit,
                                                        timeLimitSeconds = matchTimeLimitSeconds,
                                                        penaltiesEnabled = penaltiesEnabled,
                                                        rewardsEnabled = rewardsEnabled,
                                                        gameplayMode = selectedGameplayMode,
                                                        sessionProfile = selectedSessionProfile,
                                                        baseIntensity = selectedBaseIntensity,
                                                        activePackIds = selectedContentPacks.toList()
                                                    )
                                                    val newSession = GameSession(
                                                        gameId = plugin.identity.id,
                                                        config = sessionConfig,
                                                        currentRound = 1,
                                                        activeTurnIndex = configPlayers.indexOfFirst { it.id == configStartingPlayerId }.coerceAtLeast(0)
                                                    )
                                                    activeGameSession = newSession
                                                    com.example.ui.gameengine.SessionConstitution.activeSession = newSession
                                                    com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(selectedContentPacks.toList())
                                                    com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(selectedBaseIntensity.toFloat())
                                                    com.example.ui.gameengine.ContentDirectorAI.resetDirector()
                                                    sessionStartTime = System.currentTimeMillis()
                                                    earnedXpInSession = 0
                                                    activeEngineScreen = "gameplay"
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // STICKY BOTTOM BUTTONS FOR WIZARD NAVIGATION (ONLY SHOWN STEPS 1 to 5)
                            if (configStep in 1..5) {
                                val bottomBgColor = Color(0xFF0A0813)
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, bottomBgColor.copy(0.95f))
                                            )
                                        )
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (configStep > 1) {
                                        Button(
                                            onClick = { configStep-- },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.04f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .padding(end = 8.dp)
                                        ) {
                                            Text("Voltar", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }

                                    Button(
                                        onClick = { configStep++ },
                                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1.5f)
                                            .height(48.dp)
                                            .padding(start = 8.dp)
                                    ) {
                                        Text("Avançar 🌌", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
"""

# Convert replacement block to lines with correct line breaks
replacement_lines = [line + '\\n' for line in replacement_code.split('\\n')]

# Perform replacement
new_lines = lines[:3050] + replacement_lines + lines[4251:]

with open(filepath, 'w') as f:
    f.writelines(new_lines)

print("Wizard replacement successfully completed!")
