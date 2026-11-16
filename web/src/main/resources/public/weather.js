/* SCRUM-101: display the restaurant weather provided by SCRUM-100. */
(() => {
  const status = document.getElementById('weather-status');
  const current = document.getElementById('weather-current');
  if (!status || !current) return;

  // These identifiers match WeatherService. Text also describes every icon.
  const icons = {
    sun: '☀️', moon: '🌙',
    'partly-cloudy-day': '🌤️', 'partly-cloudy-night': '☁️🌙',
    cloud: '☁️', fog: '🌫️', rain: '🌧️', snow: '🌨️',
    thunderstorm: '⛈️', unknown: '🌡️',
  };

  async function loadWeather() {
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 15000);
    try {
      const response = await fetch('/weather', { signal: controller.signal, cache: 'no-store' });
      if (!response.ok) throw new Error('Weather request failed');
      const weather = await response.json();
      if (!weather || !Number.isFinite(weather.temperature) || weather.unit !== '°F'
          || typeof weather.condition !== 'string' || !weather.condition.trim()) {
        throw new Error('Invalid weather response');
      }

      document.getElementById('weather-temperature').textContent = `${Math.round(weather.temperature)} ${weather.unit}`;
      document.getElementById('weather-condition').textContent = weather.condition;
      document.getElementById('weather-icon').textContent = Object.hasOwn(icons, weather.icon)
        ? icons[weather.icon] : icons.unknown;
      current.hidden = false;
      status.textContent = '';
      status.hidden = true;
      return weather;
    } catch {
      current.hidden = true;
      status.hidden = false;
      status.textContent = 'Weather temporarily unavailable.';
      return null;
    } finally {
      clearTimeout(timeout);
    }
  }

  // Share this request with the optional menu suggestion (SCRUM-105).
  window.kioskWeather = loadWeather();
})();
