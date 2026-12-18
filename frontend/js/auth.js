function fillDemo(email, pwd) {
  const emailEl = document.getElementById('email');
  const pwdEl = document.getElementById('password');
  if (emailEl) emailEl.value = email;
  if (pwdEl) pwdEl.value = pwd;
}

document.addEventListener('DOMContentLoaded', async () => {
  const loginForm = document.getElementById('login-form');
  const registerForm = document.getElementById('register-form');

  if (loginForm) {
    await initLayout('login');
    if (AuthStorage.isLoggedIn()) {
      window.location.href = './dashboard.html';
      return;
    }

    loginForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const errBox = document.getElementById('login-error');
      errBox.classList.add('d-none');
      const btn = document.getElementById('login-btn');
      setButtonLoading(btn, true, 'Signing in...');

      try {
        const res = await apiFetch('/auth/login', {
          method: 'POST',
          body: JSON.stringify({
            email: document.getElementById('email').value.trim(),
            password: document.getElementById('password').value
          })
        });
        AuthStorage.setSession(res.token, res.user);
        window.location.href = res.user.role === 'ADMIN' ? './admin.html' : './dashboard.html';
      } catch (err) {
        errBox.textContent = err.message;
        errBox.classList.remove('d-none');
      } finally {
        setButtonLoading(btn, false);
      }
    });
  }

  if (registerForm) {
    await initLayout('register');
    if (AuthStorage.isLoggedIn()) {
      window.location.href = './dashboard.html';
      return;
    }

    registerForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const errBox = document.getElementById('reg-error');
      errBox.classList.add('d-none');
      const btn = document.getElementById('reg-btn');
      setButtonLoading(btn, true, 'Creating account...');

      try {
        const res = await apiFetch('/auth/register', {
          method: 'POST',
          body: JSON.stringify({
            fullName: document.getElementById('fullName').value.trim(),
            email: document.getElementById('email').value.trim(),
            location: document.getElementById('location').value.trim(),
            role: document.getElementById('role').value,
            password: document.getElementById('password').value
          })
        });
        AuthStorage.setSession(res.token, res.user);
        window.location.href = './dashboard.html';
      } catch (err) {
        errBox.textContent = err.message;
        errBox.classList.remove('d-none');
      } finally {
        setButtonLoading(btn, false);
      }
    });
  }
});
