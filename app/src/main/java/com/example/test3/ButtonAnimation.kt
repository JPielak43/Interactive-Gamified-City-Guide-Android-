// button animation
package com.example.test3

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ButtonAnimation(
    text: String,
    onClick: () -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier,
    buttonSize: DpSize = DpSize(Dp.Unspecified, Dp.Unspecified),
    buttonHeight: Dp? = null, // stała wysokość slotu
    padding: Dp = 0.dp,
    reserveSpaceWhenInvisible: Boolean = true // rezerwuj miejsce, by układ nie skakał
) {
    val coroutineScope = rememberCoroutineScope()
    var scale by remember { mutableFloatStateOf(1f) }
    val animatedScale by animateFloatAsState(targetValue = scale, animationSpec = tween(100), label = "")

    val sizeModifier = when {
        buttonHeight != null -> Modifier.fillMaxWidth().height(buttonHeight)
        buttonSize.width != Dp.Unspecified && buttonSize.height != Dp.Unspecified -> Modifier.size(buttonSize)
        else -> Modifier.fillMaxWidth()
    }

    val slotModifier = modifier
        .padding(padding)
        .then(sizeModifier)

    if (reserveSpaceWhenInvisible) {
        Box(slotModifier) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { 100 }, animationSpec = tween(800)) + fadeIn()
            ) {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            scale = 0.9f
                            delay(100)
                            scale = 1f
                            onClick()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(animatedScale)
                        .border(BorderStroke(3.dp, Color.Black), shape = RoundedCornerShape(12.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                ) {
                    Text(text, color = Color.Black)
                }
            }
        }
    } else {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { 100 }, animationSpec = tween(800)) + fadeIn()
        ) {
            Button(
                onClick = {
                    coroutineScope.launch {
                        scale = 0.9f
                        delay(100)
                        scale = 1f
                        onClick()
                    }
                },
                modifier = modifier
                    .scale(animatedScale)
                    .then(sizeModifier)
                    .border(BorderStroke(3.dp, Color.Black), shape = RoundedCornerShape(12.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
            ) {
                Text(text, color = Color.Black)
            }
        }
    }
}
