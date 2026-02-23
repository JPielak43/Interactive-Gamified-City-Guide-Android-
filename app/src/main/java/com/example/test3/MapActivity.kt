package com.example.test3

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.test3.data.MapViewModel
import com.example.test3.data.Place
import com.example.test3.ui.theme.Test3Theme
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapEffect
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.*
// rating options
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import com.example.test3.data.FeedbackRepository
import kotlinx.coroutines.launch

private const val USE_SIMULATED_LOCATION = true
private const val TAG_MARKERS = "MarkerIcons"

class MapActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_MODE = "mode"
        private const val EXTRA_TAG = "tag"
        private const val EXTRA_IDS = "ids"

        private const val MODE_TAG = "tag"
        private const val MODE_IDS = "ids"

        private const val REQUEST_LOCATION = 1001

        // open map screen with a route tag (predefined routes)
        fun startForTag(context: Context, tag: String) {
            val i = Intent(context, MapActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_TAG)
                putExtra(EXTRA_TAG, tag)
            }
            context.startActivity(i)
        }

        // open map screen using place ids (custom route)
        fun startForIds(context: Context, ids: LongArray) {
            val i = Intent(context, MapActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_IDS)
                putExtra(EXTRA_IDS, ids)
            }
            context.startActivity(i)
        }
    }

    private val vm: MapViewModel by viewModels() // holds route places and user location state

    // google play services location client
    private lateinit var fusedClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null

    // simulated location (debug)
    private val debugHandler = Handler(Looper.getMainLooper())
    private var debugRunnable: Runnable? = null
    private var debugIndex = 0

    private val debugPath = listOf(
        LatLng(52.241838, 21.015996),
        LatLng(52.242226, 21.014593),
        LatLng(52.243003, 21.011786),
        LatLng(52.243391, 21.010381), // Grób Nieznanego Żołnierza
        LatLng(52.240160, 21.016573),
        LatLng(52.239360, 21.018121),
        LatLng(52.239820, 21.018354),
        LatLng(52.240050, 21.018470),
        LatLng(52.240256, 21.021010),
        LatLng(52.240360, 21.022280),
        LatLng(52.234280, 21.019920),
        LatLng(52.231240, 21.018740),
        LatLng(52.252480, 21.006520),
        LatLng(52.212550, 21.035430)
    )

    // fake gps updates into the viewmodel
    private fun startSimulatedLocation() {
        stopSimulatedLocation()
        debugRunnable = object : Runnable {
            override fun run() {
                val point = debugPath[debugIndex % debugPath.size]
                vm.updateUserLocation(point)
                debugIndex++
                debugHandler.postDelayed(this, 3_000L)
            }
        }
        debugHandler.post(debugRunnable!!)
    }
    // to avoid leaks when activity stops
    private fun stopSimulatedLocation() {
        debugRunnable?.let { debugHandler.removeCallbacks(it) }
        debugRunnable = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        fusedClient = LocationServices.getFusedLocationProviderClient(this)

        val mode = intent.getStringExtra(EXTRA_MODE)
        val tag = intent.getStringExtra(EXTRA_TAG)
        val idsArray = intent.getLongArrayExtra(EXTRA_IDS)?.toList() ?: emptyList()

        when (mode) { // load route places into vm depends on mode
            MODE_TAG -> if (!tag.isNullOrBlank()) vm.loadByTag(tag)
            MODE_IDS -> if (idsArray.isNotEmpty()) vm.loadByIds(idsArray)
        }
        // compose ui entry point
        setContent {
            Test3Theme {
                MapRouteScreen(
                    viewModel = vm,
                    onBack = { finish() },
                    onReturnToRouteChoice = {
                        // jump to main flow; force app to open second screen
                        // new_task + clear_task - looks like restart flow
                        val i = Intent(this, MainActivity::class.java).apply {
                            putExtra("startAt", "second")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                        startActivity(i)
                        finish()
                    },
                    routeId = if (mode == MODE_TAG) tag else null
                )
            }
        }
    }

    override fun onStart() { // location source : sim for testing; real gps with permissions
        super.onStart()
        if (USE_SIMULATED_LOCATION) startSimulatedLocation() else checkLocationPermissionAndStart()
    }

    override fun onStop() {
        super.onStop()
        stopSimulatedLocation() // always stop location updates when exit
        stopRealLocationUpdates()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopSimulatedLocation() // double check : if activity destroyed -> nothing keeps running
        stopRealLocationUpdates()
    }

    private fun checkLocationPermissionAndStart() { // ask location permission if needed, start real gps updates if not
        val fineGranted =
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted =
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                REQUEST_LOCATION
            )
            return
        }
        startRealLocationUpdates()
    }

    private fun startRealLocationUpdates() {
        stopRealLocationUpdates()

        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            3_000L
        )
            .setMinUpdateIntervalMillis(2_000L)
            .setWaitForAccurateLocation(false)
            .build()

        locationCallback = object : LocationCallback() { // push latest location into vm
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                vm.updateUserLocation(LatLng(loc.latitude, loc.longitude))
            }
        }

        val fineGranted =
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted =
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return

        fusedClient.requestLocationUpdates(request, locationCallback!!, Looper.getMainLooper())
    }

    private fun stopRealLocationUpdates() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
    }

    // if user grants any location permission, start updates
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_LOCATION) return
        if (grantResults.isEmpty()) return

        val anyGranted = grantResults.any { it == PackageManager.PERMISSION_GRANTED }
        if (anyGranted) startRealLocationUpdates()
    }
}

