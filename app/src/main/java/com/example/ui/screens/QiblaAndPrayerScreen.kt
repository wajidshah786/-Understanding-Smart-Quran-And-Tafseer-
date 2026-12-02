package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.ui.theme.Gold700
import com.example.ui.theme.Gold900
import com.example.ui.theme.IndoPakQuranFontFamily
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.*

private val QiblaEmeraldDark = Color(0xFF052418)
private val QiblaEmeraldMid = Color(0xFF0C462F)
private val QiblaEmeraldLight = Color(0xFF156947)
private val QiblaEmeraldGlow = Color(0xFF229968)
private val QiblaGold = Color(0xFFD4AF37)
private val QiblaGoldBright = Color(0xFFFFD54F)
private val QiblaGoldLight = Color(0xFFF6E9B8)

data class CityLocation(
    val name: String,
    val nameUrdu: String,
    val country: String,
    val countryUrdu: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneOffsetHours: Double,
    val regionCategory: String = "پاکستان"
)

val MAJOR_CITIES = listOf(
    CityLocation("Karachi", "کراچی", "Pakistan", "پاکستان", 24.8607, 67.0011, 5.0, "پاکستان"),
    CityLocation("Quetta", "کوئٹہ", "Pakistan", "بلوچستان، پاکستان", 30.1798, 66.9750, 5.0, "بلوچستان"),
    CityLocation("Kalat", "قلات", "Pakistan", "بلوچستان، پاکستان", 29.0266, 66.5936, 5.0, "بلوچستان"),
    CityLocation("Khuzdar", "خضدار", "Pakistan", "بلوچستان، پاکستان", 27.8120, 66.6115, 5.0, "بلوچستان"),
    CityLocation("Mastung", "مستونگ", "Pakistan", "بلوچستان، پاکستان", 29.7997, 66.8455, 5.0, "بلوچستان"),
    CityLocation("Nushki", "نوشکی", "Pakistan", "بلوچستان، پاکستان", 29.5514, 66.0215, 5.0, "بلوچستان"),
    CityLocation("Gwadar", "گوادر", "Pakistan", "بلوچستان، پاکستان", 25.1216, 62.3254, 5.0, "بلوچستان"),
    CityLocation("Turbat", "تربت", "Pakistan", "بلوچستان، پاکستان", 26.0083, 63.0383, 5.0, "بلوچستان"),
    CityLocation("Panjgur", "پنجگور", "Pakistan", "بلوچستان، پاکستان", 26.9718, 64.0946, 5.0, "بلوچستان"),
    CityLocation("Chaman", "چمن", "Pakistan", "بلوچستان، پاکستان", 30.9210, 66.4597, 5.0, "بلوچستان"),
    CityLocation("Pishin", "پشین", "Pakistan", "بلوچستان، پاکستان", 30.5817, 66.9941, 5.0, "بلوچستان"),
    CityLocation("Loralai", "لورالائی", "Pakistan", "بلوچستان، پاکستان", 30.3705, 68.5979, 5.0, "بلوچستان"),
    CityLocation("Sibi", "سبی", "Pakistan", "بلوچستان، پاکستان", 29.5430, 67.8773, 5.0, "بلوچستان"),
    CityLocation("Zhob", "ژوب", "Pakistan", "بلوچستان، پاکستان", 31.3417, 69.4486, 5.0, "بلوچستان"),
    CityLocation("Hub", "حب", "Pakistan", "بلوچستان، پاکستان", 25.0256, 66.8894, 5.0, "بلوچستان"),
    CityLocation("Kharan", "خاران", "Pakistan", "بلوچستان، پاکستان", 28.5846, 65.4150, 5.0, "بلوچستان"),
    CityLocation("Dalbandin", "دالبندین", "Pakistan", "بلوچستان، پاکستان", 28.8854, 64.3964, 5.0, "بلوچستان"),
    CityLocation("Dera Murad Jamali", "ڈیرہ مراد جمالی", "Pakistan", "بلوچستان، پاکستان", 28.5497, 68.2231, 5.0, "بلوچستان"),
    CityLocation("Lahore", "لاہور", "Pakistan", "پاکستان", 31.5204, 74.3587, 5.0, "پاکستان"),
    CityLocation("Islamabad", "اسلام آباد", "Pakistan", "پاکستان", 33.6844, 73.0479, 5.0, "پاکستان"),
    CityLocation("Rawalpindi", "راولپنڈی", "Pakistan", "پاکستان", 33.5651, 73.0169, 5.0, "پاکستان"),
    CityLocation("Peshawar", "پشاور", "Pakistan", "پاکستان", 34.0151, 71.5249, 5.0, "پاکستان"),
    CityLocation("Multan", "ملتان", "Pakistan", "پاکستان", 30.1575, 71.5249, 5.0, "پاکستان"),
    CityLocation("Faisalabad", "فیصل آباد", "Pakistan", "پاکستان", 31.4504, 73.1350, 5.0, "پاکستان"),
    CityLocation("Hyderabad", "حیدرآباد", "Pakistan", "پاکستان", 25.3960, 68.3578, 5.0, "پاکستان"),
    CityLocation("Sukkur", "سکھر", "Pakistan", "پاکستان", 27.7052, 68.8574, 5.0, "پاکستان"),
    CityLocation("Bahawalpur", "بہاولپور", "Pakistan", "پاکستان", 29.3956, 71.6836, 5.0, "پاکستان"),
    CityLocation("Muzaffarabad", "مظفرآباد", "Pakistan", "آزاد کشمیر، پاکستان", 34.3700, 73.4711, 5.0, "پاکستان"),
    CityLocation("Gilgit", "گلگت", "Pakistan", "گلگت بلتستان، پاکستان", 35.9208, 74.3144, 5.0, "پاکستان"),
    CityLocation("Makkah", "مکہ مکرمہ", "Saudi Arabia", "سعودی عرب", 21.4225, 39.8262, 3.0, "حرمین و عالمِ اسلام"),
    CityLocation("Madinah", "مدینہ منورہ", "Saudi Arabia", "سعودی عرب", 24.5247, 39.5692, 3.0, "حرمین و عالمِ اسلام"),
    CityLocation("Riyadh", "ریاض", "Saudi Arabia", "سعودی عرب", 24.7136, 46.6753, 3.0, "حرمین و عالمِ اسلام"),
    CityLocation("Jeddah", "جدہ", "Saudi Arabia", "سعودی عرب", 21.5433, 39.1728, 3.0, "حرمین و عالمِ اسلام"),
    CityLocation("Dubai", "دبئی", "UAE", "متحدہ عرب امارات", 25.2048, 55.2708, 4.0, "حرمین و عالمِ اسلام"),
    CityLocation("Abu Dhabi", "ابوظہبی", "UAE", "متحدہ عرب امارات", 24.4539, 54.3773, 4.0, "حرمین و عالمِ اسلام"),
    CityLocation("Muscat", "مسقط", "Oman", "عمان", 23.5880, 58.3829, 4.0, "حرمین و عالمِ اسلام"),
    CityLocation("Doha", "دوحہ", "Qatar", "قطر", 25.2854, 51.5310, 3.0, "حرمین و عالمِ اسلام"),
    CityLocation("Istanbul", "استنبول", "Turkey", "ترکیہ", 41.0082, 28.9784, 3.0, "حرمین و عالمِ اسلام"),
    CityLocation("Cairo", "قاہرہ", "Egypt", "مصر", 30.0444, 31.2357, 2.0, "حرمین و عالمِ اسلام"),
    CityLocation("London", "لندن", "UK", "برطانیہ", 51.5074, -0.1278, 0.0, "عالمی"),
    CityLocation("New York", "نیویارک", "USA", "امریکہ", 40.7128, -74.0060, -5.0, "عالمی"),
    CityLocation("Toronto", "ٹورنٹو", "Canada", "کینیڈا", 43.6532, -79.3832, -5.0, "عالمی"),
    CityLocation("Sydney", "سڈنی", "Australia", "آسٹریلیا", -33.8688, 151.2093, 10.0, "عالمی")
)

enum class PrayerCalcAuthority(
    val id: String,
    val titleUrdu: String,
    val titleEn: String,
    val fajrAngle: Double,
    val ishaAngle: Double
) {
    KARACHI("KARACHI", "جامعہ علوم اسلامیہ کراچی", "Univ. of Islamic Sciences, Karachi", -18.0, -18.0),
    MAKKAH("MAKKAH", "ام القریٰ مکہ مکرمہ", "Umm al-Qura Univ., Makkah", -18.5, -18.5),
    MWL("MWL", "رابطہ عالم اسلامی", "Muslim World League (MWL)", -18.0, -17.0),
    ISNA("ISNA", "اسلامک سوسائٹی (ISNA)", "Islamic Society of North America", -15.0, -15.0)
}

data class PrayerTimeItem(
    val id: String,
    val nameEnglish: String,
    val nameUrdu: String,
    val nameArabic: String,
    val rakatInfoUrdu: String,
    val hourDecimal: Double,
    val timeFormatted: String,
    val isCurrent: Boolean = false,
    val isNext: Boolean = false,
    val isFarz: Boolean = true,
    val icon: ImageVector = Icons.Filled.NotificationsActive
)

