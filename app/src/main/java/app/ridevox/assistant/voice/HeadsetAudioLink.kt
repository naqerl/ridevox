package app.ridevox.assistant.voice

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Opens and releases the Bluetooth voice link used by a motorcycle intercom (HFP / SCO).
 *
 * Cardo's voice-dial button delivers [Intent.ACTION_VOICE_COMMAND]. Capturing from the helmet
 * microphone requires starting headset voice recognition so Android brings SCO up; merely
 * preferring a Bluetooth output device is not enough. The link must be released afterwards or
 * A2DP music stays interrupted.
 */
internal object HeadsetAudioLink {
    private val held = AtomicBoolean(false)
    private var headsetProxy: BluetoothHeadset? = null
    private var activeDevice: BluetoothDevice? = null
    private var receiver: BroadcastReceiver? = null

    @Volatile
    var onHeadsetEnded: (() -> Unit)? = null

    fun hasConnectPermission(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun isHeld(): Boolean = held.get()

    fun preferredHeadsetInput(ctx: Context): AudioDeviceInfo? {
        val am = ctx.getSystemService(AudioManager::class.java) ?: return null
        val inputs = runCatching { am.getDevices(AudioManager.GET_DEVICES_INPUTS).toList() }.getOrDefault(emptyList())
        val order = listOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
        )
        for (type in order) {
            inputs.firstOrNull { it.type == type }?.let { return it }
        }
        return null
    }

    /**
     * Starts the headset voice link and waits until SCO is up or [timeoutMs] elapses.
     * Returns false when permission is missing, no headset is connected, or the link never opens.
     */
    @SuppressLint("MissingPermission")
    fun acquire(ctx: Context, timeoutMs: Long = 5_000L): Result<Unit> {
        if (held.get()) return Result.success(Unit)
        if (!hasConnectPermission(ctx)) {
            return Result.failure(IllegalStateException("Bluetooth permission is required to use the headset microphone."))
        }
        val app = ctx.applicationContext
        val adapter = bluetoothAdapter(app) ?: return Result.failure(IllegalStateException("Bluetooth is not available."))
        if (!adapter.isEnabled) return Result.failure(IllegalStateException("Bluetooth is turned off."))

        val proxyLatch = CountDownLatch(1)
        var proxy: BluetoothHeadset? = null
        val listener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, p: BluetoothProfile?) {
                if (profile == BluetoothProfile.HEADSET) proxy = p as? BluetoothHeadset
                proxyLatch.countDown()
            }
            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.HEADSET) headsetProxy = null
            }
        }
        val bound = runCatching { adapter.getProfileProxy(app, listener, BluetoothProfile.HEADSET) }.getOrDefault(false)
        if (!bound) return Result.failure(IllegalStateException("Could not reach the Bluetooth headset profile."))
        proxyLatch.await(2_000L, TimeUnit.MILLISECONDS)
        val headset = proxy ?: return Result.failure(IllegalStateException("No Bluetooth headset is connected."))
        val device = runCatching { headset.connectedDevices.firstOrNull() }.getOrNull()
            ?: return Result.failure(IllegalStateException("No Bluetooth headset is connected."))

        val scoLatch = CountDownLatch(1)
        val scoReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                if (action == BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED) {
                    val state = intent.getIntExtra(BluetoothHeadset.EXTRA_STATE, BluetoothHeadset.STATE_AUDIO_DISCONNECTED)
                    if (state == BluetoothHeadset.STATE_AUDIO_CONNECTED) scoLatch.countDown()
                    if (state == BluetoothHeadset.STATE_AUDIO_DISCONNECTED && held.get()) {
                        onHeadsetEnded?.invoke()
                    }
                }
                if (action == BluetoothDevice.ACTION_ACL_DISCONNECTED && held.get()) {
                    onHeadsetEnded?.invoke()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(scoReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                app.registerReceiver(scoReceiver, filter)
            }
        }

        val started = runCatching { headset.startVoiceRecognition(device) }.getOrDefault(false)
        val am = app.getSystemService(AudioManager::class.java)
        if (Build.VERSION.SDK_INT >= 31) {
            val comm = runCatching { am?.availableCommunicationDevices.orEmpty() }.getOrDefault(emptyList())
            val target = comm.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
            if (target != null) runCatching { am?.setCommunicationDevice(target) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am?.startBluetoothSco() }
            @Suppress("DEPRECATION")
            runCatching { am?.isBluetoothScoOn = true }
        }

        val scoUp = started && scoLatch.await(timeoutMs, TimeUnit.MILLISECONDS)
        val inputReady = preferredHeadsetInput(app) != null
        if (!scoUp && !inputReady) {
            runCatching { headset.stopVoiceRecognition(device) }
            runCatching { adapter.closeProfileProxy(BluetoothProfile.HEADSET, headset) }
            runCatching { app.unregisterReceiver(scoReceiver) }
            releaseCommunication(am)
            return Result.failure(IllegalStateException("The headset microphone did not open. Press the headset voice button again."))
        }

        headsetProxy = headset
        activeDevice = device
        receiver = scoReceiver
        held.set(true)
        return Result.success(Unit)
    }

    @SuppressLint("MissingPermission")
    fun release(ctx: Context) {
        if (!held.getAndSet(false) && headsetProxy == null && receiver == null) {
            releaseCommunication(ctx.getSystemService(AudioManager::class.java))
            return
        }
        val app = ctx.applicationContext
        val headset = headsetProxy
        val device = activeDevice
        if (headset != null && device != null && hasConnectPermission(app)) {
            runCatching { headset.stopVoiceRecognition(device) }
        }
        val adapter = bluetoothAdapter(app)
        if (adapter != null && headset != null) {
            runCatching { adapter.closeProfileProxy(BluetoothProfile.HEADSET, headset) }
        }
        receiver?.let { runCatching { app.unregisterReceiver(it) } }
        receiver = null
        headsetProxy = null
        activeDevice = null
        releaseCommunication(app.getSystemService(AudioManager::class.java))
    }

    private fun releaseCommunication(am: AudioManager?) {
        if (am == null) return
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching { am.clearCommunicationDevice() }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.stopBluetoothSco() }
            @Suppress("DEPRECATION")
            runCatching { am.isBluetoothScoOn = false }
        }
        runCatching { am.mode = AudioManager.MODE_NORMAL }
    }

    private fun bluetoothAdapter(ctx: Context): BluetoothAdapter? {
        val mgr = ctx.getSystemService(BluetoothManager::class.java)
        return mgr?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()
    }
}
