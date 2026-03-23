/**
 * scanner.js — VaccineTracker PC Token Scanner
 * Uses jsQR to decode QR frames from webcam, then creates Token docs in Firestore.
 */

/* ── State ─────────────────────────────────────────── */
let videoStream     = null;
let animationId     = null;
let lastScannedCode = null;
let lastScanTime    = 0;
let isCooldown      = false;       // prevents duplicate scans while overlay is shown
let todayTokens     = [];          // cached list of today's tokens
let statsUnsub      = null;        // Firestore listener unsubscribe

const COOLDOWN_MS   = 3000;        // ignore same QR for 3 s after successful scan

/* ── DOM refs ──────────────────────────────────────── */
const video           = document.getElementById('camera-video');
const canvas          = document.getElementById('camera-canvas');
const ctx             = canvas.getContext('2d');
const placeholder     = document.getElementById('camera-placeholder');
const scanOverlay     = document.getElementById('scan-overlay');
const statusDot       = document.getElementById('status-dot');
const statusText      = document.getElementById('status-text');
const tokenOverlay    = document.getElementById('token-overlay');
const recentList      = document.getElementById('recent-list');
const dupBanner       = document.getElementById('duplicate-banner');
const dupMsg          = document.getElementById('duplicate-msg');

/* ── Camera ─────────────────────────────────────────── */
window.startCamera = async function () {
  try {
    videoStream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: 'environment', width: { ideal: 1280 }, height: { ideal: 720 } }
    });
    video.srcObject = videoStream;
    video.style.display = 'block';
    placeholder.style.display = 'none';
    scanOverlay.style.display = 'flex';
    statusDot.classList.add('active');
    statusText.textContent = 'Scanning…';
    video.addEventListener('loadedmetadata', () => {
      canvas.width  = video.videoWidth;
      canvas.height = video.videoHeight;
      requestAnimationFrame(scanFrame);
    });
    listenStats();
  } catch (err) {
    showToast('Camera error: ' + err.message, 'error');
  }
};

function stopCamera () {
  if (videoStream) videoStream.getTracks().forEach(t => t.stop());
  if (animationId)  cancelAnimationFrame(animationId);
  if (statsUnsub)   statsUnsub();
}

/* ── QR Frame Loop ─────────────────────────────────── */
function scanFrame () {
  animationId = requestAnimationFrame(scanFrame);
  if (video.readyState < video.HAVE_ENOUGH_DATA) return;

  ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
  const imageData     = ctx.getImageData(0, 0, canvas.width, canvas.height);
  const decoded       = jsQR(imageData.data, imageData.width, imageData.height, {
    inversionAttempts: 'dontInvert'
  });

  if (!decoded) return;
  const now = Date.now();
  if (isCooldown) return;
  if (decoded.data === lastScannedCode && now - lastScanTime < COOLDOWN_MS) return;

  lastScannedCode = decoded.data;
  lastScanTime    = now;
  handleQRData(decoded.data);
}

/* ── QR Payload Handler ────────────────────────────── */
async function handleQRData (raw) {
  let payload;
  try {
    payload = JSON.parse(raw);
  } catch {
    showToast('Invalid QR code format.', 'error');
    return;
  }

  const required = ['uid', 'patientId', 'patientName'];
  if (required.some(k => !payload[k])) {
    showToast('QR code does not belong to VaccineTracker.', 'error');
    return;
  }

  isCooldown = true;
  hideDuplicate();
  statusText.textContent = 'Processing…';

  /* Check for duplicate token today for this patient */
  const todayStr = getTodayStr();
  try {
    const existing = await db.collection('tokens')
      .where('patientId', '==', payload.patientId)
      .where('dateStr', '==', todayStr)
      .get();

    if (!existing.empty) {
      const existingToken = existing.docs[0].data();
      showDuplicate(payload.patientName, existingToken.tokenNumber);
      statusText.textContent = 'Scanning…';
      setTimeout(() => {
        isCooldown = false;
        hideDuplicate();
      }, 5000);
      return;
    }

    /* Get next token number (count today's tokens + 1) */
    const todaySnap = await db.collection('tokens')
      .where('dateStr', '==', todayStr)
      .get();
    const nextNumber = todaySnap.size + 1;

    /* Build token document */
    const token = {
      patientId:      payload.patientId,
      uid:            payload.uid,
      patientName:    payload.patientName,
      dob:            payload.dob            || '',
      gender:         payload.gender         || '',
      bloodGroup:     payload.bloodGroup     || '',
      parentName:     payload.parentName     || '',
      parentPhone:    payload.parentPhone    || '',
      vaccineDetails: payload.nextVaccine    || 'N/A',
      vaccineId:      payload.vaccineId      || '',
      tokenNumber:    nextNumber,
      status:         'waiting',
      dateStr:        todayStr,
      generatedAt:    firebase.firestore.FieldValue.serverTimestamp()
    };

    const docRef = await db.collection('tokens').add(token);
    token.id = docRef.id;

    showTokenOverlay(token);
    prependRecent(token);
    showToast(`Token #${nextNumber} generated for ${payload.patientName} 🎉`, 'success');
    statusText.textContent = 'Scanning…';
    setTimeout(() => { isCooldown = false; }, COOLDOWN_MS);

  } catch (err) {
    showToast('Firestore error: ' + err.message, 'error');
    statusText.textContent = 'Scanning…';
    isCooldown = false;
  }
}

