package com.example.test3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.test3.data.Place
import com.example.test3.data.PlacesViewModel
import androidx.compose.ui.platform.LocalContext
import com.example.test3.data.FeedbackRepository
import com.example.test3.data.FeedbackStats

@Composable
fun OwnPathScreen(navController: NavHostController) {
    // takes view model from current composition, read current places
    val vm: PlacesViewModel = viewModel()
    val places = vm.places
    val context = LocalContext.current

    LaunchedEffect(Unit) {// loads data once when screen enters - no reloading per copmosition - huge
        if (places.isEmpty()) vm.loadAll()
    }

    val selectedIds = remember { mutableStateListOf<Long>() } // store selected ids; mutable state - triggers recomposition when item change
    val gridState = rememberLazyGridState() // remember - scroll position doesn't reset on recomposition

    val feedbackRepo = remember { FeedbackRepository() }
    var placeStats by remember { mutableStateOf<Map<String, FeedbackStats>>(emptyMap()) }

    // when places list available / changes, load stats
    LaunchedEffect(places.size) {
        if (places.isNotEmpty()) {
            placeStats = feedbackRepo.getPlaceStatsBatch(places.map { it.id.toString() })
        }
    }

    // frame layer - whole screen context
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(WindowInsets.systemBars.asPaddingValues())
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(BorderStroke(6.dp, Color.Black), RoundedCornerShape(0.dp))
                .background(MintBg)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(12.dp))
                WarsawHeader()
                Spacer(Modifier.height(12.dp))
                Board {
                    Text(
                        text = "Wybierz miejsca, które chcesz odwiedzić.\n" +
                                "Stuknij w kafelek, aby zaznaczyć lub odznaczyć.\n" +
                                "Przewijaj listę palcem.",
                        fontSize = 16.sp,
                        color = Ink,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(12.dp))

                // grid of places
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth() // take all vertical space
                ) {
                    if (places.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Ładowanie...", fontSize = 16.sp, color = Ink)
                        }
                    } else {
                        // key = place.id - compose reuse item slots
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(places, key = { it.id }) { place ->
                                PlaceTile(
                                    place = place,
                                    selected = place.id in selectedIds,
                                    stats = placeStats[place.id.toString()],
                                    onToggle = { id ->
                                        if (id in selectedIds) selectedIds.remove(id)
                                        else selectedIds.add(id)
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { navController.popBackStack() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                    ) {
                        Text("Powrót", fontSize = 18.sp, color = Ink)
                    }

                    // start map activity with chosen ids
                    // button disabled when nothing selected
                    Button(
                        onClick = {
                            val idsArray = selectedIds.toLongArray()
                            MapActivity.startForIds(context, idsArray)
                        },
                        enabled = selectedIds.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            "Wybieram",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedIds.isNotEmpty()) Ink else Color.DarkGray
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceTile(
    place: Place,
    selected: Boolean,
    stats: FeedbackStats?,
    onToggle: (Long) -> Unit
) {
    val borderColor = if (selected) BoardBorder else Color.Black.copy(alpha = 0.35f)
    val borderWidth = if (selected) 3.dp else 2.dp
    val context = LocalContext.current // need for coil image request builder

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp)) // first clip to make sure rounded corners
            .border(BorderStroke(borderWidth, borderColor), RoundedCornerShape(10.dp))
            .clickable { onToggle(place.id) } // whole tile clickable
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // image square
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            place.imageUri?.let { uri ->
                val request = remember(uri) {
                    ImageRequest.Builder(context)
                        .data(uri)
                        .size(300)
                        .crossfade(true)
                        .build()
                }

                AsyncImage(
                    model = request,
                    contentDescription = place.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } ?: Box(
                modifier = Modifier.fillMaxSize().background(Color.LightGray),
                contentAlignment = Alignment.Center
            ) {
                Text("Brak\nzdjęcia", textAlign = TextAlign.Center, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(4.dp))
        // tile name
        Text(
            text = place.name,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            textAlign = TextAlign.Center,
            maxLines = 2
        )

        val label = when {
            stats == null || stats.total == 0L -> "Brak ocen"
            else -> "👍 ${stats.likePercent}%"
        }

        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
            textAlign = TextAlign.Center
        )
    }
}