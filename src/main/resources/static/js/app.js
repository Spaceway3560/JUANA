(function () {
    const storageKey = "juana-theme";
    const root = document.documentElement;

    const readStoredTheme = () => {
        try {
            const stored = window.localStorage.getItem(storageKey);
            return stored === "light" || stored === "dark" ? stored : null;
        } catch (error) {
            return null;
        }
    };

    const preferredTheme = () => {
        const stored = readStoredTheme();
        if (stored) {
            return stored;
        }

        return window.matchMedia && window.matchMedia("(prefers-color-scheme: light)").matches ? "light" : "dark";
    };

    const syncToggle = (button, theme) => {
        const label = button.querySelector(".theme-toggle__label");
        button.dataset.theme = theme;
        button.setAttribute("aria-pressed", theme === "light" ? "true" : "false");
        button.setAttribute("aria-label", theme === "light" ? "Switch to dark mode" : "Switch to light mode");
        button.title = theme === "light" ? "Switch to dark mode" : "Switch to light mode";

        if (label) {
            label.textContent = theme === "light" ? "Light" : "Dark";
        }
    };

    const applyTheme = (theme) => {
        root.dataset.theme = theme;

        try {
            window.localStorage.setItem(storageKey, theme);
        } catch (error) {
            // Storage is optional. Fall back to the current session.
        }

        document.querySelectorAll("[data-theme-toggle]").forEach((button) => syncToggle(button, theme));
    };

    const buildToggle = () => {
        const button = document.createElement("button");
        button.type = "button";
        button.className = "theme-toggle";
        button.setAttribute("data-theme-toggle", "");
        button.innerHTML = [
            '<span class="theme-toggle__icon" aria-hidden="true">Aa</span>',
            '<span class="theme-toggle__copy">',
            '<span class="theme-toggle__eyebrow">Theme</span>',
            '<span class="theme-toggle__label">Dark</span>',
            "</span>"
        ].join("");
        button.addEventListener("click", () => {
            applyTheme(root.dataset.theme === "light" ? "dark" : "light");
        });

        return button;
    };

    const mountToggles = () => {
        document.querySelectorAll("nav.nav-links").forEach((nav) => {
            if (nav.querySelector("[data-theme-toggle]")) {
                return;
            }

            nav.appendChild(buildToggle());
        });
    };

    applyTheme(preferredTheme());
    mountToggles();
})();
