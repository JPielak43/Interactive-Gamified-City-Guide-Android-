// Intro UI + animations + “Zaczynamy” navigates to second screen
package com.example.test3

import android.annotation.SuppressLint
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.zIndex
import com.example.test3.Board
import com.example.test3.PalaceBackdrop
import com.example.test3.AnimatedNightSkyline
import com.example.test3.MintBg
import com.example.test3.BoardBorder
import com.example.test3.Ink

@SuppressLint("UseOfNonLambdaOffsetOverload")
@Composable
fun StartingAnimation(navController: NavHostController) {
    // timings
    var isFrameVisible by remember { mutableStateOf(false) }
    var isHeaderVisible by remember { mutableStateOf(false) }
    var moveHeaderUp by remember { mutableStateOf(false) }
    var showDescription by remember { mutableStateOf(false) }
    var showSkyline by remember { mutableStateOf(false) }
    var showButton by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(600);  isFrameVisible = true
        delay(600);  isHeaderVisible = true
        delay(900);  moveHeaderUp = true
        delay(700);  showDescription = true
        delay(300);  showSkyline = true
        delay(700);  showButton = true
    }

    val scroll = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(WindowInsets.systemBars.asPaddingValues())
            .padding(10.dp)
    ) {
        AnimatedVisibility(visible = isFrameVisible, enter = fadeIn(tween(800))) {
            // Outer frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(BorderStroke(6.dp, Color.Black), shape = RoundedCornerShape(0.dp))
                    .background(MintBg)
                    .padding(16.dp)
            ) {
                // BIG, faint Palace in the back
                PalaceBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    res = R.drawable.palac_kultury,
                    alpha = 0.75f // your stronger visibility
                )

                // main column
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val maxH = maxHeight
                    val startSpacer = (maxH * 0.28f).coerceIn(24.dp, 120.dp)
                    val headerTopSpacer by animateDpAsState(
                        targetValue = if (moveHeaderUp) 8.dp else startSpacer,
                        animationSpec = tween(900, easing = FastOutSlowInEasing),
                        label = "HeaderTopSpacer"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(headerTopSpacer))

                        // header
                        AnimatedVisibility(visible = isHeaderVisible, enter = fadeIn(tween(900))) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Witajcie w",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = FontFamily.Serif,
                                    color = BoardBorder
                                )
                                Text(
                                    "Warszawie",
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Serif,
                                    color = Color.Black
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // description on a yellow board
                        AnimatedVisibility(visible = showDescription, enter = fadeIn(tween(700))) {
                            Board(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                            ) {
                                Text(
                                    text = "Przedstawiam wersję 1.0 mojej gry turystycznej, której celem jest oprowadzenie Cię po Warszawie i odkrycie jej wyjątkowego charakteru. " +
                                            "Do Twojej dyspozycji jest kilka tras – trzy z nich zostały starannie przygotowane przeze mnie, aby umożliwić Ci poznanie miasta w wyjątkowy sposób.\n\n" +
                                            "Dodatkowo aplikacja oferuje możliwość stworzenia własnej trasy, dzięki czemu możesz samodzielnie wybrać interesujące Cię atrakcje turystyczne " +
                                            "i dostosować zwiedzanie do własnych preferencji.\n\n" +
                                            "Życzę udanego zwiedzania oraz niezapomnianych wrażeń!",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFamily = FontFamily.Serif,
                                    color = Ink,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.verticalScroll(scroll)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        //  skyline (buildings one by one)
                        AnimatedVisibility(visible = showSkyline, enter = fadeIn(tween(300))) {
                            AnimatedNightSkyline(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        Spacer(Modifier.height(8.dp))
                    }
                }

                // clicks "Zaczynamy" and goes to second screen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(10f) // ensure on top
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp) // lift above skyline
                            .padding(WindowInsets.navigationBars.asPaddingValues())
                    ) {
                        AnimatedVisibility(
                            visible = showButton,
                            enter = fadeIn(animationSpec = tween(500)),
                            label = "StartButton"
                        ) {
                            val coroutineScope = rememberCoroutineScope()
                            var scale by remember { mutableStateOf(1f) }
                            val animatedScale by animateFloatAsState(scale, tween(100), label = "")

                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        scale = 0.9f
                                        delay(100)
                                        scale = 1f
                                        navController.navigate("second")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .scale(animatedScale)
                                    .border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                                    .padding(4.dp)
                            ) {
                                Text(
                                    text = "Zaczynamy",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Serif,
                                    color = Ink
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}