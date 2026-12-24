import { onPageLoad } from "../../shared/utils.js";
import { getLinkBaseIcon, getLinkLineIcon } from "../../shared/svgs.js";

const TRANSITION_TIME_MS = 2000;

const constructCopyButton = (href: string): HTMLButtonElement => {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "anchor-link copy-link-button";
    button.setAttribute("aria-label", "Copy link to this section");
    
    const linkBase = getLinkBaseIcon();
    linkBase.classList.add("link-base");
    linkBase.setAttribute("aria-hidden", "true");
    button.appendChild(linkBase);

    const lineIcon = getLinkLineIcon();
    lineIcon.classList.add("line");
    lineIcon.setAttribute("aria-hidden", "true");
    button.appendChild(lineIcon);
    const linePath = lineIcon.querySelector("path")!;
    linePath.setAttribute("d", "M9 15 L15 9 M15 9 L15 9");

    let resetTimer: number | undefined;
    button.addEventListener("click", async () => {
        window.clearTimeout(resetTimer);
        try {
            await navigator.clipboard.writeText(href);
            button.dataset.state = "success";
            button.setAttribute("aria-label", "Link copied");
        } catch {
            button.dataset.state = "failure";
            button.setAttribute("aria-label", "Could not copy link");
        }
        resetTimer = window.setTimeout(() => {
            delete button.dataset.state;
            button.setAttribute("aria-label", "Copy link to this section");
        }, TRANSITION_TIME_MS);
    });

    return button;
};

const initializeCopyButtons = () => {
    document.querySelectorAll<HTMLAnchorElement>("a.anchor-link").forEach((anchor) => {
        if (!anchor.href) return;
        anchor.replaceWith(constructCopyButton(anchor.href));
    });
};

onPageLoad(initializeCopyButtons);
