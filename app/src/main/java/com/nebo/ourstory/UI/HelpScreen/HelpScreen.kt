package com.nebo.ourstory.UI.HelpScreen

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.BackButton
import com.nebo.ourstory.UI.SettingScreen.Glyph
import com.nebo.ourstory.UI.SettingScreen.Symbol
import kotlinx.coroutines.launch

@Composable
fun HelpScreen(type: HelpType, back: () -> Unit) {
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val pages = remember(type, strings) { type.pages(strings) }
    var index by rememberSaveable(type) { mutableIntStateOf(0) }
    val page = pages[index]
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        BackButton(onBack = back)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(type.title(strings), Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                style = Font.mySemiBold(32), color = colors.textMulticolor)
            InteractiveBlockView(type, page)
            PageIndicators(index, pages.size)
            AnimatedContent(page, transitionSpec = {
                (fadeIn(tween(350)) togetherWith fadeOut(tween(350))).using(SizeTransform { _, _ -> tween(350) })
            }, label = "Help step") { step ->
                Column(Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MarkdownText(step.text)
                    step.note?.let { Callout(it, warning = false) }
                    step.warning?.let { Callout(it, warning = true) }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .background(colors.myPrimaryColor).clickable(role = Role.Button, interactionSource = null, indication = null) {
                if (index == pages.lastIndex) back()
                else {
                    index++
                    scope.launch { scroll.scrollTo(0) }
                }
            }.padding(3.dp).border(1.dp, Color.Black.copy(alpha = 0.15f)).padding(vertical = 13.dp),
            contentAlignment = Alignment.Center) {
            Text(if (index == pages.lastIndex) strings.helpDone else strings.helpNext,
                style = Font.mySemiBold(14), letterSpacing = 2.sp, color = Color.Black)
        }
    }
}

@Composable
private fun InteractiveBlockView(type: HelpType, page: PlaybackHelpBlocks) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(type.animation))
    key(page.playbackName) {
        val player = rememberLottieAnimatable()
        LaunchedEffect(composition) {
            val animation = composition ?: return@LaunchedEffect
            val clip = LottieClipSpec.Marker(page.playbackName)
            if (ValueAnimator.areAnimatorsEnabled()) {
                player.animate(animation, clipSpec = clip, speed = page.animationSpeed,
                    iterations = LottieConstants.IterateForever)
            } else {
                val marker = animation.getMarker(page.playbackName) ?: return@LaunchedEffect
                player.snapTo(animation, progress = animation.getProgressForFrame(marker.startFrame + marker.durationFrames / 2))
            }
        }
        LottieAnimation(composition, progress = { player.progress },
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth().aspectRatio(4f / 3f)
                .testTag("help-${page.playbackName}"))
    }
}

@Composable
private fun PageIndicators(index: Int, count: Int) {
    Row(Modifier.padding(top = 8.dp, bottom = 24.dp).semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(index + 1f, 1f..count.toFloat(), count - 2)
    }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { item ->
            val selected = item == index
            val width by animateDpAsState(if (selected) 16.dp else 8.dp,
                spring(dampingRatio = 0.7f, stiffness = 320f), label = "Help indicator")
            val color by animateColorAsState(if (selected) LocalColors.current.myPrimaryColor
                else Color.Gray.copy(alpha = 0.3f), label = "Help indicator color")
            Spacer(Modifier.size(width, 8.dp).background(color, CircleShape))
        }
    }
}

@Composable
private fun Callout(text: String, warning: Boolean) {
    val tint = if (warning) Color(0xFFFF9500) else Color(0xFF007AFF)
    Row(Modifier.fillMaxWidth().background(tint.copy(alpha = 0.1f), RoundedCornerShape(12.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Symbol(if (warning) Glyph.Warning else Glyph.Bulb, tint, Modifier.padding(top = 2.dp))
        MarkdownText(text)
    }
}

private val emphasis = Regex("""\*\*([^*]+)\*\*|\*([^*]+)\*""")

internal fun helpText(text: String) = buildAnnotatedString {
    var offset = 0
    for (match in emphasis.findAll(text)) {
        append(text.substring(offset, match.range.first))
        val bold = match.groups[1]?.value
        if (bold != null) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
        else withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(match.groupValues[2]) }
        offset = match.range.last + 1
    }
    append(text.substring(offset))
}

@Composable
private fun MarkdownText(text: String) {
    Text(remember(text) { helpText(text) }, Modifier.fillMaxWidth(),
        style = Font.myMedium(16), color = LocalColors.current.textMulticolor)
}
