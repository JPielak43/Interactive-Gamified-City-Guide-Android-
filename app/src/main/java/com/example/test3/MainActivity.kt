package com.example.test3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.test3.ui.theme.Test3Theme
import androidx.compose.runtime.LaunchedEffect
import com.example.test3.data.FirebaseAuthManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // read where we should start
        val startAt = intent.getStringExtra("startAt") ?: "intro"

        setContent {
            Test3Theme {
                LaunchedEffect(Unit) {
                    FirebaseAuthManager.ensureSignedIn()
                }

                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = startAt
                ) {
                    composable("intro") { StartingAnimation(navController) }
                    composable("second") { SecondScreen(navController) }
                    composable("ownPath") { OwnPathScreen(navController) }
                }
            }
        }
    }
}
/*
1. First app launch - WarsawDb is created -> seeding callback runs -> JSON is loaded into tables
2. UI asks for data:
    * SecondScreen gets PlacesViewModel -> calls vm.loadAll() (for now)
    * VM calls PlacesRepository -> which calls PlaceDao → Room returns rows
    * VM exposes places -> SecondScreen shows the list (your debug block)
3. Next steps:
    * Add 6+ tagged places per theme in JSON
    * Add RouteScreen and wire each button to topByTagNear(tag, center, 6) -> greedyOrder() -> show steps
    * Replace debug list with nice cards (image + shortDescription)
 */