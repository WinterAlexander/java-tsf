package com.winteralexander.tsf;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;

/**
 * Verifies that every platform native library is packaged in the jar.
 *
 * @author Alexander Winter
 */
public class NativeResourcesTest {
	private static final String[] NATIVES = {
			"natives/linux-x86_64/libtsf.so",
			"natives/linux-aarch64/libtsf.so",
			"natives/linux-arm/libtsf.so",
			"natives/windows-x86_64/tsf.dll",
			"natives/windows-aarch64/tsf.dll",
			"natives/macos-x86_64/libtsf.dylib",
			"natives/macos-aarch64/libtsf.dylib",
			"natives/android-arm64-v8a/libtsf.so",
			"natives/android-armeabi-v7a/libtsf.so",
			"natives/android-x86/libtsf.so",
			"natives/android-x86_64/libtsf.so"
	};

	@Test
	public void allNativesArePackaged() {
		for(String nativePath : NATIVES)
			assertNotNull(nativePath,
					NativeResourcesTest.class.getResource("/" + nativePath));
	}
}