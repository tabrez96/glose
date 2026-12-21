#include <atomic>
#include <jni.h>
#include <new>
#include <string>
#include <whisper.h>

namespace {

struct Engine {
  whisper_context *ctx;
  std::atomic<bool> abort{false};
};

Engine *toEngine(jlong handle) { return reinterpret_cast<Engine *>(handle); }

bool shouldAbort(void *userData) {
  return static_cast<Engine *>(userData)->abort.load();
}

} // namespace

extern "C" JNIEXPORT jlong JNICALL Java_app_glose_whisper_WhisperJni_init(
    JNIEnv *env, jobject, jstring modelPath) {
  const char *path = env->GetStringUTFChars(modelPath, nullptr);
  if (path == nullptr)
    return 0;
  whisper_context_params params = whisper_context_default_params();
  whisper_context *ctx;
  try {
    ctx = whisper_init_from_file_with_params(path, params);
  } catch (...) {
    env->ReleaseStringUTFChars(modelPath, path);
    return 0;
  }
  env->ReleaseStringUTFChars(modelPath, path);
  if (ctx == nullptr)
    return 0;
  Engine *engine = new (std::nothrow) Engine{ctx};
  if (engine == nullptr) {
    whisper_free(ctx);
    return 0;
  }
  return reinterpret_cast<jlong>(engine);
}

// Returns 0 on success, 1 when cancelled, 2 on any other failure.
extern "C" JNIEXPORT jint JNICALL Java_app_glose_whisper_WhisperJni_transcribe(
    JNIEnv *env, jobject, jlong handle, jfloatArray pcm, jbyteArray prompt,
    jint threads) {
  Engine *engine = toEngine(handle);
  whisper_full_params params =
      whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
  params.n_threads = threads;
  params.language = "auto";
  params.translate = false;
  params.no_context = true;
  params.print_progress = false;
  params.print_realtime = false;
  params.print_special = false;
  params.print_timestamps = false;
  params.abort_callback = shouldAbort;
  params.abort_callback_user_data = engine;
  // The prompt arrives as standard UTF-8 bytes, not JNI modified UTF-8.
  jsize promptLength = env->GetArrayLength(prompt);
  std::string promptText;
  try {
    promptText.assign(static_cast<size_t>(promptLength), '\0');
  } catch (...) {
    return 2;
  }
  if (promptLength > 0)
    env->GetByteArrayRegion(prompt, 0, promptLength,
                            reinterpret_cast<jbyte *>(&promptText[0]));
  params.initial_prompt = promptText.empty() ? nullptr : promptText.c_str();
  jsize count = env->GetArrayLength(pcm);
  jfloat *samples = env->GetFloatArrayElements(pcm, nullptr);
  if (samples == nullptr)
    return 2;
  int rc;
  try {
    rc = whisper_full(engine->ctx, params, samples, count);
  } catch (...) {
    env->ReleaseFloatArrayElements(pcm, samples, JNI_ABORT);
    return 2;
  }
  env->ReleaseFloatArrayElements(pcm, samples, JNI_ABORT);
  if (engine->abort.load())
    return 1;
  return rc == 0 ? 0 : 2;
}

extern "C" JNIEXPORT jint JNICALL
Java_app_glose_whisper_WhisperJni_segmentCount(JNIEnv *, jobject,
                                               jlong handle) {
  return whisper_full_n_segments(toEngine(handle)->ctx);
}

extern "C" JNIEXPORT jlong JNICALL
Java_app_glose_whisper_WhisperJni_segmentStart(JNIEnv *, jobject, jlong handle,
                                               jint i) {
  return whisper_full_get_segment_t0(toEngine(handle)->ctx, i);
}

extern "C" JNIEXPORT jlong JNICALL Java_app_glose_whisper_WhisperJni_segmentEnd(
    JNIEnv *, jobject, jlong handle, jint i) {
  return whisper_full_get_segment_t1(toEngine(handle)->ctx, i);
}

// Raw UTF-8 bytes: NewStringUTF expects modified UTF-8 and breaks on 4-byte
// characters.
extern "C" JNIEXPORT jbyteArray JNICALL
Java_app_glose_whisper_WhisperJni_segmentText(JNIEnv *env, jobject,
                                              jlong handle, jint i) {
  const char *text = whisper_full_get_segment_text(toEngine(handle)->ctx, i);
  jsize length = static_cast<jsize>(std::char_traits<char>::length(text));
  jbyteArray bytes = env->NewByteArray(length);
  if (bytes == nullptr)
    return nullptr;
  env->SetByteArrayRegion(bytes, 0, length,
                          reinterpret_cast<const jbyte *>(text));
  return bytes;
}

extern "C" JNIEXPORT void JNICALL
Java_app_glose_whisper_WhisperJni_abort(JNIEnv *, jobject, jlong handle) {
  toEngine(handle)->abort.store(true);
}

extern "C" JNIEXPORT void JNICALL
Java_app_glose_whisper_WhisperJni_resetAbort(JNIEnv *, jobject, jlong handle) {
  toEngine(handle)->abort.store(false);
}

extern "C" JNIEXPORT void JNICALL
Java_app_glose_whisper_WhisperJni_free(JNIEnv *, jobject, jlong handle) {
  Engine *engine = toEngine(handle);
  whisper_free(engine->ctx);
  delete engine;
}
