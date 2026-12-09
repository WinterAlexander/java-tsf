package com.winteralexander.tsf;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Tests the TinySoundFont wrapper and the bundled native library.
 *
 * @author Alexander Winter
 */
public class TinySoundFontTest {
	@Test
	public void rendersAudio() throws IOException {
		byte[] soundbank = readResource("/test.sf2");

		try(TinySoundFont soundFont = TinySoundFont.load(soundbank, 44100)) {
			soundFont.setPreset(0, 0, false);
			soundFont.noteOn(0, 69, 1.0f);

			short[] buffer = new short[8192];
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
	public void closeIsIdempotent() throws IOException {
		byte[] soundbank = readResource("/test.sf2");
		TinySoundFont soundFont = TinySoundFont.load(soundbank);

		soundFont.close();
		soundFont.close();

		assertTrue(soundFont.isClosed());
	}

	@Test
	public void renderingAfterCloseFails() throws IOException {
		byte[] soundbank = readResource("/test.sf2");
		TinySoundFont soundFont = TinySoundFont.load(soundbank);
		soundFont.close();

		try {
			soundFont.render(new short[16]);
			fail("Expected IllegalStateException");
		} catch(IllegalStateException ignored) {
			// Expected
		}
	}

	@Test
	public void rejectsInvalidFrameCount() throws IOException {
		byte[] soundbank = readResource("/test.sf2");

		try(TinySoundFont soundFont = TinySoundFont.load(soundbank)) {
			try {
				soundFont.render(new short[16], 17);
				fail("Expected IllegalArgumentException");
			} catch(IllegalArgumentException ignored) {
				// Expected
			}
		}
	}

	@Test
	public void rejectsInvalidSampleRate() throws IOException {
		byte[] soundbank = readResource("/test.sf2");

		try {
			TinySoundFont.load(soundbank, 0);
			fail("Expected IllegalArgumentException");
		} catch(IllegalArgumentException ignored) {
			// Expected
		}
	}

	@Test
	public void defaultSampleRateIs44100() {
		assertEquals(44100, TinySoundFont.DEFAULT_SAMPLE_RATE);
	}

	private static byte[] readResource(String path) throws IOException {
		try(InputStream in = TinySoundFontTest.class.getResourceAsStream(path)) {
			if(in == null)
				throw new IOException("Missing test resource: " + path);

			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int read;
			while((read = in.read(buffer)) != -1)
				out.write(buffer, 0, read);
			return out.toByteArray();
		}
	}
}