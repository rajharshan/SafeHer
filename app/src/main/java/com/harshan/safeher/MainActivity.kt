@file:Suppress("DEPRECATION")

package com.harshan.safeher

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.gms.location.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SafeHerHome()
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun SafeHerHome() {

    val context = LocalContext.current

    // ✅ UI STATES
    var locationText by remember { mutableStateOf("Location not fetched") }
    var alertSent by remember { mutableStateOf(false) }

    val fusedLocationClient =
        LocationServices.getFusedLocationProviderClient(context)

    /* ---------------- PERMISSION LAUNCHERS ---------------- */

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }

    val callPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }

    /* ---------------- SOS ANIMATION ---------------- */

    val infiniteTransition = rememberInfiniteTransition(label = "")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = ""
    )

    /* ---------------- UI ---------------- */

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            Text(
                text = "SafeHer",
                fontSize = 34.sp,
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(text = locationText)

            if (alertSent) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "🚨 Emergency Alert Sent!",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {

                    alertSent = true

                    /* ---------- VIBRATION ---------- */
                    val vibrator =
                        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(
                            VibrationEffect.createOneShot(
                                1000,
                                VibrationEffect.DEFAULT_AMPLITUDE
                            )
                        )
                    } else {
                        vibrator.vibrate(1000)
                    }

                    /* ---------- CALL PERMISSION ---------- */
                    if (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CALL_PHONE
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                    } else {
                        val callIntent = Intent(Intent.ACTION_CALL)
                        callIntent.data = "tel:112".toUri()
                        context.startActivity(callIntent)
                    }

                    /* ---------- LOCATION PERMISSION ---------- */
                    if (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        locationPermissionLauncher.launch(
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                        return@Button
                    }

                    /* ---------- GPS LOCATION ---------- */

                    val locationRequest =
                        LocationRequest.Builder(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            1000
                        ).build()

                    val locationCallback = object : LocationCallback() {
                        override fun onLocationResult(result: LocationResult) {

                            val location: Location? = result.lastLocation

                            location?.let {
                                val lat = it.latitude
                                val lng = it.longitude

                                locationText =
                                    "Location:\nhttps://maps.google.com/?q=$lat,$lng"
                            } ?: run {
                                locationText = "Location not available"
                            }

                            fusedLocationClient.removeLocationUpdates(this)
                        }
                    }

                    fusedLocationClient.requestLocationUpdates(
                        locationRequest,
                        locationCallback,
                        Looper.getMainLooper()
                    )
                },

                modifier = Modifier
                    .size(200.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale
                    )
            ) {
                Text("SOS", fontSize = 26.sp)
            }
        }
    }
}
