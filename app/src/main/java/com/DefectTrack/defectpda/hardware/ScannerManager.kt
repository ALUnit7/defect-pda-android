package com.DefectTrack.defectpda.hardware

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.seuic.scanner.DecodeInfo
import com.seuic.scanner.DecodeInfoCallBack
import com.seuic.scanner.Scanner
import com.seuic.scanner.ScannerFactory
import com.seuic.scanner.ScannerKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import timber.log.Timber

/** 东集 SEUIC 扫码 SDK 封装（lifecycle-aware） */
class ScannerManager(private val context: Context) : DecodeInfoCallBack {

    private val _scanResults = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val scanResults: SharedFlow<String> = _scanResults.asSharedFlow()

    private var scanner: Scanner? = null
    private var keyThread: Thread? = null
    private var broadcastReceiver: BroadcastReceiver? = null

    /** Activity/Fragment onResume 时调用 */
    fun open() {
        try {
            scanner = ScannerFactory.getScanner(context).also {
                it.open()
                it.setDecodeInfoCallBack(this)
            }
            startKeyEventLoop()
            Timber.d("ScannerManager opened")
        } catch (e: Exception) {
            Timber.e(e, "ScannerManager open failed — running in non-SEUIC environment")
        }
    }

    /** Activity/Fragment onPause 时调用 */
    fun close() {
        try {
            keyThread?.interrupt()
            scanner?.apply { setDecodeInfoCallBack(null); close() }
            scanner = null
        } catch (e: Exception) {
            Timber.e(e, "ScannerManager close error")
        }
    }

    // 通过广播（Demo 兼容模式）接收扫码结果
    fun registerBroadcast() {
        broadcastReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val barcode = intent.getStringExtra("barcode") ?: return
                _scanResults.tryEmit(barcode)
            }
        }
        context.registerReceiver(broadcastReceiver,
            IntentFilter("seuic.android.scanner.scannertestreciever"))
    }

    fun unregisterBroadcast() {
        broadcastReceiver?.let { context.unregisterReceiver(it) }
        broadcastReceiver = null
    }

    private fun startKeyEventLoop() {
        keyThread = Thread {
            if (ScannerKey.open() < 0) return@Thread
            while (!Thread.currentThread().isInterrupted) {
                when (ScannerKey.getKeyEvent()) {
                    ScannerKey.KEY_DOWN -> scanner?.startScan()
                    ScannerKey.KEY_UP   -> scanner?.stopScan()
                }
            }
        }.also { it.isDaemon = true; it.start() }
    }

    override fun onDecodeComplete(info: DecodeInfo) {
        _scanResults.tryEmit(info.barcode)
        Timber.d("Scanned: ${info.barcode} (${info.codetype})")
    }
}

/**
 * Compose 扩展：监听扫码结果并回调。
 * 用法：ScannerEffect(scannerManager) { barcode -> onScan(barcode) }
 */
@Composable
fun ScannerEffect(scanner: ScannerManager, onScan: (String) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> { scanner.open(); scanner.registerBroadcast() }
                Lifecycle.Event.ON_PAUSE  -> { scanner.close(); scanner.unregisterBroadcast() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        scanner.scanResults.collect { barcode -> onScan(barcode) }
    }
}
