package com.nebo.ourstory.UI.SearchScreen

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airbnb.lottie.compose.*
import com.nebo.ourstory.R
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.NoteListContent
import com.nebo.ourstory.UI.Components.glass
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenAction
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenStore

@Composable
fun SearchScreen(store: SearchScreenStore) {
    val state = store.state
    val owner = rememberViewModelStoreOwner()
    val list = viewModel<NoteListScreenStore>(viewModelStoreOwner = owner) { store.createNoteListStore() }
    val picking = list.friendsNote != null
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    val colors = LocalColors.current
    val close = {
        focus.clearFocus()
        store.send(SearchScreenAction.Close)
    }
    BackHandler(onBack = close)
    LaunchedEffect(Unit) { if (!picking) requester.requestFocus() }
    LaunchedEffect(state.filter) { list.send(NoteListScreenAction.UpdateFilter(state.filter)) }
    // Removing the last matching tag should not dismiss the picker under the user's finger.
    LaunchedEffect(state.query, store.notes, picking) {
        if (picking) focus.clearFocus() else store.refresh()
    }
    val scroll = remember(focus) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) focus.clearFocus()
                return Offset.Zero
            }
        }
    }
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        Text(LocalL10n.current.search, Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            style = Font.mySemiBold(32), color = colors.textMulticolor)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            NoteListContent(list, isShowDate = true, modifier = Modifier.nestedScroll(scroll), filter = state.filter)
            if (state.filter.noteIDs.isEmpty()) {
                SearchEmpty(state.notFound, Modifier.align(Alignment.TopCenter).padding(top = 70.dp))
            }
            if (!picking) {
                Column(Modifier.align(Alignment.BottomCenter)) {
                    Spacer(Modifier.fillMaxWidth().height(20.dp).pointerInput(Unit) { detectTapGestures { } })
                    SearchBar(state.query, requester, { store.send(SearchScreenAction.Search(it)) }, close)
                }
            }
        }
    }
}

@Composable
private fun SearchEmpty(notFound: Boolean, modifier: Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.search_empty))
    val marker = if (notFound) "not_found" else "idle"
    key(marker) {
        val player = rememberLottieAnimatable()
        LaunchedEffect(composition) {
            val animation = composition ?: return@LaunchedEffect
            if (ValueAnimator.areAnimatorsEnabled()) {
                player.animate(animation, clipSpec = LottieClipSpec.Marker(marker), iterations = LottieConstants.IterateForever)
            } else {
                val clip = animation.getMarker(marker) ?: return@LaunchedEffect
                player.snapTo(animation, progress = animation.getProgressForFrame(clip.startFrame + clip.durationFrames / 2))
            }
        }
        LottieAnimation(composition, progress = { player.progress }, modifier = modifier.size(180.dp).testTag("search-$marker"))
    }
}

@Composable
private fun SearchBar(query: String, requester: FocusRequester, change: (String) -> Unit, close: () -> Unit) {
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val fill = Color.White.copy(alpha = if (colors.backgroundFill.luminance() < 0.5f) 0.14f else 0.55f)
    val focus = LocalFocusManager.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).glass(fill, RoundedCornerShape(24.dp))
            .clickable(interactionSource = null, indication = null) { requester.requestFocus() }
            .heightIn(min = 52.dp).padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(16.dp)) {
                val tint = ink.copy(alpha = 0.5f)
                drawCircle(tint, 5.dp.toPx(), Offset(6.5.dp.toPx(), 6.5.dp.toPx()), style = Stroke(1.6.dp.toPx()))
                drawLine(tint, Offset(10.dp.toPx(), 10.dp.toPx()), Offset(15.dp.toPx(), 15.dp.toPx()),
                    1.8.dp.toPx(), StrokeCap.Round)
            }
            BasicTextField(query, change, modifier = Modifier.weight(1f).padding(start = 8.dp)
                .focusRequester(requester).testTag("searchInput").semantics { contentDescription = strings.searchStories },
                textStyle = Font.myRegular(16).copy(color = ink), singleLine = true,
                cursorBrush = SolidColor(ink),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })) { field ->
                Box(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                    if (query.isEmpty()) Text(strings.searchStories, style = Font.myRegular(16),
                        color = ink.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
            }
            if (query.isNotEmpty()) {
                Box(Modifier.size(40.dp).semantics { contentDescription = strings.clearSearch }
                    .clickable(role = Role.Button, interactionSource = null, indication = null) {
                        change("")
                        requester.requestFocus()
                    }, contentAlignment = Alignment.Center) {
                    Cross(colors.backgroundFill, Modifier.size(17.dp).background(ink.copy(alpha = 0.4f), CircleShape))
                }
            }
        }
        Box(Modifier.size(36.dp).glass(fill).semantics { contentDescription = strings.close }
            .clickable(role = Role.Button, interactionSource = null, indication = null, onClick = close),
            contentAlignment = Alignment.Center) {
            Cross(ink, Modifier.size(24.dp))
        }
    }
}

@Composable
private fun Cross(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val d = center.x * 0.5f
        for (sign in -1..1 step 2) {
            val offset = Offset(d, sign * d)
            drawLine(color, center - offset, center + offset, 1.8.dp.toPx(), StrokeCap.Round)
        }
    }
}
