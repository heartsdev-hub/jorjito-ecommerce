(() => {
    const shell = document.querySelector('.admin-shell');
    const toggle = document.querySelector('[data-theme-toggle]');
    const sidebarToggle = document.querySelector('[data-sidebar-toggle]');
    if (!shell) return;

    const storedTheme = localStorage.getItem('cibermax-admin-theme') || 'dark';
    shell.dataset.theme = storedTheme;
    if (toggle) {
        toggle.setAttribute('aria-pressed', String(storedTheme === 'light'));
        toggle.setAttribute('aria-label', storedTheme === 'dark' ? 'Activar modo claro' : 'Activar modo oscuro');

        toggle.addEventListener('click', () => {
            const nextTheme = shell.dataset.theme === 'dark' ? 'light' : 'dark';
            shell.dataset.theme = nextTheme;
            localStorage.setItem('cibermax-admin-theme', nextTheme);
            toggle.setAttribute('aria-pressed', String(nextTheme === 'light'));
            toggle.setAttribute('aria-label', nextTheme === 'dark' ? 'Activar modo claro' : 'Activar modo oscuro');
        });
    }

    if (sidebarToggle) {
        const storedSidebarState = localStorage.getItem('cibermax-admin-sidebar') || 'expanded';
        shell.dataset.sidebar = storedSidebarState;
        updateSidebarButton(storedSidebarState);

        sidebarToggle.addEventListener('click', () => {
            const nextState = shell.dataset.sidebar === 'collapsed' ? 'expanded' : 'collapsed';
            shell.dataset.sidebar = nextState;
            localStorage.setItem('cibermax-admin-sidebar', nextState);
            updateSidebarButton(nextState);
        });
    }

    function updateSidebarButton(state) {
        sidebarToggle.setAttribute('aria-pressed', String(state === 'collapsed'));
        sidebarToggle.setAttribute('aria-label', state === 'collapsed' ? 'Expandir menú' : 'Contraer menú');
    }
})();
