(function () {
  if (!document.querySelector('script[data-form-system]')) {
    const formSystem = document.createElement('script');
    formSystem.src = '/js/form-system.js'; formSystem.defer = true; formSystem.dataset.formSystem = '';
    document.head.appendChild(formSystem);
  }
  if (!document.querySelector('script[data-table-system]')) {
    const tableSystem = document.createElement('script');
    tableSystem.src = '/js/table-system.js';
    tableSystem.defer = true;
    tableSystem.dataset.tableSystem = '';
    document.head.appendChild(tableSystem);
  }
  if (!document.querySelector('script[data-feedback-system]')) {
    const feedbackSystem = document.createElement('script');
    feedbackSystem.src = '/js/feedback-system.js';
    feedbackSystem.defer = true;
    feedbackSystem.dataset.feedbackSystem = '';
    document.head.appendChild(feedbackSystem);
  }
  const ready = (fn) => {
    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', fn);
    } else {
      fn();
    }
  };

  ready(() => {
    enhanceTopBars();
    enhanceTables();
    enhanceForms();
    enhanceDashboards();
    enhanceInventoryCardViews();
    enhanceInventoryTables();
    enhanceStockForms();
    enhanceSalesHandling();
    animateCounters();
  });

  function enhanceTopBars() {
    const headers = document.querySelectorAll('.main-content > .d-flex:first-child');

    headers.forEach((header) => {
      if (header.dataset.premiumEnhanced === 'true') return;
      header.dataset.premiumEnhanced = 'true';

      const toolbar = header.querySelector('.btn-toolbar, .btn-group') || header;
      const actions = document.createElement('div');
      actions.className = 'premium-navbar-actions';

      const search = document.createElement('label');
      search.className = 'premium-search';
      search.innerHTML = '<i class="fas fa-search"></i><input type="search" aria-label="Search this page" placeholder="Search inventory, reports, suppliers...">';

      const notify = document.createElement('button');
      notify.className = 'premium-icon-btn';
      notify.type = 'button';
      notify.title = 'Notifications';
      notify.innerHTML = '<i class="fas fa-bell"></i>';

      const theme = document.createElement('button');
      theme.className = 'premium-icon-btn';
      theme.type = 'button';
      theme.title = 'Toggle theme';
      theme.innerHTML = '<i class="fas fa-moon"></i>';
      theme.addEventListener('click', () => {
        document.body.classList.toggle('premium-theme-light');
        theme.innerHTML = document.body.classList.contains('premium-theme-light')
          ? '<i class="fas fa-sun"></i>'
          : '<i class="fas fa-moon"></i>';
      });

      const user = document.createElement('span');
      user.className = 'premium-user-chip';
      user.innerHTML = '<span class="premium-avatar">U</span><span>User</span>';

      actions.append(search, notify, theme, user);
      toolbar.prepend(actions);

      const input = search.querySelector('input');
      input.addEventListener('input', () => filterPage(input.value));
    });
  }

  function enhanceTables() {
    document.querySelectorAll('.table-responsive').forEach((wrap) => {
      if (wrap.dataset.premiumSearch === 'true') return;
      const table = wrap.querySelector('table');
      if (!table) return;
      wrap.dataset.premiumSearch = 'true';

      const tools = document.createElement('div');
      tools.className = 'premium-table-tools';
      tools.innerHTML = '<label class="premium-search"><i class="fas fa-filter"></i><input type="search" aria-label="Filter table" placeholder="Filter table rows..."></label>';
      wrap.parentNode.insertBefore(tools, wrap);

      const input = tools.querySelector('input');
      input.addEventListener('input', () => filterRows(table, input.value));
    });
  }

  function enhanceForms() {
    document.querySelectorAll('.form-control, .form-select').forEach((control) => {
      if (!control.placeholder && control.id) {
        const label = document.querySelector(`label[for="${CSS.escape(control.id)}"]`);
        if (label) control.placeholder = label.textContent.trim();
      }
    });
  }

  function filterRows(table, value) {
    const query = normalize(value);
    table.querySelectorAll('tbody tr').forEach((row) => {
      row.classList.toggle('premium-hidden', query && !normalize(row.textContent).includes(query));
    });
  }

  function filterPage(value) {
    const query = normalize(value);
    document.querySelectorAll('.card:not(.modal .card), tbody tr').forEach((item) => {
      item.classList.toggle('premium-hidden', query && !normalize(item.textContent).includes(query));
    });
  }

  function normalize(value) {
    return String(value || '').toLowerCase().replace(/\s+/g, ' ').trim();
  }

  function animateCounters() {
    const counters = Array.from(document.querySelectorAll('.card h2, .card h3, .card h4')).filter((node) => {
      return /^\s*[$£€]?\d[\d,]*(\.\d+)?\s*$/.test(node.textContent || '');
    });

    counters.forEach((node) => {
      const raw = node.textContent.trim();
      const prefix = raw.match(/^[^\d]*/)?.[0] || '';
      const number = Number(raw.replace(/[^\d.]/g, ''));
      if (!Number.isFinite(number)) return;

      const duration = 750;
      const start = performance.now();
      const decimals = raw.includes('.') ? 2 : 0;

      const tick = (now) => {
        const progress = Math.min((now - start) / duration, 1);
        const eased = 1 - Math.pow(1 - progress, 3);
        node.textContent = `${prefix}${(number * eased).toLocaleString(undefined, {
          maximumFractionDigits: decimals,
          minimumFractionDigits: decimals
        })}`;
        if (progress < 1) requestAnimationFrame(tick);
      };

      requestAnimationFrame(tick);
    });
  }

  function enhanceInventoryTables() {
    const table = document.querySelector('#stockTable');
    if (!table || table.dataset.inventoryEnhanced === 'true') return;
    table.dataset.inventoryEnhanced = 'true';

    const card = table.closest('.inventory-dashboard-card') || table.closest('.card');
    card?.classList.add('inventory-loading');

    const tbody = table.tBodies[0];
    const allRows = Array.from(tbody?.rows || []);
    const state = { page: 1, perPage: 8, rows: allRows.slice() };

    allRows.forEach((row) => {
      const status = row.dataset.status || getCellText(row, 13);
      if (status === 'Low Stock') row.classList.add('inventory-low-stock');
      if (status === 'Out of Stock') row.classList.add('inventory-out-stock');
    });

    hydrateFilterOptions(allRows);
    bindInventoryControls();
    setTimeout(() => {
      card?.classList.remove('inventory-loading');
      applyInventoryState();
    }, 280);

    window.filterStocks = function (filter) {
      const status = document.querySelector('[data-inventory-filter="status"]');
      if (status) {
        status.value = filter === 'low' ? 'Low Stock' : filter === 'out' ? 'Out of Stock' : '';
        state.page = 1;
        applyInventoryState();
      }
    };

    function bindInventoryControls() {
      document.querySelectorAll('[data-inventory-search], [data-inventory-filter], [data-price-min], [data-price-max], [data-inventory-sort]').forEach((control) => {
        control.addEventListener('input', () => {
          state.page = 1;
          applyInventoryState();
        });
        control.addEventListener('change', () => {
          state.page = 1;
          applyInventoryState();
        });
      });

      document.querySelector('[data-export-excel]')?.addEventListener('click', () => exportInventoryExcel(state.rows));
      document.querySelector('[data-export-pdf]')?.addEventListener('click', () => exportInventoryPdf(state.rows));
    }

    function hydrateFilterOptions(rows) {
      const filters = {
        category: new Set(),
        brand: new Set(),
        supplier: new Set(),
        size: new Set()
      };

      rows.forEach((row) => {
        Object.keys(filters).forEach((key) => {
          const value = row.dataset[key];
          if (value) filters[key].add(value);
        });
      });

      Object.entries(filters).forEach(([key, values]) => {
        const select = document.querySelector(`[data-inventory-filter="${key}"]`);
        if (!select) return;
        Array.from(values).sort().forEach((value) => {
          if (Array.from(select.options).some((option) => option.value === value)) return;
          const option = document.createElement('option');
          option.value = value;
          option.textContent = value;
          select.appendChild(option);
        });
      });
    }

    function applyInventoryState() {
      const query = normalize(document.querySelector('[data-inventory-search]')?.value);
      const minPrice = Number(document.querySelector('[data-price-min]')?.value || Number.NEGATIVE_INFINITY);
      const maxPrice = Number(document.querySelector('[data-price-max]')?.value || Number.POSITIVE_INFINITY);
      const sort = document.querySelector('[data-inventory-sort]')?.value || '';
      const filterValues = {};

      document.querySelectorAll('[data-inventory-filter]').forEach((filter) => {
        filterValues[filter.dataset.inventoryFilter] = filter.value;
      });

      let rows = allRows.filter((row) => {
        const text = normalize(row.textContent);
        const price = Number(row.dataset.price || 0);
        const matchesQuery = !query || text.includes(query);
        const matchesPrice = price >= minPrice && price <= maxPrice;
        const matchesFilters = Object.entries(filterValues).every(([key, value]) => !value || row.dataset[key] === value);
        return matchesQuery && matchesPrice && matchesFilters;
      });

      if (sort) {
        const [field, direction] = sort.split('-');
        rows = rows.sort((a, b) => {
          const left = Number(a.dataset[field] || 0);
          const right = Number(b.dataset[field] || 0);
          return direction === 'asc' ? left - right : right - left;
        });
      }

      state.rows = rows;
      const totalPages = Math.max(1, Math.ceil(rows.length / state.perPage));
      state.page = Math.min(state.page, totalPages);
      const start = (state.page - 1) * state.perPage;
      const visible = new Set(rows.slice(start, start + state.perPage));

      allRows.forEach((row) => {
        row.classList.toggle('premium-hidden', !visible.has(row));
      });

      renderPagination(totalPages, rows.length);
    }

    function renderPagination(totalPages, totalRows) {
      let pagination = card?.querySelector('.inventory-pagination');
      if (!pagination) {
        pagination = document.createElement('div');
        pagination.className = 'inventory-pagination';
        table.closest('.table-responsive')?.after(pagination);
      }

      const start = totalRows === 0 ? 0 : (state.page - 1) * state.perPage + 1;
      const end = Math.min(state.page * state.perPage, totalRows);
      const pageButtons = Array.from({ length: totalPages }, (_, index) => index + 1)
        .slice(Math.max(0, state.page - 3), Math.max(5, state.page + 2))
        .map((page) => `<button type="button" class="btn btn-sm ${page === state.page ? 'btn-primary' : 'btn-outline-primary'}" data-page="${page}">${page}</button>`)
        .join('');

      pagination.innerHTML = `
        <span>Showing ${start}-${end} of ${totalRows} items</span>
        <div class="inventory-page-buttons">
          <button type="button" class="btn btn-sm btn-outline-primary" data-page-prev ${state.page === 1 ? 'disabled' : ''}>Prev</button>
          ${pageButtons}
          <button type="button" class="btn btn-sm btn-outline-primary" data-page-next ${state.page === totalPages ? 'disabled' : ''}>Next</button>
        </div>
      `;

      pagination.querySelectorAll('[data-page]').forEach((button) => {
        button.addEventListener('click', () => {
          state.page = Number(button.dataset.page);
          applyInventoryState();
        });
      });
      pagination.querySelector('[data-page-prev]')?.addEventListener('click', () => {
        state.page = Math.max(1, state.page - 1);
        applyInventoryState();
      });
      pagination.querySelector('[data-page-next]')?.addEventListener('click', () => {
        state.page = Math.min(totalPages, state.page + 1);
        applyInventoryState();
      });
    }

    function exportInventoryExcel(rows) {
      const csv = buildInventoryCsv(rows);
      const blob = new Blob([csv], { type: 'application/vnd.ms-excel;charset=utf-8;' });
      const link = document.createElement('a');
      link.href = URL.createObjectURL(blob);
      link.download = `inventory-stock-${new Date().toISOString().slice(0, 10)}.xls`;
      link.click();
      URL.revokeObjectURL(link.href);
    }

    function exportInventoryPdf(rows) {
      const printable = window.open('', '_blank');
      if (!printable) return;
      printable.document.write(`
        <html>
          <head>
            <title>Inventory Stock Report</title>
            <style>
              body { font-family: Inter, Arial, sans-serif; padding: 24px; color: #0f172a; }
              table { width: 100%; border-collapse: collapse; font-size: 11px; }
              th, td { border: 1px solid #cbd5e1; padding: 8px; text-align: left; }
              th { background: #0f172a; color: white; }
              h1 { margin-bottom: 4px; }
              p { color: #475569; }
            </style>
          </head>
          <body>
            <h1>Inventory Stock Report</h1>
            <p>Generated ${new Date().toLocaleString()}</p>
            <table>
              <thead><tr>${Array.from(table.tHead.rows[0].cells).slice(1, -1).map((cell) => `<th>${cell.textContent.trim()}</th>`).join('')}</tr></thead>
              <tbody>${rows.map((row) => `<tr>${Array.from(row.cells).slice(1, -1).map((cell) => `<td>${cell.innerText.trim()}</td>`).join('')}</tr>`).join('')}</tbody>
            </table>
          </body>
        </html>
      `);
      printable.document.close();
      printable.focus();
      printable.print();
    }

    function buildInventoryCsv(rows) {
      const headings = Array.from(table.tHead.rows[0].cells).slice(1, -1).map((cell) => cell.textContent.trim());
      const body = rows.map((row) => Array.from(row.cells).slice(1, -1).map((cell) => quoteCsv(cell.innerText.trim())).join(','));
      return [headings.map(quoteCsv).join(','), ...body].join('\n');
    }

    function quoteCsv(value) {
      return `"${String(value).replace(/"/g, '""')}"`;
    }

    function getCellText(row, index) {
      return row.cells[index]?.innerText?.trim() || '';
    }
  }

  function enhanceInventoryCardViews() {
    if (document.querySelector('#stockTable')) return;
    const cards = Array.from(document.querySelectorAll('.product-card'));
    if (!cards.length) return;

    const sourceRow = cards[0].closest('.row');
    const main = document.querySelector('.main-content');
    if (!sourceRow || !main) return;

    const shell = document.createElement('div');
    shell.className = 'card inventory-dashboard-card';
    shell.innerHTML = `
      <div class="card-header d-flex justify-content-between align-items-center">
        <h5 class="mb-0"><i class="fas fa-boxes me-2"></i>View Stock Inventory</h5>
        <a href="/sales-assistant/sales/process" class="btn btn-primary"><i class="fas fa-shopping-cart me-2"></i>Start New Sale</a>
      </div>
      <div class="card-body">
        <div class="inventory-toolbar" data-inventory-toolbar>
          <div class="inventory-search"><i class="fas fa-search"></i><input type="search" class="form-control" data-inventory-search placeholder="Search product name, Product ID, barcode..."></div>
          <select class="form-select" data-inventory-filter="category"><option value="">All categories</option></select>
          <select class="form-select" data-inventory-filter="brand"><option value="">All brands</option></select>
          <select class="form-select" data-inventory-filter="supplier"><option value="">All suppliers</option></select>
          <select class="form-select" data-inventory-filter="status"><option value="">All status</option><option value="In Stock">In Stock</option><option value="Low Stock">Low Stock</option><option value="Out of Stock">Out of Stock</option></select>
          <select class="form-select" data-inventory-filter="size"><option value="">All sizes</option></select>
          <input type="number" class="form-control" data-price-min placeholder="Min price">
          <input type="number" class="form-control" data-price-max placeholder="Max price">
          <select class="form-select" data-inventory-sort><option value="">Sort by</option><option value="quantity-asc">Quantity low to high</option><option value="quantity-desc">Quantity high to low</option><option value="price-asc">Price low to high</option><option value="price-desc">Price high to low</option></select>
          <div class="btn-group inventory-export-actions">
            <button type="button" class="btn btn-outline-success btn-sm" data-export-excel><i class="fas fa-file-excel me-1"></i>Excel</button>
            <button type="button" class="btn btn-outline-danger btn-sm" data-export-pdf><i class="fas fa-file-pdf me-1"></i>PDF</button>
          </div>
        </div>
        <div class="inventory-skeleton" aria-hidden="true"><span></span><span></span><span></span></div>
        <div class="table-responsive">
          <table class="table table-hover" id="stockTable">
            <thead class="table-dark">
              <tr>
                <th>Image</th><th>Product Name</th><th>Product ID</th><th>Barcode</th><th>Category</th><th>Brand</th><th>Size</th><th>Colour</th><th>Supplier</th><th>Purchase Price</th><th>Selling Price</th><th>Available Qty</th><th>Reserved Qty</th><th>Minimum Stock Level</th><th>Reorder Level</th><th>Status</th><th>Last Updated</th><th>Actions</th>
              </tr>
            </thead>
            <tbody></tbody>
          </table>
        </div>
      </div>
    `;

    const tbody = shell.querySelector('tbody');
    cards.forEach((card) => {
      const image = card.querySelector('img')?.getAttribute('src') || '';
      const name = card.querySelector('.card-title')?.textContent?.trim() || 'Product';
      const detailText = card.querySelector('.card-text')?.textContent || '';
      const parts = detailText.split(/(?:•|â€¢)/).map((part) => part.trim()).filter(Boolean);
      const sku = parts[0] || name.replace(/\s+/g, '-').toUpperCase();
      const category = parts[1] || 'Uncategorized';
      const gender = parts[2] || '';
      const priceText = card.querySelector('.h5')?.textContent?.trim() || 'LKR 0.00';
      const price = Number(priceText.replace(/[^\d.]/g, '')) || 0;
      const qtyText = card.querySelector('.badge')?.textContent || '';
      const quantity = Number(qtyText.replace(/[^\d]/g, '')) || 0;
      const status = card.querySelector('.alert')?.textContent?.trim()?.replace(/\s+/g, ' ') || (quantity === 0 ? 'Out of Stock' : quantity <= 10 ? 'Low Stock' : 'In Stock');
      const min = 10;
      const width = Math.min(100, Math.round((quantity * 100) / (min * 5)));
      const action = card.querySelector('a.btn')?.getAttribute('href') || '/sales-assistant/sales/process';
      const row = document.createElement('tr');
      row.dataset.product = name;
      row.dataset.sku = sku;
      row.dataset.barcode = sku;
      row.dataset.category = category;
      row.dataset.brand = 'Unassigned';
      row.dataset.size = 'Standard';
      row.dataset.color = 'N/A';
      row.dataset.supplier = 'Unassigned';
      row.dataset.price = String(price);
      row.dataset.quantity = String(quantity);
      row.dataset.reserved = '0';
      row.dataset.min = String(min);
      row.dataset.reorder = String(min);
      row.dataset.status = status;
      row.innerHTML = `
        <td>${image ? `<img src="${image}" class="product-image" alt="${escapeHtml(name)}">` : '<div class="product-image-placeholder"><i class="fas fa-shoe-prints fa-lg"></i></div>'}</td>
        <td><div class="inventory-product-name"><strong>${escapeHtml(name)}</strong><small>${escapeHtml(gender)}</small></div></td>
        <td>${escapeHtml(sku)}</td>
        <td><span class="barcode-chip">${escapeHtml(sku)}</span></td>
        <td><span class="badge bg-secondary">${escapeHtml(category)}</span></td>
        <td>Unassigned</td>
        <td>Standard</td>
        <td>N/A</td>
        <td>Unassigned</td>
        <td>${escapeHtml(priceText)}</td>
        <td>${escapeHtml(priceText)}</td>
        <td><div class="stock-progress-wrap"><div class="stock-progress-meta"><strong>${quantity}</strong><span>of ${min * 5}</span></div><div class="stock-progress"><span class="${status === 'Out of Stock' ? 'danger' : status === 'Low Stock' ? 'warning' : 'success'}" style="--stock-width:${width}%"></span></div></div></td>
        <td>0</td>
        <td>${min}</td>
        <td>${min}</td>
        <td><span class="badge ${status === 'Out of Stock' ? 'bg-danger' : status === 'Low Stock' ? 'bg-warning' : 'bg-success'}">${escapeHtml(status)}</span></td>
        <td>${new Date().toLocaleDateString()}</td>
        <td><a href="${action}" class="btn btn-primary btn-sm"><i class="fas fa-shopping-cart me-1"></i>Add</a></td>
      `;
      tbody.appendChild(row);
    });

    sourceRow.before(shell);
    sourceRow.classList.add('premium-hidden');
  }

  function escapeHtml(value) {
    return String(value ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }

  function enhanceDashboards() {
    const main = document.querySelector('.main-content');
    const title = document.querySelector('title, h1');
    if (!main || !/dashboard/i.test(title?.textContent || '')) return;
    if (main.querySelector('.premium-dashboard-grid')) return;

    const statNumbers = Array.from(main.querySelectorAll('.card h2, .card h3, .card h4'))
      .map((node) => Number((node.textContent || '').replace(/[^\d.]/g, '')))
      .filter((value) => Number.isFinite(value) && value >= 0)
      .slice(0, 8);

    const values = statNumbers.length ? statNumbers : [42, 64, 38, 82, 56, 73];
    const max = Math.max(...values, 1);
    const bars = values.map((value, index) => {
      const height = Math.max(16, Math.round((value / max) * 100));
      return `<span class="premium-bar" style="height:${height}%; animation-delay:${index * 70}ms" title="${value}"></span>`;
    }).join('');

    const quickLinks = Array.from(document.querySelectorAll('.sidebar .nav-link'))
      .filter((link) => link.getAttribute('href') || link.getAttribute('th:href'))
      .slice(0, 5)
      .map((link) => {
        const icon = link.querySelector('i')?.outerHTML || '<i class="fas fa-arrow-right"></i>';
        const text = normalize(link.textContent).replace(/\d+$/, '').trim() || 'Open';
        const href = link.getAttribute('href') || '#';
        const thHref = link.getAttribute('th:href');
        return `<a ${thHref ? `th:href="${thHref}"` : `href="${href}"`}>${icon}<span>${text}</span></a>`;
      }).join('');

    const activities = Array.from(main.querySelectorAll('.card-header h5, .alert strong, tbody tr strong'))
      .slice(0, 4)
      .map((node) => `<li><span class="premium-dot"></span><span>${node.textContent.trim()}</span></li>`)
      .join('') || '<li><span class="premium-dot"></span><span>Inventory workspace is ready</span></li>';

    const grid = document.createElement('section');
    grid.className = 'premium-dashboard-grid';
    grid.innerHTML = `
      <div class="premium-panel">
        <div class="premium-panel-title">
          <h5><i class="fas fa-chart-column me-2 text-info"></i>Sales & Inventory Pulse</h5>
          <span class="badge bg-primary">Live overview</span>
        </div>
        <div class="premium-chart" aria-label="Dashboard performance chart">${bars}</div>
      </div>
      <div class="premium-panel">
        <div class="premium-panel-title">
          <h5><i class="fas fa-bolt me-2 text-warning"></i>Quick Actions</h5>
        </div>
        <div class="premium-quick-list">${quickLinks}</div>
        <hr class="border-secondary opacity-25">
        <div class="premium-panel-title mb-2">
          <h5><i class="fas fa-clock-rotate-left me-2 text-success"></i>Recent Activity</h5>
        </div>
        <ul class="premium-activity-list">${activities}</ul>
      </div>
    `;

    const firstRow = Array.from(main.children).find((child) => child.classList?.contains('row'));
    if (firstRow) {
      main.insertBefore(grid, firstRow.nextSibling);
    } else {
      main.appendChild(grid);
    }
  }

  function enhanceStockForms() {
    const form = document.querySelector('form[action*="/warehouse-supervisor/stocks/add"], form[action*="/warehouse-supervisor/stocks/update"]');
    if (!form || form.dataset.stockFormEnhanced === 'true') return;
    form.dataset.stockFormEnhanced = 'true';

    const card = form.closest('.card');
    card?.classList.add('premium-stock-form-card');

    const isEdit = Boolean(form.querySelector('input[name="id"]'));
    const itemName = form.querySelector('#itemName');
    const itemId = form.querySelector('#itemId');
    const type = form.querySelector('#type');
    const price = form.querySelector('#price');
    const threshold = form.querySelector('#lowStockThreshold');
    const imagePath = form.querySelector('#imagePath');

    const validation = document.createElement('div');
    validation.className = 'premium-validation-summary';
    validation.innerHTML = '<i class="fas fa-circle-exclamation me-2"></i><span>Please complete the highlighted fields before saving.</span>';
    form.prepend(validation);

    const upload = document.createElement('section');
    upload.className = 'premium-form-section';
    upload.innerHTML = `
      <div class="premium-section-title"><i class="fas fa-cloud-arrow-up"></i><span>Product Image</span></div>
      <div class="premium-upload-zone" data-upload-zone>
        <input type="file" accept="image/*" data-product-upload aria-label="Upload product image">
        <div data-upload-empty>
          <span class="premium-upload-icon"><i class="fas fa-image fa-2x"></i></span>
          <h6>Drag & drop product image</h6>
          <p class="mb-1">or click to preview an image from your computer</p>
          <small class="text-muted">Backend still saves the Image URL field below.</small>
        </div>
        <img class="premium-image-preview premium-hidden" data-image-preview alt="Product preview">
      </div>
      <small class="premium-field-hint">To persist an image with the current backend, paste a public image URL in the existing Image URL field.</small>
    `;
    form.insertBefore(upload, form.firstElementChild?.nextSibling || form.firstChild);

    const details = document.createElement('section');
    details.className = 'premium-form-section';
    details.innerHTML = `
      <div class="premium-section-title"><i class="fas fa-barcode"></i><span>Extended Product Details</span></div>
      <div class="premium-form-grid">
        <div>
          <label class="form-label" for="premiumSku">SKU</label>
          <div class="input-group">
            <input type="text" id="premiumSku" class="form-control" readonly value="${escapeHtml(itemId?.value || '')}" placeholder="Auto-generated">
            <button class="btn btn-outline-primary" type="button" data-generate-sku><i class="fas fa-wand-magic-sparkles"></i></button>
          </div>
          <span class="premium-field-hint">Display-only. Existing backend controls saved item ID.</span>
        </div>
        <div>
          <label class="form-label" for="premiumBarcode">Barcode</label>
          <input type="text" id="premiumBarcode" class="form-control" placeholder="Auto from SKU">
        </div>
        <div>
          <label class="form-label" for="premiumCategory">Category</label>
          <select id="premiumCategory" class="form-select">
            <option value="">Select category</option>
            <option value="FLIP_FLOPS">Flip Flops</option>
            <option value="SLIPPERS">Slippers</option>
            <option value="SHOES">Shoes</option>
            <option value="SANDALS">Sandals</option>
          </select>
        </div>
        <div>
          <label class="form-label" for="premiumBrand">Brand</label>
          <select id="premiumBrand" class="form-select">
            <option>Unassigned</option><option>Nike</option><option>Adidas</option><option>Bata</option><option>Puma</option><option>Clarks</option>
          </select>
        </div>
        <div>
          <label class="form-label" for="premiumSize">Size</label>
          <select id="premiumSize" class="form-select">
            <option>Standard</option><option>UK 5</option><option>UK 6</option><option>UK 7</option><option>UK 8</option><option>UK 9</option><option>UK 10</option><option>UK 11</option>
          </select>
        </div>
        <div>
          <label class="form-label" for="premiumColor">Color</label>
          <select id="premiumColor" class="form-select">
            <option>N/A</option><option>Black</option><option>Brown</option><option>White</option><option>Blue</option><option>Red</option><option>Grey</option>
          </select>
        </div>
        <div>
          <label class="form-label" for="premiumSupplier">Supplier</label>
          <select id="premiumSupplier" class="form-select">
            <option>Unassigned</option><option>Primary Supplier</option><option>Local Vendor</option><option>Imported Stock</option>
          </select>
        </div>
        <div>
          <label class="form-label" for="premiumCostPrice">Cost Price</label>
          <input type="number" id="premiumCostPrice" class="form-control" min="0" step="0.01" placeholder="0.00">
        </div>
        <div>
          <label class="form-label" for="premiumSellingPrice">Selling Price</label>
          <input type="number" id="premiumSellingPrice" class="form-control" min="0" step="0.01" placeholder="0.00">
          <span class="premium-field-hint">Synced to existing Price field.</span>
        </div>
        <div>
          <label class="form-label" for="premiumDiscountPrice">Discount Price</label>
          <input type="number" id="premiumDiscountPrice" class="form-control" min="0" step="0.01" placeholder="Optional">
        </div>
        <div>
          <label class="form-label" for="premiumLocation">Stock Location</label>
          <input type="text" id="premiumLocation" class="form-control" placeholder="Warehouse A / Shelf 01">
        </div>
        <div>
          <label class="form-label" for="premiumStatus">Product Status</label>
          <select id="premiumStatus" class="form-select">
            <option>Active</option><option>Draft</option><option>Discontinued</option><option>Archived</option>
          </select>
        </div>
        <div class="full">
          <label class="form-label" for="premiumDescription">Product Description</label>
          <textarea id="premiumDescription" class="form-control" rows="3" placeholder="Add materials, fit, collection notes, or internal stock notes..."></textarea>
        </div>
      </div>
    `;

    const actions = form.querySelector('.d-flex.justify-content-between');
    form.insertBefore(details, actions || null);

    const category = details.querySelector('#premiumCategory');
    const sellingPrice = details.querySelector('#premiumSellingPrice');
    const sku = details.querySelector('#premiumSku');
    const barcode = details.querySelector('#premiumBarcode');

    if (type && category) {
      category.value = type.value || '';
      category.addEventListener('change', () => {
        type.value = category.value;
        type.dispatchEvent(new Event('change', { bubbles: true }));
      });
      type.addEventListener('change', () => category.value = type.value);
    }

    if (price && sellingPrice) {
      sellingPrice.value = price.value || '';
      sellingPrice.addEventListener('input', () => {
        price.value = sellingPrice.value;
        price.dispatchEvent(new Event('input', { bubbles: true }));
      });
      price.addEventListener('input', () => sellingPrice.value = price.value);
    }

    const generateSku = () => {
      const base = normalize(itemName?.value || 'STOCK').replace(/[^a-z0-9 ]/g, '').split(' ').filter(Boolean).map((part) => part.slice(0, 3)).join('').toUpperCase() || 'STK';
      const cat = (type?.value || category?.value || 'GEN').slice(0, 3).toUpperCase();
      const suffix = isEdit && itemId?.value ? itemId.value : Math.floor(1000 + Math.random() * 9000);
      const next = `${cat}-${base}-${suffix}`;
      sku.value = next;
      barcode.value = next.replace(/-/g, '');
    };

    details.querySelector('[data-generate-sku]')?.addEventListener('click', generateSku);
    itemName?.addEventListener('input', () => {
      if (!isEdit || !sku.value) generateSku();
    });
    type?.addEventListener('change', () => {
      if (!isEdit || !sku.value) generateSku();
    });
    if (!sku.value) generateSku();
    if (!barcode.value) barcode.value = sku.value.replace(/-/g, '');

    const zone = upload.querySelector('[data-upload-zone]');
    const fileInput = upload.querySelector('[data-product-upload]');
    const preview = upload.querySelector('[data-image-preview]');
    const empty = upload.querySelector('[data-upload-empty]');

    const showPreview = (src) => {
      if (!src) return;
      preview.src = src;
      preview.classList.remove('premium-hidden');
      empty.classList.add('premium-hidden');
    };

    if (imagePath?.value) showPreview(imagePath.value);
    imagePath?.addEventListener('input', () => showPreview(imagePath.value));

    ['dragenter', 'dragover'].forEach((eventName) => zone.addEventListener(eventName, (event) => {
      event.preventDefault();
      zone.classList.add('drag-over');
    }));
    ['dragleave', 'drop'].forEach((eventName) => zone.addEventListener(eventName, (event) => {
      event.preventDefault();
      zone.classList.remove('drag-over');
    }));
    zone.addEventListener('drop', (event) => {
      const file = event.dataTransfer.files?.[0];
      if (file) previewLocalFile(file);
    });
    fileInput?.addEventListener('change', () => {
      const file = fileInput.files?.[0];
      if (file) previewLocalFile(file);
    });

    function previewLocalFile(file) {
      if (!file.type.startsWith('image/')) return;
      showPreview(URL.createObjectURL(file));
    }

    form.addEventListener('submit', (event) => {
      validation.classList.remove('show');
      const required = Array.from(form.querySelectorAll('[required]'));
      const invalid = required.filter((field) => !field.value);
      const discount = Number(details.querySelector('#premiumDiscountPrice')?.value || 0);
      const sell = Number(sellingPrice?.value || price?.value || 0);
      const qty = Number(form.querySelector('#quantity')?.value || 0);
      const min = Number(threshold?.value || 0);

      if (discount && sell && discount > sell) {
        invalid.push(details.querySelector('#premiumDiscountPrice'));
        validation.querySelector('span').textContent = 'Discount price cannot be higher than selling price.';
      } else if (qty < 0 || min < 0) {
        validation.querySelector('span').textContent = 'Quantity and minimum stock cannot be negative.';
      } else {
        validation.querySelector('span').textContent = 'Please complete the highlighted fields before saving.';
      }

      if (invalid.length || qty < 0 || min < 0 || (discount && sell && discount > sell)) {
        event.preventDefault();
        validation.classList.add('show');
        invalid.filter(Boolean).forEach((field) => field.classList.add('is-invalid'));
        invalid.find(Boolean)?.focus();
        return;
      }

      showSuccessBurst(isEdit ? 'Updating stock' : 'Saving stock');
    });

    form.querySelectorAll('input, select, textarea').forEach((field) => {
      field.addEventListener('input', () => field.classList.remove('is-invalid'));
      field.addEventListener('change', () => field.classList.remove('is-invalid'));
    });
  }

  function showSuccessBurst(text) {
    const burst = document.createElement('div');
    burst.className = 'premium-success-burst';
    burst.innerHTML = `<div><i class="fas fa-circle-check"></i><strong>${escapeHtml(text)}</strong></div>`;
    document.body.appendChild(burst);
    setTimeout(() => burst.remove(), 2600);
  }

  function enhanceSalesHandling() {
    const salesForm = document.querySelector('#salesForm[action*="/sales-assistant/sales/process"]');
    if (!salesForm || salesForm.dataset.salesEnhanced === 'true') return;
    salesForm.dataset.salesEnhanced = 'true';

    const productContainer = document.querySelector('.col-md-8 .card .card-body');
    const productCards = Array.from(document.querySelectorAll('.product-card[id^="product_"]'));
    if (productContainer && productCards.length) {
      const tools = document.createElement('div');
      tools.className = 'premium-form-section mb-4';
      tools.innerHTML = `
        <div class="premium-section-title"><i class="fas fa-magnifying-glass"></i><span>Product Search</span></div>
        <div class="inventory-search">
          <i class="fas fa-barcode"></i>
          <input type="search" class="form-control" data-sales-product-search placeholder="Search products by name or barcode...">
        </div>
      `;
      productContainer.prepend(tools);
      tools.querySelector('[data-sales-product-search]').addEventListener('input', (event) => {
        const query = normalize(event.target.value);
        productCards.forEach((card) => {
          card.closest('[class*="col-"]')?.classList.toggle('premium-hidden', query && !normalize(card.textContent).includes(query));
        });
      });
    }

    const cartColumn = document.querySelector('.col-md-4, .col-lg-4');
    const checkoutPanel = document.createElement('div');
    checkoutPanel.className = 'card mt-4';
    checkoutPanel.innerHTML = `
      <div class="card-header"><h5 class="mb-0"><i class="fas fa-credit-card me-2"></i>Payment & Checkout</h5></div>
      <div class="card-body">
        <div class="row g-3">
          <div class="col-12">
            <label class="form-label">Customer Name</label>
            <input class="form-control" data-sale-customer-name placeholder="Walk-in Customer">
          </div>
          <div class="col-md-6">
            <label class="form-label">Customer Phone</label>
            <input class="form-control" data-sale-customer-phone placeholder="Optional">
          </div>
          <div class="col-md-6">
            <label class="form-label">Customer Email</label>
            <input type="email" class="form-control" data-sale-customer-email placeholder="Optional">
          </div>
          <div class="col-md-6">
            <label class="form-label">Payment Method</label>
            <select class="form-select" data-sale-payment>
              <option value="CASH">Cash</option>
              <option value="CARD">Card</option>
              <option value="ONLINE">Online</option>
            </select>
          </div>
          <div class="col-md-3">
            <label class="form-label">Discount</label>
            <input type="number" min="0" step="0.01" class="form-control" data-sale-discount value="0">
          </div>
          <div class="col-md-3">
            <label class="form-label">Tax %</label>
            <input type="number" min="0" step="0.01" class="form-control" data-sale-tax-rate value="0">
          </div>
        </div>
        <div class="mt-3 rounded-4 border border-white border-opacity-10 p-3">
          <div class="d-flex justify-content-between"><span>Calculated Tax</span><strong data-sale-tax-preview>LKR 0.00</strong></div>
          <div class="d-flex justify-content-between mt-2"><span>Grand Total</span><strong data-sale-grand-preview>LKR 0.00</strong></div>
        </div>
      </div>
    `;

    const processButton = Array.from(document.querySelectorAll('button')).find((button) => /Process Sale/i.test(button.textContent));
    processButton?.closest('.d-grid')?.before(checkoutPanel);
    if (!processButton && cartColumn) cartColumn.appendChild(checkoutPanel);

    ['customerName', 'customerPhone', 'customerEmail', 'paymentMethod', 'discountAmount', 'taxAmount'].forEach((name) => {
      if (!salesForm.querySelector(`[name="${name}"]`)) {
        const input = document.createElement('input');
        input.type = 'hidden';
        input.name = name;
        salesForm.appendChild(input);
      }
    });

    const refreshTotals = () => {
      const subtotal = getCartSubtotal();
      const manualDiscount = Number(document.querySelector('[data-sale-discount]')?.value || 0);
      const taxRate = Number(document.querySelector('[data-sale-tax-rate]')?.value || 0);
      const tax = Math.max(0, (subtotal - manualDiscount) * (taxRate / 100));
      const grand = Math.max(0, subtotal - manualDiscount + tax);
      const taxPreview = document.querySelector('[data-sale-tax-preview]');
      const grandPreview = document.querySelector('[data-sale-grand-preview]');
      if (taxPreview) taxPreview.textContent = `LKR ${tax.toFixed(2)}`;
      if (grandPreview) grandPreview.textContent = `LKR ${grand.toFixed(2)}`;
    };

    document.querySelector('[data-sale-discount]')?.addEventListener('input', refreshTotals);
    document.querySelector('[data-sale-tax-rate]')?.addEventListener('input', refreshTotals);
    setInterval(refreshTotals, 500);

    const originalProcessSale = window.processSale;
    window.processSale = function () {
      const subtotal = getCartSubtotal();
      const manualDiscount = Number(document.querySelector('[data-sale-discount]')?.value || 0);
      const taxRate = Number(document.querySelector('[data-sale-tax-rate]')?.value || 0);
      const tax = Math.max(0, (subtotal - manualDiscount) * (taxRate / 100));
      salesForm.querySelector('[name="customerName"]').value = document.querySelector('[data-sale-customer-name]')?.value || 'Walk-in Customer';
      salesForm.querySelector('[name="customerPhone"]').value = document.querySelector('[data-sale-customer-phone]')?.value || '';
      salesForm.querySelector('[name="customerEmail"]').value = document.querySelector('[data-sale-customer-email]')?.value || '';
      salesForm.querySelector('[name="paymentMethod"]').value = document.querySelector('[data-sale-payment]')?.value || 'CASH';
      salesForm.querySelector('[name="discountAmount"]').value = manualDiscount.toFixed(2);
      salesForm.querySelector('[name="taxAmount"]').value = tax.toFixed(2);
      if (typeof originalProcessSale === 'function') {
        originalProcessSale();
      }
    };

    function getCartSubtotal() {
      const subtotalNode = document.querySelector('#cartSubtotal');
      if (subtotalNode) return Number(subtotalNode.textContent.replace(/[^\d.]/g, '')) || 0;
      return 0;
    }
  }
})();

