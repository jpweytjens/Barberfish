package com.jpweytjens.barberfish.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.datatype.shared.Grey100
import com.jpweytjens.barberfish.datatype.shared.TextDark
import com.jpweytjens.barberfish.extension.DeveloperConfig
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.LogFile
import com.jpweytjens.barberfish.log.LogServer
import com.jpweytjens.barberfish.log.downloadBaseName
import com.jpweytjens.barberfish.log.newToken
import com.jpweytjens.barberfish.log.startLogServer
import io.nayuki.qrcodegen.QrCode
import java.io.File
import java.net.Inet4Address
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val SIZE_REFRESH_MS = 2000L
private const val QUIET_ZONE_MODULES = 4
private const val ADDRESS_MAX_SP = 14
private val QR_SIZE = 200.dp

private val NEVER_CONTAINS =
    listOf(
        "Your location or routes",
        "Names of places, routes or ride profiles",
        "Weight, FTP or heart rate",
    )

/** The Karoo's IPv4 address on Wi-Fi, or null when it is not on Wi-Fi. */
fun wifiAddress(context: Context): String? {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
    val network = cm.activeNetwork
    val onWifi =
        cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    return if (!onWifi) null
    else
        cm.getLinkProperties(network)
            ?.linkAddresses
            ?.map { it.address }
            ?.firstOrNull { it is Inet4Address }
            ?.hostAddress
}

/** A short list under the DEBUG LOG switch: a sentence-case heading, lighter than a row label. */
@Composable
private fun BulletList(heading: String, items: List<String>) =
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(heading, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
        items.forEach { HelperText("• $it") }
    }

/**
 * The Developer section: the debug log switch, what the log holds, and the code to fetch it with.
 * CONTAINS lists every [LogComponent]'s contents, the same list that decides which lines reach the
 * log. While the log is on and this section is shown, a server offers the log to phones on the same
 * Wi-Fi; it stops when the section closes or the log is switched off. [model] is read when a
 * download is named, once the Karoo has said which it is.
 */
@Composable
internal fun DeveloperSection(
    config: DeveloperConfig,
    onUpdate: (DeveloperConfig) -> Unit,
    model: () -> String,
) {
    val context = LocalContext.current
    val logFile = remember { LogFile(File(context.filesDir, "log")) }
    var size by remember { mutableLongStateOf(logFile.size()) }
    LaunchedEffect(Unit) {
        while (true) {
            size = logFile.size()
            delay(SIZE_REFRESH_MS)
        }
    }

    BoolToggleRow(
        label = "DEBUG LOG",
        value = config.logEnabled,
        onChange = { onUpdate(config.copy(logEnabled = it)) },
        help = "Keeps a log on the Karoo to help fix bugs.",
        trackColor = Grey100,
    )
    BulletList("Contains", LogComponent.entries.flatMap { it.contents })
    BulletList("Never contains", NEVER_CONTAINS)
    if (config.logEnabled) {
        LabeledHelper("EXPORT") {
            if (size == 0L) HelperText("Nothing logged yet.") else ExportLog(logFile, model)
        }
    }
}

/** Runs the log server while shown, and shows the code and address to reach it. */
@Composable
private fun ExportLog(logFile: LogFile, model: () -> String) {
    val context = LocalContext.current
    val host = remember { wifiAddress(context) }
    if (host == null) {
        HelperText("Connect the Karoo to Wi-Fi to export the log.")
        return
    }
    val token = remember { newToken() }
    var server by remember { mutableStateOf<LogServer?>(null) }
    LaunchedEffect(host, token) {
        val started =
            withContext(Dispatchers.IO) {
                startLogServer(
                    host,
                    token,
                    log = { logFile.joined() },
                    baseName = {
                        downloadBaseName(model(), BuildConfig.VERSION_NAME, LocalDate.now())
                    },
                    model = model,
                )
            }
        server = started
        try {
            awaitCancellation()
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { started?.stop() }
        }
    }
    val running = server ?: return
    val address = "$host:${running.listeningPort}/$token"
    HelperText(
        "Connect your phone to the Wi-Fi network this Karoo is on, then scan to download the log."
    )
    val qr = remember(address) { QrCode.encodeText("http://$address", QrCode.Ecc.MEDIUM) }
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

/** [qr] as black modules, [QR_SIZE] wide, with no margin of its own. */
@Composable
private fun QrCodeImage(qr: QrCode) {
    Canvas(modifier = Modifier.size(QR_SIZE)) {
        val cell = size.minDimension / qr.size
        for (y in 0 until qr.size) for (x in 0 until qr.size) {
            if (qr.getModule(x, y)) {
                drawRect(Color.Black, topLeft = Offset(x * cell, y * cell), size = Size(cell, cell))
            }
        }
    }
}
