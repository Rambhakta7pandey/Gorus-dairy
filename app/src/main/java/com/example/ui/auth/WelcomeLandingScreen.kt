package com.example.ui.auth

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.google.firebase.auth.MultiFactorResolver
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class SkyCycleState(
    val hourFloat: Float,
    val isDaytime: Boolean,
    val brightness: Float,
    val sunXFraction: Float,
    val sunYFraction: Float,
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val sunColor: Color,
    val starAlpha: Float,
    val houseLightAlpha: Float
)

fun computeSkyCycle(hourFloat: Float): SkyCycleState {
    val h = ((hourFloat % 24f) + 24f) % 24f
    val sunriseStart = 5.5f
    val sunsetEnd = 18.5f
    val isDay = h in sunriseStart..sunsetEnd
    val dayProgress = if (isDay) ((h - sunriseStart) / (sunsetEnd - sunriseStart)).coerceIn(0f, 1f) else 0f

    // Sun rises behind eastern hills (0.10, 0.58) -> high arc (0.50, 0.16) -> sets behind western hills (0.90, 0.58)
    val sunX = if (isDay) 0.10f + dayProgress * 0.80f else {
        val nightProgress = if (h >= sunsetEnd) (h - sunsetEnd) / 11f else (h + 24f - sunsetEnd) / 11f
        0.18f + nightProgress * 0.64f
    }
    val arcLift = sin(dayProgress * PI.toFloat()).coerceIn(0f, 1f)
    val sunY = if (isDay) {
        0.58f - arcLift * 0.42f
    } else {
        val nightProgress = if (h >= sunsetEnd) (h - sunsetEnd) / 11f else (h + 24f - sunsetEnd) / 11f
        0.38f - sin(nightProgress * PI.toFloat()).coerceIn(0f, 1f) * 0.20f
    }

    val brightness = when {
        h < 5.0f || h >= 19.25f -> 0.22f
        h < 7.5f -> 0.22f + ((h - 5.0f) / 2.5f) * 0.78f
        h < 16.5f -> 1.0f
        else -> 1.0f - ((h - 16.5f) / 2.75f) * 0.78f
    }.coerceIn(0.22f, 1f)

    // Smooth palette transitions across Night -> Sunrise -> Day -> Sunset -> Night
    val nightTop = Color(0xFF0E1A2B)
    val nightMid = Color(0xFF1A2B44)
    val nightHor = Color(0xFF2B3E59)

    val dawnTop = Color(0xFF3E5284)
    val dawnMid = Color(0xFFE78D76)
    val dawnHor = Color(0xFFFFDF9E)

    val dayTop = Color(0xFF7EC8E3)
    val dayMid = Color(0xFFC5EEF7)
    val dayHor = Color(0xFFF6FBE7)

    val duskTop = Color(0xFF3D3B68)
    val duskMid = Color(0xFFE06D53)
    val duskHor = Color(0xFFFFC978)

    val (top, mid, hor) = when {
        h in 5.0f..6.5f -> {
            val t = (h - 5.0f) / 1.5f
            Triple(lerp(nightTop, dawnTop, t), lerp(nightMid, dawnMid, t), lerp(nightHor, dawnHor, t))
        }
        h in 6.5f..8.25f -> {
            val t = (h - 6.5f) / 1.75f
            Triple(lerp(dawnTop, dayTop, t), lerp(dawnMid, dayMid, t), lerp(dawnHor, dayHor, t))
        }
        h in 8.25f..16.25f -> {
            Triple(dayTop, dayMid, dayHor)
        }
        h in 16.25f..17.75f -> {
            val t = (h - 16.25f) / 1.5f
            Triple(lerp(dayTop, duskTop, t), lerp(dayMid, duskMid, t), lerp(dayHor, duskHor, t))
        }
        h in 17.75f..19.25f -> {
            val t = (h - 17.75f) / 1.5f
            Triple(lerp(duskTop, nightTop, t), lerp(duskMid, nightMid, t), lerp(duskHor, nightHor, t))
        }
        else -> Triple(nightTop, nightMid, nightHor)
    }

    val sunColor = when {
        h in 5.5f..7.25f || h in 16.5f..18.5f -> Color(0xFFFFA726)
        isDay -> Color(0xFFFFE066)
        else -> Color(0xFFF3F6FA) // Moonlight
    }

    val starAlpha = when {
        h < 5.25f || h >= 19.0f -> 0.85f
        h < 6.25f -> 0.85f * (1f - (h - 5.25f))
        h >= 17.75f -> ((h - 17.75f) / 1.25f) * 0.85f
        else -> 0f
    }.coerceIn(0f, 1f)

    val houseLightAlpha = when {
        h < 6.25f || h >= 17.25f -> 0.92f
        h < 7.0f -> 0.92f * (1f - (h - 6.25f) / 0.75f)
        h >= 16.5f -> ((h - 16.5f) / 0.75f) * 0.92f
        else -> 0f
    }.coerceIn(0f, 1f)

    return SkyCycleState(
        hourFloat = h,
        isDaytime = isDay,
        brightness = brightness,
        sunXFraction = sunX,
        sunYFraction = sunY,
        skyTop = top,
        skyMid = mid,
        skyHorizon = hor,
        sunColor = sunColor,
        starAlpha = starAlpha,
        houseLightAlpha = houseLightAlpha
    )
}

