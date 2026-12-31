#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>

#include "tinyasr.h"

static char g_err[512];

static int append(char **buf, size_t *len, size_t *cap, const char *s) {
    size_t n = strlen(s);
    if (*len + n + 1 > *cap) {
        size_t next = (*cap == 0 ? 256 : *cap);
        while (*len + n + 1 > next) next *= 2;
        char *grown = (char *)realloc(*buf, next);
        if (grown == NULL) return 0;
        *buf = grown;
        *cap = next;
    }
    memcpy(*buf + *len, s, n);
    *len += n;
    (*buf)[*len] = 0;
    return 1;
}

JNIEXPORT jlong JNICALL
Java_app_ridevox_assistant_voice_TinyAsrNative_nativeLoad(
    JNIEnv *env, jclass clazz, jstring asr_path, jstring vad_path) {
    (void)clazz;
    const char *asr = (*env)->GetStringUTFChars(env, asr_path, NULL);
    const char *vad = (*env)->GetStringUTFChars(env, vad_path, NULL);
    g_err[0] = 0;
    tinyasr_models *m = tinyasr_load_file(asr, vad, g_err, sizeof g_err);
    (*env)->ReleaseStringUTFChars(env, asr_path, asr);
    (*env)->ReleaseStringUTFChars(env, vad_path, vad);
    if (m != NULL) {
        tinyasr_set_threads(m, 2);
    }
    return (jlong)(intptr_t)m;
}

JNIEXPORT jstring JNICALL
Java_app_ridevox_assistant_voice_TinyAsrNative_nativeLastError(JNIEnv *env, jclass clazz) {
    (void)clazz;
    return (*env)->NewStringUTF(env, g_err[0] ? g_err : "TinyASR load failed.");
}

JNIEXPORT void JNICALL
Java_app_ridevox_assistant_voice_TinyAsrNative_nativeFree(JNIEnv *env, jclass clazz, jlong handle) {
    (void)env;
    (void)clazz;
    tinyasr_free((tinyasr_models *)(intptr_t)handle);
}

/* Returns a JSON array of word-array pieces from the full-context file pass. */
JNIEXPORT jstring JNICALL
Java_app_ridevox_assistant_voice_TinyAsrNative_nativeTranscribe(
    JNIEnv *env, jclass clazz, jlong handle, jfloatArray pcm, jstring lang) {
    (void)clazz;
    tinyasr_models *m = (tinyasr_models *)(intptr_t)handle;
    if (m == NULL) {
        snprintf(g_err, sizeof g_err, "TinyASR model is not loaded.");
        return NULL;
    }
    const char *lang_c = (*env)->GetStringUTFChars(env, lang, NULL);
    g_err[0] = 0;
    tinyasr_file *f = tinyasr_file_new(m, lang_c, 4, g_err, sizeof g_err);
    (*env)->ReleaseStringUTFChars(env, lang, lang_c);
    if (f == NULL) {
        return NULL;
    }

    char *out = NULL;
    size_t len = 0, cap = 0;
    if (!append(&out, &len, &cap, "[")) {
        tinyasr_file_free(f);
        return NULL;
    }
    int first = 1;
    jsize n = (*env)->GetArrayLength(env, pcm);
    jfloat *samples = (*env)->GetFloatArrayElements(env, pcm, NULL);
    const jsize chunk = 1600;
    for (jsize off = 0; off < n; off += chunk) {
        jsize take = n - off;
        if (take > chunk) take = chunk;
        tinyasr_file_push(f, samples + off, (size_t)take);
        const char *piece;
        while ((piece = tinyasr_file_next(f)) != NULL) {
            if (!first && !append(&out, &len, &cap, ",")) goto fail;
            if (!append(&out, &len, &cap, piece)) goto fail;
            first = 0;
        }
    }
    (*env)->ReleaseFloatArrayElements(env, pcm, samples, JNI_ABORT);
    tinyasr_file_finish(f);
    const char *piece;
    while ((piece = tinyasr_file_next(f)) != NULL) {
        if (!first && !append(&out, &len, &cap, ",")) goto fail_nofloat;
        if (!append(&out, &len, &cap, piece)) goto fail_nofloat;
        first = 0;
    }
    if (!append(&out, &len, &cap, "]")) goto fail_nofloat;
    tinyasr_file_free(f);
    jstring result = (*env)->NewStringUTF(env, out);
    free(out);
    return result;

fail:
    (*env)->ReleaseFloatArrayElements(env, pcm, samples, JNI_ABORT);
fail_nofloat:
    tinyasr_file_free(f);
    free(out);
    snprintf(g_err, sizeof g_err, "TinyASR ran out of memory.");
    return NULL;
}
