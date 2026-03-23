/**
 * admin.js — VaccineTracker Admin Panel
 * Real-time token queue, Mark Done, and Add Custom Vaccine features.
 */

/* ── State ─────────────────────────────────────────── */
let allTokens      = [];      // full list from Firestore listener
let currentFilter  = 'waiting';
let pendingService  = null;    // { tokenId, uid, patientId, patientName, ... }
let selectedVaxIds  = [];      // local state for checkbox selection
let pendingVaxFor  = null;    // { tokenId, uid, patientId, patientName, nextOrderIndex }
let unsubscribe    = null;

/* ── Init ──────────────────────────────────────────── */
document.addEventListener('DOMContentLoaded', () => {
  const today = new Date();
  document.getElementById('stat-date').textContent =
    today.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });

  // Set default date for vaccine modal to today
  document.getElementById('vax-date').value = getTodayStr();

  listenTokens();
  listenFeedback();
});

/* ── Real-time Listener ─────────────────────────────── */
function listenTokens () {
  const todayStr = getTodayStr();
  unsubscribe = db.collection('tokens')
    .where('dateStr', '==', todayStr)
    .orderBy('tokenNumber')
    .onSnapshot(snap => {
      allTokens = snap.docs.map(d => ({ id: d.id, ...d.data() }));
      updateStats();
      renderTable();
      updateTabTitle();
    }, err => {
      showToast('Firestore error: ' + err.message, 'error');
    });
}

/* ── Stats ─────────────────────────────────────────── */
function updateStats () {
  const waiting = allTokens.filter(t => t.status === 'waiting').length;
  const done    = allTokens.filter(t => t.status === 'done').length;
  document.getElementById('stat-total').textContent   = allTokens.length;
  document.getElementById('stat-waiting').textContent = waiting;
  document.getElementById('stat-done').textContent    = done;
  document.getElementById('waiting-badge').textContent = waiting;
}

function updateTabTitle () {
  const waiting = allTokens.filter(t => t.status === 'waiting').length;
  document.title = waiting > 0
    ? `(${waiting}) Admin Panel — VaccineTracker`
    : 'Admin Panel — VaccineTracker';
}

/* ── Filter ─────────────────────────────────────────── */
window.setFilter = function (filter, btn) {
  currentFilter = filter;
  document.querySelectorAll('.filter-tab').forEach(el => el.classList.remove('active'));
  btn.classList.add('active');
  renderTable();
};

/* ── Render Table ───────────────────────────────────── */
function renderTable () {
  const filtered = currentFilter === 'all'
    ? allTokens
    : allTokens.filter(t => t.status === currentFilter);

  const tbody = document.getElementById('token-tbody');

  if (filtered.length === 0) {
    tbody.innerHTML = `
      <tr><td colspan="9">
        <div class="empty-state">
          <div class="empty-icon">${currentFilter === 'waiting' ? '⏳' : '✅'}</div>
          <h3>No ${currentFilter === 'all' ? '' : currentFilter} tokens</h3>
          <p>${currentFilter === 'waiting' ? 'All patients have been attended to.' : 'No tokens here yet.'}</p>
        </div>
      </td></tr>`;
    return;
  }

  tbody.innerHTML = filtered.map(t => {
    const isDone   = t.status === 'done';
    const timeStr  = t.generatedAt
      ? (t.generatedAt.toDate ? t.generatedAt.toDate().toLocaleTimeString() : '—')
      : '—';

    return `
      <tr class="${isDone ? 'row-done' : ''}" id="row-${t.id}">
        <td class="token-num-cell">#${t.tokenNumber}</td>
        <td class="patient-name-cell">
          <div>${esc(t.patientName)}</div>
          <div style="font-size:11px;color:var(--text-muted);margin-top:2px;">${esc(t.gender || '')}</div>
        </td>
        <td>${esc(t.dob || '—')}</td>
        <td><span class="blood-pill">${esc(t.bloodGroup || '—')}</span></td>
        <td>
          <div style="font-weight:500;">${esc(t.parentName || '—')}</div>
          <div style="font-size:12px;color:var(--text-muted)">${esc(t.parentPhone || '')}</div>
        </td>
        <td class="vaccine-cell">💉 ${esc(t.vaccineDetails || 'N/A')}</td>
        <td>
          <span class="pill ${isDone ? 'pill-done' : 'pill-waiting'}">
            ${isDone ? '✅ Done' : '⏳ Waiting'}
          </span>
        </td>
        <td class="time-cell">${timeStr}</td>
        <td class="actions-cell">
          <div class="flex items-center gap-10">
            ${!isDone ? `
              <button class="btn btn-success" onclick="openServiceModal('${t.id}')">
                🩺 Service Patient
              </button>
            ` : ''}
            <button class="btn btn-purple" onclick="openVaxModal('${t.id}')">
              ➕ Add Vaccine
            </button>
          </div>
        </td>
      </tr>`;
  }).join('');
}

