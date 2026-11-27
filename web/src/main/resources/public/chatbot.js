/* SCRUM-145: let a customer ask the shop's AI chatbot a question from the kiosk. */
(() => {
  const widget = document.getElementById('chatbot-widget');
  const toggle = document.getElementById('chatbot-toggle');
  const panel = document.getElementById('chatbot-panel');
  const log = document.getElementById('chatbot-log');
  const status = document.getElementById('chatbot-status');
  const form = document.getElementById('chatbot-form');
  const input = document.getElementById('chatbot-input');
  if (!widget || !toggle || !panel || !log || !status || !form || !input) return;

  function setPanelOpen(isOpen) {
    panel.hidden = !isOpen;
    toggle.setAttribute('aria-expanded', String(isOpen));
    if (isOpen) input.focus();
  }

  toggle.addEventListener('click', () => setPanelOpen(panel.hidden));

  document.addEventListener('click', (event) => {
    if (!panel.hidden && !widget.contains(event.target)) setPanelOpen(false);
  });

  widget.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && !panel.hidden) {
      setPanelOpen(false);
      toggle.focus();
    }
  });

  function appendBubble(role, text) {
    const bubble = document.createElement('p');
    bubble.className = `chatbot-bubble chatbot-bubble-${role}`;
    bubble.textContent = text;
    log.appendChild(bubble);
    log.scrollTop = log.scrollHeight;
  }

  function setStatus(text, isError) {
    status.textContent = text;
    status.classList.toggle('error', Boolean(isError));
  }

  const submitButton = form.querySelector('button[type="submit"]');

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const message = input.value.trim();
    if (!message) return;

    appendBubble('user', message);
    input.value = '';
    input.disabled = true;
    submitButton.disabled = true;
    setStatus('Thinking…', false);

    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 35000);
    try {
      const response = await fetch('/chatbot', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ message }),
        signal: controller.signal,
      });
      const body = await response.json();
      if (!response.ok) {
        throw new Error(typeof body.error === 'string' ? body.error : `Chatbot request failed (${response.status}).`);
      }
      if (typeof body.reply !== 'string' || !body.reply.trim()) {
        throw new Error('The chatbot returned an invalid response.');
      }
      appendBubble('assistant', body.reply);
      setStatus('', false);
    } catch (error) {
      setStatus(error.name === 'AbortError' ? 'That took too long. Please try again.' : error.message, true);
    } finally {
      clearTimeout(timeout);
      input.disabled = false;
      submitButton.disabled = false;
      input.focus();
    }
  });
})();
