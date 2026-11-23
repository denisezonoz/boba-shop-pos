(() => {
  const toggle = document.getElementById('audio-description-toggle');
  if (!toggle) return;

  const status = document.getElementById('audio-description-status');
  let enabled = false;
  let lastSpokenElement = null;
  let tabNavigation = false;

  function setStatus(message) {
    if (status) status.textContent = message;
  }

  function makeTextTabbable() {
    const selectors = 'h1, h2, h3, h4, h5, h6, p, small, li, td, th, dt, dd, span';
    for (const element of document.querySelectorAll(selectors)) {
      if (!element.textContent?.replace(/\s+/g, ' ').trim()) continue;
      if (element.closest(
        'button, a, [role="button"], [role="radio"], [role="tab"], '
        + 'label, select, input, textarea, script, style, '
        + '#audio-description-toggle, #audio-description-status, [aria-hidden="true"]',
      )) continue;
      if (element.matches('span')
          && element.parentElement?.closest('h1, h2, h3, h4, h5, h6, p, small, li')) {
        continue;
      }
      if (element.tabIndex < 0) element.tabIndex = 0;
    }
  }

  makeTextTabbable();
  new MutationObserver(makeTextTabbable).observe(document.body, {
    childList: true,
    characterData: true,
    subtree: true,
  });

  function supported() {
    return 'speechSynthesis' in window && 'SpeechSynthesisUtterance' in window;
  }

  function readableText(target) {
    if (!(target instanceof Element)) return '';
    if (target.closest('#audio-description-toggle, #audio-description-status, script, style, [aria-hidden="true"]')) {
      return '';
    }

    const control = target.closest(
      'button, a, [role="button"], [role="radio"], [role="tab"], label, select',
    );
    if (control) {
      const text = control.textContent?.replace(/\s+/g, ' ').trim();
      if (text) return text;
      return control.getAttribute('aria-label')?.trim() || '';
    }

    const textElement = target.closest(
      'h1, h2, h3, h4, h5, h6, p, span, small, label, li, td, th, dt, dd',
    );
    if (textElement) {
      return textElement.textContent?.replace(/\s+/g, ' ').trim() || '';
    }

    return target.getAttribute('aria-label')?.trim() || '';
  }

  function resolvedTarget(target) {
    if (!(target instanceof Element)) return null;
    const control = target.closest(
      'button, a, [role="button"], [role="radio"], [role="tab"], label, select',
    );
    if (control) return control;

    return target.closest(
      'h1, h2, h3, h4, h5, h6, p, span, small, label, li, td, th, dt, dd',
    ) || target;
  }

  function speakTarget(target, force = false) {
    if (!enabled || !supported()) return;
    const resolved = resolvedTarget(target);
    if (!resolved) return;
    const text = readableText(resolved);
    if (!text) return;

    if (!force && lastSpokenElement === resolved) return;

    lastSpokenElement = resolved;
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = document.documentElement.lang || 'en-US';
    utterance.rate = 0.95;
    utterance.pitch = 1;
    window.speechSynthesis.speak(utterance);
  }

  function setEnabled(nextEnabled) {
    if (nextEnabled && !supported()) {
      enabled = false;
      toggle.setAttribute('aria-pressed', 'false');
      toggle.setAttribute('aria-label', 'Enable audio description');
      toggle.setAttribute('title', 'Enable audio description');
      toggle.classList.remove('selected');
      setStatus('Audio description is not supported in this browser.');
      return;
    }

    enabled = nextEnabled;
    toggle.setAttribute('aria-pressed', String(enabled));
    toggle.setAttribute(
      'aria-label',
      enabled ? 'Disable audio description' : 'Enable audio description',
    );
    toggle.setAttribute(
      'title',
      enabled ? 'Disable audio description' : 'Enable audio description',
    );
    toggle.classList.toggle('selected', enabled);

    if (!supported()) {
      setStatus('Audio description is not supported in this browser.');
      return;
    }

    if (enabled) {
      setStatus('Audio description on.');
    } else {
      window.speechSynthesis.cancel();
      lastSpokenElement = null;
      setStatus('Audio description off.');
    }
  }

  toggle.addEventListener('click', () => setEnabled(!enabled));

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Tab') tabNavigation = true;
  });

  document.addEventListener('pointerdown', () => {
    tabNavigation = false;
  });

  document.addEventListener('focusin', (event) => {
    if (tabNavigation) speakTarget(event.target);
  });

  setEnabled(false);
})();
