// ONNX Runtime's C API for Kotlin (OnnxRuntime.kt): load a model and run it, returning its first
// output whole. It uses the ONNX Runtime sherpa-onnx brings (libonnxruntime.so, already in the app),
// found at run time, so the app holds one copy of it. Headers: onnxruntime/, from ONNX Runtime 1.28
// (MIT License), the version sherpa-onnx 1.13.8 is built with.

#include <dlfcn.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "onnxruntime/onnxruntime_c_api.h"

static const OrtApi *api = NULL;
static OrtEnv *env = NULL;

static void throw_error(JNIEnv *jni, const char *message) {
  jclass error = (*jni)->FindClass(jni, "java/lang/IllegalStateException");
  (*jni)->ThrowNew(jni, error, message);
}

// Throws and returns 1 if [status] is an error; frees it either way.
static int failed(JNIEnv *jni, OrtStatus *status) {
  if (status == NULL) return 0;
  char message[512];
  snprintf(message, sizeof(message), "ONNX Runtime: %s", api->GetErrorMessage(status));
  api->ReleaseStatus(status);
  throw_error(jni, message);
  return 1;
}

static int ready(JNIEnv *jni) {
  if (api != NULL) return 1;
  void *library = dlopen("libonnxruntime.so", RTLD_NOW);
  if (library == NULL) {
    throw_error(jni, "ONNX Runtime's library isn't loaded");
    return 0;
  }
  const OrtApiBase *(*base)(void) = (const OrtApiBase *(*)(void))dlsym(library, "OrtGetApiBase");
  if (base == NULL || (api = base()->GetApi(ORT_API_VERSION)) == NULL) {
    throw_error(jni, "ONNX Runtime's API version 28 isn't available");
    return 0;
  }
  if (failed(jni, api->CreateEnv(ORT_LOGGING_LEVEL_WARNING, "pedant", &env))) {
    api = NULL;
    return 0;
  }
  return 1;
}

JNIEXPORT jlong JNICALL Java_com_pedant_app_NativeOnnx_create(JNIEnv *jni, jclass type, jstring path, jint threads) {
  if (!ready(jni)) return 0;
  OrtSessionOptions *options = NULL;
  OrtSession *session = NULL;
  if (failed(jni, api->CreateSessionOptions(&options))) return 0;
  // As for the other speech models: ONNX Runtime's memory pool off, so working memory is freed after each run.
  OrtStatus *status = api->SetIntraOpNumThreads(options, threads);
  if (status == NULL) status = api->DisableCpuMemArena(options);
  if (status == NULL) status = api->DisableMemPattern(options);
  if (status == NULL) {
    const char *file = (*jni)->GetStringUTFChars(jni, path, NULL);
    status = api->CreateSession(env, file, options, &session);
    (*jni)->ReleaseStringUTFChars(jni, path, file);
  }
  api->ReleaseSessionOptions(options);
  if (failed(jni, status)) return 0;
  return (jlong)(intptr_t)session;
}

JNIEXPORT void JNICALL Java_com_pedant_app_NativeOnnx_close(JNIEnv *jni, jclass type, jlong handle) {
  if (api != NULL && handle != 0) api->ReleaseSession((OrtSession *)(intptr_t)handle);
}

