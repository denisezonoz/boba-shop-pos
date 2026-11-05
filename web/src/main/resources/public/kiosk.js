const languageButtons = [...document.querySelectorAll('.language-option')];
const translatableElements = [...document.querySelectorAll('[data-translate]')];
const originalText = translatableElements.map((element) => element.textContent.trim());
const languageStatus = document.getElementById('language-status');
const languagePicker = document.getElementById('language-picker');
const languageToggle = document.getElementById('language-toggle');
const languageMenu = document.getElementById('language-menu');
let translationRequest = 0;

function setLanguageMenuOpen(isOpen) {
  languageMenu.hidden = !isOpen;
  languageToggle.setAttribute('aria-expanded', String(isOpen));
}

function selectLanguageButton(language) {
  for (const button of languageButtons) {
    button.setAttribute('aria-pressed', String(button.dataset.language === language));
  }
}

async function translateText(text, targetLanguage) {
  const response = await fetch('/translate', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ text, targetLanguage }),
  });
  if (!response.ok) {
    throw new Error(`Translation request failed (${response.status}).`);
  }
  const result = await response.json();
  if (typeof result.translatedText !== 'string' || !result.translatedText.trim()) {
    throw new Error('The translation service returned an invalid response.');
  }
  return result.translatedText;
}

async function changeLanguage(language) {
  const request = ++translationRequest;
  selectLanguageButton(language);
  languageButtons.forEach((button) => { button.disabled = true; });
  languageStatus.className = 'status';

  if (language === 'en') {
    translatableElements.forEach((element, index) => {
      element.textContent = originalText[index];
    });
    document.documentElement.lang = 'en';
    languageStatus.textContent = '';
    languageButtons.forEach((button) => { button.disabled = false; });
    setLanguageMenuOpen(false);
    languageToggle.focus();
    return;
  }

  languageStatus.textContent = 'Translating…';
  try {
    const translatedText = await Promise.all(
      originalText.map((text) => translateText(text, language)),
    );
    if (request !== translationRequest) return;
    translatableElements.forEach((element, index) => {
      element.textContent = translatedText[index];
    });
    document.documentElement.lang = language;
    languageStatus.textContent = '';
    setLanguageMenuOpen(false);
    languageToggle.focus();
  } catch (error) {
    if (request !== translationRequest) return;
    translatableElements.forEach((element, index) => {
      element.textContent = originalText[index];
    });
    document.documentElement.lang = 'en';
    selectLanguageButton('en');
    languageStatus.textContent = `Translation unavailable. Showing English. ${error.message}`;
    languageStatus.className = 'status error';
    setLanguageMenuOpen(true);
  } finally {
    if (request === translationRequest) {
      languageButtons.forEach((button) => { button.disabled = false; });
    }
  }
}

languageToggle.addEventListener('click', () => {
  setLanguageMenuOpen(languageMenu.hidden);
});

languagePicker.addEventListener('keydown', (event) => {
  if (event.key === 'Escape' && !languageMenu.hidden) {
    setLanguageMenuOpen(false);
    languageToggle.focus();
  }
});

document.addEventListener('click', (event) => {
  if (!languagePicker.contains(event.target)) setLanguageMenuOpen(false);
});

languageButtons.forEach((button) => {
  button.addEventListener('click', () => changeLanguage(button.dataset.language));
});
