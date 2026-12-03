(() => {
    const editForm = document.querySelector('#editarEmpleadoForm');
    const pendingMessage = document.querySelector('#editPendingMessage');
    const photoInput = document.querySelector('#fotoPerfil');
    const photoStatus = document.querySelector('#fotoPerfilEstado');
    let photoPreview = document.querySelector('#fotoPerfilPreviewImage');
    const photoPreviewContainer = document.querySelector('#fotoPerfilPreviewContainer');
    const photoPreviewEmpty = document.querySelector('#fotoPerfilPreviewEmpty');
    const roles = document.querySelectorAll('input[name="roles"]');
    const rolesSelected = document.querySelector('#rolesSelected');
    let previewUrl = null;

    if (editForm && pendingMessage) {
        const initialState = new FormData(editForm);

        const hasChanges = () => {
            const currentState = new FormData(editForm);
            for (const [key, value] of currentState.entries()) {
                if (key === '_csrf') continue;
                if (value !== initialState.get(key)) return true;
            }
            return false;
        };

        editForm.addEventListener('input', () => {
            pendingMessage.classList.toggle('hidden', !hasChanges());
        });

        editForm.addEventListener('submit', () => {
            pendingMessage.classList.add('hidden');
        });
    }

    if (photoInput) {
        photoInput.addEventListener('change', () => {
            const selectedFile = photoInput.files && photoInput.files.length > 0 ? photoInput.files[0] : null;
            if (previewUrl) {
                URL.revokeObjectURL(previewUrl);
                previewUrl = null;
            }

            if (!selectedFile) {
                if (photoStatus) photoStatus.textContent = 'JPG o PNG · tamaño permitido según configuración';
                return;
            }

            previewUrl = URL.createObjectURL(selectedFile);
            if (!photoPreview && photoPreviewContainer) {
                photoPreview = document.createElement('img');
                photoPreview.id = 'fotoPerfilPreviewImage';
                photoPreview.className = 'max-h-52 rounded-lg object-cover';
                photoPreview.alt = 'Vista previa de la fotografía';
                photoPreviewContainer.appendChild(photoPreview);
            }

            if (photoPreview) {
                photoPreview.src = previewUrl;
                photoPreview.classList.remove('hidden');
            }
            if (photoPreviewEmpty) photoPreviewEmpty.classList.add('hidden');
            if (photoStatus) {
                photoStatus.textContent = `${selectedFile.name} · fotografía seleccionada`;
                photoStatus.classList.add('employee-upload-success');
            }
        });
    }

    const updateRoleCount = () => {
        if (!rolesSelected) return;
        const count = [...roles].filter((role) => role.checked).length;
        rolesSelected.textContent = count === 0
            ? 'Selecciona los roles necesarios.'
            : `${count} rol${count === 1 ? '' : 'es'} seleccionado${count === 1 ? '' : 's'}.`;
    };

    roles.forEach((role) => role.addEventListener('change', updateRoleCount));
    updateRoleCount();
})();