@Composable
fun MapRouteScreen(
    viewModel: MapViewModel,
    onBack: () -> Unit,
    onReturnToRouteChoice: () -> Unit,
    routeId: String? = null
) {
    val context = LocalContext.current
    val places = viewModel.routePlaces
    val userLocation = viewModel.userLocation
    val route: List<Place> by remember { derivedStateOf { places.toList() } } // list of places chosen

    val visitRadiusMeters = 25.0 // user gets within this distance to the next place, "visited" popup

    // visited tracking by id
    val visitedIds = remember { mutableStateMapOf<Long, Boolean>() }

    // marker icon cache - do not rebuild every recomposition
    val placeIcons = remember { mutableStateMapOf<Long, BitmapDescriptor>() }
    val loading = remember { mutableStateMapOf<Long, Boolean>() }

    // load icons when route changes
    LaunchedEffect(route) {
        val routeIds = route.map { it.id }.toSet()

        // remove icons places not in current route
        placeIcons.keys.toList().forEach { id -> if (id !in routeIds) placeIcons.remove(id) }
        loading.keys.toList().forEach { id -> if (id !in routeIds) loading.remove(id) }
        visitedIds.keys.toList().forEach { id -> if (id !in routeIds) visitedIds.remove(id) }

        // load icon per place
        for (p in route) {
            val id = p.id
            val uri = p.imageUri

            if (id == 0L) continue
            if (uri.isNullOrBlank()) continue
            if (placeIcons[id] != null) continue
            if (loading[id] == true) continue

            loading[id] = true

            var icon: BitmapDescriptor? = null
            repeat(3) { attempt ->
                icon = buildMarkerIconWithDiagnostics(
                    context = context,
                    uri = uri,
                    sizePx = 96,
                    borderPx = 6
                )
                if (icon != null) return@repeat
                delay(150L + attempt * 150L)
            }

            if (icon != null) {
                placeIcons[id] = icon!!
            } else {
                Log.e(TAG_MARKERS, "FAILED ICON after retries for id=$id uri=$uri") // keep log to see which uri is broken
                placeIcons.remove(id)
            }

            loading.remove(id)
        }
    }

    // pick nearest not yet visited place
    val nextPlace: Place? by remember(userLocation, route, visitedIds) {
        derivedStateOf {
            val loc = userLocation ?: return@derivedStateOf null
            route.asSequence()
                .filter { visitedIds[it.id] != true }
                .minByOrNull { p -> haversineMeters(loc.latitude, loc.longitude, p.lat, p.lng) }
        }
    }

    // distance from user to next place
    val distanceToNextMeters: Double? by remember(userLocation, nextPlace) {
        derivedStateOf {
            val loc = userLocation ?: return@derivedStateOf null
            val target = nextPlace ?: return@derivedStateOf null
            haversineMeters(loc.latitude, loc.longitude, target.lat, target.lng)
        }
    }

    var pendingPlace by remember { mutableStateOf<Place?>(null) }
    var showVisitPopup by remember { mutableStateOf(false) }

    var showFinishPopup by remember { mutableStateOf(false) }
    var finishTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(finishTrigger) {
        if (finishTrigger == 0) return@LaunchedEffect
        delay(2000)
        showFinishPopup = true
    }

    // watch distance to next place -> within radius, open visited popup ONCE
    LaunchedEffect(distanceToNextMeters, nextPlace) {
        val d = distanceToNextMeters ?: return@LaunchedEffect
        val target = nextPlace ?: return@LaunchedEffect
        val alreadyVisited = visitedIds[target.id] == true
        val alreadyPendingSame = pendingPlace?.id == target.id

        if (!alreadyVisited && !alreadyPendingSame && d <= visitRadiusMeters) {
            pendingPlace = target
            showVisitPopup = true
        }
    }

    var lastUserLoc by remember { mutableStateOf<LatLng?>(null) }
    var userBearing by remember { mutableStateOf(0f) }

    LaunchedEffect(userLocation) {
        val prev = lastUserLoc
        val curr = userLocation
        if (prev != null && curr != null) userBearing = bearingDegrees(prev, curr)
        lastUserLoc = curr
    }

    var userArrowIcon by remember { mutableStateOf<BitmapDescriptor?>(null) }

    val initialCameraPosition = remember(route, userLocation) { // prefer user location, else first route place, else default
        val target = when {
            userLocation != null -> userLocation
            route.isNotEmpty() -> LatLng(route.first().lat, route.first().lng)
            else -> LatLng(52.2297, 21.0122)
        }
        CameraPosition.fromLatLngZoom(target, 13f)
    }

    val cameraPositionState = rememberCameraPositionState { position = initialCameraPosition }

    // auto follow: when popups not visible
    // makes map tilt with user bearing - navigation feel
    LaunchedEffect(userLocation, userBearing, showVisitPopup, showFinishPopup) {
        if (showVisitPopup || showFinishPopup) return@LaunchedEffect
        val loc = userLocation ?: return@LaunchedEffect

        val navPos = CameraPosition.Builder()
            .target(loc)
            .zoom(17f)
            .tilt(60f)
            .bearing(userBearing)
            .build()

        cameraPositionState.animate(
            update = CameraUpdateFactory.newCameraPosition(navPos),
            durationMs = 900
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            MapEffect(Unit) {
                if (userArrowIcon == null) {
                    userArrowIcon = bitmapDescriptorFromVector(context, R.drawable.ic_user_arrow)
                }
            }

            // draw polyline from user to the next target place
            val loc = userLocation
            val tgt = nextPlace
            if (loc != null && tgt != null) {
                Polyline(
                    points = listOf(loc, LatLng(tgt.lat, tgt.lng)),
                    color = Color.Blue,
                    width = 5f
                )
            }

            // markers use custom icon if loaded, default icon if no picture
            // visited places faded out by alpha
            route.forEach { place ->
                val visited = visitedIds[place.id] == true
                val icon = placeIcons[place.id] // null => default marker until loaded

                Marker(
                    state = MarkerState(position = LatLng(place.lat, place.lng)),
                    title = place.name,
                    snippet = if (visited) "Odwiedzone" else place.shortDescription,
                    alpha = if (visited) 0.45f else 1f,
                    icon = icon,
                    flat = false,
                    // floating effect
                    anchor = Offset(0.5f, 1.15f)
                )
            }

            // user marker, arrow icon rotated
            loc?.let {
                Marker(
                    state = MarkerState(position = it),
                    title = "Twoja pozycja",
                    icon = userArrowIcon,
                    flat = true,
                    rotation = userBearing,
                    anchor = Offset(0.5f, 0.5f)
                )
            }
        }

        // back button + progress text + next target and distance
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Powrót", color = Ink, fontSize = 16.sp)
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Cele: ${route.size} • Odwiedzone: ${visitedIds.size}/${route.size}",
                color = Ink,
                fontSize = 16.sp
            )

            Spacer(Modifier.height(6.dp))

            val next = nextPlace
            val dist = distanceToNextMeters
            Text(
                text = when {
                    next == null -> "Ukończone!"
                    dist == null -> "Następny: ${next.name}"
                    else -> "Następny: ${next.name} • ${dist.toInt()} m"
                },
                color = Ink,
                fontSize = 16.sp
            )
        }

        // visited popup: show when user enters radius, confirm by tapping
        if (showVisitPopup && pendingPlace != null) {
            VisitPopupAnimated(
                place = pendingPlace!!,
                onContinue = {
                    val id = pendingPlace!!.id
                    val wasNew = visitedIds[id] != true
                    if (wasNew) visitedIds[id] = true

                    showVisitPopup = false
                    pendingPlace = null

                    if (wasNew && visitedIds.size == route.size) { // if visited the last place, schedule finish popup
                        finishTrigger++
                    }
                }
            )
        }
        // finish popup: show after all places visited
        if (showFinishPopup) {
            FinishPopupAnimated(
                text = "Dziękujemy za grę!",
                routeId = routeId,
                onReturnToRouteChoice = onReturnToRouteChoice
            )
        }
    }
}

