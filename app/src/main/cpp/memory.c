#include <jni.h>
#include <malloc.h>

/* Bionic's mallopt options for returning freed memory (see NativeMemory.kt). */
#ifndef M_PURGE
#define M_PURGE (-101)
#endif
#ifndef M_PURGE_ALL
#define M_PURGE_ALL (-104)
#endif

/*
 * Has the memory allocator give the memory it holds freed back to the system now. M_PURGE_ALL
 * (Android 14 and later) returns it from every thread's cache; before that, M_PURGE.
 */
JNIEXPORT jboolean JNICALL Java_com_pedant_app_NativeMemory_nativeGiveBack(JNIEnv *env, jobject self) {
  if (mallopt(M_PURGE_ALL, 0) == 1) return JNI_TRUE;
  return mallopt(M_PURGE, 0) == 1 ? JNI_TRUE : JNI_FALSE;
}