@Composable
fun AnimatedDairyVillageHeader(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    showBackButton: Boolean = false,
    backContentDescription: String = "Back",
    onBackClick: (() -> Unit)? = null,
    backTestTag: String = "onboarding_back_button",
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current

    // Real-time local clock for Sunrise / Day / Sunset / Night brightness & sun position
    var currentHourFloat by remember {
        val cal = Calendar.getInstance()
        mutableFloatStateOf(cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f)
    }
    LaunchedEffect(Unit) {
        while (true) {
            val cal = Calendar.getInstance()
            currentHourFloat = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
            delay(30_000L)
        }
    }
    val skyState = remember(currentHourFloat) { computeSkyCycle(currentHourFloat) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(235.dp)
    ) {
        AnimatedDairyVillageScene(
            sky = skyState,
            modifier = Modifier.fillMaxSize()
        )

        if (showBackButton && onBackClick != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackClick)
                    .testTag(backTestTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = backContentDescription,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    if (backContentDescription.isNotBlank() && backContentDescription != "Back") {
                        Text(
                            text = backContentDescription,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Minimal floating EN / नेपाली toggle pill
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LangToggleChip(
                    label = "EN",
                    selected = language == AppLanguage.ENGLISH,
                    onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                    testTag = "welcome_lang_en"
                )
                LangToggleChip(
                    label = "नेपाली",
                    selected = language == AppLanguage.NEPALI,
                    onClick = { onLanguageChange(AppLanguage.NEPALI) },
                    testTag = "welcome_lang_ne"
                )
            }
        }
    }
}

@Composable
fun WelcomeLandingContent(
    onOpenLogin: () -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onGoogleMfaRequired: (MultiFactorResolver) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var googleLoading by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 500.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Minimal Brand Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.gorus_app_icon_1796976558153),
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Big Prominent Login/Sign Up & Google Sign-In buttons in the middle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (googleError != null) {
                Text(
                    text = googleError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = onOpenLogin,
                enabled = !googleLoading,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("welcome_login_signup_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Login,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = strings.loginOrSignUp,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = {
                    googleError = null
                    googleLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            googleLoading = false
                            onGoogleAuthSuccess()
                        },
                        onMfaRequired = { resolver ->
                            googleLoading = false
                            onGoogleMfaRequired(resolver)
                        },
                        onAuthError = { msg ->
                            googleLoading = false
                            googleError = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            googleLoading = false
                        }
                    )
                },
                enabled = !googleLoading,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("welcome_google_sign_in_button")
            ) {
                if (googleLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.signInWithGoogle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Minimal Facilities Highlights + Short Quote below
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FacilityMiniBadge(Icons.Rounded.WaterDrop, strings.facilityMilk)
                FacilityMiniBadge(Icons.AutoMirrored.Rounded.ReceiptLong, strings.facilityBills)
                FacilityMiniBadge(Icons.Rounded.Analytics, strings.facilityProfit)
            }

            Text(
                text = strings.welcomeQuote,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun WelcomeLandingScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenLogin: () -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onGoogleMfaRequired: (MultiFactorResolver) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedDairyVillageHeader(
            language = language,
            onLanguageChange = onLanguageChange
        )
        WelcomeLandingContent(
            onOpenLogin = onOpenLogin,
            onGoogleAuthSuccess = onGoogleAuthSuccess,
            onGoogleMfaRequired = onGoogleMfaRequired,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LangToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun FacilityMiniBadge(
    icon: ImageVector,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AnimatedDairyVillageScene(
    sky: SkyCycleState,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "village_scene")

    // Walking buffalo & cow loop across back meadow
    val herdWalk by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "herd_walk"
    )

    // Farmer house-to-house milk delivery cycle (0..1)
    val deliveryCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "delivery_cycle"
    )

    // Smooth stride & milking rhythm
    val stridePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stride_phase"
    )

    // Drifting clouds
    val cloudDrift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_drift"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = (h * 0.0038f).coerceAtLeast(0.55f)

        // 1. Real-time Sky Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(sky.skyTop, sky.skyMid, sky.skyHorizon)
            ),
            size = size
        )

        // 2. Twinkling Stars during twilight/night
        if (sky.starAlpha > 0.02f) {
            val stars = listOf(
                0.10f to 0.14f, 0.22f to 0.09f, 0.35f to 0.20f, 0.48f to 0.11f,
                0.60f to 0.17f, 0.72f to 0.08f, 0.85f to 0.19f, 0.92f to 0.12f
            )
            stars.forEachIndexed { idx, (sx, sy) ->
                val twinkle = 0.65f + 0.35f * sin(stridePhase + idx * 1.1f)
                drawCircle(
                    color = Color.White.copy(alpha = (sky.starAlpha * twinkle).coerceIn(0f, 1f)),
                    radius = (1.5f + (idx % 2) * 0.8f) * unit,
                    center = Offset(w * sx, h * sy)
                )
            }
        }

        // 3. Real-time Sun rising/setting behind hills (or Moon at night)
        val orbCenter = Offset(w * sky.sunXFraction, h * sky.sunYFraction)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    sky.sunColor.copy(alpha = 0.55f),
                    sky.sunColor.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = orbCenter,
                radius = h * 0.26f
            ),
            center = orbCenter,
            radius = h * 0.26f
        )
        drawCircle(
            color = sky.sunColor,
            radius = if (sky.isDaytime) h * 0.085f else h * 0.068f,
            center = orbCenter
        )
        if (!sky.isDaytime) {
            // Subtle crescent shadow for moon
            drawCircle(
                color = sky.skyTop,
                radius = h * 0.056f,
                center = Offset(orbCenter.x + h * 0.025f, orbCenter.y - h * 0.014f)
            )
        }

        // 4. Soft clouds tinted by sky brightness
        if (sky.brightness > 0.30f) {
            val cloudAlpha = (0.35f + sky.brightness * 0.45f).coerceIn(0.25f, 0.85f)
            val cloudSpan = w * 1.3f
            val cloud1X = ((w * 0.22f + cloudDrift * cloudSpan) % cloudSpan) - w * 0.15f
            val cloud2X = ((w * 0.68f + cloudDrift * cloudSpan) % cloudSpan) - w * 0.15f
            drawCloud(Offset(cloud1X, h * 0.20f), scale = h * 0.0026f, alpha = cloudAlpha)
            drawCloud(Offset(cloud2X, h * 0.14f), scale = h * 0.0020f, alpha = cloudAlpha)
        }

        // 5. Himalayan / Mountain ridge silhouettes (Sun peeks & sets right behind these hills!)
        val mountainColor = lerp(Color(0xFF23354D), Color(0xFF8ABAB1), sky.brightness)
        val mountainPath = Path().apply {
            moveTo(0f, h * 0.65f)
            lineTo(w * 0.13f, h * 0.44f)
            lineTo(w * 0.29f, h * 0.57f)
            lineTo(w * 0.48f, h * 0.37f)
            lineTo(w * 0.67f, h * 0.55f)
            lineTo(w * 0.85f, h * 0.41f)
            lineTo(w, h * 0.56f)
            lineTo(w, h * 0.72f)
            lineTo(0f, h * 0.72f)
            close()
        }
        drawPath(mountainPath, color = mountainColor)

        // 6. Mid rolling green hill
        val backHillColor = lerp(Color(0xFF1D4433), Color(0xFF5EAA78), sky.brightness)
        val backHill = Path().apply {
            moveTo(0f, h * 0.64f)
            cubicTo(w * 0.30f, h * 0.53f, w * 0.60f, h * 0.69f, w, h * 0.57f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backHill, color = backHillColor)

        // 7. Walking Herd along the mid pasture ridge (Cow + Buffalo)
        val herdSpan = w * 0.72f
        val buffaloX = (herdWalk * herdSpan) % herdSpan
        val cowX = ((herdWalk * herdSpan) + herdSpan * 0.48f) % herdSpan
        drawWalkingBuffalo(
            anchor = Offset(buffaloX, h * 0.69f),
            unit = unit * 0.76f,
            phase = stridePhase,
            brightness = sky.brightness
        )
        drawWalkingCow(
            anchor = Offset(cowX, h * 0.71f),
            unit = unit * 0.70f,
            phase = stridePhase + 1.4f,
            brightness = sky.brightness
        )

        // 8. Foreground Village Meadow & Delivery Path
        val meadowTop = lerp(Color(0xFF1A462B), Color(0xFF4CA567), sky.brightness)
        val meadowBottom = lerp(Color(0xFF102E1C), Color(0xFF2B7A47), sky.brightness)
        val groundY = h * 0.72f
        val frontMeadow = Path().apply {
            moveTo(0f, groundY)
            cubicTo(w * 0.35f, h * 0.68f, w * 0.70f, h * 0.75f, w, groundY - h * 0.02f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = frontMeadow,
            brush = Brush.verticalGradient(
                colors = listOf(meadowTop, meadowBottom),
                startY = groundY - h * 0.04f,
                endY = h
            )
        )

        // Soft village dirt path where farmer delivers milk house-to-house
        val pathColor = lerp(Color(0xFF4C4332), Color(0xFFD5BE92), sky.brightness)
        drawRect(
            color = pathColor.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.25f, h * 0.87f),
            size = Size(w * 0.75f, h * 0.075f)
        )

        // 9. Left Milking Station: Cow + Milking Farmer + Silver Bucket (बाल्टिन)
        val milkingGroundY = h * 0.90f
        val milkingCowX = w * 0.14f
        drawStandingCow(
            anchor = Offset(milkingCowX, milkingGroundY),
            unit = unit * 0.95f,
            tailPhase = stridePhase,
            brightness = sky.brightness
        )
        drawMilkingFarmerWithBucket(
            anchor = Offset(milkingCowX + 31f * unit, milkingGroundY + 2f * unit),
            udderOffset = Offset(milkingCowX + 2f * unit, milkingGroundY - 22f * unit),
            unit = unit * 0.95f,
            milkPhase = stridePhase,
            brightness = sky.brightness
        )

        // 10. Right Village Homes (घरहरू)
        val house1X = w * 0.61f
        val house2X = w * 0.85f
        val houseGroundY = h * 0.88f

        val deliverPulseHouse1 = if (deliveryCycle in 0.26f..0.42f) {
            sin(((deliveryCycle - 0.26f) / 0.16f) * PI.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val deliverPulseHouse2 = if (deliveryCycle in 0.58f..0.74f) {
            sin(((deliveryCycle - 0.58f) / 0.16f) * PI.toFloat()).coerceIn(0f, 1f)
        } else 0f

        drawNepaliVillageHouse(
            centerBottom = Offset(house1X, houseGroundY),
            unit = unit * 0.96f,
            roofColor = Color(0xFFC04E3A),
            windowGlowAlpha = sky.houseLightAlpha,
            deliveredPulse = deliverPulseHouse1,
            brightness = sky.brightness
        )
        drawNepaliVillageHouse(
            centerBottom = Offset(house2X, houseGroundY),
            unit = unit * 0.90f,
            roofColor = Color(0xFF3E6B89),
            windowGlowAlpha = sky.houseLightAlpha,
            deliveredPulse = deliverPulseHouse2,
            brightness = sky.brightness
        )

        // 11. Animated Farmer Carrying Milk Bucket & Delivering House-to-House
        val startX = w * 0.34f
        val stop1X = house1X - 18f * unit
        val stop2X = house2X - 18f * unit
        val (milkmanX, facingRight, isPaused) = when {
            deliveryCycle < 0.26f -> {
                val t = deliveryCycle / 0.26f
                Triple(startX + (stop1X - startX) * t, true, false)
            }
            deliveryCycle < 0.42f -> Triple(stop1X, true, true)
            deliveryCycle < 0.58f -> {
                val t = (deliveryCycle - 0.42f) / 0.16f
                Triple(stop1X + (stop2X - stop1X) * t, true, false)
            }
            deliveryCycle < 0.74f -> Triple(stop2X, true, true)
            else -> {
                val t = (deliveryCycle - 0.74f) / 0.26f
                Triple(stop2X - (stop2X - startX) * t, false, false)
            }
        }
        drawDeliveringFarmer(
            anchor = Offset(milkmanX, h * 0.91f),
            unit = unit * 0.96f,
            stridePhase = if (isPaused) 0f else stridePhase * 1.4f,
            facingRight = facingRight,
            brightness = sky.brightness
        )
    }
}

private fun DrawScope.drawCloud(center: Offset, scale: Float, alpha: Float) {
    val c = Color.White.copy(alpha = alpha)
    drawCircle(c, radius = 15f * scale, center = center)
    drawCircle(c, radius = 20f * scale, center = Offset(center.x + 15f * scale, center.y - 4f * scale))
    drawCircle(c, radius = 14f * scale, center = Offset(center.x + 32f * scale, center.y))
    drawRoundRect(
        color = c,
        topLeft = Offset(center.x - 13f * scale, center.y - 2f * scale),
        size = Size(56f * scale, 16f * scale),
        cornerRadius = CornerRadius(8f * scale, 8f * scale)
    )
}

private fun DrawScope.drawStandingCow(
    anchor: Offset,
    unit: Float,
    tailPhase: Float,
    brightness: Float
) {
    val cx = anchor.x
    val groundY = anchor.y
    val bodyTopY = groundY - 43f * unit
    val bodyColor = lerp(Color(0xFF9EA0A4), Color(0xFFFFFCF7), brightness)
    val patchColor = lerp(Color(0xFF281A16), Color(0xFF3E2723), brightness)
    val darkHoof = Color(0xFF211612)
    val hipY = bodyTopY + 23f * unit

    // Swishing tail
    val tailTipX = cx - 31f * unit + sin(tailPhase * 1.2f) * 3f * unit
    drawLine(
        color = patchColor,
        start = Offset(cx - 24f * unit, bodyTopY + 7f * unit),
        end = Offset(tailTipX, bodyTopY + 25f * unit),
        strokeWidth = 2.4f * unit,
        cap = StrokeCap.Round
    )

    // Legs
    drawLeg(Offset(cx - 17f * unit, hipY), Offset(cx - 17f * unit, groundY), 5.2f * unit, bodyColor, darkHoof)
    drawLeg(Offset(cx + 15f * unit, hipY), Offset(cx + 15f * unit, groundY), 5.2f * unit, bodyColor, darkHoof)

    // Udder
    drawOval(
        color = Color(0xFFF3B0AC),
        topLeft = Offset(cx - 10f * unit, bodyTopY + 20f * unit),
        size = Size(14f * unit, 9f * unit)
    )

    // Body
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(cx - 25f * unit, bodyTopY),
        size = Size(48f * unit, 26f * unit),
        cornerRadius = CornerRadius(12f * unit, 12f * unit)
    )
    drawOval(
        color = patchColor,
        topLeft = Offset(cx - 14f * unit, bodyTopY + 4f * unit),
        size = Size(14f * unit, 11f * unit)
    )

    // Head facing left
    val headX = cx - 40f * unit
    val headY = bodyTopY - 7f * unit
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(cx - 29f * unit, bodyTopY - 2f * unit),
        size = Size(15f * unit, 16f * unit),
        cornerRadius = CornerRadius(6f * unit, 6f * unit)
    )
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(headX, headY),
        size = Size(20f * unit, 15f * unit),
        cornerRadius = CornerRadius(7f * unit, 7f * unit)
    )
    drawRoundRect(
        color = Color(0xFFF2B3AD),
        topLeft = Offset(headX - 2f * unit, headY + 6f * unit),
        size = Size(9f * unit, 8f * unit),
        cornerRadius = CornerRadius(4f * unit, 4f * unit)
    )
    drawCircle(
        color = Color(0xFF1F1A17),
        radius = 1.6f * unit,
        center = Offset(headX + 7f * unit, headY + 5f * unit)
    )
}

