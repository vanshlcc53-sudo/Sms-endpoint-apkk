package com.devicegateway.app

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------- Colors & theme ----------
val DGBlack = Color(0xFF000000)
val DGWhite = Color(0xFFFFFFFF)
val DGGreen = Color(0xFF22C55E)
val DGMuted = Color(0xFF8A8A8A)
val DGRed = Color(0xFFEF4444)
val DGAmber = Color(0xFFF5B942)
val DGCard = Color(0xFF0A0A0A)

@Composable
fun DGTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = DGBlack, surface = DGBlack, primary = DGGreen,
            onPrimary = DGBlack, onBackground = DGWhite, onSurface = DGWhite
        ),
        content = content
    )
}

fun dgPerms(): Array<String> = buildList {
    add(Manifest.permission.RECEIVE_SMS)
    add(Manifest.permission.READ_SMS)
    add(Manifest.permission.SEND_SMS)
    add("android.permission.READ_PHONE_NUMBERS")
    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

// ---------- Small UI parts ----------
@Composable
fun DGLogo(size: Dp = 80.dp) {
    val t = rememberInfiniteTransition(label = "logo")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "rot")
    val pulse by t.animateFloat(0.94f, 1.06f,
        infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    Box(Modifier.size(size).scale(pulse), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().rotate(rot)) {
            val w = this.size.minDimension * 0.07f
            drawCircle(
                brush = Brush.sweepGradient(listOf(DGGreen, DGWhite, DGGreen, Color.Transparent, DGGreen)),
                radius = this.size.minDimension / 2f - w / 2f,
                style = Stroke(width = w)
            )
        }
        Text("DG", color = DGWhite, fontWeight = FontWeight.Black, fontSize = (size.value * 0.28f).sp)
    }
}

@Composable
fun DGPulse(on: Boolean) {
    val t = rememberInfiniteTransition(label = "dot")
    val a by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "dota")
    Box(Modifier.size(9.dp).clip(CircleShape).background(if (on) DGGreen.copy(alpha = a) else DGMuted))
}

@Composable
fun DGCardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DGCard)
            .border(1.dp, DGGreen.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(18.dp),
        content = content
    )
}

