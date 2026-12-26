package com.nebo.ourstory.UI.MemoriesScreen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.Extensions.pickerColors
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.*
import com.nebo.ourstory.UI.MemoriesScreen.MemoriesScreenAction.*
import com.nebo.ourstory.UI.SettingScreen.Glyph
import com.nebo.ourstory.UI.SettingScreen.Symbol
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun memoryDate(day: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return day.format(remember(locale) { DateTimeFormatter.ofPattern("d MMMM yyyy", locale) })
}

@Composable
fun MemoriesScreen(store: MemoriesScreenStore) {
    val state = store.state
    val memories = state.memories
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    var playing by rememberSaveable(state.date) { mutableStateOf(!store.hasViewedToday) }
    var index by rememberSaveable(state.date) { mutableIntStateOf(0) }
    var revealed by rememberSaveable(state.date) { mutableStateOf(false) }
    val current = memories.getOrNull(index)
    val game = playing && current != null
    val tint = remember(index, game) { Color.pickerColors.random() }
    val openDay: (Memory) -> Unit = { store.send(OpenNotesByDate(it.note.baseDate.date)) }
    LaunchedEffect(state.date, memories.isNotEmpty()) {
        if (memories.isNotEmpty()) store.send(ScreenAppeared)
    }
    BackHandler { store.send(Back) }
    Box(Modifier.fillMaxSize()) {
        FluidGradient(when {
            game -> tint.copy(alpha = if (ink.luminance() > 0.5f) 0.7f else 0.2f)
            memories.isEmpty() -> colors.myAccentColor1
            else -> colors.myPrimaryColor.copy(alpha = 0.5f)
        })
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BackButton { store.send(Back) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.memories, style = Font.mySemiBold(18), color = ink)
                    if (game) Text(strings.memoriesGame, style = Font.myMedium(12), color = ink.copy(alpha = 0.7f))
                }
                if (memories.isNotEmpty()) {
                    IconButton(onClick = { index = 0; revealed = false; playing = !game },
                        modifier = Modifier.semantics {
                            contentDescription = if (game) strings.memoriesTodayHeading else strings.memoriesGame
                        }) {
                        Symbol(if (game) Glyph.ListRows else Glyph.Game, ink, Modifier.size(24.dp))
                    }
                } else Spacer(Modifier.size(48.dp))
            }
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                memories.isEmpty() -> Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    MemoryStarTrail(1, 0, Modifier.padding(horizontal = 32.dp).height(150.dp))
                    Text(strings.memoriesPastSilent, Modifier.padding(12.dp), style = Font.mySemiBoldItalic(20),
                        color = ink, textAlign = TextAlign.Center)
                    Text(strings.memoriesEmptyQuestion, Modifier.padding(12.dp).padding(bottom = 148.dp),
                        style = Font.myRegular(16), color = ink, textAlign = TextAlign.Center)
                }
                playing && current != null -> MemoryGame(current, memories.size, index, revealed, tint,
                    onDay = { openDay(current) }, onNext = {
                        if (revealed) {
                            if (index == memories.lastIndex) playing = false else index++
                        }
                        revealed = !revealed
                    })
                else -> MemoryList(memories, index, openDay)
            }
        }
    }
}

@Composable
private fun MemoryList(memories: List<Memory>, index: Int, open: (Memory) -> Unit) {
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            item {
                MemoryStarTrail(memories.size, index, Modifier.height(100.dp).padding(horizontal = 32.dp))
                Text(strings.memoriesTodayHeading, Modifier.padding(top = 12.dp, bottom = 42.dp),
                    style = Font.mySemiBold(22), color = ink, textAlign = TextAlign.Center)
            }
            items(memories.size, key = { memories[it].note.id }) { i ->
                val memory = memories[i]
                val note = memory.note
                Row(Modifier.fillMaxWidth().clickable(interactionSource = null, indication = null,
                    role = Role.Button) { open(memory) }.indicator(note), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(memory.period.text(strings) + " /  " + memoryDate(note.baseDate.date),
                            style = Font.myRegular(12), color = ink.copy(alpha = 0.8f))
                        Spacer(Modifier.height(6.dp))
                        note.title?.let { Text(it, style = Font.mySemiBold(18), color = ink) }
                        Text(if (memory.emoji) memory.hint.replace("\n", "") else "«${memory.hint}»",
                            Modifier.padding(top = 6.dp), style = Font.myRegular(16), color = ink, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                    }
                    Symbol(Glyph.Chevron, ink, Modifier.padding(horizontal = 12.dp))
                }
                HorizontalDivider(Modifier.padding(vertical = 16.dp), color = ink.copy(alpha = 0.1f))
            }
        }
        Text(strings.memoriesRecorded, Modifier.padding(vertical = 16.dp), color = colors.myPrimatyMulticolor,
            style = Font.mySemiBoldItalic(16), textAlign = TextAlign.Center)
    }
}

