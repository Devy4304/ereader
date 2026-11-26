package io.github.devy4304.ereader.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ReaderFrontlightSettingsStandaloneTest {
	public static void main(String[] args) throws Exception {
		Field brightness = ReaderStyle.class.getDeclaredField("brightness");
		Field warmth = ReaderStyle.class.getDeclaredField("warmth");
		brightness.setAccessible(true);
		warmth.setAccessible(true);
		check(brightness.getInt(null) == 100);
		check(warmth.getInt(null) == 0);

		Method parse = ReaderStyle.class.getDeclaredMethod("parsePercent", String.class, int.class);
		parse.setAccessible(true);
		check((int) parse.invoke(null, "42", 100) == 42);
		check((int) parse.invoke(null, "-1", 100) == 0);
		check((int) parse.invoke(null, "101", 0) == 100);
		check((int) parse.invoke(null, "bad", 100) == 100);
		check((int) parse.invoke(null, "999999999999999999999", 0) == 0);
	}

	private static void check(boolean condition) {
		if (!condition) throw new AssertionError();
	}
}