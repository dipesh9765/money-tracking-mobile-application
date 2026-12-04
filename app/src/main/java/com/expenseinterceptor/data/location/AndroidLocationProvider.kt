package com.expenseinterceptor.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.expenseinterceptor.domain.port.AppSettings
import com.expenseinterceptor.domain.port.GeoPoint
import com.expenseinterceptor.domain.port.LocationProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * The phone's last known position, read from the system without starting a location request, so it
 * costs no battery. It is used only when the user turned on "Save payment locations" and allowed
 * location access. A position older than [MAX_AGE_MILLIS] is not used: it would point at where the
 * phone was earlier, not where the payment was made.
 */
class AndroidLocationProvider
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val settings: AppSettings,
) : LocationProvider {

  // The permission is checked in hasPermission(), which lint cannot see through.
  @SuppressLint("MissingPermission")
  override fun current(): GeoPoint? {
    if (!settings.saveLocation.value || !hasPermission()) return null
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    val now = System.currentTimeMillis()
    return manager
      .getProviders(true)
      .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
      .filter { now - it.time <= MAX_AGE_MILLIS }
      .maxByOrNull { it.time }
      ?.let { GeoPoint(it.latitude, it.longitude) }
  }

  private fun hasPermission(): Boolean =
    listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
      .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

  private companion object {
    const val MAX_AGE_MILLIS = 10 * 60 * 1000L
  }
}