/* ══════════════════════════════════════════════════════
   SERVICE MODAL (MARK DONE)
══════════════════════════════════════════════════════ */
window.openServiceModal = async function (tokenId) {
  const token = allTokens.find(t => t.id === tokenId);
  if (!token) return;
  pendingService = token;
  selectedVaxIds = [];

  document.getElementById('service-patient-info').innerHTML =
    `Patient: <strong>${esc(token.patientName)}</strong> &nbsp;|&nbsp; Token: <strong>#${token.tokenNumber}</strong>`;

  const listContainer = document.getElementById('service-vax-list');
  listContainer.innerHTML = '<div class="loading-state"><div class="spinner"></div> Loading patient vaccines…</div>';
  document.getElementById('service-modal').classList.add('open');

  try {
    // Fetch all vaccines for this patient
    const snap = await db
      .collection('users').doc(token.uid)
      .collection('patients').doc(token.patientId)
      .collection('vaccines')
      .orderBy('orderIndex')
      .get();

    const vaccines = snap.docs.map(d => ({ id: d.id, ...d.data() }))
      .filter(v => v.status !== 'taken'); // Only pending/overdue

    if (vaccines.length === 0) {
      listContainer.innerHTML = '<div class="empty-state"><h3>No pending vaccines</h3><p>Patient is up to date.</p></div>';
    } else {
      listContainer.innerHTML = vaccines.map(v => `
        <div class="vax-item ${v.id === token.vaccineId ? 'selected' : ''}" onclick="toggleVaxSelection('${v.id}')" id="vax-item-${v.id}">
          <input type="checkbox" id="chk-${v.id}" ${v.id === token.vaccineId ? 'checked' : ''} onclick="event.stopPropagation(); toggleVaxSelection('${v.id}')">
          <div class="vax-item-info">
            <div class="vax-item-name">${esc(v.vaccineName)} — ${esc(v.dose)}</div>
            <div class="vax-item-date">Due: ${esc(v.dueDate || '—')}</div>
          </div>
        </div>
      `).join('');

      // Auto-select the one from the QR
      if (token.vaccineId) selectedVaxIds.push(token.vaccineId);
    }
  } catch (err) {
    listContainer.innerHTML = `<div class="toast-error">Error loading vaccines: ${err.message}</div>`;
  }
};

window.toggleVaxSelection = function (vaxId) {
  const chk = document.getElementById(`chk-${vaxId}`);
  const item = document.getElementById(`vax-item-${vaxId}`);
  
  if (selectedVaxIds.includes(vaxId)) {
    selectedVaxIds = selectedVaxIds.filter(id => id !== vaxId);
    chk.checked = false;
    item.classList.remove('selected');
  } else {
    selectedVaxIds.push(vaxId);
    chk.checked = true;
    item.classList.add('selected');
  }
};

window.closeServiceModal = function () {
  document.getElementById('service-modal').classList.remove('open');
  pendingService = null;
  selectedVaxIds = [];
};

window.confirmDone = async function () {
  if (!pendingService) return;
  const btn = document.getElementById('confirm-yes-btn');
  btn.disabled = true;
  btn.textContent = 'Saving…';

  try {
    const batch = db.batch();
    const today = getTodayStr();

    // 1. Update token
    batch.update(db.collection('tokens').doc(pendingService.id), { status: 'done' });

    // 2. Update all selected vaccines
    selectedVaxIds.forEach(vaxId => {
      const vRef = db
        .collection('users').doc(pendingService.uid)
        .collection('patients').doc(pendingService.patientId)
        .collection('vaccines').doc(vaxId);
      batch.update(vRef, {
        status: 'taken',
        takenDate: today
      });
    });

    await batch.commit();
    showToast(`Service completed for ${pendingService.patientName} ✅`, 'success');
    closeServiceModal();
  } catch (err) {
    showToast('Error: ' + err.message, 'error');
  } finally {
    btn.disabled = false;
    btn.textContent = '✅ Confirm & Mark Done';
  }
};

