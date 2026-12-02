(() => {
    const type = document.querySelector('#tipoDocumento');
    const number = document.querySelector('#numeroDocumento');
    const consultButton = document.querySelector('#consultarDocumento');
    const form = document.querySelector('form');
    const message = document.querySelector('#mensajeDocumento');
    const names = document.querySelector('#nombres');
    const surnames = document.querySelector('#apellidos');
    const birthDate = document.querySelector('#fechaNacimiento');
    const age = document.querySelector('#edad');
    const photoInput = document.querySelector('#fotoPerfil');
    const photoStatus = document.querySelector('#fotoPerfilEstado');
    const photoPreview = document.querySelector('#fotoPerfilPreviewImage');
    const photoPreviewEmpty = document.querySelector('#fotoPerfilPreviewEmpty');
    let photoPreviewUrl = null;

    if (photoInput && photoStatus) {
        photoInput.addEventListener('change', () => {
            const selectedFile = photoInput.files && photoInput.files.length > 0 ? photoInput.files[0] : null;
            const hasPhoto = Boolean(selectedFile);
            photoStatus.textContent = hasPhoto
                ? 'Fotografía seleccionada correctamente · PNG o JPG'
                : 'Ninguna fotografía seleccionada · PNG o JPG';
            photoStatus.classList.toggle('employee-upload-success', hasPhoto);

            if (photoPreviewUrl) {
                URL.revokeObjectURL(photoPreviewUrl);
                photoPreviewUrl = null;
            }
            if (hasPhoto && photoPreview && photoPreviewEmpty) {
                photoPreviewUrl = URL.createObjectURL(selectedFile);
                photoPreview.src = photoPreviewUrl;
                photoPreview.classList.remove('hidden');
                photoPreviewEmpty.classList.add('hidden');
            } else if (photoPreview && photoPreviewEmpty) {
                photoPreview.removeAttribute('src');
                photoPreview.classList.add('hidden');
                photoPreviewEmpty.classList.remove('hidden');
            }
        });
    }

    if (!type || !number || !consultButton) {
        return;
    }

    let requestSequence = 0;

    const clearDocumentData = () => {
        names.value = '';
        surnames.value = '';
        if (birthDate) {
            birthDate.value = '';
            if (age) age.textContent = '';
        }
        if (message) {
            message.textContent = '';
        }
    };

    const normalizeBirthDate = (value) => {
        if (!value) return '';
        const parts = String(value).trim().replace(/-/g, '/').split('/');
        if (parts.length !== 3) return '';

        let year;
        let month;
        let day;
        if (parts[0].length === 4) {
            year = Number(parts[0]);
            month = Number(parts[1]);
            day = Number(parts[2]);
        } else {
            day = Number(parts[0]);
            month = Number(parts[1]);
            year = Number(parts[2]);
            if (parts[2].length === 2) {
                year += year <= 30 ? 2000 : 1900;
            }
        }

        if (!Number.isInteger(year) || !Number.isInteger(month) || !Number.isInteger(day)
            || month < 1 || month > 12 || day < 1 || day > 31) {
            return '';
        }
        return `${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}`;
    };

    const calculateAge = () => {
        if (!birthDate || !age || !birthDate.value) {
            if (age) age.textContent = '';
            return;
        }
        const birth = new Date(`${birthDate.value}T00:00:00`);
        const today = new Date();
        let years = today.getFullYear() - birth.getFullYear();
        const month = today.getMonth() - birth.getMonth();
        if (month < 0 || (month === 0 && today.getDate() < birth.getDate())) {
            years -= 1;
        }
        age.textContent = years >= 0 ? `Edad: ${years}` : '';
    };

    const clearOnDocumentChange = () => {
        requestSequence += 1;
        clearDocumentData();
    };

    type.addEventListener('change', clearOnDocumentChange);
    number.addEventListener('input', clearOnDocumentChange);
    if (birthDate) birthDate.addEventListener('change', calculateAge);

    if (form && birthDate) {
        form.addEventListener('submit', () => {
            const normalizedBirthDate = normalizeBirthDate(birthDate.value);
            if (normalizedBirthDate) {
                birthDate.value = normalizedBirthDate;
            }
        });
    }

    consultButton.addEventListener('click', async (event) => {
        event.preventDefault();
        const currentSequence = ++requestSequence;
        const documentType = type.value;
        const documentNumber = number.value.trim();

        if (!documentType || !documentNumber) {
            if (message) message.textContent = 'Ingresa el tipo y número de documento.';
            return;
        }

        consultButton.disabled = true;
        if (message) message.textContent = 'Consultando documento...';

        try {
            const response = await fetch(
                `/api/v1/empleados/documentos/${encodeURIComponent(documentType)}/${encodeURIComponent(documentNumber)}`,
                {headers: {Accept: 'application/json'}}
            );
            const body = await response.json();

            if (currentSequence !== requestSequence) return;
            if (!response.ok || !body.success) {
                throw new Error(body.message || 'No se pudo consultar el documento.');
            }

            names.value = body.data.nombres || '';
            surnames.value = body.data.apellidos || '';
            const normalizedBirthDate = normalizeBirthDate(
                body.data.fechaNacimiento || body.data.fecha_nacimiento
            );
            if (birthDate && normalizedBirthDate) {
                birthDate.value = normalizedBirthDate;
                calculateAge();
            }
            if (message) message.textContent = 'Documento consultado correctamente.';
        } catch (error) {
            if (currentSequence === requestSequence && message) {
                message.textContent = error.message || 'El servicio no está disponible temporalmente.';
            }
        } finally {
            if (currentSequence === requestSequence) {
                consultButton.disabled = false;
            }
        }
    });
})();
