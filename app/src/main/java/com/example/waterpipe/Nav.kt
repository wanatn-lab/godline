package com.example.waterpipe

import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.MonsterKind
import com.example.waterpipe.ui.art.chooseRoundMonster
import com.example.waterpipe.ui.art.drawMonster
import com.example.waterpipe.ui.art.drawBuilding
import com.example.waterpipe.ui.art.drawPerson
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.screens.TraceCompleteScreen
import com.example.waterpipe.ui.screens.TraceHowToScreen
import com.example.waterpipe.ui.screens.TraceLevelsScreen
import com.example.waterpipe.ui.screens.TracePlayScreen
import com.example.waterpipe.ui.screens.WordLevelsScreen
import com.example.waterpipe.ui.screens.FruitRevealScreen
import com.example.waterpipe.ui.screens.RoundEndScreen
import com.example.waterpipe.ui.screens.NumberLevelsScreen
import com.example.waterpipe.ui.screens.NumberCompleteScreen
import com.example.waterpipe.ui.screens.RailGameScreen
import com.example.waterpipe.domain.tracing.Numbers
import com.example.waterpipe.domain.tracing.WordBank
import com.example.waterpipe.ui.theme.C

@Composable
fun AppNav(vm: AppViewModel) {
    com.example.waterpipe.ui.art.ProvideMonsterSprite()
    com.example.waterpipe.ui.art.ProvideSprites()
    com.example.waterpipe.ui.art.ProvideHeroSprites()
    val nav = rememberNavController()
    val progress by vm.progress.collectAsState()
    val tracing by vm.tracing.collectAsState()
    val words by vm.words.collectAsState()
    val numbers by vm.numbers.collectAsState()
    NavHost(navController = nav, startDestination = "pick") {
        composable("pick") {
            DesignBox {
                Text("God Line", color = C.TextBrown, fontSize = 80.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.at(240, 90, 800, 120))
                com.example.waterpipe.ui.components.ChunkyButton("ฝึกเขียน  ABC", { nav.navigate("home") }, 560f, 120f,
                    com.example.waterpipe.ui.components.Tone.Primary, Modifier.at(360, 215, 560, 118), fontSize = 44)
                com.example.waterpipe.ui.components.ChunkyButton("ไทย  ก–ฮ", { nav.navigate("thai") }, 560f, 110f,
                    com.example.waterpipe.ui.components.Tone.Primary, Modifier.at(360, 340, 560, 118), fontSize = 44)
                com.example.waterpipe.ui.components.ChunkyButton("ฝึกเขียนเลข  1–20", { nav.navigate("rail") }, 560f, 110f,
                    com.example.waterpipe.ui.components.Tone.Primary, Modifier.at(360, 465, 560, 118), fontSize = 44)
                com.example.waterpipe.ui.components.ChunkyButton("ประลองไคจู  A–Z", { nav.navigate("battle") }, 560f, 110f,
                    com.example.waterpipe.ui.components.Tone.Success, Modifier.at(360, 590, 560, 118), fontSize = 44)
            }
        }
        composable("rail") {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            var thaiOk by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
            androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                vm.voice.refresh(); thaiOk = vm.voice.thReady
                onPauseOrDispose { }
            }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                repeat(5) { kotlinx.coroutines.delay(500); vm.voice.refresh(); thaiOk = vm.voice.thReady }
            }
            androidx.compose.runtime.DisposableEffect(Unit) {
                vm.music.setEnabled(false)
                onDispose { vm.voice.stop(); vm.music.setEnabled(vm.progress.value.music) }
            }
            RailGameScreen(difficulty = tracing.difficulty, voiceOn = progress.voice, effectsOn = progress.sfx, voiceAvailable = thaiOk,
                speakTwice = { vm.voice.speakThaiTwice(it) }, speechPlaying = { vm.voice.isSpeaking() }, stopSpeech = { vm.voice.stop() },
                toggleVoice = { vm.setVoice(!progress.voice); if (progress.voice) vm.voice.stop(); vm.music.setEnabled(false) },
                toggleEffects = { val next = !progress.sfx; vm.setSfx(next); vm.music.setEnabled(false)
                    if (next) vm.sfx.play(com.example.waterpipe.audio.SfxKind.Bloom, 0.7f) else vm.sfx.stopAll() },
                playSfx = { vm.sfx.play(it, 0.7f) }, stopEffects = { vm.sfx.stopAll() }, onCompleteNumber = vm::completeNumber,
                onBack = { nav.popBackStack() }, onChooseNumber = { nav.navigate("numbers") },
                onVoiceSettings = {
                    try { ctx.startActivity(android.content.Intent("com.android.settings.TTS_SETTINGS").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (_: Throwable) { try { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) { } }
                })
        }
        composable("battle") {
            androidx.compose.runtime.DisposableEffect(Unit) {
                vm.music.setEnabled(false)
                onDispose { vm.voice.stop(); vm.music.setEnabled(vm.progress.value.music) }
            }
            com.example.waterpipe.ui.screens.BattleGameScreen(difficulty = tracing.difficulty, voiceOn = progress.voice, effectsOn = progress.sfx,
                speak = { vm.voice.speakEnglish(it) },
                toggleVoice = { vm.setVoice(!progress.voice); if (progress.voice) vm.voice.stop(); vm.music.setEnabled(false) },
                toggleEffects = { val next = !progress.sfx; vm.setSfx(next); vm.music.setEnabled(false)
                    if (next) vm.sfx.play(com.example.waterpipe.audio.SfxKind.Bloom, 0.5f) else vm.sfx.stopAll() },
                playSfx = { vm.sfx.play(it, 0.5f) }, stopEffects = { vm.sfx.stopAll() },
                onBack = { nav.popBackStack() })
        }
        composable("numbers") {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            var thaiOk by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
            androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                vm.voice.refresh(); thaiOk = vm.voice.thReady
                onPauseOrDispose { }
            }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                repeat(5) {
                    kotlinx.coroutines.delay(500)
                    vm.voice.refresh()
                    thaiOk = vm.voice.thReady
                }
            }
            NumberLevelsScreen(numbers, thaiOk, onVoiceSettings = {
                try { ctx.startActivity(android.content.Intent("com.android.settings.TTS_SETTINGS").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (_: Throwable) { try { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) { } }
            }, onBack = { nav.popBackStack() }, onPlay = { nav.navigate("numberplay/$it") })
        }
        composable("numberplay/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
            val id = (entry.arguments?.getInt("id") ?: 1).coerceIn(1, Numbers.COUNT)
            val lead = rememberSaveable(id) { chooseRoundMonster().name }
            androidx.compose.runtime.DisposableEffect(Unit) {
                vm.music.setEnabled(false)
                onDispose {
                    vm.voice.stop()
                    vm.music.setEnabled(vm.progress.value.music)
                }
            }
            TracePlayScreen(letter = Numbers.byNumber(id), alreadyDone = id in numbers.completed, difficulty = tracing.difficulty,
                soundOn = progress.voice, onToggleSound = { vm.setVoice(!progress.voice); vm.music.setEnabled(false) },
                onBack = { vm.voice.stop(); nav.popBackStack() }, onWon = {
                    vm.completeNumber(id)
                    nav.navigate("numbercomplete/$id") { popUpTo("numberplay/{id}") { inclusive = true } }
                }, playSfx = { vm.sfx.play(it) }, speak = { vm.voice.speak(it) },
                form = MonsterKind.valueOf(lead), gentle = true)
        }
        composable("numbercomplete/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
            val id = (entry.arguments?.getInt("id") ?: 1).coerceIn(1, Numbers.COUNT)
            NumberCompleteScreen(id,
                onReplay = { nav.navigate("numberplay/$id") { popUpTo("numbercomplete/{id}") { inclusive = true } } },
                onNext = { nav.navigate("numberplay/${id + 1}") { popUpTo("numbercomplete/{id}") { inclusive = true } } },
                onLevels = { nav.popBackStack("numbers", inclusive = false) })
        }
        composable("thai") {
            // Thai mode: no game music/effects while the voice reads the letter name; restored on leaving (not saved).
            androidx.compose.runtime.DisposableEffect(Unit) {
                vm.music.setEnabled(false); vm.sfx.enabled = false; vm.voice.enabled = true
                onDispose {
                    val p = vm.progress.value
                    vm.music.setEnabled(p.music); vm.sfx.enabled = p.sfx; vm.voice.enabled = p.voice
                }
            }
            val ctx = androidx.compose.ui.platform.LocalContext.current
            var thaiOk by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
            androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                vm.voice.refresh(); thaiOk = vm.voice.thReady
                onPauseOrDispose { }
            }
            androidx.compose.foundation.layout.Box {
                com.example.waterpipe.ui.screens.ThaiGameScreen(speak = { vm.voice.speak(it) })
                if (!thaiOk) DesignBox {
                    Text("เครื่องนี้ยังไม่มีเสียงอ่านภาษาไทย", color = C.TextBrown, fontSize = 26.sp,
                        modifier = Modifier.at(40, 20, 640, 40))
                    ChunkyButton("ติดตั้งเสียงไทย", {
                        try { ctx.startActivity(android.content.Intent("com.android.settings.TTS_SETTINGS").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        catch (_: Throwable) { try { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) { } }
                    }, 260f, 70f, Tone.Primary, Modifier.at(40, 64, 260, 70), fontSize = 28)
                }
            }
        }
        composable("home") {
            DesignBox {
                Text(stringResource(R.string.app_name), color = C.TextBrown, fontSize = 70.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(240, 80, 800, 110))
                Text(stringResource(R.string.trace_title), color = C.Ink, fontSize = 40.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.at(340, 200, 600, 70))
                StarChip(tracing.stars, stringResource(R.string.trace_stars_total_desc, tracing.stars), Modifier.at(48, 40, 188, 88), total = 52)
                RoundIconButton(if (progress.music || progress.sfx) IconKind.SoundOn else IconKind.SoundOff,
                    stringResource(R.string.sound_toggle), vm::toggleSound, Modifier.at(1136, 40, 96, 104))
                ChunkyButton(stringResource(R.string.play), {
                    nav.navigate(if (tracing.seenTutorial) "levels" else "howto")
                }, 400f, 132f, Tone.Primary, Modifier.at(440, 320, 400, 140), fontSize = 56)
                ChunkyButton(stringResource(R.string.word_title), { nav.navigate("words") }, 400f, 112f, Tone.Secondary, Modifier.at(440, 478, 400, 120), fontSize = 40)
                Canvas(Modifier.at(300, 610, 680, 180)) {
                    scale(density, Offset.Zero) {
                        drawMonster(Offset(160f, 170f), 130f)
                        drawBuilding(Offset(560f, 170f), 110f, 150f, 0f, 0f)
                    }
                }
            }
        }
        composable("levels") {
            TraceLevelsScreen(tracing, onBack = { nav.popBackStack() },
                onPlay = { nav.navigate("play/$it") }, onHowTo = { nav.navigate("howto") },
                onDifficulty = vm::setTraceDifficulty)
        }
        composable("words") {
            WordLevelsScreen(words, tracing.difficulty, onBack = { nav.popBackStack() },
                onPlay = { vm.endRound(); nav.navigate("wordplay/$it") }, onDifficulty = vm::setTraceDifficulty,
                onRound = { theme -> nav.navigate("wordplay/${vm.startRound(theme)}") })
        }
        composable("wordplay/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
            val id = (entry.arguments?.getInt("id") ?: 1).coerceIn(1, WordBank.count)
            val lead = rememberSaveable(id) { chooseRoundMonster().name }
            TracePlayScreen(letter = vm.wordLetter(id), alreadyDone = id in words.completed, difficulty = tracing.difficulty,
                soundOn = progress.sfx || progress.music, onToggleSound = vm::toggleSound,
                onBack = { nav.popBackStack() }, onWon = {
                    vm.completeWord(id)
                    vm.traceWon()
                    if (vm.round == null) {
                        nav.navigate("wordcomplete/$id") { popUpTo("wordplay/{id}") { inclusive = true } }
                    } else {
                        val perfect = vm.roundPerfect()
                        val next = vm.roundNext()
                        val dest = when {
                            next != null -> "wordplay/$next"
                            perfect -> "fruit"
                            else -> "roundend"
                        }
                        nav.navigate(dest) { popUpTo("wordplay/{id}") { inclusive = true } }
                    }
                }, playSfx = { vm.sfx.play(it) }, speak = { vm.voice.speakEnglish(it) },
                streak = vm.traceStreak + 1, onFailed = { vm.traceFailed(); vm.roundFailed() },
                form = MonsterKind.valueOf(lead))
        }
        composable("fruit") {
            val unlocked = remember { vm.forms.value }
            val kind = remember { vm.rollForm() }
            FruitRevealScreen(kind, isNew = kind.name !in unlocked, playSfx = { vm.sfx.play(it) }, onNext = {
                vm.endRound(); nav.popBackStack("words", inclusive = false)
            })
        }
        composable("roundend") {
            RoundEndScreen(
                onAgain = { vm.endRound(); nav.navigate("wordplay/${vm.startRound(null)}") { popUpTo("roundend") { inclusive = true } } },
                onBack = { vm.endRound(); nav.popBackStack("words", inclusive = false) })
        }
        composable("wordcomplete/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
            val id = (entry.arguments?.getInt("id") ?: 1).coerceIn(1, WordBank.count)
            TraceCompleteScreen(levelId = id, stars = words.stars, total = WordBank.count,
                starsDesc = stringResource(R.string.word_stars_total_desc, words.stars, WordBank.count),
                onReplay = { nav.navigate("wordplay/$id") { popUpTo("wordcomplete/{id}") { inclusive = true } } },
                onNext = { nav.navigate("wordplay/${id + 1}") { popUpTo("wordcomplete/{id}") { inclusive = true } } },
                onLevels = { nav.popBackStack("words", inclusive = false) })
        }
        composable("howto") {
            TraceHowToScreen(onBack = { nav.popBackStack() }, onDone = {
                vm.markTraceTutorialSeen()
                if (nav.previousBackStackEntry?.destination?.route == "levels") nav.popBackStack()
                else nav.navigate("levels") { popUpTo("howto") { inclusive = true } }
            })
        }
        composable("play/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
            val id = (entry.arguments?.getInt("id") ?: 1).coerceIn(1, 52)
            val lead = rememberSaveable(id) { chooseRoundMonster().name }
            TracePlayScreen(letter = vm.letter(id), alreadyDone = id in tracing.completed, difficulty = tracing.difficulty,
                soundOn = progress.sfx || progress.music, onToggleSound = vm::toggleSound,
                onBack = { nav.popBackStack() }, onWon = {
                    vm.completeTrace(id)
                    vm.traceWon()
                    nav.navigate("complete/$id") { popUpTo("play/{id}") { inclusive = true } }
                }, playSfx = { vm.sfx.play(it) }, speak = { vm.voice.speakEnglish(it) },
                streak = vm.traceStreak + 1, onFailed = vm::traceFailed, form = MonsterKind.valueOf(lead))
        }
        composable("complete/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
            val id = (entry.arguments?.getInt("id") ?: 1).coerceIn(1, 52)
            TraceCompleteScreen(levelId = id, stars = tracing.stars,
                onReplay = { nav.navigate("play/$id") { popUpTo("complete/{id}") { inclusive = true } } },
                onNext = { nav.navigate("play/${id + 1}") { popUpTo("complete/{id}") { inclusive = true } } },
                onLevels = { nav.popBackStack("levels", inclusive = false) })
        }
    }
}
