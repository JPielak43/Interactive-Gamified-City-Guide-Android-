// choosing path to follow
package com.example.test3

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.test3.data.PlacesViewModel
import androidx.compose.ui.platform.LocalContext
import com.example.test3.data.FeedbackRepository
import com.example.test3.data.FeedbackStats
import androidx.compose.animation.fadeOut

@Composable
fun SecondScreen(navController: NavHostController) {
    // visibility timing
    var isFrameVisible by remember { mutableStateOf(false) }
    var isChoosePathVisible1 by remember { mutableStateOf(false) }
    var isFirstOptionVisible by remember { mutableStateOf(false) }
    var isSecondOptionVisible by remember { mutableStateOf(false) }
    var isThirdOptionVisible by remember { mutableStateOf(false) }
    var isChoosePathVisible2 by remember { mutableStateOf(false) }
    var isOwnPathOptionVisible by remember { mutableStateOf(false) }
    var isBackOptionVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(400);  isFrameVisible = true
        delay(500);  isChoosePathVisible1 = true
        delay(400);  isFirstOptionVisible = true
        delay(350);  isSecondOptionVisible = true
        delay(350);  isThirdOptionVisible = true
        delay(500);  isChoosePathVisible2 = true
        delay(400);  isOwnPathOptionVisible = true
        delay(300);  isBackOptionVisible = true
    }

    // layout
    val skylineHeight: Dp = 200.dp
    // button on the buildings - 60% skyline height
    val backBtnBottomPadding: Dp = (skylineHeight * 0.3f) + 8.dp
    // view model - chyba nie trzeba?
    //val vm: PlacesViewModel = viewModel()

    val context = LocalContext.current

    // displaying feedback from firebase
    val feedbackRepo = remember { FeedbackRepository() }

    var greatPolesStats by remember { mutableStateOf(FeedbackStats()) }
    var romanticismStats by remember { mutableStateOf(FeedbackStats()) }
    var jewishWarsawStats by remember { mutableStateOf(FeedbackStats()) }

    LaunchedEffect(Unit) {
        // load current stats
        greatPolesStats = feedbackRepo.getRouteStats("GreatPoles")
        romanticismStats = feedbackRepo.getRouteStats("Romanticism")
        jewishWarsawStats = feedbackRepo.getRouteStats("JewishWarsaw")
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(WindowInsets.systemBars.asPaddingValues())
    ) {
        AnimatedVisibility(visible = isFrameVisible, enter = fadeIn(animationSpec = tween(800))) {
            // outer frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .border(BorderStroke(6.dp, Color.Black), shape = RoundedCornerShape(0.dp))
                    .background(MintBg)
                    .padding(16.dp)
            ) {
                // palace peeks through board
                PalaceBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    res = R.drawable.palac_kultury,
                    alpha = 0.35f
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(visible = isFrameVisible, enter = fadeIn(tween(900))) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Witajcie w",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = FontFamily.Serif,
                                color = BoardBorder
                            )
                            Text(
                                text = "Warszawie",
                                fontSize = 48.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Serif,
                                color = Color.Black
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // "Wybirz aspekt Wawy"
                    AnimatedVisibility(visible = isChoosePathVisible1, enter = fadeIn(tween(800))) {
                        Board {
                            Text(
                                text = "Wybierz, jaki aspekt Warszawy najbardziej Cię interesuje?",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = FontFamily.Serif,
                                color = Color.Black,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // predefined options
                    RouteOptionWithStats(
                        buttonText = "Śladami wielkich Polaków",
                        visible = isFirstOptionVisible,
                        stats = greatPolesStats,
                        onClick = { MapActivity.startForTag(context, "GreatPoles") }
                    )

                    RouteOptionWithStats(
                        buttonText = "Romantyzm w Warszawie",
                        visible = isSecondOptionVisible,
                        stats = romanticismStats,
                        onClick = { MapActivity.startForTag(context, "Romanticism") }
                    )

                    RouteOptionWithStats(
                        buttonText = "Warszawa żydowska",
                        visible = isThirdOptionVisible,
                        stats = jewishWarsawStats,
                        onClick = { MapActivity.startForTag(context, "JewishWarsaw") }
                    )

                    Spacer(Modifier.height(16.dp))

                    // "Utwórz własną trasę"
                    AnimatedVisibility(visible = isChoosePathVisible2, enter = fadeIn(tween(800))) {
                        Board {
                            Text(
                                text = "Sam wybierz interesujące Cię zabytki, a my ułożymy dla Ciebie trasę",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = FontFamily.Serif,
                                color = Color.Black,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    ButtonAnimation(
                        text = "Utwórz własną trasę",
                        onClick = { navController.navigate("ownPath") },
                        visible = isOwnPathOptionVisible,
                        buttonHeight = 56.dp
                    )

                    Spacer(Modifier.height(24.dp))

//                    // to check db contents
//                    LaunchedEffect(Unit) { vm.loadAll() }
//
//                    Column(
//                        modifier = Modifier
//                            .fillMaxWidth()
//                            .padding(top = 12.dp)
//                    ) {
//                        if (vm.places.isEmpty()) {
//                            Text("Brak danych (pusta lista).", color = Color.Black)
//                        } else {
//                            Text("Miejsca w bazie:", color = Color.Black)
//                            Spacer(Modifier.height(4.dp))
//                            vm.places.forEachIndexed { idx, p ->
//                                Text("• ${idx + 1}. ${p.name}", color = Color.Black)
//                            }
//                        }
//                    }

                }

                // skylines at the bottom
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f) // above backdrop, below buttons
                ) {
                    AnimatedNightSkyline(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(skylineHeight),
                        maxHeight = skylineHeight
                    )
                }

                // pinned "Powrót" on the buildings
                if (isBackOptionVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(10f)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 20.dp, bottom = backBtnBottomPadding)
                                .padding(WindowInsets.navigationBars.asPaddingValues())
                        ) {
                            ButtonAnimation(
                                text = "Powrót",
                                onClick = { navController.navigate("intro") },
                                visible = true,
                                buttonSize = DpSize(120.dp, 40.dp),
                                reserveSpaceWhenInvisible = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteOptionWithStats(
    buttonText: String,
    visible: Boolean,
    stats: com.example.test3.data.FeedbackStats,
    onClick: () -> Unit,
    buttonHeight: Dp = 56.dp
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(500)),  // keep consistent with your screen
        exit = fadeOut(animationSpec = tween(150))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(0.7f)) {
                ButtonAnimation(
                    text = buttonText,
                    onClick = onClick,
                    visible = true, // always true inside AnimatedVisibility
                    buttonHeight = buttonHeight,
                    reserveSpaceWhenInvisible = false // important: avoid double spacing logic
                )
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .weight(0.3f)
                    .border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val label = if (stats.total == 0L) "Brak ocen" else "👍 ${stats.likePercent}%"
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LikePercentLine(stats: FeedbackStats) {
    val text = if (stats.total == 0L) {
        "Brak ocen"
    } else {
        "👍 ${stats.likePercent}%"
    }
    Text(
        text = text,
        fontSize = 14.sp,
        color = Color.Black.copy(alpha = 0.75f),
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
    )
}