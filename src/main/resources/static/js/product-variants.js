document.addEventListener('DOMContentLoaded', () => {
  const rows = document.getElementById('variantRows');
  const template = document.getElementById('variantTemplate');
  const add = document.getElementById('addVariant');
  const generate = document.getElementById('generateVariants');
  if (!rows || !template || !add) return;

  const reindex = () => {
    [...rows.querySelectorAll('.variant-row')].forEach((row, index) => {
      row.querySelectorAll('[name]').forEach((input) => {
        input.name = input.name.replace(/variants\[\d+]/, `variants[${index}]`);
      });
    });
  };

  const appendBlank = (values = {}) => {
    const index = rows.querySelectorAll('.variant-row').length;
    rows.insertAdjacentHTML('beforeend', template.innerHTML.replaceAll('__INDEX__', index));
    const row = rows.lastElementChild;
    Object.entries(values).forEach(([field, value]) => {
      const input = row.querySelector(`[name$=".${field}"]`);
      if (input) input.value = value ?? '';
    });
    return row;
  };

  const rowValues = (row) => {
    const value = (field) => row.querySelector(`[name$=".${field}"]`)?.value || '';
    return {
      sizeSystem: value('sizeSystem'), sizeValue: value('sizeValue'), colour: value('colour'),
      sku: '', barcode: '', costPrice: value('costPrice'), sellingPrice: value('sellingPrice'),
      minimumStockLevel: value('minimumStockLevel'), reorderLevel: value('reorderLevel'),
      storageLocation: value('storageLocation'), status: value('status') || 'ACTIVE'
    };
  };

  const combinationExists = (system, size, colour) => [...rows.querySelectorAll('.variant-row')].some((row) => {
    const values = rowValues(row);
    return values.sizeSystem === system && Number(values.sizeValue) === Number(size)
      && values.colour.trim().toLowerCase() === colour.trim().toLowerCase();
  });

  add.addEventListener('click', () => appendBlank({ sizeSystem: 'EU', status: 'ACTIVE', minimumStockLevel: 0, reorderLevel: 0 }));

  rows.addEventListener('click', (event) => {
    const duplicate = event.target.closest('.variant-duplicate');
    if (duplicate) {
      appendBlank(rowValues(duplicate.closest('.variant-row')));
      return;
    }
    const remove = event.target.closest('.variant-remove');
    if (!remove || remove.disabled) return;
    if (rows.querySelectorAll('.variant-row').length === 1) {
      window.appFeedback?.warning('A product must contain at least one variant.');
      return;
    }
    remove.closest('.variant-row').remove();
    reindex();
  });

  generate?.addEventListener('click', () => {
    const system = document.getElementById('bulkSizeSystem').value;
    const colour = document.getElementById('bulkColour').value.trim();
    const sizes = [...new Set(document.getElementById('bulkSizes').value.split(',').map((size) => size.trim()).filter(Boolean))];
    if (!colour || !sizes.length) {
      window.appFeedback?.warning('Enter a colour and at least one comma-separated size.');
      return;
    }
    const invalid = sizes.find((size) => !/^\d{1,3}(?:\.\d{1,2})?$/.test(size) || Number(size) <= 0);
    if (invalid) {
      window.appFeedback?.error(`Invalid footwear size: ${invalid}`);
      return;
    }
    let created = 0;
    sizes.forEach((size) => {
      if (combinationExists(system, size, colour)) return;
      appendBlank({ sizeSystem: system, sizeValue: size, colour, status: 'ACTIVE', minimumStockLevel: 0, reorderLevel: 0 });
      created++;
    });
    if (created) window.appFeedback?.success(`${created} variant${created === 1 ? '' : 's'} generated.`);
    else window.appFeedback?.info('Those size and colour combinations already exist.');
  });
});
