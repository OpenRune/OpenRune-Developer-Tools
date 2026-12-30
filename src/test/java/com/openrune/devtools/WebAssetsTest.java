package com.openrune.devtools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebAssetsTest
{
	private static final Path WEB = Path.of("src/main/resources/com/openrune/devtools/web");
	private static final Pattern RELATIVE_IMPORT = Pattern.compile("(?:from|import) \"(\\.[^\"]+)\"");

	private final WebAssets bundled = new WebAssets(null);

	@Test
	void servesTheBundledDashboard() throws IOException
	{
		assertEquals("text/html; charset=utf-8", bundled.find("/").contentType);
		assertEquals("text/javascript; charset=utf-8", bundled.find("/features/activity/index.js").contentType);
		assertEquals("font/woff2", bundled.find("/fonts/inter.woff2").contentType);
	}

	@Test
	void refusesPathsOutsideTheWebFolder(@TempDir Path root) throws IOException
	{
		Path web = Files.createDirectory(root.resolve("web"));
		Files.writeString(web.resolve("index.html"), "local");
		Files.writeString(root.resolve("secret.js"), "secret");
		WebAssets assets = new WebAssets(web);

		for (String path : new String[]{"/../secret.js", "/features/../../secret.js", "/..\\secret.js",
			"//secret.js", "/" + root.resolve("secret.js"), "/", "/index.html"})
		{
			WebAssets.Asset asset = assets.find(path);
			assertTrue(asset == null || !text(asset).contains("secret"), path);
		}
		assertNull(bundled.find("/../McpHttpServer.class"));
		assertNull(bundled.find("/features"));
		assertNull(bundled.find("/vendor/licenses/htm-3.1.1.txt"));
	}

	@Test
	void prefersAFolderOnDiskOnlyWhenItHoldsADashboard(@TempDir Path folder) throws IOException
	{
		assertNull(new WebAssets(folder).folder());
		Files.writeString(folder.resolve("index.html"), "local");
		assertEquals("local", text(new WebAssets(folder).find("/")));
	}

	@Test
	void namesFromRuneLiteAreGenerated() throws IOException
	{
		assertTrue(text(bundled.find("/names/interfaces.json")).contains("\"12\":{\"name\":\"bankmain\""));
		assertTrue(text(bundled.find("/names/items.json")).contains("\"4151\":\"abyssal_whip\""));
		assertTrue(text(bundled.find("/names/enums.json")).contains("\"PROTECT_FROM_MAGIC\""));
	}

	/** There is no bundler to notice a mistyped import; the page would just stay blank. */
	@Test
	void everyRelativeImportPointsToAFile() throws IOException
	{
		try (Stream<Path> files = Files.walk(WEB))
		{
			for (Path script : files.filter(f -> f.toString().endsWith(".js")).collect(Collectors.toList()))
			{
				Matcher imports = RELATIVE_IMPORT.matcher(Files.readString(script));
				while (imports.find())
				{
					Path target = script.getParent().resolve(imports.group(1)).normalize();
					String url = "/" + WEB.relativize(target).toString().replace('\\', '/');
					assertNotNull(bundled.find(url), script + " imports " + imports.group(1));
				}
			}
		}
	}

	private static String text(WebAssets.Asset asset)
	{
		return new String(asset.content, StandardCharsets.UTF_8);
	}
}