// Runs the model with [names] as inputs ([values] each a float[] or long[], of [shapes]) and returns
// its first output: an Object[] of the floats and the shape (long[]).
JNIEXPORT jobjectArray JNICALL Java_com_pedant_app_NativeOnnx_run(
    JNIEnv *jni, jclass type, jlong handle, jobjectArray names, jobjectArray values, jobjectArray shapes) {
  if (!ready(jni)) return NULL;
  OrtSession *session = (OrtSession *)(intptr_t)handle;
  jsize count = (*jni)->GetArrayLength(jni, names);
  if (count > 4) {
    throw_error(jni, "At most 4 inputs");
    return NULL;
  }
  OrtMemoryInfo *memory = NULL;
  if (failed(jni, api->CreateCpuMemoryInfo(OrtDeviceAllocator, OrtMemTypeDefault, &memory))) return NULL;

  const char *input_names[4] = {0};
  jstring name_strings[4] = {0};
  OrtValue *inputs[4] = {0};
  void *buffers[4] = {0};
  jarray arrays[4] = {0};
  OrtValue *output = NULL;
  OrtAllocator *allocator = NULL;
  char *output_name = NULL;
  jobjectArray result = NULL;
  OrtStatus *status = NULL;
  jclass float_array = (*jni)->FindClass(jni, "[F");

  for (jsize i = 0; i < count && status == NULL; ++i) {
    name_strings[i] = (jstring)(*jni)->GetObjectArrayElement(jni, names, i);
    input_names[i] = (*jni)->GetStringUTFChars(jni, name_strings[i], NULL);
    arrays[i] = (jarray)(*jni)->GetObjectArrayElement(jni, values, i);
    jlongArray shape_array = (jlongArray)(*jni)->GetObjectArrayElement(jni, shapes, i);
    jsize rank = (*jni)->GetArrayLength(jni, shape_array);
    int64_t shape[8];
    jlong *dims = (*jni)->GetLongArrayElements(jni, shape_array, NULL);
    for (jsize d = 0; d < rank && d < 8; ++d) shape[d] = dims[d];
    (*jni)->ReleaseLongArrayElements(jni, shape_array, dims, JNI_ABORT);
    jsize length = (*jni)->GetArrayLength(jni, arrays[i]);
    int is_float = (*jni)->IsInstanceOf(jni, arrays[i], float_array);
    size_t bytes = (size_t)length * (is_float ? sizeof(float) : sizeof(int64_t));
    // A copy the JVM can't move while ONNX Runtime reads it.
    buffers[i] = malloc(bytes);
    if (buffers[i] == NULL) {
      status = api->CreateStatus(ORT_FAIL, "out of memory for a model's input");
      break;
    }
    if (is_float) (*jni)->GetFloatArrayRegion(jni, (jfloatArray)arrays[i], 0, length, (jfloat *)buffers[i]);
    else (*jni)->GetLongArrayRegion(jni, (jlongArray)arrays[i], 0, length, (jlong *)buffers[i]);
    status = api->CreateTensorWithDataAsOrtValue(
        memory, buffers[i], bytes, shape, (size_t)rank,
        is_float ? ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT : ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64, &inputs[i]);
  }
  if (status == NULL) status = api->GetAllocatorWithDefaultOptions(&allocator);
  if (status == NULL) status = api->SessionGetOutputName(session, 0, allocator, &output_name);
  if (status == NULL) {
    const char *output_names[1] = {output_name};
    status = api->Run(session, NULL, input_names, (const OrtValue *const *)inputs, (size_t)count, output_names, 1, &output);
  }
  if (status == NULL) {
    OrtTensorTypeAndShapeInfo *info = NULL;
    status = api->GetTensorTypeAndShape(output, &info);
    size_t rank = 0, elements = 0;
    int64_t dims[8] = {0};
    if (status == NULL) status = api->GetDimensionsCount(info, &rank);
    if (status == NULL && rank <= 8) status = api->GetDimensions(info, dims, rank);
    if (status == NULL) status = api->GetTensorShapeElementCount(info, &elements);
    if (info != NULL) api->ReleaseTensorTypeAndShapeInfo(info);
    float *data = NULL;
    if (status == NULL) status = api->GetTensorMutableData(output, (void **)&data);
    if (status == NULL) {
      jfloatArray floats = (*jni)->NewFloatArray(jni, (jsize)elements);
      (*jni)->SetFloatArrayRegion(jni, floats, 0, (jsize)elements, data);
      jlongArray shape = (*jni)->NewLongArray(jni, (jsize)rank);
      jlong out_dims[8];
      for (size_t d = 0; d < rank; ++d) out_dims[d] = dims[d];
      (*jni)->SetLongArrayRegion(jni, shape, 0, (jsize)rank, out_dims);
      result = (*jni)->NewObjectArray(jni, 2, (*jni)->FindClass(jni, "java/lang/Object"), NULL);
      (*jni)->SetObjectArrayElement(jni, result, 0, floats);
      (*jni)->SetObjectArrayElement(jni, result, 1, shape);
    }
  }

  if (output != NULL) api->ReleaseValue(output);
  if (output_name != NULL) allocator->Free(allocator, output_name);
  for (jsize i = 0; i < count; ++i) {
    if (inputs[i] != NULL) api->ReleaseValue(inputs[i]);
    if (buffers[i] != NULL) free(buffers[i]);
    if (input_names[i] != NULL) (*jni)->ReleaseStringUTFChars(jni, name_strings[i], input_names[i]);
  }
  api->ReleaseMemoryInfo(memory);
  if (failed(jni, status)) return NULL;
  return result;
}
