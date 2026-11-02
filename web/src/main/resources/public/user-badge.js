// Shows who's signed in (or "Guest") in the page header, using /api/me.
// Any page can opt in with <div id="user-badge" class="user-badge"></div>.

(async function () {
  const badge = document.getElementById('user-badge');
  if (!badge) return;

  function renderGuest() {
    badge.textContent = '';
    const guest = document.createElement('span');
    guest.className = 'guest';
    guest.textContent = 'Guest';
    badge.appendChild(guest);

    const signIn = document.createElement('a');
    signIn.href = '/login.html';
    signIn.textContent = 'Sign in';
    badge.appendChild(signIn);
  }

  try {
    const response = await fetch('/api/me');
    if (!response.ok) {
      renderGuest();
      return;
    }

    const user = await response.json();
    badge.textContent = '';
    if (user.picture && user.picture.startsWith('https://')) {
      const avatar = document.createElement('img');
      avatar.src = user.picture;
      avatar.alt = '';
      badge.appendChild(avatar);
    }
    const name = document.createElement('span');
    name.textContent = user.name || user.email;
    badge.appendChild(name);

    const signOut = document.createElement('a');
    signOut.href = '/oauth/logout';
    signOut.textContent = 'Sign out';
    badge.appendChild(signOut);
  } catch {
    renderGuest();
  }
})();
