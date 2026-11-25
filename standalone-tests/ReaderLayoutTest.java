package io.github.devy4304.ereader.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;

public class ReaderLayoutTest {
	public static void main(String[] args) throws Exception {
		ReaderLayout layout = new ReaderLayout(7, 2, String::length);
		layout.addText("one two three four\nend");
		layout.addImage(new byte[]{1});
		var pages = layout.finish();
		check(pages.size() == 3);
		check(pages.get(0).lines().get(0).text().equals("one two"));
		check(pages.get(0).lines().get(0).justify());
		check(pages.get(0).lines().get(1).text().equals("three"));
		check(!pages.get(1).lines().get(0).justify());
		check(pages.get(2).image()[0] == 1);
		ReaderLayout unicode = new ReaderLayout(1, 10, s -> s.codePointCount(0, s.length()));
		unicode.addText("😀x");
		check(unicode.finish().get(0).lines().get(0).text().equals("😀"));
		ReaderLayout empty = new ReaderLayout(10, 1, String::length);
		empty.addText("");
		empty.addText("word");
		check(empty.finish().size() == 1);
		check(empty.finish().get(0).lines().get(0).text().equals("word"));
		var spacing = ReaderLayout.spacing("one two", 7, 9, 1);
		check(spacing.word() <= 1 && spacing.letter() <= 0.5f);
		check(Math.abs(spacing.word() + 5 * spacing.letter() - 2) < 0.001f);
		check(ReaderLayout.spacing("one two", 7, 20, 1).equals(new ReaderLayout.Spacing(0, 0)));
		check(ReaderLayout.spacing("😀 x", 3, 4, 1).letter() <= 0.5f);
		byte[] icon = png(2, 2);
		byte[] large = png(30, 30);
		ReaderLayout mixed = new ReaderLayout(8, 2, String::length);
		mixed.addInlineText("ab ");
		mixed.addInlineImage(icon, 2);
		mixed.addInlineText(" cd ef");
		mixed.addInlineImage(icon, 2);
		mixed.addInlineText("!");
		mixed.addInlineImage(large, 2);
		mixed.addInlineText("\nnext");
		var mixedPages = mixed.finish();
		check(mixedPages.size() == 3);
		var runs = mixedPages.get(0).lines().get(0).runs();
		check(runs.size() == 3 && runs.get(0).text().equals("ab ") && runs.get(1).x() == 3 && runs.get(1).width() == 2 && runs.get(2).text().equals(" cd"));
		check(mixedPages.get(0).lines().get(1).runs().get(1).x() == 2);
		check(mixedPages.get(1).image() != null);
		check(mixedPages.get(2).lines().get(0).text().equals("next"));
		ReaderLayout repeated = new ReaderLayout(8, 2, String::length);
		repeated.addInlineImage(large, 2);
		repeated.addInlineImage(large, 2);
		var repeatedPages = repeated.finish();
		check(repeatedPages.get(0).image() == repeatedPages.get(1).image());
		check(repeatedPages.get(0).image() != large);
		ReaderLayout longLine = new ReaderLayout(80, 20, String::length);
		longLine.addText("x".repeat(200_000));
		check(longLine.finish().size() == 125);
		ReaderLayout unknown = new ReaderLayout(8, 2, String::length);
		unknown.addInlineImage(new byte[]{1}, 2);
		check(unknown.finish().get(0).image() != null);
		ReaderLayout header = new ReaderLayout(100, 10, String::length);
		header.addInlineImage(png(400, 80), 10);
		header.addInlineText("\nChapter text");
		var headerPages = header.finish();
		check(headerPages.size() == 1 && headerPages.get(0).image() == null);
		check(headerPages.get(0).lines().get(0).runs().get(0).width() == 100);
		check(headerPages.get(0).lines().get(0).slots() == 2);
		check(headerPages.get(0).lines().get(1).text().equals("Chapter text"));
		ReaderLayout portrait = new ReaderLayout(100, 10, String::length);
		portrait.addInlineImage(png(200, 300), 10);
		check(portrait.finish().get(0).image() != null);
		ReaderLayout anchors = new ReaderLayout(20, 1, String::length);
		check(anchors.insertionPage() == 0);
		anchors.addInlineText("first\n");
		check(anchors.insertionPage() == 1);
		anchors.addInlineText("second");
		check(anchors.insertionPage() == 1);
		check(anchors.finish().get(1).lines().get(0).text().equals("second"));
		ReaderLayout sizes = new ReaderLayout(6, 3, String::length);
		sizes.addInlineText("AB CD", false, 2);
		sizes.addInlineText("\nend");
		var sizePages = sizes.finish();
		check(sizePages.size() == 2);
		check(sizePages.get(0).lines().get(0).text().equals("AB"));
		check(sizePages.get(0).lines().get(0).slots() == 2);
		check(sizePages.get(0).lines().get(0).runs().get(0).width() == 4);
		check(sizePages.get(1).lines().get(0).text().equals("CD"));
		check(sizePages.get(1).lines().get(1).text().equals("end"));
		ReaderLayout fractional = new ReaderLayout(3, 5, s -> (int) Math.ceil(s.length() * 0.6));
		fractional.addInlineText("ab", false);
		fractional.addInlineText("cd", true);
		var fractionalLines = fractional.finish().get(0).lines();
		check(fractionalLines.size() == 2);
		check(fractionalLines.get(0).runs().stream().mapToInt(ReaderLayout.Run::width).sum() <= 3);
		check(ReaderLayout.prefixWidth("abcdefghij", 10, s -> (int) Math.ceil(s.length() * 0.6)) == 6);
	}

	private static byte[] png(int width, int height) throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
		return out.toByteArray();
	}

	private static void check(boolean condition) {
		if (!condition) throw new AssertionError();
	}
}