/* ══════════════════════════════════════════════════════
   ADD VACCINE / BOOSTER
══════════════════════════════════════════════════════ */
window.openVaxModal = async function (tokenId) {
  const token = allTokens.find(t => t.id === tokenId);
  if (!token) return;

  // Get current max orderIndex for this patient's vaccines
  let nextOrderIndex = 100;
  if (token.uid && token.patientId) {
    try {
      const vaxSnap = await db
        .collection('users').doc(token.uid)
        .collection('patients').doc(token.patientId)
        .collection('vaccines')
        .orderBy('orderIndex', 'desc')
        .limit(1)
        .get();
      if (!vaxSnap.empty) {
        nextOrderIndex = (vaxSnap.docs[0].data().orderIndex || 100) + 1;
      }
    } catch (e) { /* use default */ }
  }

  pendingVaxFor = {
    tokenId,
    uid:        token.uid,
    patientId:  token.patientId,
    patientName: token.patientName,
    nextOrderIndex
  };

  document.getElementById('modal-patient-info').innerHTML =
    `Patient: <strong>${esc(token.patientName)}</strong> &nbsp;|&nbsp; ` +
    `DOB: <strong>${esc(token.dob || '—')}</strong> &nbsp;|&nbsp; ` +
    `Blood: <strong>${esc(token.bloodGroup || '—')}</strong>`;

  // Reset form
  document.getElementById('vax-name').value  = '';
  document.getElementById('vax-dose').value  = '';
  document.getElementById('vax-date').value  = getTodayStr();
  document.getElementById('vax-notes').value = '';
  document.getElementById('vax-has-booster').checked = false;
  toggleBoosterFields(false);

  document.getElementById('vax-modal').classList.add('open');
};

window.toggleBoosterFields = function (show) {
  const section = document.getElementById('booster-section');
  if (show) {
    section.classList.add('show');
    // Pre-fill booster name with current vax name if possible
    const currentName = document.getElementById('vax-name').value;
    document.getElementById('booster-name').value = currentName ? currentName + ' Booster' : '';
  } else {
    section.classList.remove('show');
  }
};

window.closeVaxModal = function () {
  document.getElementById('vax-modal').classList.remove('open');
  pendingVaxFor = null;
};

// Close modal when clicking backdrop
document.getElementById('vax-modal').addEventListener('click', function (e) {
  if (e.target === this) closeVaxModal();
});

window.fillVax  = (v) => { document.getElementById('vax-name').value = v; };
window.fillDose = (d) => { document.getElementById('vax-dose').value = d; };

window.submitVaccine = async function () {
  const name  = document.getElementById('vax-name').value.trim();
  const dose  = document.getElementById('vax-dose').value.trim();
  const date  = document.getElementById('vax-date').value;
  const notes = document.getElementById('vax-notes').value.trim();
  
  const hasBooster  = document.getElementById('vax-has-booster').checked;
  const boosterName = document.getElementById('booster-name').value.trim();
  const boosterDate = document.getElementById('booster-date').value;

  if (!name || !dose || !date) {
    showToast('Please fill in Vaccine Name, Dose, and Date.', 'error');
    return;
  }
  if (hasBooster && (!boosterName || !boosterDate)) {
    showToast('Please fill in Booster Name and Next Due Date.', 'error');
    return;
  }

  if (!pendingVaxFor || !pendingVaxFor.uid || !pendingVaxFor.patientId) {
    showToast('Patient data missing — cannot add vaccine.', 'error');
    return;
  }

  const btn = document.getElementById('vax-submit-btn');
  btn.disabled = true;
  btn.textContent = 'Saving…';

  try {
    const { uid, patientId, nextOrderIndex } = pendingVaxFor;
    const batch = db.batch();
    const patRef = db.collection('users').doc(uid).collection('patients').doc(patientId);

    // 1. Current vaccine document
    const vRef = patRef.collection('vaccines').doc();
    batch.set(vRef, {
      vaccineName:    name,
      dose:           dose,
      dueDate:        date,
      dueDateMillis:  new Date(date).getTime(),
      takenDate:      date,
      status:         'taken',
      notes:          notes,
      orderIndex:     nextOrderIndex,
      addedByAdmin:   true
    });

    // 2. Optional Booster document
    if (hasBooster) {
      const bRef = patRef.collection('vaccines').doc();
      batch.set(bRef, {
        vaccineName:    boosterName,
        dose:           'Booster',
        dueDate:        boosterDate,
        dueDateMillis:  new Date(boosterDate).getTime(),
        takenDate:      null,
        status:         'pending',
        notes:          '',
        orderIndex:     nextOrderIndex + 1,
        addedByAdmin:   true
      });
    }

    await batch.commit();
    showToast(`${name} added to ${pendingVaxFor.patientName}'s profile ✅`, 'success');
    closeVaxModal();
  } catch (err) {
    showToast('Error saving vaccine: ' + err.message, 'error');
  } finally {
    btn.disabled = false;
    btn.textContent = '💉 Add Vaccine';
  }
};

