package com.delwin.conqr.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.os.Bundle
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

@Composable
fun MapScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

MapLibre.getInstance(context)

    // Retain references to MapLibre components
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var currentStyle by remember { mutableStateOf<Style?>(null) }

    // Launcher for location permissions
    val locationPermissionRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) ||
                        permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)
        if (isGranted) {
            enableLocationComponent(context, mapLibreMap, currentStyle)
        } else {
            Toast.makeText(context, "Location permission is required for tracking", Toast.LENGTH_SHORT).show()
        }
    }

    // MapView instance retained across recompositions
    val mapView = remember {
        MapView(context).apply {
            // Initialize the MapView lifecycle
            onCreate(Bundle())
            getMapAsync { map ->
                mapLibreMap = map
                map.setStyle("https://tiles.openfreemap.org/styles/liberty") { style ->
                    currentStyle = style
                    checkLocationPermissionsAndEnable(context, style, map, locationPermissionRequest)
                }
            }
        }
    }

    // Bind MapView lifecycle to the closest LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            // Ensure proper map destruction
            mapView.onDestroy()
        }
    }

    // Render MapView in Compose
    AndroidView(
        factory = { mapView },
        modifier = Modifier.fillMaxSize()
    )
}

// Helper to check permission and enable MapLibre LocationComponent
private fun checkLocationPermissionsAndEnable(
    context: Context,
    style: Style,
    map: MapLibreMap,
    launcher: ManagedActivityResultLauncher<Array<String>, Map<String, @JvmSuppressWildcards Boolean>>
) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    ) {
        enableLocationComponent(context, map, style)
    } else {
        launcher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
}

@SuppressLint("MissingPermission")
private fun enableLocationComponent(context: Context, map: MapLibreMap?, style: Style?) {
    if (map == null || style == null) return
    
    val locationComponent = map.locationComponent

    // Activate location with options based on context and style
    val activationOptions = LocationComponentActivationOptions.builder(context, style).build()
    locationComponent.activateLocationComponent(activationOptions)
    
    // Display the blue dot
    locationComponent.isLocationComponentEnabled = true
    
    // Keep camera following user location natively
    locationComponent.cameraMode = CameraMode.TRACKING
    
    // Add compass bearing direction to the dot
    locationComponent.renderMode = RenderMode.COMPASS
    
    // Zoom in nicely if a previous location is known
    locationComponent.lastKnownLocation?.let { location ->
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                LatLng(location.latitude, location.longitude),
                15.0 // optimal tracking zoom level
            ),
            2000 // 2 seconds animation
        )
    }
}
