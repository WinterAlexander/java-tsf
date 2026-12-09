package com.winteralexander.tsf;

import java.util.Objects;

/**
 * Thin JNI wrapper around TinySoundFont.
 * <p>
 * Instances are not thread safe. The native library is loaded on first use and
 * the same library is shared by all instances.
 * <p>
 * The wrapper renders mono 16-bit samples at the sample rate given to
 * {@link #load(byte[], int)}. The maximum number of voices is 64.
 *
 * @author Alexander Winter
 */
public final class TinySoundFont implements AutoCloseable {
	public static final int DEFAULT_SAMPLE_RATE = 44100;

	static {
		TsfNativeLoader.load();
	}

	private final long handle;
	private boolean closed = false;

	private TinySoundFont(long handle) {
		this.handle = handle;
	}

	/**
	 * Loads a soundbank and creates a TinySoundFont instance.
	 *
	 * @param soundbankData soundbank file contents
	 * @param sampleRate output sample rate in Hz
	 * @return the loaded soundfont
	 * @throws IllegalArgumentException if the soundbank cannot be loaded or the
	 * sample rate is invalid
	 */
	public static TinySoundFont load(byte[] soundbankData, int sampleRate) {
		Objects.requireNonNull(soundbankData, "soundbankData");

		if(sampleRate < 1)
			throw new IllegalArgumentException("Invalid sample rate: " + sampleRate);

		long handle = nativeCreate(soundbankData, sampleRate);
		if(handle == 0L)
			throw new IllegalArgumentException("Could not load soundbank");

		return new TinySoundFont(handle);
	}

	/**
	 * Loads a soundbank at {@link #DEFAULT_SAMPLE_RATE}.
	 *
	 * @param soundbankData soundbank file contents
	 * @return the loaded soundfont
	 */
	public static TinySoundFont load(byte[] soundbankData) {
		return load(soundbankData, DEFAULT_SAMPLE_RATE);
	}

	/**
	 * Selects the preset of a channel.
	 *
	 * @param channel channel index
	 * @param preset MIDI preset number
	 * @param drums whether the channel uses the drum kit
	 */
	public void setPreset(int channel, int preset, boolean drums) {
		checkOpen();
		nativeSetPreset(handle, channel, preset, drums);
	}

	/**
	 * Starts a note on a channel.
	 *
	 * @param channel channel index
	 * @param key MIDI note number
	 * @param velocity velocity in [0, 1]
	 */
	public void noteOn(int channel, int key, float velocity) {
		checkOpen();
		nativeNoteOn(handle, channel, key, velocity);
	}

	/**
	 * Stops a note on a channel.
	 *
	 * @param channel channel index
	 * @param key MIDI note number
	 */
	public void noteOff(int channel, int key) {
		checkOpen();
		nativeNoteOff(handle, channel, key);
	}

	/**
	 * Stops all notes.
	 */
	public void allNotesOff() {
		checkOpen();
		nativeAllNotesOff(handle);
	}

	/**
	 * Renders mono 16-bit samples.
	 *
	 * @param buffer destination buffer
	 * @param frames number of frames to render, at most {@code buffer.length}
	 */
	public void render(short[] buffer, int frames) {
		checkOpen();
		Objects.requireNonNull(buffer, "buffer");

		if(frames < 0 || frames > buffer.length)
			throw new IllegalArgumentException(
					"Invalid frame count " + frames + " for buffer of " + buffer.length);

		nativeRender(handle, buffer, frames);
	}

	/**
	 * Renders mono 16-bit samples into the whole buffer.
	 *
	 * @param buffer destination buffer
	 */
	public void render(short[] buffer) {
		render(buffer, buffer.length);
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

	private void checkOpen() {
		if(closed)
			throw new IllegalStateException("TinySoundFont is closed");
	}

	private static native long nativeCreate(byte[] data, int sampleRate);

	private static native void nativeDispose(long handle);

	private static native void nativeSetPreset(long handle, int channel, int preset, boolean drums);

	private static native void nativeNoteOn(long handle, int channel, int key, float velocity);

	private static native void nativeNoteOff(long handle, int channel, int key);

	private static native void nativeAllNotesOff(long handle);

	private static native void nativeRender(long handle, short[] buffer, int frames);
}