private fun DrawScope.drawMilkingFarmerWithBucket(
    anchor: Offset,
    udderOffset: Offset,
    unit: Float,
    milkPhase: Float,
    brightness: Float
) {
    val fx = anchor.x
    val groundY = anchor.y
    val shirtColor = lerp(Color(0xFF2B4C7E), Color(0xFF4A7BB8), brightness)
    val skinColor = Color(0xFFD99B6C)
    val topiColor = Color(0xFFB71C1C)

    // Bucket placed below cow's udder
    val bucketX = udderOffset.x - 4f * unit
    val bucketTopY = groundY - 14f * unit
    val bucketPath = Path().apply {
        moveTo(bucketX - 8f * unit, bucketTopY)
        lineTo(bucketX + 8f * unit, bucketTopY)
        lineTo(bucketX + 6f * unit, groundY)
        lineTo(bucketX - 6f * unit, groundY)
        close()
    }
    drawPath(bucketPath, color = Color(0xFFD9E1E8))
    drawLine(
        color = Color(0xFF7B8794),
        start = Offset(bucketX - 8f * unit, bucketTopY),
        end = Offset(bucketX + 8f * unit, bucketTopY),
        strokeWidth = 2.2f * unit,
        cap = StrokeCap.Round
    )
    // Milk inside bucket rim
    drawOval(
        color = Color(0xFFFFFDF9),
        topLeft = Offset(bucketX - 6f * unit, bucketTopY - 1.5f * unit),
        size = Size(12f * unit, 4f * unit)
    )

    // Animated rhythmic milk stream from udder into bucket
    val dropOffset = ((milkPhase / (2f * PI.toFloat())) * 11f * unit) % (10f * unit)
    drawLine(
        color = Color(0xFFFFFFFF).copy(alpha = 0.85f),
        start = Offset(udderOffset.x - 2f * unit, udderOffset.y + 3f * unit),
        end = Offset(bucketX - 1f * unit, bucketTopY),
        strokeWidth = 1.6f * unit,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = Color.White,
        radius = 1.9f * unit,
        center = Offset(bucketX + 1.5f * unit, udderOffset.y + 4f * unit + dropOffset)
    )

    // Wooden stool
    drawRect(
        color = Color(0xFF6D4C41),
        topLeft = Offset(fx - 7f * unit, groundY - 11f * unit),
        size = Size(14f * unit, 3f * unit)
    )
    drawLine(
        color = Color(0xFF5D4037),
        start = Offset(fx - 4f * unit, groundY - 8f * unit),
        end = Offset(fx - 5f * unit, groundY),
        strokeWidth = 2.4f * unit
    )
    drawLine(
        color = Color(0xFF5D4037),
        start = Offset(fx + 4f * unit, groundY - 8f * unit),
        end = Offset(fx + 5f * unit, groundY),
        strokeWidth = 2.4f * unit
    )

    // Seated farmer legs
    drawLine(
        color = Color(0xFF37474F),
        start = Offset(fx, groundY - 12f * unit),
        end = Offset(fx - 10f * unit, groundY - 5f * unit),
        strokeWidth = 5f * unit,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF37474F),
        start = Offset(fx - 10f * unit, groundY - 5f * unit),
        end = Offset(fx - 10f * unit, groundY),
        strokeWidth = 4.5f * unit,
        cap = StrokeCap.Round
    )

    // Farmer torso leaning gently forward
    val lean = sin(milkPhase * 2f) * 1.2f * unit
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(fx - 8f * unit + lean * 0.4f, groundY - 30f * unit),
        size = Size(14f * unit, 19f * unit),
        cornerRadius = CornerRadius(6f * unit, 6f * unit)
    )

    // Reaching milking arm moving rhythmically
    drawLine(
        color = skinColor,
        start = Offset(fx - 5f * unit, groundY - 24f * unit),
        end = Offset(udderOffset.x + 6f * unit + lean, udderOffset.y + 3f * unit),
        strokeWidth = 3.6f * unit,
        cap = StrokeCap.Round
    )

    // Head + Nepali Dhaka Topi
    val headCenter = Offset(fx - 2f * unit + lean * 0.4f, groundY - 36f * unit)
    drawCircle(color = skinColor, radius = 6.2f * unit, center = headCenter)
    drawRoundRect(
        color = topiColor,
        topLeft = Offset(headCenter.x - 6f * unit, headCenter.y - 8.5f * unit),
        size = Size(12f * unit, 6f * unit),
        cornerRadius = CornerRadius(2.5f * unit, 2.5f * unit)
    )
}