@Composable
private fun VisitPopupAnimated(
    place: Place,
    onContinue: () -> Unit
) {
    val context = LocalContext.current

    val scope = rememberCoroutineScope()
    val repo = remember { FeedbackRepository() }
    var voteSent by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // dark overlay + centered card with info
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(180)) + // fade + scale + small vertical slide
                    scaleIn(initialScale = 0.92f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    slideInVertically(initialOffsetY = { it / 10 }, animationSpec = tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150)) + // fade + scale out + slide out
                    scaleOut(targetScale = 0.96f, animationSpec = tween(150)) +
                    slideOutVertically(targetOffsetY = { it / 12 }, animationSpec = tween(150))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(3.dp, BoardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Odwiedzone!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = place.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )

                Spacer(Modifier.height(10.dp))

                if (!place.imageUri.isNullOrBlank()) { // show place image if available, if not show placeholder box
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(place.imageUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = place.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(2.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.LightGray),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Brak zdjęcia", color = Ink)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // long description fallback to short description, if no long available
                Text(
                    text = place.longDescription.ifBlank { place.shortDescription },
                    fontSize = 14.sp,
                    color = Ink
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = if (voteSent) "Dzięki za opinię!" else "Jak Ci się podobało to miejsce?",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            if (sending || voteSent) return@Button
                            sending = true
                            errorMsg = null
                            scope.launch {
                                try {
                                    repo.votePlace(place.id.toString(), 1)
                                    voteSent = true
                                } catch (e: Exception) {
                                    errorMsg = e.message ?: "Błąd zapisu opinii"
                                } finally {
                                    sending = false
                                }
                            }
                        },
                        enabled = !sending && !voteSent,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                    ) {
                        Text("Polecam", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (sending || voteSent) return@Button
                            sending = true
                            errorMsg = null
                            scope.launch {
                                try {
                                    repo.votePlace(place.id.toString(), -1)
                                    voteSent = true
                                } catch (e: Exception) {
                                    errorMsg = e.message ?: "Błąd zapisu opinii"
                                } finally {
                                    sending = false
                                }
                            }
                        },
                        enabled = !sending && !voteSent,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                    ) {
                        Text("Odradzam", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(text = errorMsg!!, color = Color.Red, fontSize = 13.sp)
                }

                Spacer(Modifier.height(14.dp))


                // confirm button to continue
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "Kontynuuj",
                        color = Ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishPopupAnimated(
    text: String,
    routeId: String?,
    onReturnToRouteChoice: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val repo = remember { FeedbackRepository() }

    var voteSent by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(180)) +
                    scaleIn(initialScale = 0.92f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    slideInVertically(initialOffsetY = { it / 10 }, animationSpec = tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(150)) +
                    scaleOut(targetScale = 0.96f, animationSpec = tween(150)) +
                    slideOutVertically(targetOffsetY = { it / 12 }, animationSpec = tween(150))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(3.dp, BoardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Koniec trasy 🎉",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = text,
                    fontSize = 15.sp,
                    color = Ink
                )

                // Only for predefined routes (routeId != null)
                if (!routeId.isNullOrBlank()) {
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = if (voteSent) "Dzięki za opinię!" else "Czy podobała Ci się ta trasa?",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                if (sending || voteSent) return@Button
                                sending = true
                                errorMsg = null
                                scope.launch {
                                    try {
                                        repo.voteRoute(routeId, 1)
                                        voteSent = true
                                    } catch (e: Exception) {
                                        errorMsg = e.message ?: "Błąd zapisu opinii"
                                    } finally {
                                        sending = false
                                    }
                                }
                            },
                            enabled = !sending && !voteSent,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                        ) {
                            Icon(Icons.Filled.ThumbUp, contentDescription = "Like", tint = Ink)
                            Spacer(Modifier.width(8.dp))
                            Text("Polecam", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (sending || voteSent) return@Button
                                sending = true
                                errorMsg = null
                                scope.launch {
                                    try {
                                        repo.voteRoute(routeId, -1)
                                        voteSent = true
                                    } catch (e: Exception) {
                                        errorMsg = e.message ?: "Błąd zapisu opinii"
                                    } finally {
                                        sending = false
                                    }
                                }
                            },
                            enabled = !sending && !voteSent,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                        ) {
                            Icon(Icons.Filled.ThumbDown, contentDescription = "Dislike", tint = Ink)
                            Spacer(Modifier.width(8.dp))
                            Text("Odradzam", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (errorMsg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(text = errorMsg!!, color = Color.Red, fontSize = 13.sp)
                    }
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = onReturnToRouteChoice,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(BorderStroke(3.dp, BoardBorder), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "Wróć do wyboru trasy",
                        color = Ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** Bearing in degrees (0..360) from from -> to. */
private fun bearingDegrees(from: LatLng, to: LatLng): Float {
    // calculate movement direction based on two points
    // to rotate user arrow marker + camera bearing
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(to.latitude)
    val dLon = Math.toRadians(to.longitude - from.longitude)

    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)

    var brng = Math.toDegrees(atan2(y, x))
    if (brng < 0) brng += 360.0
    return brng.toFloat()
}

/** Haversine distance in meters (for radius checks + UI). */
private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    // haversine formula stack overflow
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)

    val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2.0)

    val c = 2 * asin(sqrt(a))
    return r * c
}

/** Convert a vector drawable to a BitmapDescriptor */
private fun bitmapDescriptorFromVector(
    context: Context,
    @DrawableRes vectorResId: Int
): BitmapDescriptor {
    // google maps markers need bitmapdescriptor -> convert vector drawable into bitmap
    val drawable: Drawable = ContextCompat.getDrawable(context, vectorResId)
        ?: error("Drawable not found: $vectorResId")

    val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
    val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)

    return BitmapDescriptorFactory.fromBitmap(bitmap)
}

