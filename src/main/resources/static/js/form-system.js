(() => {
  const boot = () => {
    [...document.forms]
      .filter((form) => {
        const fields = form.querySelectorAll('input:not([type=hidden]), select, textarea');
        const action = form.getAttribute('action') || location.pathname;
        return form.method.toLowerCase() !== 'get'
          && form.id !== 'checkoutForm'
          && !form.closest('td, .dropdown-menu')
          && fields.length >= 2
          && !/\/login(?:\/|$)/i.test(action);
      })
      .forEach(enhanceForm);
  };

  function enhanceForm(form) {
    form.classList.add('saas-record-form');
    addErrorSummary(form);
    connectFieldFeedback(form);
    enhancePasswords(form);
    enhanceImageInputs(form);

    form.addEventListener('submit', (event) => {
      form.classList.add('was-validated');
      if (!form.checkValidity()) {
        event.preventDefault();
        event.stopImmediatePropagation();
        form.querySelector(':invalid')?.focus();
        return;
      }

      const button = form.querySelector('button[type=submit], button:not([type])');
      if (button && !button.disabled) {
        const creating = /create|add/i.test(button.textContent);
        button.disabled = true;
        button.innerHTML = `<i class="fas fa-spinner fa-spin"></i> ${creating ? 'Creating...' : 'Saving...'}`;
      }
    }, true);
  }

  function addErrorSummary(form) {
    const errors = form.querySelectorAll('.is-invalid, .invalid-feedback:not(:empty), .field-error:not(:empty)');
    if (!errors.length || form.querySelector('.saas-error-summary')) return;

    const box = document.createElement('div');
    box.className = 'saas-error-summary';
    box.role = 'alert';
    box.innerHTML = '<i class="fas fa-circle-exclamation"></i><div><strong>We couldn\'t save this record.</strong><p>Please review the highlighted fields and try again.</p></div>';
    form.prepend(box);
  }

  function connectFieldFeedback(form) {
    form.querySelectorAll('input, select, textarea').forEach((field) => {
      if (!field.id && field.name) field.id = `field-${field.name.replace(/[^a-z0-9]+/gi, '-')}`;
      const error = field.parentElement?.querySelector('.invalid-feedback, .field-error');
      const help = field.parentElement?.querySelector('.form-text, .field-help');
      if (error && !error.id) error.id = `${field.id}-error`;
      if (help && !help.id) help.id = `${field.id}-help`;
      const descriptions = [help?.id, error?.id].filter(Boolean).join(' ');
      if (descriptions) field.setAttribute('aria-describedby', descriptions);
      if (field.classList.contains('is-invalid')) field.setAttribute('aria-invalid', 'true');
    });
  }

  function enhancePasswords(form) {
    form.querySelectorAll('input[type=password]').forEach((password, index) => {
      if (password.closest('.saas-password-wrap')) return;
      const wrap = document.createElement('div');
      wrap.className = 'saas-password-wrap';
      password.before(wrap);
      wrap.append(password);

      const toggle = document.createElement('button');
      toggle.type = 'button';
      toggle.className = 'saas-password-toggle';
      toggle.ariaLabel = 'Show password';
      toggle.innerHTML = '<i class="far fa-eye"></i>';
      wrap.append(toggle);
      toggle.addEventListener('click', () => {
        const show = password.type === 'password';
        password.type = show ? 'text' : 'password';
        toggle.ariaLabel = show ? 'Hide password' : 'Show password';
        toggle.innerHTML = `<i class="far fa-eye${show ? '-slash' : ''}"></i>`;
      });

      if (index === 0) addStrengthMeter(password, wrap);
    });
  }

  function addStrengthMeter(password, wrap) {
    const meter = document.createElement('div');
    meter.className = 'saas-strength';
    meter.innerHTML = '<span></span>';
    wrap.after(meter);
    const hint = document.createElement('small');
    hint.className = 'saas-password-help';
    hint.textContent = 'Use 8+ characters with upper and lowercase letters, a number, and a symbol.';
    meter.after(hint);
    password.addEventListener('input', () => {
      const value = password.value;
      const score = Number(value.length >= 8)
        + Number(/[a-z]/.test(value) && /[A-Z]/.test(value))
        + Number(/\d/.test(value))
        + Number(/[^\w]/.test(value));
      meter.className = `saas-strength ${score >= 4 ? 'strong' : score >= 2 ? 'medium' : 'weak'}`;
    });
  }

  function enhanceImageInputs(form) {
    form.querySelectorAll('input[type=file][accept*=image]').forEach((input) => {
      input.addEventListener('change', () => {
        const file = input.files?.[0];
        let preview = input.parentElement.querySelector('.saas-file-preview');
        if (!file) {
          preview?.remove();
          return;
        }
        if (!preview) {
          preview = document.createElement('div');
          preview.className = 'saas-file-preview';
          preview.innerHTML = '<img alt="Selected image preview"><div><strong></strong><small></small></div>';
          input.after(preview);
        }
        preview.querySelector('img').src = URL.createObjectURL(file);
        preview.querySelector('strong').textContent = file.name;
        preview.querySelector('small').textContent = `${(file.size / 1048576).toFixed(2)} MB`;
      });
    });
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot);
  else boot();
})();