/* ── Stats Listener ────────────────────────────────── */
function listenStats () {
  const todayStr = getTodayStr();
  statsUnsub = db.collection('tokens')
    .where('dateStr', '==', todayStr)
    .onSnapshot(snap => {
      let waiting = 0, done = 0;
      snap.forEach(d => {
        if (d.data().status === 'waiting') waiting++;
        else done++;
      });
      document.getElementById('stat-today').textContent   = snap.size;
      document.getElementById('stat-waiting').textContent = waiting;
      document.getElementById('stat-done').textContent    = done;
    });
}

/* ── Token Overlay ─────────────────────────────────── */
function showTokenOverlay (token) {
  document.getElementById('tok-number').textContent  = token.tokenNumber;
  document.getElementById('tok-name').textContent    = token.patientName;
  document.getElementById('tok-vaccine').textContent = token.vaccineDetails !== 'N/A'
    ? '💉 ' + token.vaccineDetails
    : '✅ All vaccines up to date';

  const details = [
    { label: 'DOB',          val: token.dob         || '—' },
    { label: 'Gender',       val: token.gender       || '—' },
    { label: 'Blood Group',  val: token.bloodGroup   || '—' },
    { label: 'Parent',       val: token.parentName   || '—' },
    { label: 'Phone',        val: token.parentPhone  || '—' },
    { label: 'Date',         val: token.dateStr      || '—' },
  ];

  const grid = document.getElementById('tok-details');
  grid.innerHTML = details.map(d => `
    <div class="token-detail-item">
      <div class="td-label">${d.label}</div>
      <div class="td-val">${d.val}</div>
    </div>
  `).join('');

  tokenOverlay.classList.add('show');
  tokenOverlay.onclick = () => dismissToken();
  // Auto-dismiss after 12 s
  setTimeout(() => dismissToken(), 12000);
}

window.dismissToken = function () {
  tokenOverlay.classList.remove('show');
};

/* ── Recent List ───────────────────────────────────── */
function prependRecent (token) {
  const empty = recentList.querySelector('.empty-state');
  if (empty) empty.remove();

  const el = document.createElement('div');
  el.className = 'recent-item';
  el.innerHTML = `
    <div class="ri-top">
      <span class="ri-name">${esc(token.patientName)}</span>
      <span class="ri-token">#${token.tokenNumber}</span>
    </div>
    <div class="ri-vaccine">${esc(token.vaccineDetails)}</div>
    <div class="ri-time">${new Date().toLocaleTimeString()}</div>
  `;
  recentList.insertBefore(el, recentList.firstChild);
}

/* ── Duplicate Banner ──────────────────────────────── */
function showDuplicate (name, existingNum) {
  dupMsg.textContent = `${name} already has Token #${existingNum} for today.`;
  dupBanner.classList.add('show');
}
function hideDuplicate () {
  dupBanner.classList.remove('show');
}

/* ── Toast Helper ──────────────────────────────────── */
function showToast (msg, type = 'info') {
  const icons = { success: '✅', error: '❌', info: 'ℹ️' };
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  el.innerHTML = `<span>${icons[type]}</span><span>${msg}</span>`;
  document.getElementById('toast-container').appendChild(el);
  setTimeout(() => {
    el.style.animation = 'slideOut 0.3s ease forwards';
    setTimeout(() => el.remove(), 310);
  }, 4000);
}

/* ── Util ──────────────────────────────────────────── */
function getTodayStr () {
  return new Date().toISOString().slice(0, 10); // "YYYY-MM-DD"
}

function esc (str) {
  const div = document.createElement('div');
  div.textContent = str || '';
  return div.innerHTML;
}

/* ── Cleanup on page hide ──────────────────────────── */
window.addEventListener('beforeunload', stopCamera);