@Composable
fun DGButton(text: String, modifier: Modifier = Modifier, loading: Boolean = false,
             outlined: Boolean = false, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.5f), label = "btn")
    Box(
        modifier.fillMaxWidth().height(52.dp).scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(if (outlined) Color.Transparent else DGGreen)
            .border(1.dp, if (outlined) DGGreen else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(interactionSource = src, indication = null, enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(color = if (outlined) DGGreen else DGBlack,
                strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(text, color = if (outlined) DGGreen else DGBlack, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DGField(value: String, onChange: (String) -> Unit, label: String, keyboard: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = DGWhite, unfocusedTextColor = DGWhite,
            focusedBorderColor = DGGreen, unfocusedBorderColor = DGMuted,
            focusedLabelColor = DGGreen, unfocusedLabelColor = DGMuted, cursorColor = DGGreen
        )
    )
}

@Composable
fun DGLogBox(lines: List<String>) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(DGBlack)
            .border(1.dp, DGGreen, RoundedCornerShape(14.dp)).padding(14.dp)
    ) {
        Text(
            if (lines.isEmpty()) "Abhi koi log nahi" else lines.joinToString("\n"),
            color = DGGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
    }
}

// ---------- Root ----------
@Composable
fun DGApp(prefs: Prefs) {
    var registered by remember { mutableStateOf(prefs.registered) }
    Box(Modifier.fillMaxSize().background(DGBlack)) {
        AnimatedContent(targetState = registered, label = "root") { r ->
            if (r) DashboardScreen(prefs) else SetupScreen(prefs) { registered = true }
        }
    }
}

// ---------- Setup: server URL, phone, naam, register ----------
@Composable
fun SetupScreen(prefs: Prefs, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(prefs.serverUrl) }
    var phone by remember { mutableStateOf(prefs.phone) }
    var name by remember { mutableStateOf(prefs.name) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ -> }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        DGLogo(90.dp)
        Spacer(Modifier.height(12.dp))
        Text("Device setup", color = DGWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "Server URL, phone number aur device ka naam daalo. Register ke baad owner panel par is device ko approve karna hai.",
            color = DGMuted, fontSize = 13.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        DGCardBox {
            DGField(url, { url = it }, "Server URL (https://...)")
            Spacer(Modifier.height(12.dp))
            DGField(phone, { phone = it }, "Phone number (+91...)", KeyboardType.Phone)
            Spacer(Modifier.height(12.dp))
            DGField(name, { name = it }, "Device name")
        }
        error?.let {
            Text(it, color = DGRed, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(20.dp))
        DGButton("Permissions do", outlined = true) { permLauncher.launch(dgPerms()) }
        Spacer(Modifier.height(10.dp))
        DGButton("Register device", loading = busy) {
            prefs.serverUrl = url
            prefs.phone = phone
            prefs.name = name
            if (prefs.serverUrl.isBlank()) {
                error = "Server URL daalo"
            } else {
                scope.launch {
                    busy = true
                    error = null
                    try {
                        val r = Api.register(prefs)
                        prefs.status = r.optString("status", "pending")
                        prefs.registered = true
                        prefs.log("Register ho gaya. Owner panel par approve karo.")
                        GatewayService.start(ctx)
                        onDone()
                    } catch (e: HttpError) {
                        error = e.message
                    } catch (e: Exception) {
                        error = "Network error: ${e.message}"
                    } finally {
                        busy = false
                    }
                }
            }
        }
    }
}

// ---------- Dashboard: status, device info, log ----------
@Composable
fun DashboardScreen(prefs: Prefs) {
    val ctx = LocalContext.current
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            tick = System.currentTimeMillis()
            delay(1000)
        }
    }

    val status = if (tick >= 0) prefs.status else ""
    val statusColor = when (status) {
        "active" -> DGGreen
        "blocked" -> DGRed
        else -> DGAmber
    }
    val statusText = when (status) {
        "active" -> "Active, live chal raha hai"
        "blocked" -> "Blocked, owner ne band kiya"
        else -> "Owner approval pending"
    }
    val ago = if (prefs.lastSync == 0L) "abhi nahi" else "${(tick - prefs.lastSync) / 1000}s pehle"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DGLogo(44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("DEVICE GATEWAY", color = DGWhite, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text(prefs.name, color = DGMuted, fontSize = 12.sp)
            }
            DGPulse(status == "active")
        }
        Spacer(Modifier.height(18.dp))

        DGCardBox {
            Text("STATUS", color = DGMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(6.dp))
            Text(statusText, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(10.dp))
            Text("Last sync: $ago", color = DGMuted, fontSize = 12.sp)
            Text("Pending SMS queue: ${prefs.queue().size}", color = DGMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))

        DGCardBox {
            Text("DEVICE", color = DGMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(8.dp))
            Text("Phone: ${prefs.phone.ifBlank { "-" }}", color = DGWhite, fontSize = 14.sp)
            Text("ID: ${prefs.deviceId}", color = DGGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            Text("Server: ${prefs.serverUrl}", color = DGMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))

        DGCardBox {
            Text("LOG", color = DGMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(8.dp))
            DGLogBox(prefs.logLines())
        }
        Spacer(Modifier.height(18.dp))

        DGButton("Service start karo", outlined = true) { GatewayService.start(ctx) }
        Spacer(Modifier.height(10.dp))
        DGButton("Service band karo", outlined = true) { GatewayService.stop(ctx) }
        Spacer(Modifier.height(10.dp))
        DGButton("Permissions check / do", outlined = true) { /* permissions Setup screen me hain */ }
    }
}
