package com.winteralexander.java.tsf;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.zip.CRC32;

/**
 * Loads the TinySoundFont native library bundled in the jar.
 * <p>
 * On Android the library is first looked up as a regular JNI library, which
 * works when the application packages the native libraries from the
 * {@code natives/android-*} resources into its {@code jniLibs}. Otherwise the
 * library is extracted from the jar to a temporary file.
 *
 * 
 */
final class TsfNativeLoader {
	private static boolean loaded = false;

	private TsfNativeLoader() {}

	static synchronized void load() {
		if(loaded)
			return;

		if(isIOS()) {
			loaded = true;
			return;
		}

		String platform = getPlatform();
		String fileName = getFileName(platform);

		if(isAndroid()) {
			try {
				System.loadLibrary("tsf");
				loaded = true;
				return;
			} catch(UnsatisfiedLinkError ignored) {
				// Fall back to extracting the bundled library
			}
		}

		String resource = "/natives/" + platform + "/" + fileName;
		byte[] data = readResource(resource);
		File file = writeTempFile(data, fileName);

		try {
			System.load(file.getAbsolutePath());
		} catch(UnsatisfiedLinkError ex) {
			// The cached file may be stale or corrupted
			if(!file.delete())
				throw ex;
			file = writeTempFile(data, fileName);
			System.load(file.getAbsolutePath());
		}

		loaded = true;
	}

	private static byte[] readResource(String resource) {
		try(InputStream in = TsfNativeLoader.class.getResourceAsStream(resource)) {
			if(in == null)
				throw new UnsatisfiedLinkError("Native library not found: " + resource);

			ByteArrayOutputStream out = new ByteArrayOutputStream(65536);
			byte[] buffer = new byte[8192];
			int read;
			while((read = in.read(buffer)) != -1)
				out.write(buffer, 0, read);
			return out.toByteArray();
		} catch(IOException ex) {
			throw new UnsatisfiedLinkError("Could not read native library " + resource
					+ ": " + ex);
		}
	}

	private static File writeTempFile(byte[] data, String fileName) {
		CRC32 crc = new CRC32();
		crc.update(data);
		String suffix = fileName.substring(fileName.lastIndexOf('.'));
		String name = "tsf-" + Long.toHexString(crc.getValue()) + suffix;

		File dir = getTempDirectory();
		File file = new File(dir, name);

		if(file.isFile() && file.length() == data.length)
			return file;

		File tmp = new File(dir, name + ".tmp");
		try(FileOutputStream out = new FileOutputStream(tmp)) {
			out.write(data);
		} catch(IOException ex) {
			throw new UnsatisfiedLinkError("Could not extract native library "
					+ fileName + ": " + ex);
		}

		if(file.exists() && !file.delete())
			return tmp;

		if(tmp.renameTo(file))
			return file;

		return tmp;
	}

	private static File getTempDirectory() {
		String tmp = System.getProperty("java.io.tmpdir");
		File dir = tmp != null ? new File(tmp, "java-tsf") : null;

		if(dir == null || (!dir.isDirectory() && !dir.mkdirs()) || !dir.canWrite()) {
			String home = System.getProperty("user.home");
			dir = home != null ? new File(home, ".java-tsf") : null;

			if(dir == null || (!dir.isDirectory() && !dir.mkdirs()) || !dir.canWrite())
				throw new UnsatisfiedLinkError("Could not create a temporary directory for "
						+ "the TinySoundFont native library");
		}

		return dir;
	}

	private static String getPlatform() {
		String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
		String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);

		String architecture;
		if(arch.equals("amd64") || arch.equals("x86_64"))
			architecture = "x86_64";
		else if(arch.equals("aarch64") || arch.equals("arm64"))
			architecture = "aarch64";
		else if(arch.startsWith("arm"))
			architecture = "arm";
		else if(arch.equals("x86") || arch.equals("i386") || arch.equals("i686"))
			architecture = "x86";
		else
			throw new UnsatisfiedLinkError("Unsupported architecture: " + arch);

		if(isAndroid()) {
			switch(architecture) {
				case "x86_64":
					return "android-x86_64";
				case "aarch64":
					return "android-arm64-v8a";
				case "arm":
					return "android-armeabi-v7a";
				case "x86":
					return "android-x86";
				default:
					throw new UnsatisfiedLinkError("Unsupported Android architecture: " + arch);
			}
		}

		if(os.contains("win")) {
			if(architecture.equals("x86_64") || architecture.equals("aarch64"))
				return "windows-" + architecture;
			throw new UnsatisfiedLinkError("Unsupported Windows architecture: " + arch);
		}

		if(os.contains("mac") || os.contains("darwin")) {
			if(architecture.equals("x86_64") || architecture.equals("aarch64"))
				return "macos-" + architecture;
			throw new UnsatisfiedLinkError("Unsupported macOS architecture: " + arch);
		}

		if(os.contains("linux")) {
			if(architecture.equals("x86_64") || architecture.equals("aarch64")
					|| architecture.equals("arm"))
				return "linux-" + architecture;
			throw new UnsatisfiedLinkError("Unsupported Linux architecture: " + arch);
		}

		throw new UnsatisfiedLinkError("Unsupported operating system: " + os);
	}

	private static String getFileName(String platform) {
		if(platform.startsWith("windows"))
			return "tsf.dll";
		if(platform.startsWith("macos"))
			return "libtsf.dylib";
		return "libtsf.so";
	}

	private static boolean isAndroid() {
		String vm = System.getProperty("java.vm.name", "").toLowerCase(Locale.ROOT);
		String vendor = System.getProperty("java.specification.vendor", "")
				.toLowerCase(Locale.ROOT);
		return vm.contains("dalvik") || vm.contains("art") || vendor.contains("android");
	}

	private static boolean isIOS() {
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		String vm = System.getProperty("java.vm.name", "").toLowerCase(Locale.ROOT);
		return os.contains("ios") || vm.contains("robovm");
	}
}