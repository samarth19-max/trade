package com.trades.app.sync

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import java.io.File

/**
 * Kronos as a real ONNX model on-device: loads Kronos-mini (or any
 * kronos-*.onnx) from app assets via onnxruntime-android. When no model file
 * is bundled (fresh clones), forecast falls back to the drift-projection in
 * KronosForecaster so the feature never breaks on phones without the export.
 *
 * File naming: assets/models/kronos.onnx (converted via torch.onnx.export).
 */
class KronosOnnxModel(context: Context, assetName: String = "models/kronos.onnx") : AutoCloseable {
    private var session: OrtSession? = null

    val hasModel: Boolean get() = session != null

    init {
        runCatching {
            val env = OrtEnvironment.getEnvironment()
            val tmp = File(context.cacheDir, "kronos.onnx")
            context.assets.open(assetName).use { input -> tmp.outputStream().use { input.copyTo(it) } }
            session = env.createSession(tmp.absolutePath)
        }
    }

    /** Predicts the next [steps] closes. Returns empty when no model file present. */
    fun forecast(closes: List<Double>, steps: Int = 30): List<Double> {
        val sess = session ?: return emptyList()
        return runCatching {
            val env = OrtEnvironment.getEnvironment()
            val shape = longArrayOf(1, closes.size.toLong(), 4)
            val buf = java.nio.FloatBuffer.wrap(FloatArray(closes.size * 4).also { a ->
                closes.forEachIndexed { i, c -> a[i * 4] = c.toFloat() }
            })
            val tensor = ai.onnxruntime.OnnxTensor.createTensor(env, buf, shape)
            val output = sess.run(mapOf(sess.inputNames.first() to tensor))
            @Suppress("UNCHECKED_CAST")
            val out = (output[0].value as? Array<Array<DoubleArray>>)
            (out?.firstOrNull()?.firstOrNull())?.toList() ?: emptyList()
        }.getOrDefault(emptyList())
    }

    override fun close() { session?.close() }
}
