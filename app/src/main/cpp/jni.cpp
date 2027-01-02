#include <jni.h>

#include <string>

#include "core.hpp"

#define FN(ret, fn) extern "C" JNIEXPORT ret JNICALL Java_com_plus_client_Core_##fn

FN(jint, count)(JNIEnv*, jobject) { return plus::count(); }
FN(jstring, name)(JNIEnv* env, jobject, jint i) { return env->NewStringUTF(plus::name(i)); }
FN(jstring, category)(JNIEnv* env, jobject, jint i) { return env->NewStringUTF(plus::category(i)); }
FN(jboolean, isHud)(JNIEnv*, jobject, jint i) { return plus::isHud(i); }
FN(jboolean, isWorking)(JNIEnv*, jobject, jint i) { return plus::isWorking(i); }
FN(jint, get)(JNIEnv*, jobject, jint i, jint field) { return plus::get(i, field); }
FN(void, set)(JNIEnv*, jobject, jint i, jint field, jint value) { plus::set(i, field, value); }
FN(void, allOff)(JNIEnv*, jobject) { plus::allOff(); }
FN(void, resetHud)(JNIEnv*, jobject) { plus::resetHud(); }
FN(jstring, hudText)(JNIEnv* env, jobject, jint i, jint h, jint m, jint battery) {
    return env->NewStringUTF(plus::hudText(i, h, m, battery).c_str());
}
FN(jstring, save)(JNIEnv* env, jobject) { return env->NewStringUTF(plus::save().c_str()); }
FN(void, load)(JNIEnv* env, jobject, jstring data) {
    const char* chars = env->GetStringUTFChars(data, nullptr);
    if (!chars) return;
    plus::load(chars);
    env->ReleaseStringUTFChars(data, chars);
}
