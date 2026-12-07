(() => {
    const searchInput = document.querySelector('#marca-search');
    const rows = [...document.querySelectorAll('#marcasTableBody tr[data-search]')];
    const count = document.querySelector('#marca-count');
    const noResults = document.querySelector('#marca-no-results');

    if (!searchInput || !count) return;

    const updateList = () => {
        const query = searchInput.value.trim().toLocaleLowerCase();
        let visible = 0;

        rows.forEach((row) => {
            const matches = row.dataset.search.toLocaleLowerCase().includes(query);
            row.classList.toggle('hidden', !matches);
            if (matches) visible += 1;
        });

        count.textContent = `${visible} ${visible === 1 ? 'marca registrada' : 'marcas registradas'}`;
        if (noResults) noResults.classList.toggle('hidden', visible !== 0 || rows.length === 0);
    };

    searchInput.addEventListener('input', updateList);
})();
