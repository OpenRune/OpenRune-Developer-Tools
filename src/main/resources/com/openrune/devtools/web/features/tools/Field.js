import { useId } from "preact/hooks";
import { html } from "../../core/html.js";

const isWide = type => type === "array" || type === "object";

export function Field({ field, value, error, onChange }) {
	const id = useId();
	const shared = {
		id,
		class: "input",
		value,
		"aria-required": field.required,
		"aria-invalid": Boolean(error),
		"aria-describedby": `${id}-help`,
		onInput: event => onChange(event.currentTarget.value),
	};
	return html`
		<div class="field" data-wide=${isWide(field.type) || null}>
			<label for=${id}>${field.name}${field.required && html`<span class="required" aria-hidden="true">*</span>`}</label>
			<${Control} type=${field.type} shared=${shared} />
			<div id=${`${id}-help`}>
				${error && html`<p class="field-error">${error}</p>`}
				<p class="field-help">${field.help}</p>
			</div>
		</div>
	`;
}

function Control({ type, shared }) {
	if (type === "boolean") {
		return html`
			<select ...${shared}>
				<option value="">Not set</option>
				<option value="true">Yes</option>
				<option value="false">No</option>
			</select>
		`;
	}
	if (isWide(type)) return html`<textarea ...${shared} rows="4" spellcheck=${false}></textarea>`;
	const inputMode = type === "integer" ? "numeric" : type === "number" ? "decimal" : null;
	return html`<input ...${shared} type="text" inputmode=${inputMode} autocomplete="off" spellcheck=${false} />`;
}
