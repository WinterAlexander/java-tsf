package com.winteralexander.java.tsf;

import java.util.Objects;

/**
 * Thin JNI wrapper around TinySoundFont.
 * <p>
 * Instances are not thread safe. The native library is loaded on first use and
 * the same library is shared by all instances.
 * <p>
 * The wrapper renders 16-bit samples at the sample rate given to
 * {@link #load(byte[], int, boolean)}. The maximum number of voices is 64.
 */
public final class TinySoundFont implements AutoCloseable {
	static {
		TsfNativeLoader.load();
	}

	private final long handle;
	private final int channels;
	private boolean closed = false;

	private TinySoundFont(long handle, int channels) {
		this.handle = handle;
		this.channels = channels;
	}

	/**
	 * Loads a soundbank and creates a TinySoundFont instance
	 *
	 * @param soundbankData soundbank file contents
	 * @param sampleRate output sample rate in hertz
	 * @param stereo true for stereo playback, otherwise false
	 * @return the loaded soundfont
	 * @throws IllegalArgumentException if the soundbank cannot be loaded or the
	 * sample rate is invalid
	 */
	public static TinySoundFont load(byte[] soundbankData, int sampleRate, boolean stereo) {
		Objects.requireNonNull(soundbankData, "soundbankData");

		if(sampleRate < 1)
			throw new IllegalArgumentException("Invalid sample rate: " + sampleRate);

		int outputModeCode = stereo ? 1 : 0;
		long handle = nativeCreate(soundbankData, sampleRate, outputModeCode);
		if(handle == 0L)
			throw new IllegalArgumentException("Could not load soundbank");

		return new TinySoundFont(handle, stereo ? 2 : 1);
	}

	/**
	 * Selects the preset (MIDI instrument) of a channel
	 *
	 * @param channel channel index
	 * @param preset MIDI preset number
	 * @param drums whether the channel uses the drum kit
	 */
	public void setPreset(int channel, int preset, boolean drums) {
		ensureOpen();
		nativeSetPreset(handle, channel, preset, drums);
	}

	public void setPan(int channel, float pan) {
		ensureOpen();

		if(pan < 0f || pan > 1f)
			throw new IllegalArgumentException("Invalid pan: " + pan);

		nativeSetPan(handle, channel, pan);
	}

	public int getChannels() {
		return channels;
	}

	/**
	 * Starts a note on a channel
	 *
	 * @param channel channel index
	 * @param key MIDI note number
	 * @param velocity velocity in [0, 1]
	 */
	public void noteOn(int channel, int key, float velocity) {
		ensureOpen();
		nativeNoteOn(handle, channel, key, velocity);
	}

	/**
	 * Stops a note on a channel
	 *
	 * @param channel channel index
	 * @param key MIDI note number
	 */
	public void noteOff(int channel, int key) {
		ensureOpen();
		nativeNoteOff(handle, channel, key);
	}

	/**
	 * Stops all notes
	 */
	public void allNotesOff() {
		ensureOpen();
		nativeAllNotesOff(handle);
	}

	public void render(short[] buffer, int frames) {
		ensureOpen();
		Objects.requireNonNull(buffer, "buffer");

		if(frames < 0 || (long)frames * channels > buffer.length)
			throw new IllegalArgumentException("Invalid frame count " + frames
					+ " for " + channels + "-channel buffer of " + buffer.length);

		nativeRender(handle, buffer, frames);
	}

	public void render(short[] buffer) {
		render(buffer, buffer.length / channels);
	}

	@Override
	public void close() {
		if(closed)
			return;

		closed = true;
		nativeDispose(handle);
	}

	public boolean isClosed() {
		return closed;
	}

	private void ensureOpen() {
		if(closed)
			throw new IllegalStateException("TinySoundFont is closed");
	}

	private static native long nativeCreate(byte[] data, int sampleRate, int outputMode);

	private static native void nativeDispose(long handle);

	private static native void nativeSetPreset(long handle, int channel, int preset, boolean drums);

	private static native void nativeSetPan(long handle, int channel, float pan);

	private static native void nativeNoteOn(long handle, int channel, int key, float velocity);

	private static native void nativeNoteOff(long handle, int channel, int key);

	private static native void nativeAllNotesOff(long handle);

	private static native void nativeRender(long handle, short[] buffer, int frames);
}