private fun DrawScope.drawNepaliVillageHouse(
    centerBottom: Offset,
    unit: Float,
    roofColor: Color,
    windowGlowAlpha: Float,
    deliveredPulse: Float,
    brightness: Float
) {
    val cx = centerBottom.x
    val groundY = centerBottom.y
    val wallW = 46f * unit
    val wallH = 29f * unit
    val wallColor = lerp(Color(0xFF8C7A68), Color(0xFFF6EFE2), brightness)
    val baseTrim = lerp(Color(0xFF5D3A29), Color(0xFFA45A3F), brightness)

    // Wall
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(cx - wallW / 2f, groundY - wallH),
        size = Size(wallW, wallH),
        cornerRadius = CornerRadius(2f * unit, 2f * unit)
    )
    // Terracotta mud-plaster lower trim common in Nepali homes
    drawRect(
        color = baseTrim,
        topLeft = Offset(cx - wallW / 2f, groundY - 8f * unit),
        size = Size(wallW, 8f * unit)
    )

    // Sloped pitched roof
    val roofPath = Path().apply {
        moveTo(cx - wallW * 0.62f, groundY - wallH + 2f * unit)
        lineTo(cx, groundY - wallH - 18f * unit)
        lineTo(cx + wallW * 0.62f, groundY - wallH + 2f * unit)
        close()
    }
    drawPath(roofPath, color = lerp(roofColor.copy(alpha = 0.65f), roofColor, brightness))

    // Wooden door
    drawRoundRect(
        color = Color(0xFF5D4037),
        topLeft = Offset(cx - 13f * unit, groundY - 19f * unit),
        size = Size(11f * unit, 19f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit)
    )

    // Window (warm glow at evening/night)
    val winColor = if (windowGlowAlpha > 0.05f) {
        lerp(Color(0xFF455A64), Color(0xFFFFD54F), windowGlowAlpha)
    } else {
        Color(0xFF5D7B8A)
    }
    drawRoundRect(
        color = winColor,
        topLeft = Offset(cx + 4f * unit, groundY - 21f * unit),
        size = Size(10f * unit, 9f * unit),
        cornerRadius = CornerRadius(2f * unit, 2f * unit)
    )

    // Fresh milk bottle/sparkle indicator on doorstep when farmer delivers!
    if (deliveredPulse > 0.05f) {
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - 18f * unit, groundY - 8f * unit),
            size = Size(5f * unit, 8f * unit),
            cornerRadius = CornerRadius(1.5f * unit, 1.5f * unit)
        )
        drawCircle(
            color = Color(0xFFFFF59D).copy(alpha = deliveredPulse * 0.85f),
            radius = (7f + deliveredPulse * 6f) * unit,
            center = Offset(cx - 15.5f * unit, groundY - 12f * unit - deliveredPulse * 6f * unit)
        )
    }
}

