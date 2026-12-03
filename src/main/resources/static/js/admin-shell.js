(() => {
    const shell = document.querySelector('.admin-shell');
    const toggle = document.querySelector('[data-theme-toggle]');
    const sidebarToggle = document.querySelector('[data-sidebar-toggle]');
    const profileMenu = document.querySelector('[data-profile-menu]');
    const profileToggle = document.querySelector('[data-profile-toggle]');
    const profileDropdown = document.querySelector('[data-profile-dropdown]');
    const profileChevron = document.querySelector('[data-profile-chevron]');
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

    if (profileMenu && profileToggle && profileDropdown) {
        profileToggle.addEventListener('click', () => {
            const isOpen = profileToggle.getAttribute('aria-expanded') === 'true';
            setProfileMenuState(!isOpen);
        });

        profileDropdown.querySelectorAll('[data-profile-action]').forEach((action) => {
            action.addEventListener('click', () => setProfileMenuState(false));
        });

        document.addEventListener('click', (event) => {
            if (!profileMenu.contains(event.target)) {
                setProfileMenuState(false);
            }
        });

        document.addEventListener('keydown', (event) => {
            if (event.key === 'Escape') {
                setProfileMenuState(false);
                profileToggle.focus();
            }
        });
    }

    function setProfileMenuState(open) {
        if (!profileToggle || !profileDropdown) return;
        profileToggle.setAttribute('aria-expanded', String(open));
        profileDropdown.classList.toggle('hidden', !open);
        if (profileChevron) {
            profileChevron.classList.toggle('rotate-180', open);
        }
    }

    function updateSidebarButton(state) {
        sidebarToggle.setAttribute('aria-pressed', String(state === 'collapsed'));
        sidebarToggle.setAttribute('aria-label', state === 'collapsed' ? 'Expandir menú' : 'Contraer menú');
    }
})();
