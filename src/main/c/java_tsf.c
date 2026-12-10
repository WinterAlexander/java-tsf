#include <jni.h>
#include <stdint.h>
#include <stdlib.h>

#define TSF_IMPLEMENTATION
#include "tsf.h"

JNIEXPORT jlong JNICALL
Java_com_winteralexander_java_tsf_TinySoundFont_nativeCreate(
		JNIEnv* env, jclass clazz, jbyteArray data, jint sampleRate, jint outputMode) {
	(void)clazz;

	jsize size = (*env)->GetArrayLength(env, data);
	jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL);
	if(bytes == NULL)
		return 0;

	tsf* soundFont = tsf_load_memory(bytes, size);
	(*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);

	if(soundFont == NULL)
		return 0;

	tsf_set_output(soundFont,
			outputMode == 1 ? TSF_STEREO_INTERLEAVED : TSF_MONO,
			sampleRate,
			0.0f);
	tsf_set_max_voices(soundFont, 64);
	return (jlong)(intptr_t)soundFont;
}

JNIEXPORT void JNICALL
Java_com_winteralexander_java_tsf_TinySoundFont_nativeDispose(
		JNIEnv* env, jclass clazz, jlong handle) {
	(void)env;
	(void)clazz;
	tsf_close((tsf*)(intptr_t)handle);
}

JNIEXPORT void JNICALL
Java_com_winteralexander_java_tsf_TinySoundFont_nativeSetPreset(
		JNIEnv* env, jclass clazz, jlong handle, jint channel, jint preset, jboolean drums) {
	(void)env;
	(void)clazz;
	tsf_channel_set_presetnumber((tsf*)(intptr_t)handle, channel, preset, drums ? 1 : 0);
}

JNIEXPORT void JNICALL
Java_com_winteralexander_java_tsf_TinySoundFont_nativeSetPan(
		JNIEnv* env, jclass clazz, jlong handle, jint channel, jfloat pan) {
	(void)env;
	(void)clazz;
	tsf_channel_set_pan((tsf*)(intptr_t)handle, channel, pan);
}

JNIEXPORT void JNICALL
Java_com_winteralexander_java_tsf_TinySoundFont_nativeNoteOn(
		JNIEnv* env, jclass clazz, jlong handle, jint channel, jint key, jfloat velocity) {
	(void)env;
	(void)clazz;
	tsf_channel_note_on((tsf*)(intptr_t)handle, channel, key, velocity);
}

JNIEXPORT void JNICALL
Java_com_winteralexander_java_tsf_TinySoundFont_nativeNoteOff(
		JNIEnv* env, jclass clazz, jlong handle, jint channel, jint key) {
	(void)env;
	(void)clazz;
	tsf_channel_note_off((tsf*)(intptr_t)handle, channel, key);
}

JNIEXPORT void JNICALL
Java_com_winteralexander_java_tsf_TinySoundFont_nativeAllNotesOff(
		JNIEnv* env, jclass clazz, jlong handle) {
	(void)env;
	(void)clazz;
	tsf_note_off_all((tsf*)(intptr_t)handle);
}

JNIEXPORT void JNICALL
Java_com_winteralexander_java_tsf_TinySoundFont_nativeRender(
		JNIEnv* env, jclass clazz, jlong handle, jshortArray output, jint frames) {
	(void)clazz;

	jshort* samples = (*env)->GetShortArrayElements(env, output, NULL);
	if(samples == NULL)
		return;

	tsf_render_short((tsf*)(intptr_t)handle, samples, frames, 0);
	(*env)->ReleaseShortArrayElements(env, output, samples, 0);
}