/* Shared CRUD actions, tooltips, loading states, and confirmations. */
(() => {
  const ready = callback => document.readyState === 'loading' ? document.addEventListener('DOMContentLoaded', callback) : callback();
  ready(() => {
    const modal = createConfirmationDialog();
    enhanceActionTables();
    installActionMenuDelegation();
    enhanceButtons();
    enhanceInlineConfirmations(modal);
    installTooltips();
  });

  function enhanceActionTables() {
    document.querySelectorAll('table').forEach(table => {
      const headers = Array.from(table.querySelectorAll('thead th'));
      const actionIndex = headers.findIndex(header => /actions?/i.test(header.textContent.trim()));
      if (actionIndex < 0) return;
      table.querySelectorAll('tbody tr').forEach(row => {
        const cell = row.children[actionIndex];
        if (!cell || cell.querySelector('.empty-state,.movement-empty') || cell.dataset.saasActions) return;
        cell.dataset.saasActions = 'true';
        const source = cell.querySelector('.row-actions,.product-actions') || cell;
        const candidates = Array.from(source.children).filter(element => element.matches('a,button,form') && !element.hidden);
        if (!candidates.length) return;
        const wrapper = document.createElement('div'); wrapper.className = 'saas-row-actions'; wrapper.setAttribute('role','group'); wrapper.setAttribute('aria-label','Row actions');
        const primary = [], extras = [];
        candidates.forEach(element => {
          const control = element.matches('form') ? element.querySelector('button,a') : element;
          const label = actionLabel(control);
          if (/^view|details|invoice$/i.test(label)) primary.push({ element, control, kind:'view' });
          else if (/^edit|adjust( stock)?$/i.test(label) && primary.filter(item => item.kind === 'edit').length === 0) primary.push({ element, control, kind: /adjust/i.test(label)?'adjust':'edit' });
          else extras.push({ element, control, label });
        });
        primary.slice(0,2).forEach(item => {
          item.control.classList.add('saas-action',`saas-action-${item.kind}`); item.control.setAttribute('aria-label',actionLabel(item.control)); item.control.dataset.saasTooltip=actionLabel(item.control); wrapper.appendChild(item.element);
        });
        primary.slice(2).forEach(item => extras.unshift({element:item.element,control:item.control,label:actionLabel(item.control)}));
        if (extras.length) wrapper.appendChild(createMoreMenu(extras));
        if (source !== cell) source.replaceWith(wrapper); else cell.appendChild(wrapper);
      });
    });
  }

  function createMoreMenu(items) {
    const wrap=document.createElement('div');wrap.className='saas-more-wrap';
    const button=document.createElement('button');button.type='button';button.className='saas-action saas-more';button.setAttribute('aria-label','More actions');button.setAttribute('aria-expanded','false');button.setAttribute('aria-haspopup','menu');button.innerHTML='<i class="fas fa-ellipsis-vertical"></i>';button.dataset.saasTooltip='More actions';
    const menu=document.createElement('div');menu.className='saas-more-menu';menu.setAttribute('role','menu');menu.setAttribute('aria-hidden','true');
    items.forEach(({element,control,label})=>{if(!control)return;control.removeAttribute('title');control.removeAttribute('data-bs-toggle');control.removeAttribute('data-bs-title');control.className='';const lower=label.toLowerCase();if(/delete|remove|reject|cancel/.test(lower))control.classList.add('saas-danger-action');else if(/discontinue|damage|disable|block/.test(lower))control.classList.add('saas-warning-action');else if(/activate|approve|restore|receive/.test(lower))control.classList.add('saas-status-action');if(!control.querySelector('span')&&!control.textContent.trim()){const span=document.createElement('span');span.textContent=label;control.appendChild(span)}else if(!control.textContent.trim().replace(/\s/g,'')){control.append(document.createTextNode(label));}if(/edit/i.test(label))control.classList.add('saas-mobile-edit');control.setAttribute('role','menuitem');menu.appendChild(element)});
    menu._saasTrigger=button;
    const close=focusTrigger=>{menu.classList.remove('is-open');menu.setAttribute('aria-hidden','true');button.setAttribute('aria-expanded','false');wrap.classList.remove('is-open');if(focusTrigger)button.focus()};
    const position=()=>{const rect=button.getBoundingClientRect();const width=Math.max(190,menu.offsetWidth);const left=Math.min(window.innerWidth-width-8,Math.max(8,rect.right-width));const spaceBelow=window.innerHeight-rect.bottom;menu.style.left=`${left}px`;menu.style.right='auto';if(spaceBelow>=Math.min(menu.scrollHeight+10,260)){menu.style.top=`${rect.bottom+7}px`;menu.style.bottom='auto'}else{menu.style.top='auto';menu.style.bottom=`${window.innerHeight-rect.top+7}px`}};
    button._saasMenu=menu;menu._saasClose=close;menu._saasPosition=position;
    wrap.append(button);document.body.appendChild(menu);return wrap;
  }

  function closeAllActionMenus(exceptMenu) {document.querySelectorAll('.saas-more-menu.is-open').forEach(menu=>{if(menu===exceptMenu)return;menu.classList.remove('is-open');menu.setAttribute('aria-hidden','true');const trigger=menu._saasTrigger;trigger?.setAttribute('aria-expanded','false');trigger?.closest('.saas-more-wrap')?.classList.remove('is-open')})}

  function installActionMenuDelegation() {
    document.addEventListener('click',event=>{
      const trigger=event.target.closest('.saas-more');
      if(trigger){event.preventDefault();event.stopPropagation();const menu=trigger._saasMenu;if(!menu){console.error('Action menu not found for trigger');return}const opening=!menu.classList.contains('is-open');closeAllActionMenus(menu);if(!opening){menu._saasClose?.();return}trigger.closest('.saas-more-wrap')?.classList.add('is-open');menu.classList.add('is-open');menu.setAttribute('aria-hidden','false');trigger.setAttribute('aria-expanded','true');menu._saasPosition?.();return}
      if(event.target.closest('.saas-more-menu'))return;
      closeAllActionMenus();
    });
    document.addEventListener('keydown',event=>{
      const trigger=event.target.closest?.('.saas-more');
      if(trigger&&(event.key==='Enter'||event.key===' '||event.key==='ArrowDown')){event.preventDefault();if(!trigger._saasMenu?.classList.contains('is-open'))trigger.click();if(event.key==='ArrowDown')trigger._saasMenu?.querySelector('a,button')?.focus();return}
      const menu=event.target.closest?.('.saas-more-menu');
      if(!menu){if(event.key==='Escape')closeAllActionMenus();return}
      const controls=Array.from(menu.querySelectorAll('a,button'));const index=controls.indexOf(document.activeElement);
      if(event.key==='Escape'){event.preventDefault();const menuTrigger=menu._saasTrigger;menu._saasClose?.(true);menuTrigger?.focus()}
      if(event.key==='ArrowDown'){event.preventDefault();controls[(index+1)%controls.length]?.focus()}
      if(event.key==='ArrowUp'){event.preventDefault();controls[(index-1+controls.length)%controls.length]?.focus()}
    });
    const closeForViewportChange=()=>closeAllActionMenus();
    window.addEventListener('resize',closeForViewportChange,{passive:true});
    window.addEventListener('scroll',closeForViewportChange,{passive:true,capture:true});
  }

  function actionLabel(control) {
    if (!control) return 'Action';
    const explicit=control.dataset.bsTitle||control.getAttribute('title')||control.getAttribute('aria-label');if(explicit)return explicit.replace(/ product$/i,'').trim();
    const text=control.textContent.trim();if(text)return text;
    const icon=control.querySelector('i')?.className||'';if(icon.includes('eye'))return'View details';if(icon.includes('edit')||icon.includes('pen'))return'Edit';if(icon.includes('trash'))return'Delete';if(icon.includes('power'))return'Change status';if(icon.includes('plus'))return'Add';if(icon.includes('minus'))return'Reduce';if(icon.includes('print'))return'Print';return'Action';
  }

  function enhanceButtons() {
    document.querySelectorAll('a.btn,button.btn').forEach(button=>{const text=button.textContent.toLowerCase();if(/excel/.test(text))button.classList.add('btn-export-excel');if(/pdf/.test(text))button.classList.add('btn-export-pdf');if(/print/.test(text))button.classList.add('btn-print')});
    document.querySelectorAll('form').forEach(form=>form.addEventListener('submit',()=>{const button=form.querySelector('button[type="submit"],button:not([type])');if(!button||form.dataset.confirmPending==='true'||!form.checkValidity())return;button.classList.add('saas-loading');button.disabled=true;button.dataset.saasOriginal=button.innerHTML;button.innerHTML='<i class="fas fa-spinner fa-spin"></i> '+(button.textContent.trim()||'Working...')}));
  }

  function enhanceInlineConfirmations(modal) {
    document.querySelectorAll('form[onsubmit*="confirm("],form[data-saas-confirm],form[data-confirm]').forEach(form=>{const source=form.getAttribute('onsubmit')||'';const match=source.match(/confirm\(['"]([^'"]+)/);const message=form.dataset.saasConfirm||form.dataset.confirm||match?.[1]||'Are you sure you want to continue?';form.removeAttribute('onsubmit');form.removeAttribute('data-confirm');form.addEventListener('submit',event=>{if(form.dataset.confirmed==='true')return;event.preventDefault();event.stopImmediatePropagation();const entity=inferEntity(form,message);const destructive=/delete|remove/i.test(`${form.action} ${message}`);modal.open({title:`${destructive?'Delete':'Confirm'} ${entity}?`,message,confirmLabel:destructive?`Delete ${entity}`:'Confirm',danger:destructive,onConfirm:()=>{form.dataset.confirmed='true';form.submit()}})},{capture:true})});
  }

  function inferEntity(form,message='') { const source=`${form.action} ${message}`.toLowerCase();for(const entity of ['Product','Supplier','Category','Brand','User','Role','Promotion','Stock Item'])if(source.includes(entity.toLowerCase().replace(' ',''))||source.includes(entity.toLowerCase()))return entity;return'Item'; }

  function createConfirmationDialog() {
    const root=document.createElement('div');root.className='saas-confirm-backdrop';root.setAttribute('aria-hidden','true');root.innerHTML='<div class="saas-confirm-dialog" role="dialog" aria-modal="true" aria-labelledby="saasConfirmTitle" aria-describedby="saasConfirmMessage"><span class="saas-confirm-icon"><i class="fas fa-triangle-exclamation"></i></span><h2 id="saasConfirmTitle">Confirm action</h2><p id="saasConfirmMessage">Are you sure?</p><div class="saas-confirm-actions"><button type="button" class="btn btn-secondary" data-saas-cancel>Cancel</button><button type="button" class="btn btn-danger" data-saas-confirm>Confirm</button></div></div>';document.body.appendChild(root);let callback=null,lastFocus=null;const cancel=root.querySelector('[data-saas-cancel]'),confirm=root.querySelector('[data-saas-confirm]');const close=()=>{root.classList.remove('is-open');root.setAttribute('aria-hidden','true');callback=null;lastFocus?.focus()};cancel.addEventListener('click',close);root.addEventListener('click',event=>{if(event.target===root)close()});confirm.addEventListener('click',()=>{const fn=callback;confirm.disabled=true;confirm.innerHTML='<i class="fas fa-spinner fa-spin"></i> Working...';if(fn)fn();else close()});document.addEventListener('keydown',event=>{if(root.classList.contains('is-open')&&event.key==='Escape')close()});const api={open(options){lastFocus=document.activeElement;callback=options.onConfirm;root.querySelector('h2').textContent=options.title||'Confirm action';root.querySelector('p').textContent=options.message||'Are you sure?';confirm.textContent=options.confirmLabel||'Confirm';confirm.className=`btn ${options.danger===false?'btn-primary':'btn-danger'}`;confirm.disabled=false;root.classList.add('is-open');root.setAttribute('aria-hidden','false');cancel.focus()},close};window.saasConfirm=options=>api.open(options);return api;
  }

  function installTooltips() {let tooltip=document.querySelector('.saas-action-tooltip');if(!tooltip){tooltip=document.createElement('div');tooltip.className='saas-action-tooltip';tooltip.setAttribute('role','tooltip');document.body.appendChild(tooltip)}document.addEventListener('pointerover',event=>{const target=event.target.closest('[data-saas-tooltip]');if(!target)return;tooltip.textContent=target.dataset.saasTooltip;const rect=target.getBoundingClientRect();tooltip.style.left=`${Math.max(8,rect.left+rect.width/2-tooltip.offsetWidth/2)}px`;tooltip.style.top=`${rect.top-32}px`;tooltip.classList.add('is-visible')});document.addEventListener('pointerout',event=>{if(event.target.closest('[data-saas-tooltip]'))tooltip.classList.remove('is-visible')});document.addEventListener('click',event=>{if(!event.target.closest('.saas-more-wrap,.saas-more-menu'))closeAllActionMenus()});}
})();

/* Dashboard presentation helpers. */
(() => {
  const date = document.querySelector('[data-current-date]');
  if (date) {
    const now = new Date();
    date.dateTime = now.toISOString().slice(0, 10);
    date.textContent = new Intl.DateTimeFormat(undefined, { weekday: 'long', month: 'long', day: 'numeric', year: 'numeric' }).format(now);
    const daypart = document.querySelector('[data-daypart]');
    if (daypart) daypart.textContent = now.getHours() < 12 ? 'morning' : now.getHours() < 18 ? 'afternoon' : 'evening';
  }
  const search = document.getElementById('globalSearch');
  if (search) {
    const filterDashboard = () => {
      const query = search.value.trim().toLowerCase();
      document.querySelectorAll('.dashboard-kpi,.quick-action-list a').forEach(item => {
        item.hidden = Boolean(query) && !item.textContent.toLowerCase().includes(query);
      });
    };
    search.addEventListener('input', filterDashboard);
    document.addEventListener('keydown', event => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault(); search.focus(); search.select();
      }
      if (event.key === 'Escape' && document.activeElement === search) { search.value = ''; filterDashboard(); search.blur(); }
    });
  }
})();

/* Enterprise v2 behavior for legacy Thymeleaf screens. */
(() => {
  const body = document.body;
  if (!body || body.classList.contains('app-shell')) return;
  body.classList.add('enterprise-v2');

  const savedTheme = localStorage.getItem('footwear-theme') || 'light';
  body.classList.toggle('v2-dark', savedTheme === 'dark');
  document.querySelectorAll('.premium-icon-btn[title="Toggle theme"]').forEach(button => {
    const refresh = () => { button.innerHTML = body.classList.contains('v2-dark') ? '<i class="fas fa-sun"></i>' : '<i class="fas fa-moon"></i>'; };
    refresh();
    button.addEventListener('click', () => {
      body.classList.toggle('v2-dark');
      localStorage.setItem('footwear-theme', body.classList.contains('v2-dark') ? 'dark' : 'light');
      refresh();
    });
  });

  const sidebar = document.querySelector('.sidebar');
  if (sidebar) {
    const topbar = document.querySelector('.main-content > .d-flex:first-child');
    if (topbar && !topbar.querySelector('[data-v2-menu]')) {
      const menu = document.createElement('button');
      menu.type = 'button'; menu.className = 'premium-icon-btn v2-menu-button'; menu.dataset.v2Menu = '';
      menu.setAttribute('aria-label', 'Open navigation'); menu.innerHTML = '<i class="fas fa-bars"></i>';
      topbar.prepend(menu);
      menu.addEventListener('click', () => body.classList.toggle('v2-mobile-open'));
    }
    sidebar.querySelectorAll('a').forEach(link => link.addEventListener('click', () => body.classList.remove('v2-mobile-open')));
  }

  const alerts = Array.from(document.querySelectorAll('.main-content > .alert, main > .alert'));
  if (alerts.length) {
    let stack = document.querySelector('.toast-stack');
    if (!stack) { stack = document.createElement('div'); stack.className = 'toast-stack'; stack.setAttribute('aria-live', 'polite'); body.appendChild(stack); }
    alerts.forEach(alert => {
      const kind = alert.classList.contains('alert-danger') ? 'error' : alert.classList.contains('alert-warning') ? 'warning' : alert.classList.contains('alert-info') ? 'info' : 'success';
      const icon = kind === 'success' ? 'check' : kind === 'error' ? 'exclamation' : kind === 'warning' ? 'triangle-exclamation' : 'info';
      const toast = document.createElement('div'); toast.className = `app-toast toast-${kind}`; toast.setAttribute('role', kind === 'error' ? 'alert' : 'status');
      toast.innerHTML = `<span class="toast-icon"><i class="fas fa-${icon}"></i></span><div><strong>${kind.charAt(0).toUpperCase()+kind.slice(1)}</strong><p></p></div><button type="button" aria-label="Close"><i class="fas fa-xmark"></i></button>`;
      toast.querySelector('p').textContent = alert.textContent.trim(); toast.querySelector('button').addEventListener('click', () => toast.remove()); stack.appendChild(toast); alert.remove(); setTimeout(() => toast.remove(), 5200);
    });
  }

  document.querySelectorAll('.btn').forEach(button => button.addEventListener('pointerdown', event => {
    const ripple = document.createElement('span'); ripple.className = 'v2-ripple';
    const rect = button.getBoundingClientRect(); ripple.style.left = `${event.clientX-rect.left}px`; ripple.style.top = `${event.clientY-rect.top}px`;
    button.appendChild(ripple); setTimeout(() => ripple.remove(), 550);
  }));
})();

/* Enterprise shell interactions. */
(() => {
  const shell = document.querySelector('.app-shell');
  if (!shell) return;
  const theme = localStorage.getItem('footwear-theme') || 'light';
  shell.dataset.theme = theme;
  const updateThemeIcon = () => {
    const icon = document.querySelector('[data-theme-toggle] i');
    if (icon) icon.className = shell.dataset.theme === 'dark' ? 'far fa-sun' : 'far fa-moon';
  };
  updateThemeIcon();
  document.querySelector('[data-theme-toggle]')?.addEventListener('click', () => {
    shell.dataset.theme = shell.dataset.theme === 'dark' ? 'light' : 'dark';
    localStorage.setItem('footwear-theme', shell.dataset.theme);
    updateThemeIcon();
  });
  document.querySelector('[data-sidebar-collapse]')?.addEventListener('click', () => {
    shell.classList.toggle('sidebar-collapsed');
    localStorage.setItem('footwear-sidebar', shell.classList.contains('sidebar-collapsed') ? 'collapsed' : 'expanded');
  });
  if (localStorage.getItem('footwear-sidebar') === 'collapsed') shell.classList.add('sidebar-collapsed');
  document.querySelector('[data-mobile-menu]')?.addEventListener('click', () => shell.classList.add('mobile-nav-open'));
  document.querySelector('[data-sidebar-backdrop]')?.addEventListener('click', () => shell.classList.remove('mobile-nav-open'));
  document.querySelectorAll('[data-toast-close]').forEach(button => button.addEventListener('click', () => button.closest('.app-toast')?.remove()));
  document.querySelectorAll('[data-auto-dismiss]').forEach(toast => setTimeout(() => toast.remove(), 5000));
  document.querySelectorAll('[data-clear-input]').forEach(button => button.addEventListener('click', () => {
    const input = document.getElementById(button.dataset.clearInput);
    if (input) { input.value = ''; input.focus(); }
  }));
  document.querySelectorAll('[data-upload-zone]').forEach(zone => {
    const input = zone.querySelector('input[type="file"]');
    const preview = zone.querySelector('[data-upload-preview]');
    ['dragenter','dragover'].forEach(type => zone.addEventListener(type, event => { event.preventDefault(); zone.classList.add('drag-over'); }));
    ['dragleave','drop'].forEach(type => zone.addEventListener(type, event => { event.preventDefault(); zone.classList.remove('drag-over'); }));
    input?.addEventListener('change', () => {
      const file = input.files?.[0];
      if (file && preview) { preview.src = URL.createObjectURL(file); preview.hidden = false; }
    });
  });
  document.querySelectorAll('[data-count-target]').forEach(field => {
    const target = document.getElementById(field.dataset.countTarget);
    const refresh = () => { if (target) target.textContent = `${field.value.length} / ${field.maxLength}`; };
    field.addEventListener('input', refresh); refresh();
  });
  document.querySelectorAll('form[data-loading-form]').forEach(form => form.addEventListener('submit', () => {
    const button = form.querySelector('button[type="submit"]');
    if (button && form.checkValidity()) { button.disabled = true; button.dataset.original = button.innerHTML; button.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Saving...'; }
  }));
  const modalElement = document.getElementById('confirmActionModal');
  if (modalElement && window.bootstrap) {
    const modal = new bootstrap.Modal(modalElement);
    let pendingForm;
    document.querySelectorAll('form[data-confirm]').forEach(form => form.addEventListener('submit', event => {
      event.preventDefault(); pendingForm = form;
      modalElement.querySelector('[data-confirm-message]').textContent = form.dataset.confirm;
      modalElement.querySelector('[data-confirm-submit]').className = `btn ${form.dataset.confirmStyle === 'warning' ? 'btn-primary' : 'btn-danger'}`;
      modal.show();
    }));
    modalElement.querySelector('[data-confirm-submit]')?.addEventListener('click', () => pendingForm?.submit());
  }
})();
