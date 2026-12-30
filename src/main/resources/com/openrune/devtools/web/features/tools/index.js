import { html } from "../../core/html.js";
import { Search } from "../../ui/Search.js";
import { loadChoices } from "./choices.js";
import { ToolsView } from "./ToolsView.js";
import { search, start } from "./tools.js";

export const tools = {
	id: "tools",
	title: "Tools",
	icon: "wrench",
	styles: new URL("./tools.css", import.meta.url).href,
	views: [{ id: "run", title: "Run", icon: "play", View: ToolsView }],
	TopBar: () => html`<${Search} label="Search tools" value=${search} />`,
	start: () => {
		loadChoices();
		start();
	},
};
