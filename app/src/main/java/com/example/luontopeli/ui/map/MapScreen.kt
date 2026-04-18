// 📁 ui/map/MapScreen.kt
package com.example.luontopeli.ui.map

import android.Manifest
import android.graphics.Color
import android.graphics.PorterDuff
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.luontopeli.viewmodel.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MapScreen(
    mapViewModel: MapViewModel = viewModel(),
    walkViewModel: WalkViewModel = viewModel()
) {
    val context = LocalContext.current
    val permissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    if (!permissionState.allPermissionsGranted) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Button(onClick = { permissionState.launchMultiplePermissionRequest() }) {
                Text("Myönnä sijaintilupa")
            }
        }
        return
    }

    val isWalking by walkViewModel.isWalking.collectAsState()
    val routePoints by mapViewModel.routePoints.collectAsState()
    val currentLocation by mapViewModel.currentLocation.collectAsState()
    val natureSpots by mapViewModel.natureSpots.collectAsState()
    val session by walkViewModel.currentSession.collectAsState()
    val elapsedSeconds by walkViewModel.elapsedSeconds.collectAsState()

    LaunchedEffect(isWalking) {
        if (isWalking) mapViewModel.startTracking()
        else mapViewModel.stopTracking()
    }

    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            val startPoint = remember { GeoPoint(65.0121, 25.4651) }

            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        setHorizontalMapRepetitionEnabled(false)
                        setVerticalMapRepetitionEnabled(false)
                        minZoomLevel = 3.0
                        controller.setZoom(15.0)
                        controller.setCenter(currentLocation?.let { GeoPoint(it.latitude, it.longitude) } ?: startPoint)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = { mapView ->
                    mapView.overlays.clear()
                    
                    // Piirretään reittiviiva
                    if (routePoints.size >= 2) {
                        mapView.overlays.add(Polyline().apply {
                            setPoints(routePoints)
                            outlinePaint.color = 0xFF2E7D32.toInt() // M3 Vihreä
                            outlinePaint.strokeWidth = 12f
                        })
                    }

                    // --- PARANNETUT MARKERIT LÖYDÖILLE ---
                    natureSpots.forEach { spot ->
                        if (spot.latitude != 0.0 && spot.longitude != 0.0) {
                            val marker = Marker(mapView).apply {
                                position = GeoPoint(spot.latitude, spot.longitude)
                                title = spot.plantLabel ?: spot.name
                                snippet = "Löydetty: " + spot.timestamp.toFormattedDate()
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                
                                // Tehdään markerista vihreä erottumaan käyttäjästä
                                val icon = ContextCompat.getDrawable(context, org.osmdroid.library.R.drawable.marker_default)?.mutate()
                                icon?.setColorFilter(0xFF2E7D32.toInt(), PorterDuff.Mode.SRC_IN)
                                setIcon(icon)
                                
                                // Näytä info-ikkuna klikattaessa
                                setOnMarkerClickListener { m, _ ->
                                    m.showInfoWindow()
                                    true
                                }
                            }
                            mapView.overlays.add(marker)
                        }
                    }

                    // Seurataan käyttäjän nykyistä sijaintia (jos liikkeellä)
                    currentLocation?.let { loc ->
                        val currentPoint = GeoPoint(loc.latitude, loc.longitude)
                        if (mapView.zoomLevelDouble < 10.0) {
                            mapView.controller.setZoom(16.0)
                            mapView.controller.setCenter(currentPoint)
                        } else {
                            mapView.controller.animateTo(currentPoint)
                        }
                    }
                    mapView.invalidate()
                }
            )
        }

        WalkStatsCard(
            isWalking = isWalking,
            session = session,
            elapsedSeconds = elapsedSeconds,
            onStart = { walkViewModel.startWalk() },
            onStop = { walkViewModel.stopWalk() }
        )
    }
}

@Composable
fun WalkStatsCard(
    isWalking: Boolean,
    session: com.example.luontopeli.data.local.entity.WalkSession?,
    elapsedSeconds: Long,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (isWalking) "Kävely käynnissä" else "Valmis aloitukseen",
                style = MaterialTheme.typography.titleMedium
            )

            session?.let { s ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBox(value = "${s.stepCount}", label = "askelta")
                    StatBox(value = formatDistance(s.distanceMeters), label = "matka")
                    StatBox(value = formatDuration(elapsedSeconds), label = "aika")
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = if (isWalking) onStop else onStart,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isWalking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isWalking) "Lopeta kävely" else "Aloita uusi kävely")
            }
        }
    }
}

@Composable
fun StatBox(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