@Composable
private fun MemoryGame(memory: Memory, count: Int, index: Int, revealed: Boolean, tint: Color,
                       onDay: () -> Unit, onNext: () -> Unit) {
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val scroll = rememberScrollState()
    LaunchedEffect(memory.note.id, revealed) { scroll.scrollTo(0) }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp).padding(top = 16.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).verticalScroll(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
            MemoryStarTrail(count, index, Modifier.height(150.dp))
            AnimatedContent(memory to revealed, transitionSpec = {
                (fadeIn(tween(260)) togetherWith fadeOut(tween(180))).using(null)
            }, label = "Memory page") { (item, full) ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item.period.text(strings), style = Font.mySemiBoldItalic(20),
                        color = lerp(ink, tint, if (ink.luminance() > 0.5f) 0.85f else 0.45f))
                    Text(memoryDate(item.note.baseDate.date), Modifier.padding(top = 6.dp),
                        style = Font.mySemiBold(26), textAlign = TextAlign.Center, color = ink)
                    if (item.emoji || !full) {
                        Text(if (item.emoji) item.hint else "«${item.hint}»",
                            Modifier.padding(top = if (full) 8.dp else 32.dp), textAlign = TextAlign.Center,
                            style = if (item.emoji) Font.myRegular(24) else Font.mySemiBoldItalic(22), color = ink)
                    }
                    if (full) FullStory(item.note)
                    else Text(if (item.emoji) strings.memoriesEmojiQuestion else strings.memoriesFragmentQuestion,
                        Modifier.padding(top = 32.dp), style = Font.myMedium(16), color = ink.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center)
                }
            }
        }
        AnimatedVisibility(revealed) {
            Row(Modifier.clickable(role = Role.Button, onClick = onDay).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(strings.memoriesRecallDay, color = colors.myPrimatyMulticolor, style = Font.myMedium(14))
                Symbol(Glyph.Chevron, colors.myPrimatyMulticolor, Modifier.size(14.dp))
            }
        }
        Box(Modifier.fillMaxWidth().glass(colors.myPrimaryColor).clickable(role = Role.Button, onClick = onNext)
            .heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            Text(if (revealed) strings.memoriesNext else strings.memoriesOpenStory,
                style = Font.myMedium(16), color = colors.titleDarkColor)
        }
    }
}

@Composable
private fun FullStory(note: Note) {
    val strings = LocalL10n.current
    val ink = LocalColors.current.textMulticolor
    val owner = note.owner
    if (owner != null || note.friends.isNotEmpty()) {
        Row(Modifier.fillMaxWidth().padding(top = 32.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (owner != null) Spacer(Modifier.size(16.dp).background(Color.fromHex(owner.color), CircleShape))
            Text(if (owner != null) "${strings.memoriesAuthor} ${owner.name}"
                else strings.memoriesFriends + " " + note.friends.joinToString { it.name },
                style = Font.myMedium(16), color = ink.copy(alpha = 0.8f))
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).indicator(note, 4).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        note.title?.let { Text(it, style = Font.mySemiBold(20), color = ink) }
        Text(note.text, style = Font.myRegular(18), color = ink)
    }
}

private fun Modifier.indicator(note: Note, gap: Int = 12): Modifier {
    if (note.owner == null && note.friends.isEmpty()) return this
    return drawWithCache {
        val width = 16.dp.toPx()
        val owner = note.owner
        if (owner != null) {
            val color = Color.fromHex(owner.color)
            val path = Path().apply {
                moveTo(width / 2, 0f)
                var y = 0f
                var direction = 1f
                while (y < size.height) {
                    quadraticTo(width / 2 + width * direction, y + width / 2, width / 2, y + width)
                    direction *= -1
                    y += width
                }
            }
            val stroke = Stroke(3.dp.toPx())
            onDrawBehind { clipRect { drawPath(path, color, style = stroke) } }
        } else {
            val palette = note.friends.map { Color.fromHex(it.color) }
            val brush = Brush.verticalGradient(if (palette.size == 1) palette + palette else palette)
            onDrawBehind { drawRect(brush, size = size.copy(width = width)) }
        }
    }.padding(start = (16 + gap).dp)
}