data class NawafilTimingSummary(
    val tahajjudTime: String,
    val seharEndTime: String,
    val ishraqTime: String,
    val chashtTime: String,
    val zawalTime: String,
    val iftarTime: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaAndPrayerScreen(
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("quran_qibla_prayer_prefs", Context.MODE_PRIVATE)
    }

    var selectedCityIndex by remember {
        mutableIntStateOf(prefs.getInt("selected_city_index", 0).coerceIn(0, MAJOR_CITIES.lastIndex))
    }
    var useMobileGpsLocation by remember {
        mutableStateOf(prefs.getBoolean("use_mobile_gps_location", true))
    }
    var isHanafiFiqh by remember {
        mutableStateOf(prefs.getBoolean("is_hanafi_fiqh", true))
    }
    var selectedAuthority by remember {
        val savedId = prefs.getString("calc_authority", PrayerCalcAuthority.KARACHI.id)
        mutableStateOf(PrayerCalcAuthority.entries.find { it.id == savedId } ?: PrayerCalcAuthority.KARACHI)
    }

    // Per-prayer notification toggles
    val enabledAlarms = remember {
        mutableStateMapOf(
            "Fajr" to prefs.getBoolean("alarm_Fajr", true),
            "Sunrise" to prefs.getBoolean("alarm_Sunrise", false),
            "Dhuhr" to prefs.getBoolean("alarm_Dhuhr", true),
            "Asr" to prefs.getBoolean("alarm_Asr", true),
            "Maghrib" to prefs.getBoolean("alarm_Maghrib", true),
            "Isha" to prefs.getBoolean("alarm_Isha", true)
        )
    }

    // ── REAL-TIME MOBILE GPS / NETWORK LOCATION TRACKING STATE ──
    fun checkHasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun checkIsDeviceLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return try {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        } catch (e: Exception) {
            false
        }
    }

    var hasLocationPermission by remember { mutableStateOf(checkHasLocationPermission()) }
    var isDeviceLocationEnabled by remember { mutableStateOf(checkIsDeviceLocationEnabled()) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var gpsAccuracyMeters by remember { mutableStateOf<Float?>(null) }

    // Restore last known GPS coordinates if previously tracked
    var gpsTrackedCity by remember {
        val savedLat = prefs.getFloat("last_gps_lat", Float.NaN)
        val savedLng = prefs.getFloat("last_gps_lng", Float.NaN)
        val savedNameEn = prefs.getString("last_gps_name_en", null)
        val savedNameUr = prefs.getString("last_gps_name_ur", null)
        val savedCountryEn = prefs.getString("last_gps_country_en", null)
        val savedCountryUr = prefs.getString("last_gps_country_ur", null)
        if (!savedLat.isNaN() && !savedLng.isNaN() && savedNameEn != null && savedNameUr != null) {
            val latD = savedLat.toDouble()
            val lngD = savedLng.toDouble()
            val nearest = MAJOR_CITIES.minByOrNull { c ->
                (c.latitude - latD).pow(2.0) + (c.longitude - lngD).pow(2.0)
            }
            val distKm = nearest?.let { calculateDistanceBetweenKm(latD, lngD, it.latitude, it.longitude) } ?: 9999.0
            val tzHours = resolveLocationTimeZoneOffsetHours(latD, lngD, nearest, distKm)
            mutableStateOf<CityLocation?>(
                CityLocation(
                    name = savedNameEn,
                    nameUrdu = savedNameUr,
                    country = savedCountryEn ?: "Mobile GPS",
                    countryUrdu = savedCountryUr ?: "موبائل لوکیشن",
                    latitude = latD,
                    longitude = lngD,
                    timeZoneOffsetHours = tzHours,
                    regionCategory = "GPS"
                )
            )
        } else {
            mutableStateOf<CityLocation?>(null)
        }
    }

    fun updateFromAndroidLocation(loc: Location) {
        val lat = loc.latitude
        val lng = loc.longitude
        gpsAccuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null
        isFetchingGps = false

        // Find nearest city in MAJOR_CITIES for immediate Urdu name & accurate regional timezone
        val nearest = MAJOR_CITIES.minByOrNull { c ->
            (c.latitude - lat).pow(2.0) + (c.longitude - lng).pow(2.0)
        } ?: MAJOR_CITIES.first()
        val distToNearestKm = calculateDistanceBetweenKm(lat, lng, nearest.latitude, nearest.longitude)
        val tzHours = resolveLocationTimeZoneOffsetHours(lat, lng, nearest, distToNearestKm)

        val initialNameEn = if (distToNearestKm <= 45.0) nearest.name else "Live GPS (${String.format(Locale.US, "%.2f", lat)}°N)"
        val initialNameUr = if (distToNearestKm <= 45.0) "${nearest.nameUrdu} (موبائل لوکیشن)" else "موبائل لوکیشن (${nearest.nameUrdu} کے قریب)"

        val immediateCity = CityLocation(
            name = initialNameEn,
            nameUrdu = initialNameUr,
            country = nearest.country,
            countryUrdu = "لائیو GPS • ${nearest.countryUrdu}",
            latitude = lat,
            longitude = lng,
            timeZoneOffsetHours = tzHours,
            regionCategory = "GPS"
        )
        gpsTrackedCity = immediateCity

        // Also reverse-geocode on IO thread for exact sub-locality / city name if Geocoder is present
        coroutineScope.launch(Dispatchers.IO) {
            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(lat, lng, 1)
                    val addr = addresses?.firstOrNull()
                    if (addr != null) {
                        val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea
                        val subLoc = addr.subLocality
                        val countryName = addr.countryName ?: nearest.country
                        if (!locality.isNullOrBlank()) {
                            val resolvedEn = if (!subLoc.isNullOrBlank() && !subLoc.equals(locality, ignoreCase = true)) {
                                "$subLoc, $locality"
                            } else {
                                locality
                            }
                            val matchedKnown = MAJOR_CITIES.find {
                                it.name.equals(locality, ignoreCase = true) ||
                                    locality.contains(it.name, ignoreCase = true)
                            }
                            val resolvedUr = matchedKnown?.nameUrdu ?: if (distToNearestKm <= 35.0) nearest.nameUrdu else locality
                            val updatedGpsCity = CityLocation(
                                name = resolvedEn,
                                nameUrdu = "$resolvedUr (لائیو GPS)",
                                country = countryName,
                                countryUrdu = "موبائل لوکیشن • ${matchedKnown?.countryUrdu ?: nearest.countryUrdu}",
                                latitude = lat,
                                longitude = lng,
                                timeZoneOffsetHours = tzHours,
                                regionCategory = "GPS"
                            )
                            withContext(Dispatchers.Main) {
                                gpsTrackedCity = updatedGpsCity
                                prefs.edit()
                                    .putFloat("last_gps_lat", lat.toFloat())
                                    .putFloat("last_gps_lng", lng.toFloat())
                                    .putString("last_gps_name_en", updatedGpsCity.name)
                                    .putString("last_gps_name_ur", updatedGpsCity.nameUrdu)
                                    .putString("last_gps_country_en", updatedGpsCity.country)
                                    .putString("last_gps_country_ur", updatedGpsCity.countryUrdu)
                                    .apply()
                            }
                            return@launch
                        }
                    }
                }
            } catch (_: Exception) {
                // Geocoder unavailable offline; keep nearest city fallback
            }
            withContext(Dispatchers.Main) {
                prefs.edit()
                    .putFloat("last_gps_lat", lat.toFloat())
                    .putFloat("last_gps_lng", lng.toFloat())
                    .putString("last_gps_name_en", immediateCity.name)
                    .putString("last_gps_name_ur", immediateCity.nameUrdu)
                    .putString("last_gps_country_en", immediateCity.country)
                    .putString("last_gps_country_ur", immediateCity.countryUrdu)
                    .apply()
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun triggerImmediateLocationFetch() {
        hasLocationPermission = checkHasLocationPermission()
        isDeviceLocationEnabled = checkIsDeviceLocationEnabled()
        if (!hasLocationPermission || !isDeviceLocationEnabled) return

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        isFetchingGps = true
        try {
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var bestLoc: Location? = null
            for (p in providers) {
                if ( runCatching { lm.isProviderEnabled(p) }.getOrDefault(false) ) {
                    val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
                    if (loc != null && (bestLoc == null || loc.time > bestLoc.time)) {
                        bestLoc = loc
                    }
                }
            }
            if (bestLoc != null) {
                updateFromAndroidLocation(bestLoc)
            }
        } catch (_: Exception) {
            isFetchingGps = false
        }
    }

    // Asked when a prayer bell is switched on and notifications are not allowed yet (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* the reminder card re-reads the permission state on resume */ }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        isDeviceLocationEnabled = checkIsDeviceLocationEnabled()
        if (granted) {
            useMobileGpsLocation = true
            prefs.edit().putBoolean("use_mobile_gps_location", true).apply()
            triggerImmediateLocationFetch()
        }
    }

    // Observe lifecycle resume (e.g. when user returns from turning ON mobile Location in Settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val permNow = checkHasLocationPermission()
                val gpsOnNow = checkIsDeviceLocationEnabled()
                hasLocationPermission = permNow
                isDeviceLocationEnabled = gpsOnNow
                if (permNow && gpsOnNow && useMobileGpsLocation) {
                    triggerImmediateLocationFetch()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Periodic check so if the user toggles Location ON from Quick Settings shade, it auto-detects immediately
    LaunchedEffect(Unit) {
        while (true) {
            val permNow = checkHasLocationPermission()
            val gpsOnNow = checkIsDeviceLocationEnabled()
            val wasOff = !isDeviceLocationEnabled
            hasLocationPermission = permNow
            isDeviceLocationEnabled = gpsOnNow
            if (wasOff && gpsOnNow && permNow) {
                useMobileGpsLocation = true
                prefs.edit().putBoolean("use_mobile_gps_location", true).apply()
                triggerImmediateLocationFetch()
            }
            delay(2500L)
        }
    }

    // Continuous live LocationListener while permission + device location + useMobileGpsLocation are active
    @SuppressLint("MissingPermission")
    DisposableEffect(hasLocationPermission, isDeviceLocationEnabled, useMobileGpsLocation) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (useMobileGpsLocation) {
                    updateFromAndroidLocation(location)
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {
                isDeviceLocationEnabled = checkIsDeviceLocationEnabled()
            }
            override fun onProviderDisabled(provider: String) {
                isDeviceLocationEnabled = checkIsDeviceLocationEnabled()
            }
        }

        if (lm != null && hasLocationPermission && isDeviceLocationEnabled && useMobileGpsLocation) {
            triggerImmediateLocationFetch()
            try {
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000L, 10f, listener)
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 10f, listener)
                }
            } catch (e: Exception) { com.example.util.SafeLog.ignored("QiblaAndPrayerScreen", e) }
        }

        onDispose {
            try {
                lm?.removeUpdates(listener)
            } catch (e: Exception) { com.example.util.SafeLog.ignored("QiblaAndPrayerScreen", e) }
        }
    }

    val isLiveGpsActive = useMobileGpsLocation && hasLocationPermission && isDeviceLocationEnabled && gpsTrackedCity != null
    val city = if (useMobileGpsLocation && gpsTrackedCity != null) {
        gpsTrackedCity!!
    } else {
        MAJOR_CITIES[selectedCityIndex]
    }

    // Hardware Sensor State + Interactive Manual Offset for Emulator / Calibration
    var sensorAzimuth by remember { mutableFloatStateOf(0f) }
    var manualCompassOffset by remember { mutableFloatStateOf(0f) }
    var hasHardwareCompass by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ORIENTATION)

        hasHardwareCompass = rotationSensor != null

        val listener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val orientation = FloatArray(3)

            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val degrees = (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
                    sensorAzimuth = degrees.toFloat()
                } else if (event.sensor.type == Sensor.TYPE_ORIENTATION) {
                    sensorAzimuth = ((event.values[0].toDouble() + 360.0) % 360.0).toFloat()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotationSensor != null) {
            sensorManager?.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    val effectiveAzimuth = ((sensorAzimuth + manualCompassOffset) % 360f + 360f) % 360f

    // Qibla Bearing & Distance to Makkah (21.4225° N, 39.8262° E)
    val qiblaBearing = remember(city) {
        calculateQiblaAngle(city.latitude, city.longitude)
    }
    val distanceToMakkahKm = remember(city) {
        calculateDistanceToMakkahKm(city.latitude, city.longitude)
    }
    val formattedDistanceKm = remember(distanceToMakkahKm) {
        NumberFormat.getNumberInstance(Locale.US).format(distanceToMakkahKm.roundToInt())
    }

    // Angular delta between current phone heading and Qibla bearing (-180° to +180°)
    val qiblaDeltaDegrees = remember(effectiveAzimuth, qiblaBearing) {
        val rawDiff = (qiblaBearing - effectiveAzimuth + 540.0) % 360.0 - 180.0
        rawDiff
    }
    val isAlignedWithQibla = abs(qiblaDeltaDegrees) <= 6.0

    val animatedCompassRotation by animateFloatAsState(
        targetValue = -effectiveAzimuth,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 180f),
        label = "compass_rotation"
    )

    // Live ticking clock state for Next Prayer Countdown
    var currentTickMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTickMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Calculate Prayer Times & Nawafil for selected/tracked location's exact coordinates & timezone
    val (prayerTimes, nawafilSummary, countdownInfo) = remember(city, isHanafiFiqh, selectedAuthority, currentTickMillis / 10000L) {
        calculateFullPrayerSchedule(
            city = city,
            isHanafi = isHanafiFiqh,
            authority = selectedAuthority,
            currentMillis = currentTickMillis
        )
    }

    // Live local time at the selected/tracked location
    val locationLocalTimeStr = remember(currentTickMillis, city.timeZoneOffsetHours) {
        val locCal = getLocationCalendar(city.timeZoneOffsetHours, currentTickMillis)
        val h = locCal.get(Calendar.HOUR_OF_DAY)
        val m = locCal.get(Calendar.MINUTE)
        val s = locCal.get(Calendar.SECOND)
        val isPm = h >= 12
        val displayH = if (h % 12 == 0) 12 else h % 12
        String.format(Locale.US, "%02d:%02d:%02d %s", displayH, m, s, if (isPm) "PM" else "AM")
    }

    // Live second-by-second countdown string to next prayer in the location's timezone
    val liveCountdownText = remember(currentTickMillis, countdownInfo.third, city.timeZoneOffsetHours) {
        val nowCal = getLocationCalendar(city.timeZoneOffsetHours, currentTickMillis)
        val nowSecondsOfDay = nowCal.get(Calendar.HOUR_OF_DAY) * 3600 +
            nowCal.get(Calendar.MINUTE) * 60 +
            nowCal.get(Calendar.SECOND)
        val targetSecondsOfDay = (countdownInfo.third * 3600.0).roundToInt()
        val diffSeconds = if (targetSecondsOfDay >= nowSecondsOfDay) {
            targetSecondsOfDay - nowSecondsOfDay
        } else {
            (24 * 3600 - nowSecondsOfDay) + targetSecondsOfDay
        }
        val hrs = diffSeconds / 3600
        val mins = (diffSeconds % 3600) / 60
        val secs = diffSeconds % 60
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }

    val hijriDateUrdu = remember(currentTickMillis / 60000L, city.timeZoneOffsetHours) {
        getApproximateHijriDateUrdu(context, city.timeZoneOffsetHours, currentTickMillis)
    }
    val gregorianDateStr = remember(currentTickMillis / 60000L, city.timeZoneOffsetHours) {
        val locCal = getLocationCalendar(city.timeZoneOffsetHours, currentTickMillis)
        val sdf = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
        sdf.timeZone = locCal.timeZone
        sdf.format(locCal.time)
    }

    var showCityPicker by remember { mutableStateOf(false) }
    var citySearchQuery by remember { mutableStateOf("") }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = QiblaEmeraldDark,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(QiblaEmeraldDark, QiblaEmeraldMid, QiblaEmeraldDark)
                            )
                        )
                        .statusBarsPadding() // header text below the clock, green behind it
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            onClick = onNavigateBack,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, QiblaGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("qibla_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = QiblaGoldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(QiblaGold.copy(alpha = 0.22f))
                                .border(1.dp, QiblaGold.copy(alpha = 0.75f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Explore,
                                contentDescription = null,
                                tint = QiblaGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Qibla Compass & Prayer Timings",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "سمتِ قبلہ، اوقاتِ نماز، سحری و افطار اور نوافل",
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = QiblaGoldLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Interactive City & Live GPS Selector Button in Top Bar
                    Surface(
                        onClick = { showCityPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isLiveGpsActive) Color(0xFF195E3F) else QiblaGold,
                        border = BorderStroke(1.dp, if (isLiveGpsActive) QiblaGoldBright else Color.White.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("open_city_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiveGpsActive) Icons.Filled.MyLocation else Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = if (isLiveGpsActive) QiblaGoldBright else QiblaEmeraldDark,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isLiveGpsActive) "GPS • ${city.name}" else "${city.nameUrdu} • ${city.name}",
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = if (isLiveGpsActive) Color.White else QiblaEmeraldDark,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = null,
                                tint = if (isLiveGpsActive) QiblaGoldBright else QiblaEmeraldDark,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp)
        ) {
            // ── 0. LIVE MOBILE GPS LOCATION TRACKER BANNER ──
            item {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = QiblaEmeraldDark,
                    border = BorderStroke(
                        width = if (isLiveGpsActive) 1.4.dp else 1.1.dp,
                        color = if (isLiveGpsActive) QiblaGoldBright else QiblaGold.copy(alpha = 0.8f)
                    ),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (isLiveGpsActive) {
                                        listOf(Color(0xFF0E5237), QiblaEmeraldMid, QiblaEmeraldDark)
                                    } else {
                                        listOf(QiblaEmeraldDark, QiblaEmeraldMid, QiblaEmeraldDark)
                                    }
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(QiblaGold.copy(alpha = 0.22f))
                                    .border(
                                        1.dp,
                                        if (isLiveGpsActive) QiblaGoldBright else QiblaGold,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isLiveGpsActive) Icons.Filled.GpsFixed else Icons.Filled.LocationSearching,
                                    contentDescription = null,
                                    tint = QiblaGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isLiveGpsActive -> "موبائل لوکیشن فعال ہے • Live GPS Active"
                                            !hasLocationPermission -> "موبائل لوکیشن کی اجازت دیں • Enable GPS"
                                            !isDeviceLocationEnabled -> "موبائل کی لوکیشن آن کریں • Turn On GPS"
                                            useMobileGpsLocation && isFetchingGps -> "موبائل لوکیشن تلاش کی جا رہی ہے..."
                                            else -> "دستی شہر منتخب ہے • Manual City Mode"
                                        },
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaGoldBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = when {
                                        isLiveGpsActive -> "کوآرڈینیٹس: ${String.format(Locale.US, "%.4f°N, %.4f°E", city.latitude, city.longitude)}${gpsAccuracyMeters?.let { " • درستگی ±${it.roundToInt()}m" } ?: ""}"
                                        !hasLocationPermission -> "آپ جہاں بھی ہوں گے، قبلہ اور نماز کے اوقات خودکار سیٹ ہوں گے"
                                        !isDeviceLocationEnabled -> "موبائل کی لوکیشن آن ہوتے ہی ایپ خودکار طور پر آپ کی جگہ ٹریک کرے گی"
                                        else -> "موجودہ شہر: ${city.nameUrdu} (${city.name}) • لائیو GPS یا دوسرا شہر منتخب کریں"
                                    },
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.5.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Action Button: Activate / Refresh Live GPS or Open Device Location Settings
                            Surface(
                                onClick = {
                                    when {
                                        !hasLocationPermission -> {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                        !isDeviceLocationEnabled -> {
                                            useMobileGpsLocation = true
                                            prefs.edit().putBoolean("use_mobile_gps_location", true).apply()
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                            }
                                        }
                                        else -> {
                                            useMobileGpsLocation = true
                                            prefs.edit().putBoolean("use_mobile_gps_location", true).apply()
                                            triggerImmediateLocationFetch()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = QiblaGold,
                                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("activate_live_gps_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isLiveGpsActive) Icons.Filled.Refresh else Icons.Filled.MyLocation,
                                        contentDescription = null,
                                        tint = QiblaEmeraldDark,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = when {
                                            !hasLocationPermission -> "اجازت دیں"
                                            !isDeviceLocationEnabled -> "لوکیشن آن کریں"
                                            isLiveGpsActive -> "تازہ کریں"
                                            else -> "لائیو GPS"
                                        },
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaEmeraldDark
                                    )
                                }
                            }

                            // Open Upgraded City & Location Hub Modal
                            Surface(
                                onClick = { showCityPicker = true },
                                shape = RoundedCornerShape(9.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.9.dp, QiblaGold)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationCity,
                                        contentDescription = null,
                                        tint = QiblaGoldBright,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "شہر بدلیں",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── 1. ROYAL NEXT PRAYER LIVE COUNTDOWN, HIJRI DATE & SEHRI/IFTAR HERO CARD ──
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = QiblaEmeraldDark),
                    border = BorderStroke(1.2.dp, QiblaGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(QiblaEmeraldMid, QiblaEmeraldDark, Color(0xFF031910))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Top Row: Location + Hijri & Gregorian Calendar Badges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = QiblaGold.copy(alpha = 0.22f),
                                    border = BorderStroke(0.8.dp, QiblaGold)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mosque,
                                        contentDescription = null,
                                        tint = QiblaGoldBright,
                                        modifier = Modifier
                                            .padding(6.dp)
                                            .size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${city.nameUrdu} (${city.countryUrdu}) • ${city.name}",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "مقامی وقت: $locationLocalTimeStr • فاصلہ مکہ: $formattedDistanceKm km • قبلہ: ${qiblaBearing.roundToInt()}°",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaGoldLight.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.28f),
                                border = BorderStroke(0.8.dp, QiblaGold.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = hijriDateUrdu,
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaGoldBright,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = gregorianDateStr,
                                        fontSize = 9.sp,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Middle Banner: Next Prayer Live Countdown + Sehri & Iftar Strip
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = Color.White.copy(alpha = 0.09f),
                            border = BorderStroke(0.9.dp, QiblaGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "اگلی نماز • NEXT PRAYER",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = QiblaGoldLight,
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = countdownInfo.first,
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color.White
                                        )
                                        Text(
                                            text = "(${countdownInfo.second})",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = QiblaGoldBright
                                        )
                                    }
                                }

                                // Live Countdown Clock Badge
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = QiblaGold,
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.6f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "باقی وقت • Remaining",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = QiblaEmeraldDark
                                        )
                                        Text(
                                            text = liveCountdownText,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = QiblaEmeraldDark
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Row: Sehri, Iftar & Fiqh Mode Quick Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.26f),
                                border = BorderStroke(0.7.dp, QiblaGold.copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "🌙 ختمِ سحری:",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaGoldLight
                                    )
                                    Text(
                                        text = nawafilSummary.seharEndTime,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.26f),
                                border = BorderStroke(0.7.dp, QiblaGold.copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "🌇 وقتِ افطار:",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaGoldLight
                                    )
                                    Text(
                                        text = nawafilSummary.iftarTime,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = QiblaGoldBright
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. ROYAL ASTROLABE QIBLA COMPASS CARD WITH PRECISION ALIGNMENT DETECTOR ──
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (isAlignedWithQibla) 1.8.dp else 1.2.dp,
                        color = if (isAlignedWithQibla) QiblaEmeraldGlow else QiblaGold
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Royal Emerald Header Banner for Compass Section
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(QiblaEmeraldDark, QiblaEmeraldMid, QiblaEmeraldDark)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = QiblaGold.copy(alpha = 0.22f),
                                        border = BorderStroke(0.9.dp, QiblaGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Explore,
                                            contentDescription = null,
                                            tint = QiblaGoldBright,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(16.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "ROYAL QIBLA ASTROLABE • شاہی قبلہ نما کمپس",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QiblaGoldLight,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.5.sp,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                        Text(
                                            text = "کعبہ شریف کا زاویہ: ${qiblaBearing.roundToInt()}° (شمال سے گھڑی وار)",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isAlignedWithQibla) QiblaGoldBright else Color.Black.copy(alpha = 0.35f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAlignedWithQibla) Color.White else QiblaGold
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isAlignedWithQibla) Icons.Filled.CheckCircle else Icons.Filled.Explore,
                                            contentDescription = null,
                                            tint = if (isAlignedWithQibla) QiblaEmeraldDark else QiblaGoldBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isAlignedWithQibla) {
                                                "قبلہ رخ بالکل درست ہے ✓"
                                            } else {
                                                val turnDir = if (qiblaDeltaDegrees > 0) "دائیں مڑیں ↻" else "بائیں مڑیں ↺"
                                                "$turnDir (${abs(qiblaDeltaDegrees.roundToInt())}°)"
                                            },
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = if (isAlignedWithQibla) QiblaEmeraldDark else QiblaGoldBright
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Live Compass Telemetry Strip (Heading, Qibla Bearing, Sensor Mode)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = QiblaEmeraldDark.copy(alpha = 0.07f),
                                    border = BorderStroke(0.8.dp, QiblaGold.copy(alpha = 0.55f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "فون کا رخ:",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${effectiveAzimuth.roundToInt()}°",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = QiblaEmeraldDark
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = QiblaGold.copy(alpha = 0.16f),
                                    border = BorderStroke(0.8.dp, QiblaGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🕋 سمتِ قبلہ:",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Gold900
                                        )
                                        Text(
                                            text = "${qiblaBearing.roundToInt()}°",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = QiblaEmeraldDark
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = QiblaEmeraldDark.copy(alpha = 0.07f),
                                    border = BorderStroke(0.8.dp, QiblaGold.copy(alpha = 0.55f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "فرق زاویہ:",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${abs(qiblaDeltaDegrees.roundToInt())}°",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isAlignedWithQibla) QiblaEmeraldMid else Color(0xFFB71C1C)
                                        )
                                    }
                                }
                            }

                        // Top Fixed Reference Pointer (Phone Heading Reference)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = null,
                                tint = if (isAlignedWithQibla) QiblaEmeraldGlow else QiblaGold,
                                modifier = Modifier.size(20.dp)
                            )

                            // Luxury Multi-Ring Astrolabe Compass Dial
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(236.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                QiblaEmeraldMid,
                                                QiblaEmeraldDark,
                                                Color(0xFF02130C)
                                            )
                                        )
                                    )
                                    .border(
                                        width = if (isAlignedWithQibla) 3.dp else 2.dp,
                                        brush = Brush.sweepGradient(
                                            colors = listOf(
                                                QiblaGold,
                                                QiblaGoldBright,
                                                QiblaGold,
                                                QiblaGoldBright,
                                                QiblaGold
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                            ) {
                                // Rotating Compass Dial Canvas (72 degree ticks + ornamental circles + Qibla ray)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .rotate(animatedCompassRotation),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val center = Offset(size.width / 2f, size.height / 2f)
                                        val outerRadius = size.minDimension / 2f - 10.dp.toPx()
                                        val innerRingRadius = outerRadius - 24.dp.toPx()
                                        val coreRingRadius = innerRingRadius - 32.dp.toPx()

                                        // Ornamental concentric circles
                                        drawCircle(
                                            color = QiblaGold.copy(alpha = 0.35f),
                                            radius = outerRadius,
                                            center = center,
                                            style = Stroke(width = 1.2.dp.toPx())
                                        )
                                        drawCircle(
                                            color = QiblaGold.copy(alpha = 0.25f),
                                            radius = innerRingRadius,
                                            center = center,
                                            style = Stroke(width = 1.dp.toPx())
                                        )
                                        drawCircle(
                                            color = Color.White.copy(alpha = 0.12f),
                                            radius = coreRingRadius,
                                            center = center,
                                            style = Stroke(width = 0.8.dp.toPx())
                                        )

                                        // 72 Precision Degree Ticks around the perimeter (every 5°)
                                        for (deg in 0 until 360 step 5) {
                                            val angleRad = Math.toRadians((deg - 90).toDouble())
                                            val isCardinal = deg % 90 == 0
                                            val isMajor = deg % 30 == 0
                                            val tickLen = when {
                                                isCardinal -> 11.dp.toPx()
                                                isMajor -> 7.dp.toPx()
                                                else -> 4.dp.toPx()
                                            }
                                            val startR = outerRadius - tickLen
                                            val startPos = Offset(
                                                x = center.x + (startR * cos(angleRad)).toFloat(),
                                                y = center.y + (startR * sin(angleRad)).toFloat()
                                            )
                                            val endPos = Offset(
                                                x = center.x + (outerRadius * cos(angleRad)).toFloat(),
                                                y = center.y + (outerRadius * sin(angleRad)).toFloat()
                                            )
                                            drawLine(
                                                color = when {
                                                    deg == 0 -> Color(0xFFFF5252)
                                                    isCardinal -> QiblaGoldBright
                                                    isMajor -> QiblaGold.copy(alpha = 0.8f)
                                                    else -> Color.White.copy(alpha = 0.32f)
                                                },
                                                start = startPos,
                                                end = endPos,
                                                strokeWidth = if (isCardinal) 2.2.dp.toPx() else if (isMajor) 1.4.dp.toPx() else 0.8.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }

                                        // Subtle Crosshair lines
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.10f),
                                            start = Offset(center.x, center.y - innerRingRadius),
                                            end = Offset(center.x, center.y + innerRingRadius),
                                            strokeWidth = 0.8.dp.toPx()
                                        )
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.10f),
                                            start = Offset(center.x - innerRingRadius, center.y),
                                            end = Offset(center.x + innerRingRadius, center.y),
                                            strokeWidth = 0.8.dp.toPx()
                                        )

                                        // Golden Qibla Ray from center toward Qibla angle
                                        val qiblaRad = Math.toRadians(qiblaBearing - 90.0)
                                        val rayEnd = Offset(
                                            x = center.x + ((innerRingRadius - 6.dp.toPx()) * cos(qiblaRad)).toFloat(),
                                            y = center.y + ((innerRingRadius - 6.dp.toPx()) * sin(qiblaRad)).toFloat()
                                        )
                                        drawLine(
                                            brush = Brush.linearGradient(
                                                colors = listOf(QiblaGold.copy(alpha = 0.2f), QiblaGoldBright),
                                                start = center,
                                                end = rayEnd
                                            ),
                                            start = center,
                                            end = rayEnd,
                                            strokeWidth = 3.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }

                                    // Cardinal Direction Labels (N, S, E, W with Urdu)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 18.dp)
                                    ) {
                                        Text(
                                            text = "N • شمال",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFFF6E6E)
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 18.dp)
                                    ) {
                                        Text(
                                            text = "S • جنوب",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = QiblaGoldLight
                                        )
                                    }
                                    Text(
                                        text = "E\nمشرق",
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = QiblaGoldLight,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 18.dp)
                                    )
                                    Text(
                                        text = "W\nمغرب",
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = QiblaGoldLight,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(start = 18.dp)
                                    )

                                    // Qibla Kaaba Golden Pointer rotated to Qibla Bearing
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .rotate(qiblaBearing.toFloat()),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(top = 34.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = QiblaGoldBright,
                                                border = BorderStroke(1.dp, Color.White),
                                                shadowElevation = 4.dp
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = "🕋 قبلہ",
                                                        style = TextStyle(
                                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                        ),
                                                        color = QiblaEmeraldDark
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Filled.Navigation,
                                                contentDescription = "Qibla Direction",
                                                tint = QiblaGoldBright,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }

                                // Center Ornamental Hub showing live heading degree
                                Surface(
                                    shape = CircleShape,
                                    color = QiblaEmeraldDark,
                                    border = BorderStroke(1.5.dp, QiblaGold),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${effectiveAzimuth.roundToInt()}°",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = QiblaGoldBright
                                        )
                                        Text(
                                            text = "قبلہ ${qiblaBearing.roundToInt()}°",
                                            fontSize = 8.5.sp,
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }
                                }
                            }
                        }

                        // Interactive Compass Alignment & Calibration Studio Bar (High-Contrast Royal Emerald & Gold)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = QiblaEmeraldDark,
                            border = BorderStroke(1.dp, QiblaGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(QiblaEmeraldDark, QiblaEmeraldMid, QiblaEmeraldDark)
                                        )
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (hasHardwareCompass) {
                                            "فون کو ہموار سطح پر رکھیں یا دستی طور پر قبلہ رخ ملائیں"
                                        } else {
                                            "سمولیشن / دستی کمپس کنٹرول (قبلہ رخ سیدھا کرنے کے لیے ٹیپ کریں)"
                                        },
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaGoldLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { manualCompassOffset = (manualCompassOffset - 15f + 360f) % 360f },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(0.9.dp, QiblaGold)
                                    ) {
                                        Text(
                                            text = "↺ -15°",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }

                                    Surface(
                                        onClick = {
                                            // Instantly align compass pointer to exact Qibla angle
                                            manualCompassOffset = (qiblaBearing.toFloat() - sensorAzimuth + 360f) % 360f
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = QiblaGold,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                        modifier = Modifier.testTag("align_qibla_button")
                                    ) {
                                        Text(
                                            text = "🕋 قبلہ رخ ملائیں",
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = QiblaEmeraldDark
                                        )
                                    }

                                    Surface(
                                        onClick = { manualCompassOffset = (manualCompassOffset + 15f) % 360f },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(0.9.dp, QiblaGold)
                                    ) {
                                        Text(
                                            text = "+15° ↻",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }

            // ── 3. FIQH (مسلک: حنفی / شافعی) & CALCULATION AUTHORITY SELECTOR CARD ──
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, QiblaGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Royal Emerald Header Strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(QiblaEmeraldDark, QiblaEmeraldMid, QiblaEmeraldDark)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "FIQH & CALCULATION • فقہی مسلک اور فلکیاتی معیار",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QiblaGoldLight,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.5.sp,
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                    Text(
                                        text = "نمازِ عصر اور فجر و عشاء کے زاویے کا انتخاب",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White
                                    )
                                }

                                // Fiqh Toggle Buttons in Header
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val fiqhOptions = listOf(
                                        true to "فقہ حنفی (مثلین)",
                                        false to "شافعی / جمہور"
                                    )
                                    fiqhOptions.forEach { (hanafiVal, labelUrdu) ->
                                        val selected = isHanafiFiqh == hanafiVal
                                        Surface(
                                            onClick = {
                                                isHanafiFiqh = hanafiVal
                                                prefs.edit().putBoolean("is_hanafi_fiqh", hanafiVal).apply()
                                            },
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (selected) QiblaGold else Color.White.copy(alpha = 0.14f),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (selected) Color.White else QiblaGold.copy(alpha = 0.7f)
                                            ),
                                            modifier = Modifier.testTag("fiqh_toggle_${if (hanafiVal) "hanafi" else "shafii"}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = null,
                                                        tint = QiblaEmeraldDark,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Text(
                                                    text = labelUrdu,
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (selected) QiblaEmeraldDark else Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Calculation Authority High-Contrast Cards with Solar Angles
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                PrayerCalcAuthority.entries.forEach { auth ->
                                    val isSelected = selectedAuthority == auth
                                    Surface(
                                        onClick = {
                                            selectedAuthority = auth
                                            prefs.edit().putString("calc_authority", auth.id).apply()
                                        },
                                        shape = RoundedCornerShape(11.dp),
                                        color = if (isSelected) QiblaEmeraldDark else QiblaEmeraldDark.copy(alpha = 0.06f),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.3.dp else 0.9.dp,
                                            color = if (isSelected) QiblaGold else QiblaGold.copy(alpha = 0.55f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = auth.titleUrdu,
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isSelected) QiblaGoldBright else QiblaEmeraldDark
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Verified,
                                                        contentDescription = null,
                                                        tint = QiblaGoldBright,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "فجر ${abs(auth.fajrAngle)}° • عشاء ${abs(auth.ishaAngle)}°",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = if (isSelected) Color.White.copy(alpha = 0.9f) else Gold900
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 4. TODAY'S 5 FARZ PRAYERS & SUNRISE TIMETABLE CARD ──
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, QiblaGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Royal Emerald Header Banner for Timetable
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(QiblaEmeraldDark, QiblaEmeraldMid, QiblaEmeraldDark)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = QiblaGold.copy(alpha = 0.22f),
                                        border = BorderStroke(0.9.dp, QiblaGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = QiblaGoldBright,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(16.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "TODAY'S PRAYER TIMETABLE • آج کے اوقاتِ نماز",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QiblaGoldLight,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.5.sp,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                        Text(
                                            text = "${city.nameUrdu} کے مطابق پنجگانہ فرائض اور طلوعِ آفتاب",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = QiblaGold,
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = if (isHanafiFiqh) "مسلکِ حنفی" else "مسلکِ شافعی",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaEmeraldDark
                                    )
                                }
                            }
                        }

                        // Reminders: notification permission, exact time, daily ayah, azkar, test
                        com.example.ui.components.ReminderSettingsCard(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )

                        // Sculpted Compact Prayer Cards List (Zero Extra Vertical Space)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            prayerTimes.forEach { item ->
                                val isAlarmOn = enabledAlarms[item.id] ?: true
                                val isHighlightedDark = item.isCurrent || item.isNext
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        item.isCurrent -> QiblaEmeraldDark
                                        item.isNext -> Color(0xFF0A3926)
                                        else -> QiblaEmeraldDark.copy(alpha = 0.055f)
                                    },
                                    border = BorderStroke(
                                        width = when {
                                            item.isCurrent -> 1.4.dp
                                            item.isNext -> 1.3.dp
                                            else -> 0.85.dp
                                        },
                                        color = when {
                                            item.isCurrent -> QiblaGoldBright
                                            item.isNext -> QiblaGold
                                            else -> QiblaGold.copy(alpha = 0.48f)
                                        }
                                    ),
                                    shadowElevation = if (isHighlightedDark) 2.dp else 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (item.isCurrent) {
                                                    Modifier.background(
                                                        Brush.horizontalGradient(
                                                            colors = listOf(QiblaEmeraldMid, QiblaEmeraldDark)
                                                        )
                                                    )
                                                } else if (item.isNext) {
                                                    Modifier.background(
                                                        Brush.horizontalGradient(
                                                            colors = listOf(Color(0xFF104F35), Color(0xFF072B1C))
                                                        )
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            // Compact Prayer Icon Medallion
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(
                                                        if (isHighlightedDark) QiblaGold.copy(alpha = 0.24f)
                                                        else QiblaEmeraldDark
                                                    )
                                                    .border(
                                                        0.9.dp,
                                                        if (isHighlightedDark) QiblaGoldBright else QiblaGold,
                                                        RoundedCornerShape(9.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = null,
                                                    tint = QiblaGoldBright,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = "${item.nameUrdu} • ${item.nameEnglish}",
                                                        style = TextStyle(
                                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                        ),
                                                        color = if (isHighlightedDark) Color.White else QiblaEmeraldDark,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    // Arabic Calligraphy Pill (Single-line locked)
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = if (isHighlightedDark) Color.White.copy(alpha = 0.14f) else QiblaGold.copy(alpha = 0.18f),
                                                        border = BorderStroke(0.6.dp, QiblaGold.copy(alpha = 0.6f))
                                                    ) {
                                                        Text(
                                                            text = item.nameArabic,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                            style = TextStyle(
                                                                fontFamily = IndoPakQuranFontFamily,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                            ),
                                                            color = if (isHighlightedDark) QiblaGoldBright else Gold900,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }

                                                    if (item.isCurrent) {
                                                        Surface(
                                                            shape = RoundedCornerShape(5.dp),
                                                            color = QiblaGoldBright
                                                        ) {
                                                            Text(
                                                                text = "جاری • NOW",
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = QiblaEmeraldDark,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                            )
                                                        }
                                                    } else if (item.isNext) {
                                                        Surface(
                                                            shape = RoundedCornerShape(5.dp),
                                                            color = QiblaGold
                                                        ) {
                                                            Text(
                                                                text = "اگلی • NEXT",
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = QiblaEmeraldDark,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                            )
                                                        }
                                                    }
                                                }

                                                Text(
                                                    text = item.rakatInfoUrdu,
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isHighlightedDark) QiblaGoldLight else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // Highlighted Time Badge (Single-line locked)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isHighlightedDark) Color.Black.copy(alpha = 0.28f) else Color.White,
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (isHighlightedDark) QiblaGold else QiblaEmeraldMid.copy(alpha = 0.35f)
                                                )
                                            ) {
                                                Text(
                                                    text = item.timeFormatted,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isHighlightedDark) QiblaGoldBright else QiblaEmeraldDark,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }

                                            // Interactive Alarm / Notification Bell Toggle
                                            Surface(
                                                onClick = {
                                                    val nextState = !isAlarmOn
                                                    enabledAlarms[item.id] = nextState
                                                    // Saving re-schedules the alarms (listener in QuranApp)
                                                    prefs.edit().putBoolean("alarm_${item.id}", nextState).apply()
                                                    if (nextState &&
                                                        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                                        !com.example.notifications.PrayerAlarmReceiver.canPostNotifications(context)
                                                    ) {
                                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                },
                                                shape = CircleShape,
                                                color = if (isAlarmOn) {
                                                    if (isHighlightedDark) QiblaGold else QiblaEmeraldDark
                                                } else {
                                                    if (isHighlightedDark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                                                },
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (isAlarmOn) QiblaGoldBright else QiblaGold.copy(alpha = 0.4f)
                                                ),
                                                modifier = Modifier
                                                    .size(31.dp)
                                                    .testTag("prayer_alarm_toggle_${item.id}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (isAlarmOn) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsOff,
                                                        contentDescription = "Toggle Reminder",
                                                        tint = when {
                                                            isAlarmOn && isHighlightedDark -> QiblaEmeraldDark
                                                            isAlarmOn -> QiblaGoldBright
                                                            isHighlightedDark -> Color.White.copy(alpha = 0.65f)
                                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 5. NAWAFIL (تہجد، اشراق، چاشت) & ZAWAL TIMINGS CARD ──
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, QiblaGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Royal Emerald Header Banner for Nawafil
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(QiblaEmeraldDark, QiblaEmeraldMid, QiblaEmeraldDark)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = QiblaGold.copy(alpha = 0.22f),
                                        border = BorderStroke(0.9.dp, QiblaGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = QiblaGoldBright,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(16.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "NAWAFIL & SUNNAH TIMINGS • نوافل اور مستحب اوقات",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QiblaGoldLight,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.5.sp
                                        )
                                        Text(
                                            text = "تہجد، اشراق، چاشت (ضحیٰ) اور مکروہ وقتِ زوال",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, QiblaGold)
                                ) {
                                    Text(
                                        text = "فضائلِ نوافل",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = QiblaGoldBright
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                NawafilMiniTile(
                                    titleUrdu = "نمازِ تہجد",
                                    titleEn = "Tahajjud",
                                    rakatBadgeUrdu = "۸ تا ۱۲ رکعت",
                                    timeText = nawafilSummary.tahajjudTime,
                                    subtitleUrdu = "تہائی رات • قبولیتِ دعا کا وقت",
                                    icon = Icons.Filled.NightsStay,
                                    accentColor = QiblaEmeraldDark,
                                    isZawalWarning = false,
                                    modifier = Modifier.weight(1f)
                                )
                                NawafilMiniTile(
                                    titleUrdu = "نمازِ اشراق",
                                    titleEn = "Ishraq",
                                    rakatBadgeUrdu = "۲ تا ۴ رکعت",
                                    timeText = nawafilSummary.ishraqTime,
                                    subtitleUrdu = "طلوعِ آفتاب سے ۱۸ منٹ بعد",
                                    icon = Icons.Filled.WbSunny,
                                    accentColor = QiblaEmeraldMid,
                                    isZawalWarning = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                NawafilMiniTile(
                                    titleUrdu = "نمازِ چاشت",
                                    titleEn = "Chasht",
                                    rakatBadgeUrdu = "۴ تا ۱۲ رکعت",
                                    timeText = nawafilSummary.chashtTime,
                                    subtitleUrdu = "نمازِ ضحیٰ • رزق میں برکت",
                                    icon = Icons.Filled.LightMode,
                                    accentColor = QiblaEmeraldLight,
                                    isZawalWarning = false,
                                    modifier = Modifier.weight(1f)
                                )
                                NawafilMiniTile(
                                    titleUrdu = "وقتِ زوال",
                                    titleEn = "Zawal",
                                    rakatBadgeUrdu = "نماز ممنوع",
                                    timeText = nawafilSummary.zawalTime,
                                    subtitleUrdu = "مکروہ وقت • نماز منع ہے",
                                    icon = Icons.Filled.Block,
                                    accentColor = Color(0xFFB71C1C),
                                    isZawalWarning = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ── ROYAL EMERALD & GOLD LOCATION & CITY HUB DIALOG ──
    if (showCityPicker) {
        val regionTabs = remember {
            listOf("تمام شہر", "بلوچستان", "پاکستان", "حرمین و عالمِ اسلام", "عالمی")
        }
        var selectedRegionTab by remember { mutableStateOf("تمام شہر") }

        val filteredCities = remember(citySearchQuery, selectedRegionTab) {
            MAJOR_CITIES.mapIndexedNotNull { idx, loc ->
                val matchesRegion = selectedRegionTab == "تمام شہر" || loc.regionCategory == selectedRegionTab
                val q = citySearchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    loc.name.contains(q, ignoreCase = true) ||
                    loc.nameUrdu.contains(q) ||
                    loc.country.contains(q, ignoreCase = true) ||
                    loc.countryUrdu.contains(q)
                if (matchesRegion && matchesQuery) idx to loc else null
            }
        }

        Dialog(
            onDismissRequest = { showCityPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .heightIn(max = 640.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, QiblaGold),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 1. Luxury Royal Emerald & Gold Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(QiblaEmeraldDark, QiblaEmeraldMid, QiblaEmeraldDark)
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = QiblaGold.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, QiblaGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Explore,
                                            contentDescription = null,
                                            tint = QiblaGoldBright,
                                            modifier = Modifier
                                                .padding(7.dp)
                                                .size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "موبائل لوکیشن اور شہر منتخب کریں",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = QiblaGoldBright
                                        )
                                        Text(
                                            text = "Live GPS Location Tracker & Global City Directory",
                                            fontSize = 10.5.sp,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { showCityPicker = false },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(0.8.dp, QiblaGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close",
                                            tint = QiblaGoldLight,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            // 2. Live Mobile GPS Auto-Tracking Card inside Modal
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isLiveGpsActive) Color(0xFF0F593B) else Color.Black.copy(alpha = 0.28f),
                                border = BorderStroke(
                                    width = if (isLiveGpsActive) 1.3.dp else 0.9.dp,
                                    color = if (isLiveGpsActive) QiblaGoldBright else QiblaGold.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        when {
                                            !hasLocationPermission -> {
                                                permissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            }
                                            !isDeviceLocationEnabled -> {
                                                useMobileGpsLocation = true
                                                prefs.edit().putBoolean("use_mobile_gps_location", true).apply()
                                                runCatching {
                                                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                }
                                            }
                                            else -> {
                                                useMobileGpsLocation = true
                                                prefs.edit().putBoolean("use_mobile_gps_location", true).apply()
                                                triggerImmediateLocationFetch()
                                                showCityPicker = false
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(QiblaGold.copy(alpha = 0.22f))
                                                .border(1.dp, QiblaGoldBright, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MyLocation,
                                                contentDescription = null,
                                                tint = QiblaGoldBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "موبائل کی لائیو لوکیشن (Auto GPS Track)",
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = Color.White
                                                )
                                                if (isLiveGpsActive) {
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = QiblaGoldBright
                                                    ) {
                                                        Text(
                                                            text = "ACTIVE",
                                                            fontSize = 8.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = QiblaEmeraldDark,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = when {
                                                    isLiveGpsActive && gpsTrackedCity != null ->
                                                        "${gpsTrackedCity!!.nameUrdu} • ${String.format(Locale.US, "%.3f°N, %.3f°E", gpsTrackedCity!!.latitude, gpsTrackedCity!!.longitude)}"
                                                    !hasLocationPermission ->
                                                        "کلک کریں اور لوکیشن کی اجازت دیں تاکہ موبائل آپ کی جگہ خودکار ٹریک کرے"
                                                    !isDeviceLocationEnabled ->
                                                        "موبائل کی لوکیشن بند ہے — آن کرنے کے لیے یہاں ٹیپ کریں"
                                                    else ->
                                                        "موبائل لوکیشن کے مطابق خودکار سمتِ قبلہ اور اوقاتِ نماز"
                                                },
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.5.sp,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = QiblaGoldLight,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = QiblaGold,
                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = when {
                                                !hasLocationPermission -> "اجازت دیں"
                                                !isDeviceLocationEnabled -> "آن کریں"
                                                isLiveGpsActive -> "منتخب ہے ✓"
                                                else -> "فعال کریں"
                                            },
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = QiblaEmeraldDark,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // 3. Clean Styled Search Bar (No Text Clipping)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, QiblaGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = QiblaEmeraldMid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedTextField(
                                            value = citySearchQuery,
                                            onValueChange = { citySearchQuery = it },
                                            placeholder = {
                                                Text(
                                                    text = "شہر تلاش کریں (مثلاً کوئٹہ، قلات، خضدار، کراچی، مکہ...)",
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 13.sp,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = Color.Gray,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color.Transparent,
                                                unfocusedBorderColor = Color.Transparent,
                                                focusedContainerColor = Color.Transparent,
                                                unfocusedContainerColor = Color.Transparent,
                                                focusedTextColor = QiblaEmeraldDark,
                                                unfocusedTextColor = QiblaEmeraldDark
                                            ),
                                            textStyle = TextStyle(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = QiblaEmeraldDark
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (citySearchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { citySearchQuery = "" },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Clear,
                                                contentDescription = "Clear",
                                                tint = Color.Gray,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Region Filter Pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                regionTabs.forEach { tab ->
                                    val isTabSelected = selectedRegionTab == tab
                                    Surface(
                                        onClick = { selectedRegionTab = tab },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isTabSelected) QiblaGold else Color.White.copy(alpha = 0.1f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isTabSelected) Color.White else QiblaGold.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Text(
                                            text = tab,
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = if (isTabSelected) QiblaEmeraldDark else QiblaGoldLight,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Rich City Cards Directory List
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 6.dp)
                    ) {
                        if (filteredCities.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "کوئی شہر نہیں ملا • No matching city found",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 15.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(filteredCities, key = { it.first }) { (idx, item) ->
                                val isSelected = !useMobileGpsLocation && idx == selectedCityIndex
                                val itemQibla = remember(item) { calculateQiblaAngle(item.latitude, item.longitude).roundToInt() }
                                val itemDistKm = remember(item) {
                                    NumberFormat.getNumberInstance(Locale.US).format(
                                        calculateDistanceToMakkahKm(item.latitude, item.longitude).roundToInt()
                                    )
                                }
                                val utcSign = if (item.timeZoneOffsetHours >= 0) "+" else ""
                                val utcText = "UTC$utcSign${if (item.timeZoneOffsetHours % 1.0 == 0.0) item.timeZoneOffsetHours.toInt().toString() else item.timeZoneOffsetHours.toString()}"

                                Surface(
                                    shape = RoundedCornerShape(13.dp),
                                    color = if (isSelected) QiblaEmeraldDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.3.dp else 0.7.dp,
                                        color = if (isSelected) QiblaGold else QiblaGold.copy(alpha = 0.28f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            useMobileGpsLocation = false
                                            selectedCityIndex = idx
                                            prefs.edit()
                                                .putBoolean("use_mobile_gps_location", false)
                                                .putInt("selected_city_index", idx)
                                                .apply()
                                            showCityPicker = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(
                                                        if (isSelected) QiblaGold.copy(alpha = 0.22f)
                                                        else QiblaEmeraldDark.copy(alpha = 0.08f)
                                                    )
                                                    .border(
                                                        0.8.dp,
                                                        if (isSelected) QiblaGold else QiblaEmeraldMid.copy(alpha = 0.3f),
                                                        RoundedCornerShape(9.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (item.regionCategory == "حرمین و عالمِ اسلام") Icons.Filled.Mosque else Icons.Filled.LocationOn,
                                                    contentDescription = null,
                                                    tint = if (isSelected) QiblaGoldBright else QiblaEmeraldMid,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${item.nameUrdu} • ${item.name}",
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isSelected) QiblaGoldBright else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.countryUrdu} (${item.country}) • $utcText",
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 11.5.sp,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isSelected) Color.White.copy(alpha = 0.86f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        // Right Metadata Badges: Qibla Angle + Distance to Makkah
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (isSelected) QiblaGold.copy(alpha = 0.22f) else QiblaEmeraldDark.copy(alpha = 0.08f),
                                                    border = BorderStroke(0.6.dp, QiblaGold.copy(alpha = 0.55f))
                                                ) {
                                                    Text(
                                                        text = "🕋 $itemQibla°",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isSelected) QiblaGoldBright else QiblaEmeraldDark,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "$itemDistKm km",
                                                    fontSize = 9.5.sp,
                                                    color = if (isSelected) QiblaGoldLight else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = QiblaGoldBright,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. Modal Footer Bar
                    Surface(
                        color = QiblaEmeraldDark.copy(alpha = 0.06f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "کل دستیاب شہر: ${filteredCities.size} • لائیو GPS ٹریکنگ دستیاب",
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Surface(
                                onClick = { showCityPicker = false },
                                shape = RoundedCornerShape(10.dp),
                                color = QiblaEmeraldDark,
                                border = BorderStroke(1.dp, QiblaGold)
                            ) {
                                Text(
                                    text = "بند کریں • Close",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = QiblaGoldBright,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun calculateDistanceBetweenKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2.0) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2).pow(2.0)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusKm * c
}

@Composable
private fun NawafilMiniTile(
    titleUrdu: String,
    titleEn: String,
    rakatBadgeUrdu: String,
    timeText: String,
    subtitleUrdu: String,
    icon: ImageVector,
    accentColor: Color,
    isZawalWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (isZawalWarning) Color(0xFFFFEBEE).copy(alpha = 0.7f) else QiblaEmeraldDark.copy(alpha = 0.06f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isZawalWarning) Color(0xFFD32F2F).copy(alpha = 0.55f) else QiblaGold.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isZawalWarning) Color(0xFFC62828) else QiblaEmeraldDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isZawalWarning) Color.White else QiblaGoldBright,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = titleUrdu,
                        style = TextStyle(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = if (isZawalWarning) Color(0xFFB71C1C) else QiblaEmeraldDark,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = if (isZawalWarning) Color(0xFFC62828) else QiblaGold.copy(alpha = 0.25f),
                    border = BorderStroke(0.6.dp, if (isZawalWarning) Color.Transparent else QiblaGold)
                ) {
                    Text(
                        text = rakatBadgeUrdu,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        style = TextStyle(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = if (isZawalWarning) Color.White else QiblaEmeraldDark,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Compact Single-Line Time Pill (Never wraps vertically)
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (isZawalWarning) Color(0xFFC62828).copy(alpha = 0.12f) else QiblaEmeraldDark,
                border = BorderStroke(0.7.dp, if (isZawalWarning) Color(0xFFC62828).copy(alpha = 0.45f) else QiblaGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 7.dp, vertical = 3.5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isZawalWarning) Color(0xFFB71C1C) else QiblaGoldBright,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = titleEn,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isZawalWarning) Color(0xFFB71C1C).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Text(
                text = subtitleUrdu,
                style = TextStyle(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (isZawalWarning) Color(0xFFB71C1C) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Calculates Great Circle bearing angle from current lat/long to Makkah (21.4225, 39.8262).
 */
private fun calculateQiblaAngle(latitude: Double, longitude: Double): Double {
    val makkahLat = Math.toRadians(21.4225)
    val makkahLng = Math.toRadians(39.8262)
    val userLat = Math.toRadians(latitude)
    val userLng = Math.toRadians(longitude)

    val deltaLng = makkahLng - userLng
    val y = sin(deltaLng) * cos(makkahLat)
    val x = cos(userLat) * sin(makkahLat) - sin(userLat) * cos(makkahLat) * cos(deltaLng)

    val initialBearing = Math.toDegrees(atan2(y, x))
    return (initialBearing + 360.0) % 360.0
}

/**
 * Calculates Haversine Great-Circle distance in kilometers to the Holy Kaaba in Makkah.
 */
private fun calculateDistanceToMakkahKm(latitude: Double, longitude: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(21.4225 - latitude)
    val dLng = Math.toRadians(39.8262 - longitude)
    val a = sin(dLat / 2).pow(2.0) +
        cos(Math.toRadians(latitude)) * cos(Math.toRadians(21.4225)) *
        sin(dLng / 2).pow(2.0)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return (earthRadiusKm * c).coerceAtLeast(1.0)
}

/**
 * Resolves the accurate local timezone offset in hours for a given GPS coordinate.
 * Ensures that even if an emulator/device clock is set to a different timezone, the GPS coordinate's
 * true local timezone (e.g., UTC+5 for Pakistan, UTC+3 for Saudi Arabia) is used for prayer times.
 */
internal fun resolveLocationTimeZoneOffsetHours(
    latitude: Double,
    longitude: Double,
    nearestCity: CityLocation?,
    distanceToNearestKm: Double
): Double {
    if (nearestCity != null && distanceToNearestKm <= 450.0) {
        return nearestCity.timeZoneOffsetHours
    }
    // Country bounding checks for key Islamic regions
    if (latitude in 23.5..37.2 && longitude in 60.8..77.8) return 5.0 // Pakistan
    if (latitude in 16.0..32.2 && longitude in 34.5..55.7) return 3.0 // Saudi Arabia
    if (latitude in 22.5..26.5 && longitude in 51.0..56.5) return 4.0 // UAE / Oman
    if (latitude in 29.0..38.8 && longitude in 60.5..74.9) return 4.5 // Afghanistan
    if (latitude in 25.0..39.8 && longitude in 44.0..63.3) return 3.5 // Iran

    val deviceOffsetHours = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0
    val solarOffsetHours = longitude / 15.0
    return if (abs(deviceOffsetHours - solarOffsetHours) <= 2.0) {
        deviceOffsetHours
    } else {
        solarOffsetHours.roundToInt().toDouble()
    }
}

/**
 * Returns a Calendar configured to the target location's exact UTC offset so that day-of-year,
 * current local hour, active prayer, and next prayer countdown always match the selected/tracked location.
 */
internal fun getLocationCalendar(
    timeZoneOffsetHours: Double,
    currentMillis: Long = System.currentTimeMillis()
): Calendar {
    val totalMinutes = (timeZoneOffsetHours * 60.0).roundToInt()
    val sign = if (totalMinutes >= 0) "+" else "-"
    val absMinutes = abs(totalMinutes)
    val hours = absMinutes / 60
    val mins = absMinutes % 60
    val tzId = String.format(Locale.US, "GMT%s%02d:%02d", sign, hours, mins)
    val tz = TimeZone.getTimeZone(tzId)
    return Calendar.getInstance(tz).apply {
        timeInMillis = currentMillis
    }
}

/**
 * Hijri date at the selected location (its own time zone), from the app-wide [com.example.util.HijriDates]
 * source, so Home, this screen and the Hijri calendar always show the same date.
 */
private fun getApproximateHijriDateUrdu(
    context: android.content.Context,
    timeZoneOffsetHours: Double = 5.0,
    currentMillis: Long = System.currentTimeMillis()
): String {
    return try {
        val localMillis = currentMillis + (timeZoneOffsetHours * 3600000.0).toLong()
        val epochDay = Math.floorDiv(localMillis, 86_400_000L)
        val h = com.example.util.HijriDates.fromEpochDay(epochDay, com.example.util.HijriDates.adjustment(context))
        com.example.util.HijriDates.format(h)
    } catch (e: Exception) {
        "۱۴۴۸ ہجری"
    }
}

/**
 * Full astronomical solar prayer times & Nawafil calculation supporting Hanafi/Shafi'i Fiqh and multiple authorities,
 * strictly synchronized to the selected or GPS-tracked location's coordinates and local timezone.
 */
fun calculateFullPrayerSchedule(
    city: CityLocation,
    isHanafi: Boolean = true,
    authority: PrayerCalcAuthority = PrayerCalcAuthority.KARACHI,
    currentMillis: Long = System.currentTimeMillis()
): Triple<List<PrayerTimeItem>, NawafilTimingSummary, Triple<String, String, Double>> {
    val calendar = getLocationCalendar(city.timeZoneOffsetHours, currentMillis)
    val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
    val currentHour = calendar.get(Calendar.HOUR_OF_DAY) +
        calendar.get(Calendar.MINUTE) / 60.0 +
        calendar.get(Calendar.SECOND) / 3600.0

    // High-precision solar declination & Equation of Time for exact location coordinates
    val gamma = (2.0 * Math.PI / 365.0) * (dayOfYear - 1 + ((currentHour - 12.0) / 24.0))
    val eqOfTimeMinutes = 229.18 * (
        0.000075 +
            0.001868 * cos(gamma) -
            0.032077 * sin(gamma) -
            0.014615 * cos(2 * gamma) -
            0.040849 * sin(2 * gamma)
        )
    val declRad = 0.006918 -
        0.399912 * cos(gamma) +
        0.070257 * sin(gamma) -
        0.006758 * cos(2 * gamma) +
        0.000907 * sin(2 * gamma) -
        0.002697 * cos(3 * gamma) +
        0.00148 * sin(3 * gamma)

    val decRad = declRad
    val latRad = Math.toRadians(city.latitude)

    val noon = 12.0 + (city.timeZoneOffsetHours * 15.0 - city.longitude) / 15.0 - (eqOfTimeMinutes / 60.0)

    fun hourAngle(angleDeg: Double): Double {
        val rad = Math.toRadians(angleDeg)
        val cosHA = (sin(rad) - sin(latRad) * sin(decRad)) / (cos(latRad) * cos(decRad))
        val clamped = cosHA.coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(clamped)) / 15.0
    }

    val fajrHA = hourAngle(authority.fajrAngle)
    val fajrHour = noon - fajrHA

    val sunriseHA = hourAngle(-0.833)
    val sunriseHour = noon - sunriseHA

    val dhuhrHour = noon + (3.0 / 60.0)

    // Authentic Hanafi (shadow factor = 2.0) vs Shafi'i/Standard (shadow factor = 1.0)
    val shadowFactor = if (isHanafi) 2.0 else 1.0
    val asrShadow = shadowFactor + tan(abs(latRad - decRad))
    val asrAlt = Math.toDegrees(atan(1.0 / asrShadow))
    val asrHA = hourAngle(asrAlt)
    val asrHour = noon + asrHA

    val maghribHour = noon + sunriseHA + (2.0 / 60.0)
    val ishaHA = hourAngle(authority.ishaAngle)
    val ishaHour = noon + ishaHA

    fun formatHour(hourDec: Double): String {
        val normalized = ((hourDec % 24.0) + 24.0) % 24.0
        val totalMinutes = (normalized * 60.0).roundToInt()
        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        val isPm = h >= 12
        val displayH = if (h % 12 == 0) 12 else h % 12
        return String.format(Locale.US, "%02d:%02d %s", displayH, m, if (isPm) "PM" else "AM")
    }

    val isFajrCurrent = currentHour >= fajrHour && currentHour < sunriseHour
    val isDhuhrCurrent = currentHour >= dhuhrHour && currentHour < asrHour
    val isAsrCurrent = currentHour >= asrHour && currentHour < maghribHour
    val isMaghribCurrent = currentHour >= maghribHour && currentHour < ishaHour
    val isIshaCurrent = currentHour >= ishaHour || currentHour < fajrHour

    val nextPrayerId = when {
        currentHour < fajrHour -> "Fajr"
        currentHour < dhuhrHour -> "Dhuhr"
        currentHour < asrHour -> "Asr"
        currentHour < maghribHour -> "Maghrib"
        currentHour < ishaHour -> "Isha"
        else -> "Fajr"
    }

    val items = listOf(
        PrayerTimeItem(
            id = "Fajr",
            nameEnglish = "Fajr",
            nameUrdu = "فجر",
            nameArabic = "الفجر",
            rakatInfoUrdu = "۲ سنت مؤکدہ • ۲ فرض (کل ۴ رکعات)",
            hourDecimal = fajrHour,
            timeFormatted = formatHour(fajrHour),
            isCurrent = isFajrCurrent,
            isNext = nextPrayerId == "Fajr",
            icon = Icons.Filled.WbTwilight
        ),
        PrayerTimeItem(
            id = "Sunrise",
            nameEnglish = "Sunrise",
            nameUrdu = "طلوعِ آفتاب",
            nameArabic = "الشروق",
            rakatInfoUrdu = "ختمِ وقتِ فجر (۲۰ منٹ تک نماز ممنوع)",
            hourDecimal = sunriseHour,
            timeFormatted = formatHour(sunriseHour),
            isCurrent = false,
            isNext = false,
            isFarz = false,
            icon = Icons.Filled.WbSunny
        ),
        PrayerTimeItem(
            id = "Dhuhr",
            nameEnglish = "Dhuhr",
            nameUrdu = "ظہر",
            nameArabic = "الظهر",
            rakatInfoUrdu = "۴ سنت • ۴ فرض • ۲ سنت • ۲ نفل (کل ۱۲ رکعات)",
            hourDecimal = dhuhrHour,
            timeFormatted = formatHour(dhuhrHour),
            isCurrent = isDhuhrCurrent,
            isNext = nextPrayerId == "Dhuhr",
            icon = Icons.Filled.LightMode
        ),
        PrayerTimeItem(
            id = "Asr",
            nameEnglish = "Asr",
            nameUrdu = "عصر",
            nameArabic = "العصر",
            rakatInfoUrdu = "۴ سنت غیر مؤکدہ • ۴ فرض (${if (isHanafi) "وقتِ حنفی" else "وقتِ شافعی"})",
            hourDecimal = asrHour,
            timeFormatted = formatHour(asrHour),
            isCurrent = isAsrCurrent,
            isNext = nextPrayerId == "Asr",
            icon = Icons.Filled.WbCloudy
        ),
        PrayerTimeItem(
            id = "Maghrib",
            nameEnglish = "Maghrib",
            nameUrdu = "مغرب",
            nameArabic = "المغرب",
            rakatInfoUrdu = "۳ فرض • ۲ سنت مؤکدہ • ۲ نفل (کل ۷ رکعات)",
            hourDecimal = maghribHour,
            timeFormatted = formatHour(maghribHour),
            isCurrent = isMaghribCurrent,
            isNext = nextPrayerId == "Maghrib",
            icon = Icons.Filled.NightsStay
        ),
        PrayerTimeItem(
            id = "Isha",
            nameEnglish = "Isha",
            nameUrdu = "عشاء",
            nameArabic = "العشاء",
            rakatInfoUrdu = "۴ سنت • ۴ فرض • ۲ سنت • ۳ وتر واجب (کل ۱۷ رکعات)",
            hourDecimal = ishaHour,
            timeFormatted = formatHour(ishaHour),
            isCurrent = isIshaCurrent,
            isNext = nextPrayerId == "Isha",
            icon = Icons.Filled.Bedtime
        )
    )

    // Nawafil & Special Timings
    val nightDuration = (24.0 - maghribHour) + fajrHour
    val lastThirdStart = (fajrHour - (nightDuration / 3.0) + 24.0) % 24.0
    val ishraqStart = sunriseHour + (18.0 / 60.0)
    val chashtStart = sunriseHour + ((noon - sunriseHour) * 0.45)
    val zawalStart = noon - (7.0 / 60.0)

    val nawafil = NawafilTimingSummary(
        tahajjudTime = "${formatHour(lastThirdStart)} – ${formatHour(fajrHour - 0.08)}",
        seharEndTime = formatHour(fajrHour - (2.0 / 60.0)),
        ishraqTime = formatHour(ishraqStart),
        chashtTime = formatHour(chashtStart),
        zawalTime = "${formatHour(zawalStart)} – ${formatHour(dhuhrHour)}",
        iftarTime = formatHour(maghribHour)
    )

    val nextPrayerItem = items.find { it.id == nextPrayerId } ?: items.first()
    val countdownTriple = Triple(
        "${nextPrayerItem.nameUrdu} (${nextPrayerItem.nameEnglish})",
        nextPrayerItem.timeFormatted,
        nextPrayerItem.hourDecimal
    )

    return Triple(items, nawafil, countdownTriple)
}

/**
 * Legacy helper kept for compatibility if called elsewhere.
 */
fun calculatePrayerTimes(city: CityLocation): List<PrayerTimeItem> {
    return calculateFullPrayerSchedule(city).first
}
