let isRegister = false;

const authForm = document.getElementById('authForm');
const nameGroup = document.getElementById('nameGroup');
const authBtn = document.getElementById('authBtn');
const authSubtitle = document.getElementById('authSubtitle');
const toggleAuth = document.getElementById('toggleAuth');
const authMsg = document.getElementById('authMsg');

// Redirect if already logged in
if (localStorage.getItem('token')) {
  window.location.href = '/dashboard.html';
}

toggleAuth.addEventListener('click', () => {
  isRegister = !isRegister;
  nameGroup.style.display = isRegister ? 'block' : 'none';
  authBtn.textContent = isRegister ? 'Create Account' : 'Login';
  authSubtitle.textContent = isRegister ? 'Register a new account' : 'Sign in to manage your finances';
  toggleAuth.textContent = isRegister ? 'Already have an account? Login' : "Don't have an account? Register";
  authMsg.style.display = 'none';
});

authForm.addEventListener('submit', async (e) => {
  e.preventDefault();
  const payload = {
    email: document.getElementById('email').value.trim(),
    password: document.getElementById('password').value
  };
  if (isRegister) payload.name = document.getElementById('name').value.trim();

  try {
    const res = await fetch(isRegister ? '/api/auth/register' : '/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    const data = await res.json();

    if (!res.ok) {
      authMsg.textContent = data.message || 'Authentication failed';
      authMsg.className = 'msg';
      authMsg.style.display = 'block';
      return;
    }

    localStorage.setItem('token', data.token);
    localStorage.setItem('userName', data.name || '');
    localStorage.setItem('openingCash', data.openingCashBalance ?? 0);
    localStorage.setItem('openingBank', data.openingBankBalance ?? 0);
    window.location.href = '/dashboard.html';
  } catch (err) {
    authMsg.textContent = 'Server error. Make sure Spring Boot is running.';
    authMsg.style.display = 'block';
  }
});