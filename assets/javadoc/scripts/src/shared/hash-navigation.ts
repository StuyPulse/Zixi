import { scrollBehavior, getElementFromHash } from "./utils.js";

const hashNavigationCallbacks: HashNavigationCallback[] = [];

let currentTarget: HTMLElement | null = null;
const HASH_TARGET_CLASS = "hash-target";

const handleHashNavigation = () => {
    const hash = window.location.hash;

    if (currentTarget) {
        currentTarget.classList.remove(HASH_TARGET_CLASS);
        currentTarget = null;
    }

    if (hash === "#" || hash === "") {
        window.scrollTo({ top: 0, behavior: scrollBehavior() });
        return;
    }

    const element = getElementFromHash();
    if (!element) return;

    element.classList.add(HASH_TARGET_CLASS);
    currentTarget = element;

    const handled = hashNavigationCallbacks.some(
        callback => callback(element)
    );

    if (!handled) {
        element.scrollIntoView({ behavior: scrollBehavior(), block: "start" });
    }
}

const initializeHashNavigation = () => {
    document.querySelectorAll('a[href^="#"]').forEach((anchor) => {
        anchor.addEventListener("click", (event) => {
            const href = anchor.getAttribute("href");

            event.preventDefault();

            if (window.location.hash !== href) {
                history.pushState(null, "", href);
            }

            handleHashNavigation();
        });
    });

    window.addEventListener("hashchange", handleHashNavigation);

    if (getElementFromHash()) {
        handleHashNavigation();
    }
}

const onHashNavigate = (callback: HashNavigationCallback) => {
    hashNavigationCallbacks.push(callback);
}

initializeHashNavigation();

type HashNavigationCallback = (element: HTMLElement) => boolean;

export { onHashNavigate };
export type { HashNavigationCallback };