/**
 * Build marker icon with diagnostics:
 * 1) Try BitmapFactory for android_asset URIs
 * 2) If it fails, fallback to Coil
 */
private suspend fun buildMarkerIconWithDiagnostics(
    context: Context,
    uri: String,
    sizePx: Int,
    borderPx: Int
): BitmapDescriptor? {
    // first try: direct asset decode
    val assetTry = withContext(Dispatchers.IO) {
        bitmapDescriptorFromAssetImageUriWithLogs(
            context = context,
            assetUri = uri,
            sizePx = sizePx,
            borderPx = borderPx
        )
    }
    if (assetTry != null) return assetTry

    // second try: coil decode ( more uri types supported)
    return withContext(Dispatchers.IO) {
        bitmapDescriptorFromCoil(
            context = context,
            data = uri,
            sizePx = sizePx,
            borderPx = borderPx
        )
    }
}

/** BitmapFactory path (ONLY file:///android_asset/...). */
private fun bitmapDescriptorFromAssetImageUriWithLogs(
    context: Context,
    assetUri: String,
    sizePx: Int = 96,
    borderPx: Int = 6
): BitmapDescriptor? {
    val prefix = "file:///android_asset/"
    if (!assetUri.startsWith(prefix)) return null

    val assetPath = assetUri.removePrefix(prefix) // e.g. places/nieznany.jpg

    // 1) if asset exists and readable
    try {
        context.assets.open(assetPath).close()
    } catch (t: Throwable) {
        Log.e(TAG_MARKERS, "ASSET NOT FOUND / NOT READABLE: $assetPath", t)
        return null
    }

    // 2) read only metadata (width/height) without allocating full bitmap
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    try {
        context.assets.open(assetPath).use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
        Log.d(TAG_MARKERS, "BOUNDS $assetPath => ${opts.outWidth}x${opts.outHeight} mime=${opts.outMimeType}")
    } catch (t: Throwable) {
        Log.e(TAG_MARKERS, "Bounds decode exception for $assetPath", t)
    }

    // 3) decode bitmap from the asset stream
    val original: Bitmap? = try {
        context.assets.open(assetPath).use { input ->
            BitmapFactory.decodeStream(input)
        }
    } catch (t: Throwable) {
        Log.e(TAG_MARKERS, "BitmapFactory decode exception for $assetPath", t)
        null
    }

    // bitmapfactory may return null if decode failed !!!!
    if (original == null) {
        Log.e(TAG_MARKERS, "BitmapFactory returned null for $assetPath (mime=${opts.outMimeType})")
        return null
    }

    // resize to marker icon size and make circle with border
    val scaled = Bitmap.createScaledBitmap(original, sizePx, sizePx, true)
    val finalBmp = circleCropWithBorder(scaled, borderPx)
    return BitmapDescriptorFactory.fromBitmap(finalBmp)
}

