// Sign In: shows the Google sign-in button, or the signed-in user, based on /api/me.

const $ = (id) => document.getElementById(id);

async function loadCurrentUser() {
  const response = await fetch('/api/me');
  if (!response.ok) return;

  const user = await response.json();
  $('signed-out').hidden = true;
  $('signed-in').hidden = false;
  $('user-info').textContent = user.name ? `${user.name} (${user.email})` : user.email;
}

loadCurrentUser();
