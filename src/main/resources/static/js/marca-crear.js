(() => {
    const nameInput = document.querySelector('#nombre');
    const counter = document.querySelector('#nombreContador');

    if (!nameInput || !counter) return;

    const updateCounter = () => {
        counter.textContent = `${nameInput.value.length} / 100`;
        counter.classList.toggle('brand-character-count-near-limit', nameInput.value.length >= 80);
    };

    nameInput.addEventListener('input', updateCounter);
    updateCounter();
})();
