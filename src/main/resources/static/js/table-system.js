(() => {
  const menuState = { menu: null, trigger: null };

  function boot() {
    document.querySelectorAll('table').forEach(enhanceTable);
    normalizeBootstrapActionMenus();
    installMenuDelegation();
  }

  function enhanceTable(table) {
    if (table.dataset.tableSystem === 'true') return;
    table.dataset.tableSystem = 'true';
    table.classList.add('saas-table');

    const headers = [...table.querySelectorAll('thead th')];
    headers.forEach((header) => header.setAttribute('scope', 'col'));
    const actionIndex = headers.findIndex((header) => /actions?/i.test(header.textContent.trim()));
    if (actionIndex >= 0) table.classList.add('saas-management-table');

    if (!table.querySelector('caption')) {
      const caption = document.createElement('caption');
      const heading = table.closest('section, .card, main')?.querySelector('h1, h2, h3, h4, h5');
      caption.textContent = heading?.textContent.trim() || document.title || 'Management records';
      table.prepend(caption);
    }

    table.querySelectorAll('tbody tr').forEach((row) => {
      const cells = [...row.children];
      cells.forEach((cell, index) => {
        if (cell.tagName !== 'TD' || cell.hasAttribute('colspan')) return;
        cell.dataset.label = headers[index]?.textContent.trim() || '';
      });
      if (cells.length === 1 && cells[0].hasAttribute('colspan')) row.classList.add('saas-table-empty');
    });

    table.querySelectorAll('.badge').forEach(normalizeBadge);
  }

  function normalizeBadge(badge) {
    const status = badge.textContent.trim().toLowerCase().replace(/[\s_]+/g, '-');
    if (!status) return;
    badge.classList.add('saas-status-badge', `status-${status}`);
  }

  function normalizeBootstrapActionMenus() {
    document.querySelectorAll('table').forEach((table) => {
      const headers = [...table.querySelectorAll('thead th')];
      const index = headers.findIndex((header) => /actions?/i.test(header.textContent.trim()));
      if (index < 0) return;
      table.querySelectorAll('tbody tr').forEach((row) => {
        const cell = row.children[index];
        const dropdown = cell?.querySelector('.dropdown');
        if (!dropdown) return;
        const items = [...dropdown.querySelectorAll('.dropdown-menu > li > a, .dropdown-menu > li > form')];
        if (!items.length) return;

        cell.dataset.saasActions = 'true';
        const group = document.createElement('div');
        group.className = 'saas-row-actions';
        group.setAttribute('role', 'group');
        group.setAttribute('aria-label', dropdown.querySelector('button')?.getAttribute('aria-label') || 'Row actions');
        const secondary = [];

        items.forEach((item) => {
          const control = item.matches('form') ? item.querySelector('button, a') : item;
          const label = control?.textContent.trim() || control?.getAttribute('aria-label') || 'Action';
          if (/^view/i.test(label) || /^edit/i.test(label)) {
            control.className = `saas-action ${/^view/i.test(label) ? 'saas-action-view' : 'saas-action-edit'}`;
            control.setAttribute('aria-label', label);
            control.dataset.saasTooltip = label;
            group.append(item);
          } else secondary.push({ item, control, label });
        });

        if (secondary.length) group.append(createMenu(secondary));
        dropdown.replaceWith(group);
      });
    });
  }

  function createMenu(items) {
    const wrapper = document.createElement('div');
    wrapper.className = 'more-actions-wrapper';
    const trigger = document.createElement('button');
    trigger.type = 'button';
    trigger.className = 'saas-action more-actions-btn';
    trigger.setAttribute('aria-label', 'More actions');
    trigger.setAttribute('aria-expanded', 'false');
    trigger.setAttribute('aria-haspopup', 'menu');
    trigger.innerHTML = '<i class="fas fa-ellipsis-vertical"></i>';
    const menu = document.createElement('div');
    menu.className = 'more-actions-menu';
    menu.setAttribute('role', 'menu');
    menu.setAttribute('aria-hidden', 'true');
    items.forEach(({ item, control, label }) => {
      control.className = '';
      control.setAttribute('role', 'menuitem');
      if (/delete|remove|reject/i.test(label)) control.classList.add('table-danger-action');
      menu.append(item);
    });
    wrapper.append(trigger);
    document.body.append(menu);
    trigger._tableMenu = menu;
    menu._tableTrigger = trigger;
    return wrapper;
  }

  function installMenuDelegation() {
    document.addEventListener('click', (event) => {
      const trigger = event.target.closest('.more-actions-btn');
      if (trigger) {
        event.preventDefault();
        event.stopPropagation();
        const menu = trigger._tableMenu;
        if (!menu) return;
        const opening = menu !== menuState.menu;
        closeMenu();
        if (opening) openMenu(trigger, menu);
        return;
      }
      if (!event.target.closest('.more-actions-menu')) closeMenu();
    });
    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape') closeMenu(true);
      const menu = event.target.closest?.('.more-actions-menu');
      if (!menu || !['ArrowDown', 'ArrowUp'].includes(event.key)) return;
      event.preventDefault();
      const controls = [...menu.querySelectorAll('a, button')];
      const current = controls.indexOf(document.activeElement);
      const step = event.key === 'ArrowDown' ? 1 : -1;
      controls[(current + step + controls.length) % controls.length]?.focus();
    });
    window.addEventListener('resize', () => closeMenu(), { passive: true });
    window.addEventListener('scroll', () => closeMenu(), { passive: true, capture: true });
  }

  function openMenu(trigger, menu) {
    const rect = trigger.getBoundingClientRect();
    menu.classList.add('is-open');
    menu.setAttribute('aria-hidden', 'false');
    trigger.setAttribute('aria-expanded', 'true');
    const width = Math.max(200, menu.offsetWidth);
    menu.style.left = `${Math.min(innerWidth - width - 8, Math.max(8, rect.right - width))}px`;
    const fitsBelow = innerHeight - rect.bottom > Math.min(menu.scrollHeight + 12, 280);
    menu.style.top = fitsBelow ? `${rect.bottom + 7}px` : 'auto';
    menu.style.bottom = fitsBelow ? 'auto' : `${innerHeight - rect.top + 7}px`;
    menuState.menu = menu;
    menuState.trigger = trigger;
  }

  function closeMenu(restoreFocus = false) {
    if (!menuState.menu) return;
    menuState.menu.classList.remove('is-open');
    menuState.menu.setAttribute('aria-hidden', 'true');
    menuState.trigger?.setAttribute('aria-expanded', 'false');
    if (restoreFocus) menuState.trigger?.focus();
    menuState.menu = null;
    menuState.trigger = null;
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot);
  else boot();
})();
