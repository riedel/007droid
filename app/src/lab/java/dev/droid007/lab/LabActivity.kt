package dev.droid007.lab

import android.os.Bundle
import android.util.Base64
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.common.KeyType
import net.schmizz.sshj.connection.channel.forwarded.AbstractForwardedChannel

class LabActivity : ComponentActivity() {
    private val lab by viewModels<LabProbe>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val endpoint = LabEndpoint(
            intent.getIntExtra("port", 0),
            intent.getStringExtra("username").orEmpty(),
            intent.getStringExtra("fingerprint").orEmpty(),
            intent.getStringExtra("socket").orEmpty(),
        )
        val output = checkNotNull(getExternalFilesDir(null)).resolve("transport.pub")
        output.writeText(lab.publicCredential + "\n")
        setContent {
            MaterialTheme {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Disposable SSH lab")
                    Text(lab.status)
                    Button(
                        onClick = { lab.connect(endpoint) },
                        enabled = endpoint.port in 1024..65535 && endpoint.username.isNotEmpty() &&
                            endpoint.fingerprint.startsWith("SHA256:") && endpoint.socket.startsWith("/") &&
                            !lab.started,
                    ) {
                        Text("Connect lab tunnel")
                    }
                }
            }
        }
    }
}

internal class LabProbe : ViewModel() {
    private val credential = KeyPairGenerator.getInstance("EC").apply {
        initialize(ECGenParameterSpec("secp256r1"))
    }.generateKeyPair()

    val publicCredential = "${KeyType.fromKey(credential.public)} ${
        Base64.encodeToString(Buffer.PlainBuffer().putPublicKey(credential.public).compactData, Base64.NO_WRAP)
    }"

    var status by mutableStateOf("Waiting for lab enrollment")
        private set
    var started by mutableStateOf(false)
        private set
    private var transport: LabTransport? = null

    fun connect(endpoint: LabEndpoint) {
        if (started) return
        started = true
        status = "Connecting"
        val tunnel = LabTransport()
        transport = tunnel
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    tunnel.connect(endpoint, credential) { channel ->
                        viewModelScope.launch(Dispatchers.IO) { serveProbe(channel) }
                    }
                }
                status = "Remote Unix socket is ready"
            } catch (failure: Exception) {
                withContext(Dispatchers.IO) { runCatching { tunnel.close() } }
                Log.w("007droidLab", "Transport connection failed", failure)
                status = "Lab connection failed: ${failure.javaClass.simpleName}"
                started = false
            }
        }
    }

    override fun onCleared() {
        val tunnel = transport ?: return
        Thread { runCatching { tunnel.close() } }.start()
    }

    // Transport proof only: the stock client gets an empty list; no signing message is accepted.
    private fun serveProbe(channel: AbstractForwardedChannel) {
        channel.use {
            val input = DataInputStream(it.inputStream)
            val output = DataOutputStream(it.outputStream)
            if (input.readInt() == 1 && input.readUnsignedByte() == 11) {
                output.writeInt(5)
                output.writeByte(12)
                output.writeInt(0)
                output.flush()
            }
        }
    }
}
