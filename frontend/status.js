const output = document.querySelector('output');
const refresh = document.querySelector('button');

async function checkHealth() {
  refresh.disabled = true;
  output.textContent = 'Checking…';
  output.className = '';
  try {
    const response = await fetch('/api/health', { signal: AbortSignal.timeout(5000) });
    if (!response.ok || (await response.json()).status !== 'ok') {
      throw new Error('Unexpected health response');
    }
    output.textContent = 'Online';
    output.className = 'online';
  } catch {
    output.textContent = 'Unavailable';
  } finally {
    refresh.disabled = false;
  }
}

refresh.addEventListener('click', checkHealth);
checkHealth();
