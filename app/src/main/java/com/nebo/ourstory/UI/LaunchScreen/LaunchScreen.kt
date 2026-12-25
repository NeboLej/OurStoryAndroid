package com.nebo.ourstory.UI.LaunchScreen

import android.animation.ValueAnimator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.nebo.ourstory.R
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun LaunchScreen(onFinished: () -> Unit) {
    val resource = rememberSaveable {
        if (Random.nextBoolean()) R.raw.our_story_launch else R.raw.our_story_launch_v2
    }
    val result = rememberLottieComposition(LottieCompositionSpec.RawRes(resource))
    val player = rememberLottieAnimatable()
    LaunchedEffect(result.isComplete) {
        if (!result.isComplete) return@LaunchedEffect
        val composition = result.value
        if (composition != null && ValueAnimator.areAnimatorsEnabled()) {
            player.animate(composition, iterations = 1)
            delay(500)
        }
        onFinished()
    }
    Box(
        modifier = Modifier.fillMaxSize().padding(bottom = 40.dp).testTag("launch"),
        contentAlignment = Alignment.Center
    ) {
        LottieAnimation(
            composition = result.value,
            progress = { player.progress },
            modifier = Modifier.width(230.dp)
        )
    }
}
