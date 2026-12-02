(() => {
    const search = document.querySelector('#employee-search');
    const status = document.querySelector('#employee-status');
    const rows = [...document.querySelectorAll('.employee-table tbody tr[data-status]')];
    const count = document.querySelector('#employee-count');

    if (!search || !status || !rows.length) return;

    const updateRows = () => {
        const query = search.value.trim().toLowerCase();
        const selectedStatus = status.value;
        let visible = 0;

        rows.forEach((row) => {
            const matchesText = (row.dataset.search || '').toLowerCase().includes(query);
            const matchesStatus = selectedStatus === 'todos' || row.dataset.status === selectedStatus;
            const shouldShow = matchesText && matchesStatus;
            row.hidden = !shouldShow;
            if (shouldShow) visible += 1;
        });

        if (count) {
            count.textContent = `Mostrando ${visible} de ${rows.length} empleados en esta página`;
        }
    };

    search.addEventListener('input', updateRows);
    status.addEventListener('change', updateRows);
})();
