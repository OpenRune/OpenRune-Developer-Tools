import { useMemo, useState } from "preact/hooks";
import { html } from "../../core/html.js";
import { formatDuration, formatTicks, formatTime } from "../../core/format.js";
import { Button } from "../../ui/Button.js";
import { CopyButton } from "../../ui/CopyButton.js";
import { JsonView } from "../../ui/JsonView.js";
import { Lightbox } from "../../ui/Lightbox.js";
import { SectionMessage } from "../../ui/SectionMessage.js";
import { KindIcon, Status } from "./CallParts.js";
import { followNewest, isPinned } from "./calls.js";
import { KINDS } from "./kinds.js";

/** Pass onClose where the details sit in a panel of their own. */
export function CallDetails({ call, onClose }) {
	const hasArgs = Object.keys(call.args).length > 0;
	return html`
		<article class="issue">
			<header class="issue-header">
				<${KindIcon} kind=${call.kind} /><span class="call-label">${call.label}</span>
				<span class="issue-actions">
					${onClose
						? html`<${Button} variant="subtle" icon="x" aria-label="Close details" onClick=${onClose} />`
						: isPinned.value
							? html`<${Button} variant="subtle" icon="arrow-up-to-line" onClick=${followNewest}>Go to newest<//>`
							: html`<span class="following">Following the newest call</span>`}
				</span>
			</header>
			<h2>${call.tool}</h2>
			<div class="issue-columns">
				<div class="issue-main">
					${call.failed && call.texts.map(text => html`<${SectionMessage} title="The call failed">${text}<//>`)}
					${call.imagesDropped && html`
						<${SectionMessage} icon="image-off" tone="neutral" title="Image no longer kept">
							Only recent screenshots stay in memory.
						<//>
					`}
					${call.images.length > 0 && html`
						<section class="issue-section">
							<header><h3>Attachments</h3><span class="badge">${call.images.length}</span></header>
							${call.images.map(data => html`<${Attachment} data=${data} call=${call} />`)}
						</section>
					`}
					<${Section} title="Arguments" copy=${hasArgs && JSON.stringify(call.args, null, 2)}>
						${hasArgs ? html`<${JsonView} value=${call.args} />` : html`<p class="none">None</p>`}
					<//>
					${!call.failed && call.texts.map(text => html`<${Result} text=${text} />`)}
				</div>
				<aside class="fields" aria-label="Details">
					<h3>Details</h3>
					<dl>
						<dt>Status</dt><dd><${Status} call=${call} /></dd>
						<dt>Type</dt><dd><${KindIcon} kind=${call.kind} />${KINDS.find(({ id }) => id === call.kind).single}</dd>
						<dt>Duration</dt><dd>${formatDuration(call.durationMs)}</dd>
						<dt>Game ticks</dt><dd>${formatTicks(call.durationMs)}</dd>
						<dt>Started</dt><dd>${formatTime(call.startedAt)}</dd>
						<dt>Finished</dt><dd>${formatTime(call.endedAt)}</dd>
					</dl>
				</aside>
			</div>
		</article>
	`;
}

function Section({ title, copy, children }) {
	return html`
		<section class="issue-section">
			<header><h3>${title}</h3>${copy && html`<${CopyButton} text=${copy} />`}</header>
			${children}
		</section>
	`;
}

function Result({ text }) {
	const json = useMemo(() => parseObject(text), [text]);
	return html`
		<${Section} title="Result" copy=${json ? JSON.stringify(json, null, 2) : text}>
			${json ? html`<${JsonView} value=${json} />` : html`<pre class="plain-text">${text}</pre>`}
		<//>
	`;
}

function parseObject(text) {
	try {
		const value = JSON.parse(text);
		return value !== null && typeof value === "object" ? value : null;
	} catch {
		return null;
	}
}

function Attachment({ data, call }) {
	const [enlarged, setEnlarged] = useState(false);
	const src = `data:image/png;base64,${data}`;
	const alt = `Image returned by ${call.tool}`;
	return html`
		<button type="button" class="attachment" aria-label="Enlarge image" onClick=${() => setEnlarged(true)}>
			<img src=${src} alt=${alt} />
			<span>${call.tool}, ${formatTime(call.endedAt)}</span>
		</button>
		${enlarged && html`<${Lightbox} src=${src} alt=${alt} onClose=${() => setEnlarged(false)} />`}
	`;
}
