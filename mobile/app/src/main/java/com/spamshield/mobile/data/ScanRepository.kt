package com.spamshield.mobile.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Raised when the jury can't be convened (no server and no saved answer). */
class JuryUnavailableException(message: String) : Exception(message)

/**
 * Single entry point the ViewModels use to talk to the detector.
 *
 * Order of preference for a scan:
 *  1. The live SpamShield server (the real 10-model backend).
 *  2. A saved real answer from assets/demo_cache.json (sample messages and game cards).
 *  3. The small on-device heuristic port, clearly labelled as a lightweight estimate.
 * "Offline demo mode" skips step 1.
 */
class ScanRepository(
    private val settings: AppSettings,
    private val demoCache: DemoCache,
) {

    private fun api(): SpamShieldApi = ApiClient.create(settings.apiUrl)

    suspend fun scan(text: String): ScanResult = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (!settings.offlineMode) {
            try {
                return@withContext ScanResult(clean, api().predict(PredictRequest(text = clean)), Source.LIVE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Fall through to the offline paths below.
            }
        }
        offlineScan(clean)
    }

    suspend fun jury(text: String): JuryResult = withContext(Dispatchers.IO) {
        val clean = text.trim()
        var failure: Exception? = null
        if (!settings.offlineMode) {
            try {
                return@withContext JuryResult(api().compare(PredictRequest(text = clean)), Source.LIVE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure = e
            }
        }
        demoCache.lookup(clean)?.compare?.let { return@withContext JuryResult(it, Source.DEMO_CACHE) }
        throw JuryUnavailableException(
            if (failure != null) "The jury needs the SpamShield server to vote on a new message, and it can't be reached."
            else "The jury needs the SpamShield server for new messages. Turn off offline demo mode on the About tab.",
        )
    }

    /** Returns round-trip time in ms, or throws if the server is unreachable. */
    suspend fun ping(): Long = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        api().health()
        (System.nanoTime() - start) / 1_000_000
    }

    private fun offlineScan(text: String): ScanResult {
        demoCache.lookup(text)?.predict?.let { return ScanResult(text, it, Source.DEMO_CACHE) }
        return ScanResult(text, OnDeviceLite.analyze(text), Source.ON_DEVICE)
    }
}
