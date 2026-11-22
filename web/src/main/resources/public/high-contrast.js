(() => {
  const storageKey = 'ordering-high-contrast';
  const button = document.getElementById('high-contrast-toggle');
  const page = document.documentElement;

  function apply(on) {
    page.classList.toggle('high-contrast', on);
    button.setAttribute('aria-pressed', String(on));
  }

  let enabled = false;
  try {
    enabled = localStorage.getItem(storageKey) === 'true';
  } catch {
    // The toggle still works for the current page if storage is blocked.
  }
  apply(enabled);

  button.addEventListener('click', () => {
    enabled = !enabled;
    apply(enabled);
    try {
      localStorage.setItem(storageKey, String(enabled));
    } catch {
      // Keep the current setting even if it cannot be saved.
    }
  });
})();