private fun DrawScope.drawDeliveringFarmer(
    anchor: Offset,
    unit: Float,
    stridePhase: Float,
    facingRight: Boolean,
    brightness: Float
) {
    val fx = anchor.x
    val groundY = anchor.y
    val dir = if (facingRight) 1f else -1f
    val bob = if (stridePhase == 0f) 0f else sin(stridePhase * 2f) * 1.4f * unit
    val legSwing = sin(stridePhase) * 6.5f * unit
    val shirtColor = lerp(Color(0xFF1F5D46), Color(0xFF2E8B63), brightness)
    val skinColor = Color(0xFFD99B6C)

    // Legs
    drawLine(
        color = Color(0xFF263238),
        start = Offset(fx - 2f * unit, groundY - 16f * unit + bob),
        end = Offset(fx - 2f * unit + legSwing, groundY),
        strokeWidth = 4.6f * unit,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF37474F),
        start = Offset(fx + 2f * unit, groundY - 16f * unit + bob),
        end = Offset(fx + 2f * unit - legSwing, groundY),
        strokeWidth = 4.6f * unit,
        cap = StrokeCap.Round
    )

    // Torso
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(fx - 6.5f * unit, groundY - 35f * unit + bob),
        size = Size(13f * unit, 20f * unit),
        cornerRadius = CornerRadius(5f * unit, 5f * unit)
    )

    // Head + Nepali Dhaka Topi
    val headCenter = Offset(fx, groundY - 41f * unit + bob)
    drawCircle(color = skinColor, radius = 6f * unit, center = headCenter)
    drawRoundRect(
        color = Color(0xFFB71C1C),
        topLeft = Offset(headCenter.x - 5.5f * unit, headCenter.y - 8.5f * unit),
        size = Size(11f * unit, 5.5f * unit),
        cornerRadius = CornerRadius(2.5f * unit, 2.5f * unit)
    )

    // Arm holding Milk Bucket (बाल्टिन)
    val handOffset = Offset(fx + dir * 11f * unit, groundY - 21f * unit + bob)
    drawLine(
        color = skinColor,
        start = Offset(fx + dir * 3f * unit, groundY - 30f * unit + bob),
        end = handOffset,
        strokeWidth = 3.5f * unit,
        cap = StrokeCap.Round
    )

    // Swinging silver milk bucket
    val canTopY = handOffset.y + 2f * unit
    drawArc(
        color = Color(0xFF607D8B),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(handOffset.x - 5f * unit, handOffset.y - 2f * unit),
        size = Size(10f * unit, 8f * unit),
        style = Stroke(width = 1.6f * unit)
    )
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(handOffset.x - 6f * unit, canTopY),
        size = Size(12f * unit, 13f * unit),
        cornerRadius = CornerRadius(2.5f * unit, 2.5f * unit)
    )
    // Pure white milk stripe on can
    drawRect(
        color = Color.White,
        topLeft = Offset(handOffset.x - 4f * unit, canTopY + 3f * unit),
        size = Size(8f * unit, 4f * unit)
    )
}

