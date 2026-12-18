function initVoiceSearch({ inputId, buttonId, statusId }) {
  const input = document.getElementById(inputId);
  const btn = document.getElementById(buttonId);
  if (!input || !btn) return;

  btn.classList.remove('d-none');
  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;

  let recognition = null;
  let listening = false;

  const setStatus = (html, tone = 'muted') => {
    if (!statusId) return;
    const el = document.getElementById(statusId);
    if (!el) return;
    if (!html) {
      el.classList.add('d-none');
      el.innerHTML = '';
      return;
    }
    el.className = `small mt-2 text-${tone}`;
    el.innerHTML = html;
  };

  const resetBtn = () => {
    listening = false;
    btn.classList.remove('btn-danger', 'kl-voice-listening');
    btn.classList.add('btn-outline-sage');
    btn.title = 'Search by Voice';
    btn.innerHTML = '<i class="bi bi-mic-fill me-1"></i><span class="d-none d-md-inline">Voice</span>';
  };

  resetBtn();

  btn.addEventListener('click', () => {
    if (!SpeechRecognition) {
      showToast('Voice search is not supported in this browser. Please type your keywords instead.', 'warning');
      setStatus('<i class="bi bi-info-circle me-1"></i>Voice recognition is unavailable in this browser — normal text search is ready.', 'muted');
      input.focus();
      return;
    }

    if (listening && recognition) {
      recognition.stop();
      resetBtn();
      setStatus('<i class="bi bi-x-circle me-1"></i>Voice search stopped.', 'muted');
      return;
    }

    recognition = new SpeechRecognition();
    recognition.lang = navigator.language || 'en-US';
    recognition.interimResults = true;
    recognition.continuous = false;
    recognition.maxAlternatives = 1;

    recognition.onstart = () => {
      listening = true;
      btn.classList.remove('btn-outline-sage');
      btn.classList.add('btn-danger', 'kl-voice-listening');
      btn.title = 'Stop Voice Search';
      btn.innerHTML = '<i class="bi bi-stop-circle-fill me-1"></i><span>Stop</span>';
      setStatus('<i class="bi bi-mic-fill text-danger me-1"></i><strong>Listening...</strong> Speak your search keywords, or click Stop to cancel.', 'danger');
    };

    recognition.onresult = (event) => {
      let transcript = '';
      for (let i = 0; i < event.results.length; i++) {
        transcript += event.results[i][0].transcript;
      }
      input.value = transcript.trim();
      const isFinal = event.results[event.results.length - 1].isFinal;
      if (isFinal) {
        setStatus('<i class="bi bi-check-circle-fill text-success me-1"></i>Recognized! Edit the text above if needed, then press <strong>Search</strong>.', 'success');
        input.focus();
      }
    };

    recognition.onerror = (event) => {
      resetBtn();
      if (event.error === 'not-allowed' || event.error === 'service-not-allowed') {
        showToast('Microphone permission was denied. Allow mic access or use text search.', 'warning');
        setStatus('<i class="bi bi-mic-mute me-1"></i>Microphone permission denied. Please enable microphone access in your browser or type your search.', 'danger');
      } else if (event.error === 'no-speech') {
        setStatus('<i class="bi bi-volume-mute me-1"></i>No speech detected. Click the microphone to try again or type your search.', 'muted');
      } else {
        showToast(`Voice search error: ${event.error}`, 'warning');
        setStatus(`<i class="bi bi-exclamation-triangle me-1"></i>Voice recognition error (${escapeHtml(event.error)}). You can type normally instead.`, 'danger');
      }
    };

    recognition.onend = () => {
      if (listening) {
        resetBtn();
      }
    };

    try {
      recognition.start();
    } catch {
      resetBtn();
    }
  });
}
