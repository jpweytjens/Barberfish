package com.jpweytjens.barberfish.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.jpweytjens.barberfish.BarberfishApplication
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Grey100
import com.jpweytjens.barberfish.datatype.shared.TextDark
import com.jpweytjens.barberfish.extension.DeveloperConfig
import com.jpweytjens.barberfish.log.FileTree
import com.jpweytjens.barberfish.log.LogServer
import com.jpweytjens.barberfish.log.downloadBaseName
import com.jpweytjens.barberfish.log.newToken
import com.jpweytjens.barberfish.log.startLogServer
import io.nayuki.qrcodegen.QrCode
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.time.LocalDate
import kotlin.math.floor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

private const val SIZE_REFRESH_MS = 2000L
private const val QUIET_ZONE_MODULES = 4
private const val ADDRESS_MAX_SP = 14
private const val PNG_QUALITY = 100
private val QR_SIZE = 200.dp

private val NEVER_CONTAINS =
    listOf(
        "Your location or routes",
        "Names of places, routes or ride profiles",
        "Weight, FTP or heart rate",
    )

// From what stays the same to what changes as Barberfish runs.
private val CONTAINS =
    listOf(
        "Barberfish, Android and Karoo versions",
        "Your Barberfish settings",
        "Karoo language, theme, units and zone counts",
        "What Barberfish is doing",
        "Crashes",
    )

/** The Karoo's IPv4 address on Wi-Fi, or null when it is not on Wi-Fi. */
fun wifiAddress(context: Context): String? {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
    val network = cm.activeNetwork
    val onWifi =
        cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    return if (onWifi) ipv4(cm.getLinkProperties(network)) else null
}

/** The app bar's logo as PNG bytes, for the export page; the beta build has its own. */
private fun logoPng(context: Context): ByteArray? {
    val logo =
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_logo_bar) ?: return null
    return ByteArrayOutputStream().use {
        logo.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it)
        it.toByteArray()
    }
}

private fun ipv4(link: LinkProperties?): String? =
    link?.linkAddresses?.map { it.address }?.firstOrNull { it is Inet4Address }?.hostAddress

/** [wifiAddress] now and after every change: Wi-Fi joined, lost, or given a new address. */
private fun wifiAddresses(context: Context): Flow<String?> = callbackFlow {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    val callback =
        object : ConnectivityManager.NetworkCallback() {
            override fun onLinkPropertiesChanged(network: Network, link: LinkProperties) {
                trySend(ipv4(link))
            }

            override fun onLost(network: Network) {
                trySend(null)
            }
        }
    trySend(wifiAddress(context))
    val wifi = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
    cm.registerNetworkCallback(wifi, callback)
    awaitClose { cm.unregisterNetworkCallback(callback) }
}
    .distinctUntilChanged()

/** A short list under the DEBUG LOG switch: a sentence-case heading, lighter than a row label. */
@Composable
private fun BulletList(heading: String, items: List<String>) =
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(heading, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
        items.forEach { HelperText("• $it") }
    }

/**
 * The Report a bug section: the debug log switch, what the log holds, and the code to fetch it
 * with. While the log is on and this section is on screen, a server offers the log to phones on the
 * same Wi-Fi, and the screen stays on so the code can be scanned. The server stops when the section
 * closes, the config screen goes to the background, or the log is switched off. [model] is read
 * when a download is named, once the Karoo has said which it is.
 */
@Composable
internal fun BugReportSection(
    config: DeveloperConfig,
    onUpdate: (DeveloperConfig) -> Unit,
    model: () -> String,
) {
    val context = LocalContext.current
    val log = remember { (context.applicationContext as BarberfishApplication).debugLog }
    var size by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(Unit) {
        while (true) {
            size = withContext(Dispatchers.IO) { log.size() }
            delay(SIZE_REFRESH_MS)
        }
    }

    BoolToggleRow(
        label = "DEBUG LOG",
        value = config.logEnabled,
        onChange = { onUpdate(config.copy(logEnabled = it)) },
        help =
            "Keeps a log on this Karoo to help fix bugs. It leaves only when you export it. " +
                "Turning it off deletes it.",
        trackColor = Grey100,
    )
    BulletList("Contains", CONTAINS)
    BulletList("Never contains", NEVER_CONTAINS)
    if (config.logEnabled) {
        LabeledHelper("EXPORT") {
            when {
                size < 0L -> {}
                size == 0L -> HelperText("Nothing logged yet.")
                else -> ExportLog(log, model)
            }
        }
    }
}

/**
 * Offers the log while the config screen is in the foreground and the Karoo is on Wi-Fi. The screen
 * stays on meanwhile, so the only way to the background is leaving, which stops the server.
 */
@Composable
private fun ExportLog(log: FileTree, model: () -> String) {
    val context = LocalContext.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val host by remember { wifiAddresses(context) }.collectAsState(initial = wifiAddress(context))
    val current = host
    when {
        !lifecycle.isAtLeast(Lifecycle.State.STARTED) -> {}
        current == null -> HelperText("Connect the Karoo to Wi-Fi to export the log.")
        else -> ServeLog(log, current, model)
    }
}

/** Runs the log server on [host], and shows the code and address to reach it. */
@Composable
private fun ServeLog(log: FileTree, host: String, model: () -> String) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val token = remember { newToken() }
    val context = LocalContext.current
    val logo = remember { logoPng(context) }
    var server by remember { mutableStateOf<LogServer?>(null) }
    LaunchedEffect(host, token) {
        server = null
        // Assigned inside the IO block, so a server that finishes binding as this effect is
        // cancelled is still stopped below.
        var started: LogServer? = null
        try {
            withContext(Dispatchers.IO) {
                started =
                    startLogServer(
                        host,
                        token,
                        log = { log.read() },
                        baseName = {
                            downloadBaseName(model(), BuildConfig.VERSION_NAME, LocalDate.now())
                        },
                        model = model,
                        logo = logo,
                    )
            }
            server = started
            awaitCancellation()
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { started?.stop() }
        }
    }
    val running = server ?: return
    ExportCode("$host:${running.listeningPort}/$token")
}

/** The code that opens [url], with [address] below it to type instead. */
@Composable
internal fun ExportCode(address: String, url: String = "http://$address") {
    HelperText(
        "Connect your phone to the Wi-Fi network this Karoo is on, then scan to download the log."
    )
    val qr = remember(url) { fishQrCode(url) }
    val module = QR_SIZE / qr.size
    // The white card is the quiet zone: four modules above, and two below before the address,
    // which phone scanners tolerate.
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = module * QUIET_ZONE_MODULES),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(module * 2),
    ) {
        QrCodeImage(qr)
        BasicText(
            address,
            modifier = Modifier.width(QR_SIZE),
            style =
                TextStyle(
                    color = TextDark,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(maxFontSize = ADDRESS_MAX_SP.sp),
        )
    }
}

/**
 * [qr] with its fish, at most [QR_SIZE] wide, with no margin of its own. Modules are whole pixels,
 * so no seams show between them.
 */
@Composable
private fun QrCodeImage(qr: QrCode) {
    Canvas(modifier = Modifier.size(QR_SIZE)) {
        val cell = floor(size.minDimension / qr.size)
        val inset = floor((size.minDimension - cell * qr.size) / 2)
        for (y in 0 until qr.size) for (x in 0 until qr.size) {
            drawRect(
                qr.moduleColor(x, y),
                topLeft = Offset(inset + x * cell, inset + y * cell),
                size = Size(cell, cell),
            )
        }
    }
}
