package com.pedant.app

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer

/** ONNX Runtime's JVM package, standing in on a computer for the phone's [NativeOnnx]. */
object JvmOnnx : OnnxLoader {
    override fun load(file: File, threads: Int): OnnxModel {
        val env = OrtEnvironment.getEnvironment()
        val session: OrtSession = OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(threads)
            options.setCPUArenaAllocator(false)
            options.setMemoryPatternOptimization(false)
            env.createSession(file.path, options)
        }
        return object : OnnxModel {
            override fun run(inputs: List<OnnxInput>): OnnxOutput {
                val tensors = inputs.associate { input ->
                    input.name to when (val v = input.values) {
                        is FloatArray -> OnnxTensor.createTensor(env, FloatBuffer.wrap(v), input.shape)
                        is LongArray -> OnnxTensor.createTensor(env, LongBuffer.wrap(v), input.shape)
                        else -> error("unsupported input ${v.javaClass}")
                    }
                }
                try {
                    session.run(tensors).use { result ->
                        val out = result[0] as OnnxTensor
                        val buffer = out.floatBuffer
                        return OnnxOutput(FloatArray(buffer.remaining()) { buffer.get(it) }, out.info.shape)
                    }
                } finally {
                    tensors.values.forEach { it.close() }
                }
            }

            override fun close() = session.close()
        }
    }
}
