(() => {
  if (window.bootstrap?.Tooltip) {
    document.querySelectorAll('.product-actions [data-bs-toggle="tooltip"]').forEach(element => new bootstrap.Tooltip(element, { boundary: document.body, trigger: 'hover focus' }));
  }

  const modalElement = document.getElementById('deleteProductModal');
  if (!modalElement || !window.bootstrap?.Modal) return;
  const modal = new bootstrap.Modal(modalElement);
  const confirmButton = modalElement.querySelector('[data-delete-product-confirm]');
  let pendingForm = null;

  document.querySelectorAll('form[data-product-delete]').forEach(form => {
    form.addEventListener('submit', event => {
      event.preventDefault();
      pendingForm = form;
      document.activeElement?.blur();
      modal.show();
    });
  });

  confirmButton?.addEventListener('click', () => {
    if (!pendingForm) return;
    confirmButton.disabled = true;
    confirmButton.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Deleting...';
    pendingForm.submit();
  });

  modalElement.addEventListener('hidden.bs.modal', () => {
    pendingForm = null;
    if (confirmButton) {
      confirmButton.disabled = false;
      confirmButton.innerHTML = '<i class="fas fa-trash-can"></i> Delete Product';
    }
  });
})();