private fun DrawScope.drawWalkingCow(
    anchor: Offset,
    unit: Float,
    phase: Float,
    brightness: Float
) {
    val bob = sin(phase * 2f) * 1.6f * unit
    val cx = anchor.x
    val groundY = anchor.y
    val bodyTopY = groundY - 44f * unit + bob
    val bodyColor = lerp(Color(0xFFA2A5A8), Color(0xFFFFFCF7), brightness)
    val patchColor = lerp(Color(0xFF281A16), Color(0xFF3E2723), brightness)
    val darkHoof = Color(0xFF2C1B14)

    val legSwing1 = sin(phase) * 7f * unit
    val legSwing2 = sin(phase + PI.toFloat()) * 7f * unit
    val hipY = bodyTopY + 23f * unit

    drawLeg(Offset(cx - 19f * unit, hipY), Offset(cx - 19f * unit + legSwing2, groundY), 5.2f * unit, bodyColor, darkHoof)
    drawLeg(Offset(cx + 15f * unit, hipY), Offset(cx + 15f * unit + legSwing1, groundY), 5.2f * unit, bodyColor, darkHoof)

    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(cx - 26f * unit, bodyTopY),
        size = Size(50f * unit, 26f * unit),
        cornerRadius = CornerRadius(12f * unit, 12f * unit)
    )
    drawOval(
        color = patchColor,
        topLeft = Offset(cx - 15f * unit, bodyTopY + 3f * unit),
        size = Size(15f * unit, 11f * unit)
    )
    drawOval(
        color = patchColor,
        topLeft = Offset(cx + 5f * unit, bodyTopY + 8f * unit),
        size = Size(11f * unit, 9f * unit)
    )

    val headX = cx + 20f * unit
    val headY = bodyTopY - 7f * unit + cos(phase * 2f) * 1.0f * unit
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(cx + 14f * unit, bodyTopY - 2f * unit),
        size = Size(14f * unit, 17f * unit),
        cornerRadius = CornerRadius(6f * unit, 6f * unit)
    )
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(headX, headY),
        size = Size(20f * unit, 15f * unit),
        cornerRadius = CornerRadius(7f * unit, 7f * unit)
    )
    drawRoundRect(
        color = Color(0xFFF3B6B0),
        topLeft = Offset(headX + 12f * unit, headY + 6f * unit),
        size = Size(9f * unit, 8f * unit),
        cornerRadius = CornerRadius(4f * unit, 4f * unit)
    )
    drawCircle(
        color = Color(0xFF1F1A17),
        radius = 1.5f * unit,
        center = Offset(headX + 11f * unit, headY + 5f * unit)
    )
}

