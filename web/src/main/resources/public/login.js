// Sign In: shows the Google sign-in button, or the signed-in user, based on /api/me.

const $ = (id) => document.getElementById(id);

async function loadCurrentUser() {
  const response = await fetch('/api/me');
  if (!response.ok) return;

  const user = await response.json();
  $('signed-out').hidden = true;
  $('signed-in').hidden = false;

  const info = $('user-info');
  info.textContent = '';
  if (user.picture && user.picture.startsWith('https://')) {
    const avatar = document.createElement('img');
    avatar.src = user.picture;
    avatar.alt = '';
    info.appendChild(avatar);
  }
  const text = document.createElement('span');
  text.textContent = user.name ? `${user.name} (${user.email})` : user.email;
  info.appendChild(text);
}

loadCurrentUser();
