(() => {
  const storageKey = 'ordering-text-level';
  const slider = document.getElementById('ordering-text-size');
  const levelDisplay = document.getElementById('ordering-text-level');
  const page = document.documentElement;

  function applyLevel() {
    const level = slider.valueAsNumber;
    const scale = 90 + level * 7;
    page.style.setProperty('--ordering-content-scale', String(scale / 100));
    page.classList.add('ordering-text-scaled');
    page.classList.toggle('ordering-large-text', scale > 100);
    levelDisplay.textContent = slider.value;
  }

  try {
    const savedLevel = localStorage.getItem(storageKey);
    slider.value = savedLevel ?? (localStorage.getItem('ordering-larger-text') === 'true' ? '5' : '0');
  } catch {
    // The control still works for the current page if storage is blocked.
  }
  applyLevel();
  slider.closest('.ordering-text-size').hidden = false;

  slider.addEventListener('input', () => {
    applyLevel();
    try {
      localStorage.setItem(storageKey, slider.value);
    } catch {
      // Keep the current setting even if it cannot be saved.
    }
  });
})();
