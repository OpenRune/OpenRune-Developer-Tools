package com.openrune.devtools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.ui.DrawManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/** Under display scaling a frame has more pixels than the canvas, whose coordinates the tools use. */
class ScreenshotCropTest
{
	private static final int CANVAS_WIDTH = 765;
	private static final int CANVAS_HEIGHT = 503;
	private static final Rectangle BUTTON = new Rectangle(400, 200, 120, 60);
	private static final int BUTTON_ID = 786435;

	private final Client client = Mockito.mock(Client.class);
	private McpTools tools;
	private BufferedImage frame;

	@BeforeEach
	void setUp()
	{
		when(client.getCanvasWidth()).thenReturn(CANVAS_WIDTH);
		when(client.getCanvasHeight()).thenReturn(CANVAS_HEIGHT);
		Widget button = Mockito.mock(Widget.class);
		when(button.getBounds()).thenReturn(BUTTON);
		when(client.getWidget(BUTTON_ID)).thenReturn(button);

		ClientThread clientThread = Mockito.mock(ClientThread.class);
		doAnswer(invocation ->
		{
			invocation.<BooleanSupplier>getArgument(0).getAsBoolean();
			return null;
		}).when(clientThread).invoke(any(BooleanSupplier.class));
		doAnswer(invocation ->
		{
			invocation.<Runnable>getArgument(0).run();
			return null;
		}).when(clientThread).invoke(any(Runnable.class));
		DrawManager drawManager = Mockito.mock(DrawManager.class);
		doAnswer(invocation ->
		{
			invocation.<Consumer<Image>>getArgument(0).accept(frame);
			return null;
		}).when(drawManager).requestNextFrameListener(any());
		tools = new McpTools(client, clientThread, drawManager, new McpEventRecorder());
	}

	@ParameterizedTest
	@ValueSource(doubles = {1, 1.25, 1.5, 2})
	void cropShowsTheComponentAtAnyScaling(double scale) throws Exception
	{
		frame = frameWithButton(scale, Color.RED);
		JsonObject args = new JsonObject();
		args.addProperty("componentId", BUTTON_ID);

		BufferedImage picture = screenshot(args);

		assertEquals(BUTTON.width * scale, picture.getWidth(), 1);
		assertEquals(BUTTON.height * scale, picture.getHeight(), 1);
		for (int inset = 2, x = inset; x < picture.getWidth() - inset; x++)
		{
			assertEquals(Color.RED.getRGB(), picture.getRGB(x, inset), "at " + x);
			assertEquals(Color.RED.getRGB(), picture.getRGB(x, picture.getHeight() - 1 - inset), "at " + x);
		}
	}

	@Test
	void regionReachingPastTheCanvasIsCutAtItsEdge() throws Exception
	{
		frame = frameWithButton(1.5, Color.RED);

		BufferedImage picture = screenshot(region(CANVAS_WIDTH - 100, CANVAS_HEIGHT - 50, 500, 500));

		assertEquals(150, picture.getWidth(), 1);
		assertEquals(75, picture.getHeight(), 1);
		assertThrows(IllegalArgumentException.class, () -> screenshot(region(CANVAS_WIDTH + 10, 0, 50, 50)));
	}

	@Test
	void withoutACropTheWholeFrameIsReturned() throws Exception
	{
		frame = frameWithButton(1.5, Color.RED);

		BufferedImage picture = screenshot(new JsonObject());

		assertEquals(frame.getWidth(), picture.getWidth());
		assertEquals(frame.getHeight(), picture.getHeight());
	}

	@Test
	void saysHowToConvertPositionsWhenTheyDiffer() throws Exception
	{
		frame = frameWithButton(1.5, Color.RED);
		assertTrue(conversion(new JsonObject()).endsWith("canvasX = x / 1.5, canvasY = y / 1.5"));
		assertTrue(conversion(region(250, 200, 260, 140)).endsWith("canvasX = 250 + x / 1.5, canvasY = 200 + y / 1.5"));

		frame = frameWithButton(1, Color.RED);
		assertTrue(conversion(region(250, 200, 260, 140)).endsWith("canvasX = 250 + x, canvasY = 200 + y"));
		assertNull(conversion(new JsonObject()));
	}

	private String conversion(JsonObject args) throws Exception
	{
		JsonArray content = tools.callTool("screenshot", args).getAsJsonArray("content");
		assertEquals("image", content.get(0).getAsJsonObject().get("type").getAsString());
		return content.size() > 1 ? content.get(1).getAsJsonObject().get("text").getAsString() : null;
	}

	@Test
	void comparisonReportsTheChangeInCanvasCoordinates() throws Exception
	{
		frame = frameWithButton(1.5, Color.RED);
		tools.callTool("compare_screenshot", region(300, 100, 300, 300));
		frame = frameWithButton(1.5, Color.BLUE);

		JsonObject result = McpHttpServer.GSON.fromJson(tools.callTool("compare_screenshot", region(300, 100, 300, 300))
			.getAsJsonArray("content").get(0).getAsJsonObject().get("text").getAsString(), JsonObject.class);

		assertEquals(300, result.get("cropX").getAsInt());
		assertEquals(100, result.get("cropY").getAsInt());
		JsonObject bounds = result.getAsJsonObject("diffBounds");
		assertEquals(BUTTON.x, bounds.get("x").getAsInt(), 1);
		assertEquals(BUTTON.y, bounds.get("y").getAsInt(), 1);
		assertEquals(BUTTON.width, bounds.get("width").getAsInt(), 2);
		assertEquals(BUTTON.height, bounds.get("height").getAsInt(), 2);
		assertTrue(result.get("changedPixels").getAsInt() > 0);
	}

	private static JsonObject region(int x, int y, int width, int height)
	{
		JsonObject args = new JsonObject();
		args.addProperty("x", x);
		args.addProperty("y", y);
		args.addProperty("width", width);
		args.addProperty("height", height);
		return args;
	}

	private BufferedImage screenshot(JsonObject args) throws Exception
	{
		String data = tools.callTool("screenshot", args)
			.getAsJsonArray("content").get(0).getAsJsonObject().get("data").getAsString();
		return ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(data)));
	}

	private static BufferedImage frameWithButton(double scale, Color color)
	{
		BufferedImage image = new BufferedImage(
			(int) (CANVAS_WIDTH * scale), (int) (CANVAS_HEIGHT * scale), BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.setColor(color);
		g.fillRect((int) Math.round(BUTTON.x * scale), (int) Math.round(BUTTON.y * scale),
			(int) Math.round(BUTTON.width * scale), (int) Math.round(BUTTON.height * scale));
		g.dispose();
		return image;
	}
}
