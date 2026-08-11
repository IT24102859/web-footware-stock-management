(() => {
  const rows = Array.from(document.querySelectorAll('[data-movement-body] tr[data-movement]'));
  const normalize = value => String(value || '').trim().toUpperCase();
  const incoming = new Set(['INITIAL', 'ADD', 'PURCHASE', 'RETURN', 'RESTORE_DAMAGE']);
  const outgoing = new Set(['REDUCE', 'SALE']);
  const adjustments = new Set(['DAMAGE', 'CORRECT', 'SETTINGS_UPDATE']);

  const counts = rows.reduce((result, row) => {
    const type = normalize(row.dataset.movement);
    if (incoming.has(type)) result.in += 1;
    if (outgoing.has(type)) result.out += 1;
    if (adjustments.has(type)) result.adjust += 1;
    return result;
  }, { in: 0, out: 0, adjust: 0 });
  const setText = (selector, value) => { const element = document.querySelector(selector); if (element) element.textContent = value; };
  setText('[data-summary-in]', counts.in); setText('[data-summary-out]', counts.out); setText('[data-summary-adjust]', counts.adjust);

  rows.forEach(row => {
    const type = normalize(row.dataset.movement);
    const badge = row.querySelector('[data-movement-badge]');
    const quantity = row.querySelector('[data-quantity-movement]');
    if (badge) badge.classList.add(incoming.has(type) ? 'movement-in' : outgoing.has(type) ? 'movement-out' : adjustments.has(type) ? 'movement-damage' : 'movement-adjust');
    if (quantity) quantity.classList.add(incoming.has(type) ? 'quantity-in' : outgoing.has(type) || type === 'DAMAGE' ? 'quantity-out' : '');
  });

  document.querySelectorAll('[data-movement-date]').forEach(element => {
    const raw = element.getAttribute('datetime');
    if (!raw) { element.textContent = '-'; return; }
    const date = new Date(raw.replace(' ', 'T'));
    if (Number.isNaN(date.getTime())) return;
    element.textContent = new Intl.DateTimeFormat('en-GB', { day:'2-digit', month:'short', year:'numeric', hour:'2-digit', minute:'2-digit', hour12:true }).format(date).replace(',', ',');
  });

  const movementFilter = document.querySelector('[data-movement-type]');
  const clientEmpty = document.querySelector('[data-client-empty]');
  movementFilter?.addEventListener('change', () => {
    const selected = normalize(movementFilter.value);
    let visible = 0;
    rows.forEach(row => { const show = !selected || normalize(row.dataset.movement) === selected; row.hidden = !show; if (show) visible += 1; });
    if (clientEmpty) clientEmpty.hidden = visible !== 0;
  });

  const form = document.querySelector('[data-movement-filters]');
  form?.addEventListener('submit', event => {
    const from = form.querySelector('[name="fromDate"]').value;
    const to = form.querySelector('[name="toDate"]').value;
    const error = form.querySelector('[data-date-error]');
    if (from && to && from > to) { event.preventDefault(); error.hidden = false; form.querySelector('[name="fromDate"]').focus(); }
    else error.hidden = true;
  });
})();
