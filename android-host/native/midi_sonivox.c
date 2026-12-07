/*
 * Copyright 2026 J2MEX contributors.
 * Sonivox core files and eas_host.c retain their upstream Apache-2.0 notices.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
#include <jni.h>
#include <limits.h>
#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "sonivox/host_src/eas.h"

extern void JL_EAS_Realtime(int active);
extern int JL_EAS_RealtimeAllocations(void);

typedef struct {
    FILE *file;
    int length;
    EAS_FILE locator;
} J2mexFile;

typedef struct {
    EAS_DATA_HANDLE eas;
    J2mexFile source;
    int loaded;
} J2mexBank;

typedef struct {
    EAS_DATA_HANDLE eas;
    EAS_HANDLE media;
    EAS_HANDLE midi;
    J2mexFile source;
} J2mexPlayer;

static int file_size(void *handle) {
    J2mexFile *source = (J2mexFile *)handle;
    return source == NULL ? -1 : source->length;
}

static int file_read_at(void *handle, void *buffer, int offset, int count) {
    J2mexFile *source = (J2mexFile *)handle;
    size_t available;
    size_t wanted;
    size_t read;
    if (source == NULL || source->file == NULL || offset < 0 || count < 0
            || offset > source->length || fseek(source->file, offset, SEEK_SET) != 0) {
        return -1;
    }
    available = (size_t)(source->length - offset);
    wanted = (size_t)count < available ? (size_t)count : available;
    read = fread(buffer, 1, wanted, source->file);
    if (read != wanted && ferror(source->file)) return -1;
    return (int)read;
}

static int open_file(J2mexFile *source, const char *path) {
    long length;
    memset(source, 0, sizeof(*source));
    source->file = fopen(path, "rb");
    if (source->file == NULL) return 0;
    if (fseek(source->file, 0, SEEK_END) != 0) goto fail;
    length = ftell(source->file);
    if (length < 0 || length > INT_MAX || fseek(source->file, 0, SEEK_SET) != 0)
        goto fail;
    source->length = (int)length;
    source->locator.handle = source;
    source->locator.readAt = file_read_at;
    source->locator.size = file_size;
    return 1;
fail:
    fclose(source->file);
    memset(source, 0, sizeof(*source));
    return 0;
}

static void close_file(J2mexFile *source) {
    if (source != NULL && source->file != NULL) fclose(source->file);
    if (source != NULL) memset(source, 0, sizeof(*source));
}

static void throw_error(JNIEnv *env, const char *operation, EAS_RESULT result) {
    char message[160];
    jclass exceptionClass;
    if ((*env)->ExceptionCheck(env)) return;
    snprintf(message, sizeof(message), "%s failed (Sonivox error %ld)",
            operation, (long)result);
    exceptionClass = (*env)->FindClass(env, "java/lang/IllegalStateException");
    if (exceptionClass != NULL) {
        (*env)->ThrowNew(env, exceptionClass, message);
        (*env)->DeleteLocalRef(env, exceptionClass);
    }
}

static void throw_io(JNIEnv *env, const char *operation) {
    jclass exceptionClass;
    if ((*env)->ExceptionCheck(env)) return;
    exceptionClass = (*env)->FindClass(env, "java/io/IOException");
    if (exceptionClass != NULL) {
        (*env)->ThrowNew(env, exceptionClass, operation);
        (*env)->DeleteLocalRef(env, exceptionClass);
    }
}

static const char *get_string(JNIEnv *env, jstring value, const char *operation) {
    const char *path;
    if (value == NULL) {
        throw_io(env, operation);
        return NULL;
    }
    path = (*env)->GetStringUTFChars(env, value, NULL);
    if (path == NULL && !(*env)->ExceptionCheck(env)) throw_io(env, operation);
    return path;
}

static J2mexBank *bank_from(jlong handle) {
    return (J2mexBank *)(intptr_t)handle;
}

static J2mexPlayer *player_from(jlong handle) {
    return (J2mexPlayer *)(intptr_t)handle;
}

JNIEXPORT jlong JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeCreateBank(
        JNIEnv *env, jclass type, jstring pathValue) {
    J2mexBank *bank = (J2mexBank *)calloc(1, sizeof(*bank));
    EAS_RESULT result;
    (void)type;
    if (bank == NULL) {
        throw_io(env, "Cannot allocate a MIDI soundbank");
        return 0;
    }
    result = EAS_Init(&bank->eas);
    if (result != EAS_SUCCESS) {
        throw_error(env, "Initialize Sonivox soundbank", result);
        free(bank);
        return 0;
    }
    result = EAS_SetHeaderSearchFlag(bank->eas, EAS_FALSE);
    if (result != EAS_SUCCESS) {
        throw_error(env, "Configure Sonivox soundbank", result);
        EAS_Shutdown(bank->eas);
        free(bank);
        return 0;
    }
    if (pathValue != NULL) {
        const char *path = get_string(env, pathValue, "Missing SoundFont path");
        if (path == NULL) {
            EAS_Shutdown(bank->eas);
            free(bank);
            return 0;
        }
        if (!open_file(&bank->source, path)) {
            (*env)->ReleaseStringUTFChars(env, pathValue, path);
            throw_io(env, "Cannot open the selected MIDI soundbank");
            EAS_Shutdown(bank->eas);
            free(bank);
            return 0;
        }
        (*env)->ReleaseStringUTFChars(env, pathValue, path);
        result = EAS_LoadDLSCollection(bank->eas, NULL, &bank->source.locator);
        if (result != EAS_SUCCESS) {
            throw_error(env, "Load selected MIDI soundbank", result);
            close_file(&bank->source);
            EAS_Shutdown(bank->eas);
            free(bank);
            return 0;
        }
        bank->loaded = 1;
    }
    return (jlong)(intptr_t)bank;
}

JNIEXPORT void JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeDestroyBank(
        JNIEnv *env, jclass type, jlong handle) {
    J2mexBank *bank = bank_from(handle);
    (void)env;
    (void)type;
    if (bank == NULL) return;
    close_file(&bank->source);
    if (bank->eas != NULL) EAS_Shutdown(bank->eas);
    free(bank);
}

JNIEXPORT jlong JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeCreatePlayer(
        JNIEnv *env, jclass type, jlong bankHandle) {
    J2mexBank *bank = bank_from(bankHandle);
    J2mexPlayer *player = (J2mexPlayer *)calloc(1, sizeof(*player));
    EAS_RESULT result;
    (void)type;
    if (bank == NULL || player == NULL) {
        free(player);
        throw_io(env, "MIDI soundbank is not available");
        return 0;
    }
    result = EAS_Init(&player->eas);
    if (result != EAS_SUCCESS) {
        throw_error(env, "Initialize Sonivox player", result);
        free(player);
        return 0;
    }
    result = EAS_SetHeaderSearchFlag(player->eas, EAS_FALSE);
    if (result == EAS_SUCCESS && bank->loaded)
        result = EAS_ShareDLSCollection(player->eas, bank->eas);
    if (result == EAS_SUCCESS)
        result = EAS_SetVolume(player->eas, NULL, EAS_REF_VOLUME);
    if (result != EAS_SUCCESS) {
        throw_error(env, "Configure Sonivox player", result);
        EAS_Shutdown(player->eas);
        free(player);
        return 0;
    }
    return (jlong)(intptr_t)player;
}

JNIEXPORT jlong JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeOpenFile(
        JNIEnv *env, jclass type, jlong handle, jstring pathValue) {
    J2mexPlayer *player = player_from(handle);
    const char *path;
    EAS_RESULT result;
    EAS_I32 duration = -1;
    (void)type;
    if (player == NULL || player->eas == NULL || player->media != NULL) {
        throw_io(env, "Sonivox player is not ready for a MIDI file");
        return -1;
    }
    path = get_string(env, pathValue, "Missing MIDI file path");
    if (path == NULL) return -1;
    if (!open_file(&player->source, path)) {
        (*env)->ReleaseStringUTFChars(env, pathValue, path);
        throw_io(env, "Cannot open MIDI file");
        return -1;
    }
    (*env)->ReleaseStringUTFChars(env, pathValue, path);
    result = EAS_OpenFile(player->eas, &player->source.locator, &player->media);
    if (result == EAS_SUCCESS) result = EAS_Prepare(player->eas, player->media);
    if (result == EAS_SUCCESS) result = EAS_ParseMetaData(player->eas, player->media, &duration);
    if (result == EAS_SUCCESS)
        result = EAS_OpenMIDIStream(player->eas, &player->midi, player->media);
    if (result != EAS_SUCCESS) {
        throw_error(env, "Prepare MIDI file", result);
        if (player->midi != NULL) {
            EAS_CloseMIDIStream(player->eas, player->midi);
            player->midi = NULL;
        }
        if (player->media != NULL) {
            EAS_CloseFile(player->eas, player->media);
            player->media = NULL;
        }
        close_file(&player->source);
        return -1;
    }
    return duration < 0 ? -1 : (jlong)duration * 1000L;
}

JNIEXPORT void JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeOpenMidiStream(
        JNIEnv *env, jclass type, jlong handle) {
    J2mexPlayer *player = player_from(handle);
    EAS_RESULT result;
    (void)type;
    if (player == NULL || player->eas == NULL) {
        throw_io(env, "Sonivox player is not available");
        return;
    }
    if (player->midi != NULL) return;
    result = EAS_OpenMIDIStream(player->eas, &player->midi, player->media);
    if (result != EAS_SUCCESS) throw_error(env, "Open interactive MIDI stream", result);
}

JNIEXPORT void JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeMidiEvent(
        JNIEnv *env, jclass type, jlong handle, jint status, jint data1, jint data2) {
    J2mexPlayer *player = player_from(handle);
    EAS_U8 bytes[3];
    EAS_I32 length;
    EAS_RESULT result;
    (void)type;
    if (player == NULL || player->eas == NULL) {
        throw_io(env, "Sonivox player is not available");
        return;
    }
    if (player->midi == NULL) {
        result = EAS_OpenMIDIStream(player->eas, &player->midi, player->media);
        if (result != EAS_SUCCESS) {
            throw_error(env, "Open interactive MIDI stream", result);
            return;
        }
    }
    bytes[0] = (EAS_U8)(status & 0xff);
    bytes[1] = (EAS_U8)(data1 & 0x7f);
    bytes[2] = (EAS_U8)(data2 & 0x7f);
    length = ((bytes[0] & 0xf0) == 0xc0 || (bytes[0] & 0xf0) == 0xd0) ? 2 : 3;
    result = EAS_WriteMIDIStream(player->eas, player->midi, bytes, length);
    if (result != EAS_SUCCESS) throw_error(env, "Queue MIDI event", result);
}

JNIEXPORT jint JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeRender(
        JNIEnv *env, jclass type, jlong handle, jshortArray output) {
    J2mexPlayer *player = player_from(handle);
    EAS_PCM samples[512];
    EAS_I32 generated = 0;
    EAS_RESULT result;
    (void)type;
    if (player == NULL || player->eas == NULL || output == NULL
            || (*env)->GetArrayLength(env, output) < 512) {
        throw_io(env, "Invalid Sonivox render buffer");
        return -1;
    }
    JL_EAS_Realtime(1);
    result = EAS_Render(player->eas, samples, 256, &generated);
    int realtimeAllocations = JL_EAS_RealtimeAllocations();
    JL_EAS_Realtime(0);
    if (realtimeAllocations != 0) {
        throw_io(env, "Sonivox attempted to allocate memory on the audio thread");
        return -1;
    }
    if (result != EAS_SUCCESS || generated != 256) {
        throw_error(env, "Render MIDI audio",
                result == EAS_SUCCESS ? EAS_BUFFER_SIZE_MISMATCH : result);
        return -1;
    }
    (*env)->SetShortArrayRegion(env, output, 0, 512, (const jshort *)samples);
    return (*env)->ExceptionCheck(env) ? -1 : generated;
}

JNIEXPORT jlong JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativePosition(
        JNIEnv *env, jclass type, jlong handle) {
    J2mexPlayer *player = player_from(handle);
    EAS_I32 milliseconds = 0;
    (void)type;
    if (player == NULL || player->eas == NULL || player->media == NULL) return 0;
    if (EAS_GetLocation(player->eas, player->media, &milliseconds) != EAS_SUCCESS)
        return 0;
    return (jlong)milliseconds * 1000L;
}

JNIEXPORT jlong JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeSeek(
        JNIEnv *env, jclass type, jlong handle, jlong microseconds) {
    J2mexPlayer *player = player_from(handle);
    EAS_I32 requested;
    EAS_I32 actual = 0;
    EAS_RESULT result;
    (void)type;
    if (player == NULL || player->media == NULL) return 0;
    if (microseconds < 0) microseconds = 0;
    if (microseconds / 1000L > INT_MAX) microseconds = (jlong)INT_MAX * 1000L;
    requested = (EAS_I32)(microseconds / 1000L);
    result = EAS_Locate(player->eas, player->media, requested, EAS_FALSE);
    if (result == EAS_SUCCESS) result = EAS_GetLocation(player->eas, player->media, &actual);
    if (result != EAS_SUCCESS) {
        throw_error(env, "Seek MIDI file", result);
        return -1;
    }
    return (jlong)actual * 1000L;
}

JNIEXPORT void JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeSetRepeat(
        JNIEnv *env, jclass type, jlong handle, jint repeats) {
    J2mexPlayer *player = player_from(handle);
    EAS_RESULT result;
    (void)type;
    if (player == NULL || player->media == NULL) return;
    result = EAS_SetRepeat(player->eas, player->media, repeats);
    if (result != EAS_SUCCESS) throw_error(env, "Set MIDI repeat", result);
}

JNIEXPORT void JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeSetVolume(
        JNIEnv *env, jclass type, jlong handle, jint volume) {
    J2mexPlayer *player = player_from(handle);
    EAS_HANDLE stream;
    EAS_RESULT result;
    EAS_I32 easVolume;
    (void)type;
    if (player == NULL || player->eas == NULL) return;
    if (volume < 0) volume = 0;
    if (volume > 100) volume = 100;
    stream = player->media != NULL ? player->media : player->midi;
    /*
     * MMAPI VolumeControl is a linear 0..100 level. Sonivox instead accepts
     * decibels in 1 dB steps, with EAS_REF_VOLUME (100) equal to 0 dB.
     * Passing the percentage directly made level 40 mean -60 dB and nearly
     * silenced games that set their own player volume.
     */
    if (volume == 0) {
        easVolume = 0;
    } else {
        easVolume = (EAS_I32)lround((double)EAS_REF_VOLUME
                + 20.0 * log10((double)volume / 100.0));
        if (easVolume < 0) easVolume = 0;
        if (easVolume > EAS_REF_VOLUME) easVolume = EAS_REF_VOLUME;
    }
    result = EAS_SetVolume(player->eas, stream, easVolume);
    if (result != EAS_SUCCESS) throw_error(env, "Set MIDI volume", result);
}

JNIEXPORT jboolean JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeIsFinished(
        JNIEnv *env, jclass type, jlong handle) {
    J2mexPlayer *player = player_from(handle);
    EAS_STATE state;
    (void)env;
    (void)type;
    if (player == NULL || player->eas == NULL || player->media == NULL) return JNI_FALSE;
    if (EAS_State(player->eas, player->media, &state) != EAS_SUCCESS) return JNI_FALSE;
    return state == EAS_STATE_STOPPED ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_org_recompile_freej2me_lite_audio_SonivoxBindings_nativeClosePlayer(
        JNIEnv *env, jclass type, jlong handle) {
    J2mexPlayer *player = player_from(handle);
    (void)env;
    (void)type;
    if (player == NULL) return;
    if (player->midi != NULL) EAS_CloseMIDIStream(player->eas, player->midi);
    if (player->media != NULL) EAS_CloseFile(player->eas, player->media);
    close_file(&player->source);
    if (player->eas != NULL) EAS_Shutdown(player->eas);
    free(player);
}
