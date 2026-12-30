package com.openrune.devtools;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.runelite.api.Client;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.ui.DrawManager;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/** The dashboard's choices are kept apart from the tools, so a renamed field would silently lose them. */
class ToolChoicesTest
{
	private final McpTools tools = tools();
	private final Map<String, JsonObject> fieldsByTool = new HashMap<>();
	private final JsonObject choices;

	ToolChoicesTest() throws IOException
	{
		for (JsonElement tool : tools.listTools())
		{
			JsonObject schema = tool.getAsJsonObject().getAsJsonObject("inputSchema");
			fieldsByTool.put(tool.getAsJsonObject().get("name").getAsString(), schema.getAsJsonObject("properties"));
		}
		byte[] json = new WebAssets(null).find("/features/tools/choices.json").content;
		choices = new JsonParser().parse(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	@Test
	void everyChoiceBelongsToAField()
	{
		for (String key : choices.getAsJsonObject("fields").keySet())
		{
			int dot = key.indexOf('.');
			boolean exists = dot < 0
				? fieldsByTool.values().stream().anyMatch(fields -> fields.has(key))
				: fieldsByTool.containsKey(key.substring(0, dot))
					&& fieldsByTool.get(key.substring(0, dot)).has(key.substring(dot + 1));
			assertTrue(exists, key);
		}
	}

	@Test
	void everyConditionIsKnownToWaitForAndUsesItsFields()
	{
		for (Map.Entry<String, JsonElement> condition : choices.getAsJsonObject("conditions").entrySet())
		{
			for (String list : new String[]{"needs", "uses"})
			{
				if (condition.getValue().getAsJsonObject().has(list))
				{
					condition.getValue().getAsJsonObject().getAsJsonArray(list).forEach(field ->
						assertTrue(fieldsByTool.get("wait_for").has(field.getAsString()), condition.getKey() + " " + field));
				}
			}
			assertFalse(isUnknownCondition(condition.getKey()), condition.getKey());
		}
		assertTrue(isUnknownCondition("made_up"), "the check above would miss an unknown condition");
	}

	private boolean isUnknownCondition(String condition)
	{
		JsonObject args = new JsonObject();
		args.addProperty("condition", condition);
		args.addProperty("timeoutMs", 1);
		try
		{
			tools.callTool("wait_for", args);
			return false;
		}
		catch (Exception e)
		{
			return String.valueOf(e.getMessage()).contains("Unknown condition");
		}
	}

	private static McpTools tools()
	{
		ClientThread clientThread = Mockito.mock(ClientThread.class);
		doAnswer(invocation -> invocation.<BooleanSupplier>getArgument(0).getAsBoolean())
			.when(clientThread).invoke(any(BooleanSupplier.class));
		doAnswer(invocation ->
		{
			invocation.<Runnable>getArgument(0).run();
			return null;
		}).when(clientThread).invoke(any(Runnable.class));
		return new McpTools(Mockito.mock(Client.class), clientThread, Mockito.mock(DrawManager.class), new McpEventRecorder());
	}
}
