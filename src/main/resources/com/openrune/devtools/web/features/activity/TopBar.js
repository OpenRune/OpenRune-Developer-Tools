import { useEffect, useRef } from "preact/hooks";
import { html } from "../../core/html.js";
import { Button } from "../../ui/Button.js";
import { Icon } from "../../ui/Icon.js";
import { calls, clearCalls, held, paused, search, togglePause, toolNames } from "./calls.js";

export function TopBar() {
	const waiting = held.value.length;
	return html`
		<${Search} />
		${paused.value
			? html`<${Button} variant="primary" icon="play" onClick=${togglePause}>${waiting ? `Resume, ${waiting} new` : "Resume"}<//>`
			: html`<${Button} variant="primary" icon="pause" onClick=${togglePause}>Pause<//>`}
	`;
}

export function Actions() {
	return html`<${Button} icon="trash-2" disabled=${calls.value.length === 0} onClick=${clearCalls}>Clear<//>`;
}

function Search() {
	const input = useRef(null);
	useEffect(() => {
		const focusOnSlash = event => {
			if (event.key !== "/" || event.target.closest?.("input, textarea")) return;
			event.preventDefault();
			input.current.focus();
		};
		addEventListener("keydown", focusOnSlash);
		return () => removeEventListener("keydown", focusOnSlash);
	}, []);
	return html`
		<label class="search">
			<${Icon} name="search" />
			<input ref=${input} type="search" list="tool-names" placeholder="Search calls" aria-label="Search calls"
				value=${search.value} onInput=${event => { search.value = event.currentTarget.value; }} />
			<datalist id="tool-names">
				${toolNames.value.map(name => html`<option key=${name} value=${name} />`)}
			</datalist>
		</label>
	`;
}