private fun DrawScope.drawWalkingBuffalo(
    anchor: Offset,
    unit: Float,
    phase: Float,
    brightness: Float
) {
    val bob = sin(phase * 2f) * 1.5f * unit
    val cx = anchor.x
    val groundY = anchor.y
    val bodyTopY = groundY - 47f * unit + bob
    val coatColor = lerp(Color(0xFF1B1F26), Color(0xFF2B2F36), brightness)
    val darkHoof = Color(0xFF111317)

    val legSwing1 = sin(phase) * 7.2f * unit
    val legSwing2 = sin(phase + PI.toFloat()) * 7.2f * unit
    val hipY = bodyTopY + 24f * unit

    drawLeg(Offset(cx - 20f * unit, hipY), Offset(cx - 20f * unit + legSwing2, groundY), 6f * unit, coatColor, darkHoof)
    drawLeg(Offset(cx + 16f * unit, hipY), Offset(cx + 16f * unit + legSwing1, groundY), 6f * unit, coatColor, darkHoof)

    drawRoundRect(
        color = coatColor,
        topLeft = Offset(cx - 29f * unit, bodyTopY),
        size = Size(55f * unit, 29f * unit),
        cornerRadius = CornerRadius(13f * unit, 13f * unit)
    )

    val headX = cx + 21f * unit
    val headY = bodyTopY - 5f * unit + cos(phase * 2f) * 1.0f * unit
    drawRoundRect(
        color = coatColor,
        topLeft = Offset(cx + 15f * unit, bodyTopY - 1f * unit),
        size = Size(16f * unit, 18f * unit),
        cornerRadius = CornerRadius(7f * unit, 7f * unit)
    )
    drawRoundRect(
        color = coatColor,
        topLeft = Offset(headX, headY),
        size = Size(21f * unit, 15f * unit),
        cornerRadius = CornerRadius(7f * unit, 7f * unit)
    )

    val hornPath = Path().apply {
        moveTo(headX + 5f * unit, headY + 2f * unit)
        cubicTo(
            headX - 4f * unit, headY - 8f * unit,
            headX - 14f * unit, headY - 5f * unit,
            headX - 15f * unit, headY + 3f * unit
        )
    }
    drawPath(
        path = hornPath,
        color = Color(0xFF4F5560),
        style = Stroke(width = 3.8f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawLeg(
    top: Offset,
    bottom: Offset,
    thickness: Float,
    color: Color,
    hoofColor: Color
) {
    drawLine(
        color = color,
        start = top,
        end = bottom,
        strokeWidth = thickness,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = hoofColor,
        radius = thickness * 0.48f,
        center = bottom
    )
}
