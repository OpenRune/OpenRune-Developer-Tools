package com.openrune.devtools;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The dashboard's static files, read from the {@code web/} resource folder or, while working
 * on the dashboard, from a folder on disk so a browser refresh picks up edits.
 */
class WebAssets
{
	private static final Map<String, String> CONTENT_TYPES = Map.of(
		"html", "text/html; charset=utf-8",
		"js", "text/javascript; charset=utf-8",
		"json", "application/json",
		"css", "text/css; charset=utf-8",
		"svg", "image/svg+xml",
		"png", "image/png",
		"woff2", "font/woff2");

	/** Folder names carry no dots, so a request can never climb out of the web folder. */
	private static final Pattern FILE_PATH =
		Pattern.compile("(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+)*\\.([a-z0-9]+)");

	private final Path folder;

	/** @param folder read files from here if it holds an index.html; null for the bundled files */
	WebAssets(Path folder)
	{
		this.folder = folder != null && Files.isRegularFile(folder.resolve("index.html")) ? folder : null;
	}

	/** The folder on disk in use, or null when serving the bundled files. */
	Path folder()
	{
		return folder;
	}

	/** The file behind a request path, or null when there is none. */
	Asset find(String requestPath) throws IOException
	{
		String path = "/".equals(requestPath) ? "index.html" : requestPath.substring(1);
		Matcher matcher = FILE_PATH.matcher(path);
		String contentType = matcher.matches() ? CONTENT_TYPES.get(matcher.group(1)) : null;
		if (contentType == null)
		{
			return null;
		}
		byte[] content = read(path);
		return content != null ? new Asset(contentType, content) : null;
	}

	/** Files missing from the folder on disk come from the jar, as some are made by the build. */
	private byte[] read(String path) throws IOException
	{
		if (folder != null && Files.isRegularFile(folder.resolve(path)))
		{
			return Files.readAllBytes(folder.resolve(path));
		}
		try (InputStream in = WebAssets.class.getResourceAsStream("web/" + path))
		{
			return in != null ? in.readAllBytes() : null;
		}
	}

	static class Asset
	{
		final String contentType;
		final byte[] content;

		Asset(String contentType, byte[] content)
		{
			this.contentType = contentType;
			this.content = content;
		}
	}
}
