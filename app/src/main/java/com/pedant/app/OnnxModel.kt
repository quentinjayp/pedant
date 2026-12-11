package com.pedant.app

import java.io.File

/** A model input: its name, its values (a FloatArray or a LongArray) and its shape. */
class OnnxInput(val name: String, val values: Any, val shape: LongArray)

/** A model's first output: its values in order, and its shape. */
class OnnxOutput(val values: FloatArray, val shape: LongArray)

/** An ONNX model, loaded and ready to run. */
interface OnnxModel : AutoCloseable {
    fun run(inputs: List<OnnxInput>): OnnxOutput
}

/** Loads [OnnxModel]s; [threads] as for the other speech models, with ONNX Runtime's memory pool off. */
fun interface OnnxLoader {
    fun load(file: File, threads: Int): OnnxModel
}

/**
 * ONNX Runtime on the phone, through ort.c: the copy of ONNX Runtime that sherpa-onnx brings, so
 * the app holds one. (ONNX Runtime's own Android package can't share it: each library asks for its
 * own exact version of ONNX Runtime's functions, 1.28.0 against sherpa-onnx's 1.28.2.)
 */
object NativeOnnx : OnnxLoader {
    private val loaded by lazy {
        System.loadLibrary("onnxruntime")
        System.loadLibrary("pedant_ort")
    }

    @JvmStatic private external fun create(path: String, threads: Int): Long

    @JvmStatic private external fun close(handle: Long)

    @JvmStatic private external fun run(handle: Long, names: Array<String>, values: Array<Any>, shapes: Array<LongArray>): Array<Any>

    override fun load(file: File, threads: Int): OnnxModel {
        loaded
        val handle = create(file.path, threads)
        return object : OnnxModel {
            private var open = true

            override fun run(inputs: List<OnnxInput>): OnnxOutput {
                check(open) { "model closed" }
                val out = run(handle, inputs.map { it.name }.toTypedArray(), inputs.map { it.values }.toTypedArray(), inputs.map { it.shape }.toTypedArray())
                return OnnxOutput(out[0] as FloatArray, out[1] as LongArray)
            }

            override fun close() {
                if (open) close(handle)
                open = false
            }
        }
    }
}
