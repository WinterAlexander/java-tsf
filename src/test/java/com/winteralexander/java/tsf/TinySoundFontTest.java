package com.winteralexander.java.tsf;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link TinySoundFont}
 */
public class TinySoundFontTest {
	private static final int TEST_SAMPLE_RATE = 44_100;

	@Test
	public void rendersAudio() throws IOException {
		byte[] soundbank = readResource("/test.sf2");

		try(TinySoundFont soundFont = TinySoundFont.load(soundbank, TEST_SAMPLE_RATE, false)) {
			soundFont.setPreset(0, 0, false);
			soundFont.noteOn(0, 69, 1.0f);

			short[] buffer = new short[8_192];
			soundFont.render(buffer);

			boolean nonZero = false;
			for(short sample : buffer)
				if(sample != 0) {
					nonZero = true;
					break;
				}

			assertTrue("The rendered buffer is silent", nonZero);
		}
	}

	@Test
	public void rendersStereoAudio() throws IOException {
		byte[] soundbank = readResource("/test.sf2");

		try(TinySoundFont soundFont = TinySoundFont.load(soundbank, TEST_SAMPLE_RATE, true)) {
			assertEquals(2, soundFont.getChannels());
			soundFont.setPreset(0, 0, false);
			soundFont.setPan(0, 0.25f);
			soundFont.noteOn(0, 69, 1.0f);

			short[] buffer = new short[8_192];
			soundFont.render(buffer);

			boolean nonZero = false;
			for(short sample : buffer)
				if(sample != 0) {
					nonZero = true;
					break;
				}

			assertTrue("The rendered stereo buffer is silent", nonZero);
		}
	}

	@Test
	public void closeIsIdempotent() throws IOException {
		byte[] soundbank = readResource("/test.sf2");
		TinySoundFont soundFont = TinySoundFont.load(soundbank, TEST_SAMPLE_RATE, true);

		soundFont.close();
		soundFont.close();

		assertTrue(soundFont.isClosed());
	}

	@Test(expected = IllegalStateException.class)
	public void renderingAfterCloseFails() throws IOException {
		byte[] soundbank = readResource("/test.sf2");
		TinySoundFont soundFont = TinySoundFont.load(soundbank, TEST_SAMPLE_RATE, true);
		soundFont.close();

		soundFont.render(new short[16]);
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsInvalidFrameCount() throws IOException {
		byte[] soundbank = readResource("/test.sf2");

		try(TinySoundFont soundFont = TinySoundFont.load(soundbank, TEST_SAMPLE_RATE, true)) {
			soundFont.render(new short[16], 17);
		}
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsInvalidSampleRate() throws IOException {
		byte[] soundbank = readResource("/test.sf2");

		TinySoundFont.load(soundbank, 0, true);
	}

	private static byte[] readResource(String path) throws IOException {
		try(InputStream in = TinySoundFontTest.class.getResourceAsStream(path)) {
			if(in == null)
				throw new IOException("Missing test resource: " + path);

			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[8_192];
			int read;
			while((read = in.read(buffer)) != -1)
				out.write(buffer, 0, read);
			return out.toByteArray();
		}
	}
}