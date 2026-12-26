package com.nebo.ourstory.UI.FriendListScreen

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*
import com.nebo.ourstory.R
import com.nebo.ourstory.Resources.Font.Font
import com.nebo.ourstory.Services.LocalColors
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.Components.*
import com.nebo.ourstory.UI.FriendListScreen.FriendListScreenAction.*

@Composable
fun FriendListScreen(store: FriendListScreenStore) {
    val friends = store.state.allFriends
    val strings = LocalL10n.current
    val colors = LocalColors.current
    val ink = colors.textMulticolor
    val back = { store.send(Back) }
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().background(colors.backgroundFill).safeDrawingPadding()) {
        BackButton(onBack = back)
        Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 100.dp)) {
                item {
                    Text(strings.friends, Modifier.padding(horizontal = 20.dp), style = Font.mySemiBold(32), color = ink)
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp),
                        color = ink.copy(alpha = 0.35f))
                }
                if (friends.isEmpty()) item { EmptyFriends() }
                items(friends, key = { it.id }) { friend ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                        .clickable(role = Role.Button) { store.send(ToFriend(friend.id)) }
                        .padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        FriendAvatar(friend.color, 34.dp)
                        Text(friend.name.uppercase(), Modifier.weight(1f), style = Font.myMedium(16),
                            letterSpacing = 0.5.sp, color = ink)
                        Text("›", Modifier.padding(end = 4.dp), fontSize = 22.sp, color = ink.copy(alpha = 0.4f))
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = ink.copy(alpha = 0.2f))
                }
            }
            Column(Modifier.align(Alignment.BottomCenter)) {
                Spacer(Modifier.fillMaxWidth().height(24.dp).background(Brush.verticalGradient(
                    listOf(colors.backgroundFill.copy(alpha = 0f), colors.backgroundFill))))
                Box(Modifier.background(colors.backgroundFill).padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
                    FriendButton("＋  " + strings.addFriend) { store.send(ToNewFriend) }
                }
            }
        }
    }
}

@Composable
private fun EmptyFriends() {
    val strings = LocalL10n.current
    val ink = LocalColors.current.textMulticolor
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.storytellers))
    val player = rememberLottieAnimatable()
    LaunchedEffect(composition) {
        val animation = composition ?: return@LaunchedEffect
        if (!ValueAnimator.areAnimatorsEnabled()) {
            player.snapTo(animation, progress = 0.5f)
            return@LaunchedEffect
        }
        player.animate(animation, clipSpec = LottieClipSpec.Marker("intro"), speed = 0.9f)
        player.animate(animation, clipSpec = LottieClipSpec.Marker("loop"), speed = 0.9f,
            iterations = LottieConstants.IterateForever, initialProgress = player.progress)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        LottieAnimation(composition, progress = { player.progress }, modifier = Modifier.size(300.dp))
        Text(strings.addFriendShort, style = Font.myMedium(22), color = ink.copy(alpha = 0.8f))
        listOf(strings.addFriendHint1, strings.addFriendHint2).forEach {
            Text(it, style = Font.myRegular(16), lineHeight = 23.sp,
                color = ink.copy(alpha = 0.7f), textAlign = TextAlign.Center)
        }
    }
}