/* ══════════════════════════════════════════════════════
   FEEDBACK & QUERIES
══════════════════════════════════════════════════════ */

let allFeedback       = [];
let currentFbFilter   = 'unread';
let feedbackUnsub     = null;

// Start listening when DOM is ready (called from DOMContentLoaded)
function listenFeedback () {
  feedbackUnsub = db.collection('feedback')
    .orderBy('submittedAt', 'desc')
    .onSnapshot(snap => {
      allFeedback = snap.docs.map(d => ({ id: d.id, ...d.data() }));
      renderFeedback();
      updateFeedbackBadge();
    }, err => {
      showToast('Feedback load error: ' + err.message, 'error');
    });
}

window.setFeedbackFilter = function (filter, btn) {
  currentFbFilter = filter;
  document.querySelectorAll('[data-fb-filter]').forEach(el => el.classList.remove('active'));
  btn.classList.add('active');
  renderFeedback();
};

function renderFeedback () {
  const filtered = currentFbFilter === 'all'
    ? allFeedback
    : allFeedback.filter(f => f.status === 'unread');

  const list = document.getElementById('feedback-list');

  if (filtered.length === 0) {
    list.innerHTML = `
      <div class="empty-state" style="padding:40px 0;">
        <div class="empty-icon">📭</div>
        <h3>No ${currentFbFilter === 'unread' ? 'unread' : ''} feedback</h3>
        <p>${currentFbFilter === 'unread' ? 'All queries have been read.' : 'No feedback submitted yet.'}</p>
      </div>`;
    return;
  }

  list.innerHTML = filtered.map(f => {
    const isUnread = f.status === 'unread';
    const ts = f.submittedAt
      ? (f.submittedAt.toDate ? f.submittedAt.toDate().toLocaleString('en-IN') : '—')
      : '—';

    return `
      <div class="feedback-card ${isUnread ? 'unread' : ''}" id="fb-${f.id}">
        <div class="fb-header">
          <div>
            <div class="fb-subject">${esc(f.subject)}</div>
            <div class="fb-meta">
              👤 ${esc(f.userName || 'Unknown')} &nbsp;|&nbsp;
              ✉ ${esc(f.userEmail || '—')} &nbsp;|&nbsp;
              🕒 ${ts}
            </div>
          </div>
          <div style="display:flex;gap:8px;align-items:center;flex-shrink:0;margin-left:12px;">
            ${isUnread ? `<span class="badge-unread">Unread</span>` : `<span style="font-size:11px;color:var(--success);">✅ Read</span>`}
            ${isUnread
              ? `<button class="btn btn-primary" style="font-size:12px;padding:6px 14px;" onclick="markFeedbackRead('${f.id}')">Mark Read</button>`
              : ''}
          </div>
        </div>
        <div class="fb-message">${esc(f.message)}</div>
      </div>`;
  }).join('');
}

window.markFeedbackRead = async function (feedbackId) {
  try {
    await db.collection('feedback').doc(feedbackId).update({ status: 'read' });
    showToast('Marked as read ✅', 'success');
  } catch (err) {
    showToast('Error: ' + err.message, 'error');
  }
};

function updateFeedbackBadge () {
  const unread = allFeedback.filter(f => f.status === 'unread').length;
  document.getElementById('feedback-unread-badge').textContent = unread;
}

/* ── Toast ──────────────────────────────────────────── */
function showToast (msg, type = 'info') {
  const icons = { success: '✅', error: '❌', info: 'ℹ️' };
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  el.innerHTML = `<span>${icons[type]}</span><span>${esc(msg)}</span>`;
  document.getElementById('toast-container').appendChild(el);
  setTimeout(() => {
    el.style.animation = 'slideOut 0.3s ease forwards';
    setTimeout(() => el.remove(), 310);
  }, 4000);
}

/* ── Util ──────────────────────────────────────────── */
function getTodayStr () {
  return new Date().toISOString().slice(0, 10);
}

function esc (str) {
  const d = document.createElement('div');
  d.textContent = str || '';
  return d.innerHTML;
}

window.addEventListener('beforeunload', () => {
  if (unsubscribe) unsubscribe();
  if (feedbackUnsub) feedbackUnsub();
});