/** Coil fallback (Coil 2.6.0): decode -> Bitmap -> circle crop -> descriptor. */
private suspend fun bitmapDescriptorFromCoil(
    context: Context,
    data: Any,
    sizePx: Int = 96,
    borderPx: Int = 6
): BitmapDescriptor? {
    // coil handles more sources and caches, but i need hardware disabled for map marker bitmaps
    return try {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(data)
            .allowHardware(false) // we need a SOFTWARE bitmap for Marker icons
            .size(sizePx, sizePx)
            .build()

        val result = loader.execute(request) // suspend in Coil 2.x
        if (result !is SuccessResult) {
            Log.e(TAG_MARKERS, "Coil not success for $data: ${result::class.java.simpleName}")
            return null
        }

        val drawable = result.drawable
        val bmp = (drawable as? BitmapDrawable)?.bitmap
        if (bmp == null) {
            Log.e(TAG_MARKERS, "Coil drawable not BitmapDrawable for $data: ${drawable::class.java.simpleName}")
            return null
        }

        val scaled = Bitmap.createScaledBitmap(bmp, sizePx, sizePx, true)
        val finalBmp = circleCropWithBorder(scaled, borderPx)
        BitmapDescriptorFactory.fromBitmap(finalBmp)
    } catch (t: Throwable) {
        Log.e(TAG_MARKERS, "Coil decode exception for $data", t)
        null
    }
}

private fun circleCropWithBorder(src: Bitmap, borderPx: Int): Bitmap {
    // makes circular cropped bitmap from a square bitmap and draw border
    // place markers look like round photos
    val size = min(src.width, src.height)
    val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val r = size / 2f

    // mask step: draw circle, then bitmap into that circle with xfermode
    canvas.drawCircle(r, r, r, paint)
    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    canvas.drawBitmap(src, 0f, 0f, paint)
    paint.xfermode = null

    // border around the circle
    if (borderPx > 0) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = borderPx.toFloat()
        paint.color = android.graphics.Color.WHITE
        canvas.drawCircle(r, r, r - borderPx / 2f, paint)
    }

    return output
}