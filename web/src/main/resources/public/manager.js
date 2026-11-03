// Manager menu view and creation form.
(function () {
  const refreshButton = document.getElementById('refresh-menu');
  const status = document.getElementById('menu-status');
  const table = document.getElementById('menu-table');
  const rows = document.getElementById('menu-items');
  const money = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });
  const form = document.getElementById('add-menu-item');
  const saveButton = document.getElementById('save-menu-item');
  const reloadIngredients = document.getElementById('reload-ingredients');
  const ingredientChoices = document.getElementById('ingredient-choices');
  const addStatus = document.getElementById('add-menu-status');
  let ingredientsReady = false;
  let saving = false;
  const editForm = document.getElementById('edit-menu-item');
  const editName = document.getElementById('edit-item-name');
  const editPrice = document.getElementById('edit-item-price');
  const updateButton = document.getElementById('update-menu-item');
  const cancelEdit = document.getElementById('cancel-menu-edit');
  const editStatus = document.getElementById('edit-menu-status');
  let editingId = null;
  let updating = false;

  function startEditing(item) {
    if (updating) return;
    editingId = item.id;
    editName.value = item.name;
    editPrice.value = item.price;
    editForm.hidden = false;
    editStatus.textContent = '';
    editName.focus();
  }

  async function updateMenuItem(event) {
    event.preventDefault();
    if (updating || editingId === null || !editForm.reportValidity()) return;
    const name = editName.value.trim();
    editStatus.className = 'status error';
    if (!name) {
      editStatus.textContent = 'Name is required.';
      return;
    }
    updating = true;
    updateButton.disabled = true;
    cancelEdit.disabled = true;
    editStatus.className = 'status';
    editStatus.textContent = 'Saving changes...';
    try {
      const response = await fetch(`/api/menu/${editingId}`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, price: editPrice.value }),
      });
      if (!response.ok) {
        const body = await response.json();
        throw new Error(body.error || `Request failed (${response.status}).`);
      }
      editingId = null;
      editForm.hidden = true;
      editStatus.className = 'status ok';
      editStatus.textContent = `${name} updated successfully.`;
      await loadMenu();
      refreshButton.focus();
    } catch (error) {
      editStatus.className = 'status error';
      editStatus.textContent = `Could not confirm the update. ${error.message} Check Refresh menu before retrying.`;
    } finally {
      updating = false;
      updateButton.disabled = false;
      cancelEdit.disabled = false;
    }
  }

  async function loadIngredients() {
    ingredientsReady = false;
    saveButton.disabled = true;
    reloadIngredients.disabled = true;
    ingredientChoices.textContent = 'Loading ingredients...';
    try {
      const response = await fetch('/api/inventory', { cache: 'no-store' });
      if (!response.ok) throw new Error(response.status === 401 ? 'Sign in and reload the page.' : 'Could not load ingredients.');
      const items = await response.json();
      if (!Array.isArray(items)) throw new Error('Unexpected inventory response.');
      ingredientChoices.replaceChildren();
      for (const item of items) {
        const label = document.createElement('label');
        const checkbox = document.createElement('input');
        checkbox.type = 'checkbox';
        checkbox.name = 'ingredientIds';
        checkbox.value = item.id;
        label.append(checkbox, document.createTextNode(item.name));
        ingredientChoices.appendChild(label);
      }
      ingredientsReady = items.length > 0;
      if (!ingredientsReady) ingredientChoices.textContent = 'No inventory items available. Add inventory before creating a drink.';
    } catch (error) {
      ingredientChoices.textContent = `${error.message} Use Reload ingredients to retry.`;
    } finally {
      reloadIngredients.disabled = false;
      saveButton.disabled = !ingredientsReady || saving;
    }
  }

  async function addMenuItem(event) {
    event.preventDefault();
    if (saving || !ingredientsReady || !form.reportValidity()) return;
    const ingredientIds = [...ingredientChoices.querySelectorAll('input:checked')].map(input => Number(input.value));
    const name = document.getElementById('item-name').value.trim();
    const category = document.getElementById('item-category').value.trim();
    addStatus.className = 'status error';
    if (!name || !category || ingredientIds.length === 0) {
      addStatus.textContent = 'Enter a name and category, and select at least one ingredient or supply.';
      return;
    }
    saving = true;
    saveButton.disabled = true;
    reloadIngredients.disabled = true;
    addStatus.className = 'status';
    addStatus.textContent = 'Saving menu item...';
    try {
      const response = await fetch('/api/menu', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, category, price: document.getElementById('item-price').value, ingredientIds }),
      });
      if (!response.ok) {
        const body = await response.json();
        throw new Error(body.error || `Request failed (${response.status}).`);
      }
      form.reset();
      addStatus.className = 'status ok';
      addStatus.textContent = `${name} added successfully.`;
      await loadMenu();
    } catch (error) {
      addStatus.className = 'status error';
      addStatus.textContent = `Could not confirm the save. ${error.message} Check Refresh menu before retrying.`;
    } finally {
      saving = false;
      saveButton.disabled = !ingredientsReady;
      reloadIngredients.disabled = false;
    }
  }

  async function loadMenu() {
    refreshButton.disabled = true;
    table.hidden = true;
    rows.replaceChildren();
    status.className = 'status';
    status.textContent = 'Loading menu...';
    table.setAttribute('aria-busy', 'true');

    try {
      const response = await fetch('/api/menu', { cache: 'no-store' });
      if (!response.ok) throw new Error(`Request failed (${response.status}).`);
      const items = await response.json();
      if (!Array.isArray(items)) throw new Error('Unexpected menu response.');

      for (const item of items) {
        const row = document.createElement('tr');
        for (const value of [item.name, item.category, money.format(item.price)]) {
          const cell = document.createElement('td');
          cell.textContent = value;
          row.appendChild(cell);
        }
        row.children[2].className = 'menu-price';
        const actions = document.createElement('td');
        const edit = document.createElement('button');
        edit.type = 'button';
        edit.textContent = 'Edit';
        edit.setAttribute('aria-label', `Edit ${item.name}`);
        edit.addEventListener('click', () => startEditing(item));
        actions.appendChild(edit);
        row.appendChild(actions);
        rows.appendChild(row);
      }
      table.hidden = items.length === 0;
      status.textContent = items.length === 0 ? 'No menu items available.' : `${items.length} menu items loaded.`;
    } catch (error) {
      rows.replaceChildren();
      status.className = 'status error';
      status.textContent = `Could not load the menu. ${error.message} Try Refresh menu.`;
    } finally {
      table.setAttribute('aria-busy', 'false');
      refreshButton.disabled = false;
    }
  }

  refreshButton.addEventListener('click', loadMenu);
  reloadIngredients.addEventListener('click', loadIngredients);
  form.addEventListener('submit', addMenuItem);
  editForm.addEventListener('submit', updateMenuItem);
  cancelEdit.addEventListener('click', () => {
    if (updating) return;
    editingId = null;
    editForm.hidden = true;
    editStatus.textContent = '';
    refreshButton.focus();
  });
  loadMenu();
  loadIngredients();
})();
