import { computed, signal } from "@preact/signals";
import { features } from "../features/index.js";

const hash = signal(location.hash);
addEventListener("hashchange", () => { hash.value = location.hash; });

export const linkTo = (feature, view) => `#/${feature.id}/${view.id}`;

/** The feature and view named by the address, e.g. #/activity/timeline. */
export const route = computed(() => {
	const [, featureId, viewId] = hash.value.split("/");
	const feature = features.find(({ id }) => id === featureId) ?? features[0];
	const view = feature.views.find(({ id }) => id === viewId) ?? feature.views[0];
	return { feature, view };
});
