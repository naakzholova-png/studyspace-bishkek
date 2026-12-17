/* StudySpace — фронтенд без фреймворков. Карта: 2ГИС (если есть ключ) или OpenStreetMap. */
'use strict';

// ---------------- helpers ----------------
const $ = (s, el = document) => el.querySelector(s);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const store = {
  get(k) { try { return localStorage.getItem(k); } catch { return null; } },
  set(k, v) { try { v == null ? localStorage.removeItem(k) : localStorage.setItem(k, v); } catch { /* ignore */ } },
};
const ICON = {
  wifi: '<path d="M12 20h.01"/><path d="M2 8.82a15 15 0 0 1 20 0"/><path d="M5 12.86a10 10 0 0 1 14 0"/><path d="M8.5 16.43a5 5 0 0 1 7 0"/>',
  plug: '<path d="M12 22v-5"/><path d="M9 8V2"/><path d="M15 8V2"/><path d="M18 8v5a4 4 0 0 1-4 4h-4a4 4 0 0 1-4-4V8Z"/>',
  quiet: '<path d="M3 14h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a9 9 0 0 1 18 0v7a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3"/>',
  food: '<path d="M10 2v2"/><path d="M14 2v2"/><path d="M6 2v2"/><path d="M16 8a1 1 0 0 1 1 1v8a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V9a1 1 0 0 1 1-1h14a4 4 0 1 1 0 8h-1"/>',
  price: '<path d="M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1"/><path d="M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4"/>',
  clock: '<circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/>',
  pin: '<path d="M20 10c0 5-5.54 10.19-7.4 11.8a1 1 0 0 1-1.2 0C9.54 20.19 4 15 4 10a8 8 0 0 1 16 0"/><circle cx="12" cy="10" r="3"/>',
  route: '<path d="M3 11 22 2l-9 19-2-8-8-2z"/>',
  users: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>',
  sparkles: '<path d="M9.94 15.5A2 2 0 0 0 8.5 14.06l-6.13-1.58a.5.5 0 0 1 0-.96L8.5 9.94A2 2 0 0 0 9.94 8.5l1.58-6.14a.5.5 0 0 1 .96 0l1.58 6.14a2 2 0 0 0 1.44 1.44l6.14 1.58a.5.5 0 0 1 0 .96l-6.14 1.58a2 2 0 0 0-1.44 1.44l-1.58 6.13a.5.5 0 0 1-.96 0z"/>',
  heart: '<path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>',
  left: '<path d="m15 18-6-6 6-6"/>', x: '<path d="M18 6 6 18"/><path d="m6 6 12 12"/>', check: '<path d="M20 6 9 17l-5-5"/>',
  user: '<path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
  calendar: '<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4"/><path d="M8 2v4"/><path d="M3 10h18"/>',
  image: '<rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="9" cy="9" r="2"/><path d="m21 15-3.09-3.09a2 2 0 0 0-2.82 0L6 21"/>',
  home: '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/>',
  book: '<path d="M12 7v14"/><path d="M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z"/>',
};
const ic = (n, size = 20) => `<svg class="i" style="width:${size}px;height:${size}px" viewBox="0 0 24 24">${ICON[n]}</svg>`;
const LEVEL = { low: 'мало людей', mid: 'средне', high: 'много людей' };
const LEVEL_SHORT = { low: 'Мало', mid: 'Средне', high: 'Много' };
const COLOR = { low: '#22C55E', mid: '#F59E0B', high: '#EF4444', none: '#94A3B8' };

function toast(msg, ms = 2600) {
  const t = $('#toast'); t.textContent = msg; t.hidden = false;
  clearTimeout(toast._t); toast._t = setTimeout(() => { t.hidden = true; }, ms);
}

// ---------------- API ----------------
const state = {
  token: store.get('ss_token'), user: null, places: [], selected: null, config: null,
  filters: { free: false, wifi: false, sockets: false, quiet: false, open_now: false, bookable: false, favorites: false, type: '' },
  near: null, myPos: null, q: '', picking: null, view: 'map',
};

async function api(path, opts = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (state.token) headers.Authorization = `Bearer ${state.token}`;
  const res = await fetch(path, { ...opts, headers: { ...headers, ...(opts.headers || {}) },
    body: opts.body && typeof opts.body !== 'string' ? JSON.stringify(opts.body) : opts.body });
  let data = null;
  try { data = await res.json(); } catch { /* пустой ответ */ }
  if (!res.ok) {
    if (res.status === 401 && state.token && !path.startsWith('/api/auth')) { logout(true); }
    const d = data && data.detail;
    throw new Error(Array.isArray(d) ? 'Проверьте заполнение полей' : (d || 'Ошибка сервера'));
  }
  return data;
}

// ---------------- map adapter: 2GIS или Leaflet ----------------
const MapView = {
  kind: null, map: null, markers: new Map(), extra: [],
  loadScript(src) {
    return new Promise((ok, fail) => { const s = document.createElement('script'); s.src = src; s.onload = ok; s.onerror = fail; document.head.appendChild(s); });
  },
  loadCss(href) { const l = document.createElement('link'); l.rel = 'stylesheet'; l.href = href; document.head.appendChild(l); },
  async init(el, center, key) {
    if (key) {
      try {
        await this.loadScript('https://mapgl.2gis.com/api/js/v1');
        this.map = new mapgl.Map(el, { center: [center[1], center[0]], zoom: 12.5, key });
        this.map.on('click', e => this.onClick && this.onClick(e.lngLat[1], e.lngLat[0]));
        this.kind = '2gis';
        this._watchSize(el);
        return;
      } catch (e) { console.warn('2ГИС не загрузился, переключаюсь на OpenStreetMap', e); }
    }
    this.loadCss('https://unpkg.com/leaflet@1.9.4/dist/leaflet.css');
    await this.loadScript('https://unpkg.com/leaflet@1.9.4/dist/leaflet.js');
    this.map = L.map(el, { zoomControl: true }).setView(center, 13);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '© OpenStreetMap' }).addTo(this.map);
    this.map.on('click', e => this.onClick && this.onClick(e.latlng.lat, e.latlng.lng));
    this.kind = 'leaflet';
    this._watchSize(el);
  },
  // карта сама подстраивается под размер блока (меняется при смене раздела, открытии карточки, размере окна)
  _watchSize(el) {
    const fit = () => { try { this.map && this.map.invalidateSize(); } catch { /* ignore */ } };
    if (window.ResizeObserver) new ResizeObserver(fit).observe(el);
    window.addEventListener('resize', fit);
    setTimeout(fit, 300);
  },
  refreshSize() { try { this.map && this.map.invalidateSize(); } catch { /* ignore */ } },
  _add(lat, lng, el, anchor) {
    if (!this.kind) return null;
    if (this.kind === '2gis') {
      return new mapgl.HtmlMarker(this.map, { coordinates: [lng, lat], html: el, anchor, interactive: true });
    }
    const icon = L.divIcon({ html: el, className: '', iconSize: null, iconAnchor: anchor });
    return L.marker([lat, lng], { icon }).addTo(this.map);
  },
  _remove(m) { if (!m) return; this.kind === '2gis' ? m.destroy() : m.remove(); },
  setPlaces(places, onClick) {
    this.markers.forEach(m => this._remove(m)); this.markers.clear();
    places.filter(p => p.lat != null).forEach(p => {
      const el = document.createElement('div');
      el.className = 'pin'; el.dataset.id = p.id; el.title = p.name;
      const c = COLOR[p.busy_now || 'none'];
      el.innerHTML = `<svg viewBox="0 0 32 40"><path d="M16 1C7.7 1 1 7.6 1 15.8 1 27 16 39 16 39s15-12 15-23.2C31 7.6 24.3 1 16 1z" fill="${c}" stroke="#fff" stroke-width="2"/><circle cx="16" cy="15.5" r="5.5" fill="#fff"/></svg>`;
      el.addEventListener('click', ev => { ev.stopPropagation(); onClick(p.id); });
      this.markers.set(p.id, this._add(p.lat, p.lng, el, [16, 40]));
    });
  },
  highlight(id) { document.querySelectorAll('.pin').forEach(el => el.classList.toggle('sel', +el.dataset.id === id)); },
  setExtra(items) { // моё местоположение, дом, учёба, друзья
    this.extra.forEach(m => this._remove(m)); this.extra = [];
    items.forEach(it => {
      const el = document.createElement('div'); el.className = it.cls; el.innerHTML = it.html || ''; if (it.title) el.title = it.title;
      this.extra.push(this._add(it.lat, it.lng, el, it.anchor || [10, 10]));
    });
  },
  center(lat, lng, zoom) {
    if (!this.kind) return;
    if (this.kind === '2gis') { this.map.setCenter([lng, lat]); if (zoom) this.map.setZoom(zoom); }
    else this.map.setView([lat, lng], zoom || this.map.getZoom());
  },
};

// ---------------- UI: top bar ----------------
function renderTop() {
  renderTabs();
  const el = $('#topActions');
  if (state.user) {
    el.innerHTML = `<button class="avatar" id="bProfile" title="Профиль">${esc(state.user.name.slice(0, 1).toUpperCase())}</button>`;
    $('#bProfile').onclick = () => setView('profile');
  } else {
    el.innerHTML = `<button class="btn btn-primary btn-sm" id="bLogin">Войти</button>`;
    $('#bLogin').onclick = () => openAuth('login');
  }
}

// ---------------- UI: filters ----------------
const CHIPS = [
  ['free', 'Бесплатно', null], ['wifi', 'Wi-Fi', 'wifi'], ['sockets', 'Розетки', 'plug'], ['quiet', 'Тихо', 'quiet'],
  ['open_now', 'Открыто сейчас', 'clock'], ['bookable', 'Можно забронировать', 'calendar'], ['favorites', 'Избранное', 'heart'],
];
const TYPES = ['', 'Коворкинг', 'Библиотека', 'Кафе', 'Антикафе', 'Парк'];

function renderChips() {
  $('#chips').innerHTML = CHIPS.map(([k, label, icn]) =>
    `<button class="chip ${state.filters[k] ? 'on' : ''}" data-k="${k}">${icn ? ic(icn, 18) : ''}${label}</button>`).join('') +
    `<span class="chip ${state.filters.type ? 'on' : ''}"><select id="typeSel">${TYPES.map(t =>
      `<option value="${t}" ${state.filters.type === t ? 'selected' : ''}>${t || 'Тип места'}</option>`).join('')}</select></span>`;
  $('#chips').querySelectorAll('button.chip').forEach(b => b.onclick = () => {
    const k = b.dataset.k;
    if (k === 'favorites' && !state.user) return openAuth('login', 'Войдите, чтобы сохранять избранное');
    state.filters[k] = !state.filters[k]; renderChips(); loadPlaces();
  });
  $('#typeSel').onchange = e => { state.filters.type = e.target.value; renderChips(); loadPlaces(); };

  const near = [['me', 'Рядом со мной', 'pin'], ['home', 'Ближе к дому', 'home'], ['study', 'Ближе к учёбе', 'book']];
  $('#near').innerHTML = near.map(([k, l, icn]) => `<button class="chip ${state.near === k ? 'on' : ''}" data-n="${k}">${ic(icn, 18)}${l}</button>`).join('');
  $('#near').querySelectorAll('button').forEach(b => b.onclick = () => setNear(b.dataset.n));
}

async function setNear(mode) {
  if (state.near === mode) { state.near = null; renderChips(); return loadPlaces(); }
  if (mode === 'me') {
    if (!state.myPos) { await locate(); if (!state.myPos) return; }
  } else {
    if (!state.user) return openAuth('login', 'Войдите, чтобы искать рядом с домом или учёбой');
    if (state.user[`${mode}_lat`] == null) { toast(`Укажите адрес ${mode === 'home' ? 'дома' : 'учёбы'} в профиле`); return setView('profile'); }
  }
  state.near = mode; renderChips(); loadPlaces();
  const o = originPoint(); if (o) MapView.center(o[0], o[1], 14);
}

function originPoint() {
  if (state.near === 'me' && state.myPos) return state.myPos;
  if (state.near && state.user && state.user[`${state.near}_lat`] != null) return [state.user[`${state.near}_lat`], state.user[`${state.near}_lng`]];
  return state.myPos;
}

// ---------------- places list ----------------
async function loadPlaces() {
  const p = new URLSearchParams();
  Object.entries(state.filters).forEach(([k, v]) => { if (v) p.set(k === 'type' ? 'type' : k, k === 'type' ? v : 'true'); });
  if (state.q) p.set('q', state.q);
  if (state.near === 'home' || state.near === 'study') p.set('near', state.near);
  else if (state.myPos) { p.set('lat', state.myPos[0]); p.set('lng', state.myPos[1]); }
  try {
    state.places = await api('/api/places?' + p.toString());
  } catch (e) { toast(e.message); state.places = []; }
  renderList();
  MapView.setPlaces(state.places, id => openPlace(id));
  if (state.selected) MapView.highlight(state.selected);
  renderExtraMarkers();
}

function amenSpan(val, icn, label) {
  const cls = val === 1 ? '' : val === 0 ? 'no' : 'unk';
  return `<span class="amen ${cls}" title="${val == null ? 'уточнять' : ''}">${ic(icn, 14)}${label}${val == null ? '?' : ''}</span>`;
}

function busyBadge(level, prefix = '') {
  return level ? `<span class="badge ${level}">${prefix}${LEVEL[level]}</span>` : '<span class="badge none">нет данных</span>';
}

function openLabel(p) {
  if (p.open_now === true) return `<span class="open">Открыто${p.closes_at && p.closes_at !== 'круглосуточно' ? ' до ' + p.closes_at : ' круглосуточно'}</span>`;
  if (p.open_now === false) return '<span class="closed">Закрыто</span>';
  return '<span class="muted">Часы уточнять</span>';
}

function renderList() {
  const n = state.places.length;
  $('#count').textContent = n ? `${n} ${plural(n, 'место', 'места', 'мест')}` : 'Ничего не найдено';
  $('#sortLabel').textContent = state.near === 'home' ? 'ближе к дому' : state.near === 'study' ? 'ближе к учёбе' : state.myPos ? 'ближе ко мне' : '';
  $('#list').innerHTML = n ? state.places.map(p => `
    <button class="card ${state.selected === p.id ? 'active' : ''}" data-id="${p.id}">
      <div class="thumb t-${esc(p.type)}" ${p.photo_url ? `style="background-image:url('${esc(p.photo_url)}')"` : ''}>${p.photo_url ? '' : ic('image', 28)}</div>
      <div class="card-body">
        <div class="card-title">${esc(p.name)}</div>
        <div class="muted small">${esc(p.type)}${p.distance ? ' · ' + p.distance : ''}${p.rating ? ` · ★ ${p.rating}` : ''}</div>
        <div class="row" style="margin:6px 0">${amenSpan(p.wifi, 'wifi', 'Wi-Fi')}${amenSpan(p.sockets, 'plug', 'Розетки')}${p.quiet === 1 ? amenSpan(1, 'quiet', 'Тихо') : ''}</div>
        <div class="row">${busyBadge(p.busy_now)} ${openLabel(p)}</div>
        ${p.lat == null ? '<div class="muted small" style="margin-top:4px">Нет координат — не показано на карте</div>' : ''}
      </div>
    </button>`).join('') : '<p class="muted">Попробуйте убрать часть фильтров.</p>';
  $('#list').querySelectorAll('.card').forEach(c => c.onclick = () => openPlace(+c.dataset.id));
}

function plural(n, a, b, c) {
  const m10 = n % 10, m100 = n % 100;
  return m10 === 1 && m100 !== 11 ? a : m10 >= 2 && m10 <= 4 && (m100 < 10 || m100 >= 20) ? b : c;
}

// ---------------- place detail ----------------
async function openPlace(id) {
  state.selected = id;
  MapView.highlight(id);
  const o = state.myPos;
  let p;
  try { p = await api(`/api/places/${id}` + (o ? `?lat=${o[0]}&lng=${o[1]}` : '')); } catch (e) { return toast(e.message); }
  if (p.lat != null) MapView.center(p.lat, p.lng, 15);
  const reviews = await api(`/api/places/${id}/reviews`).catch(() => []);
  if (state.view !== 'map' && state.view !== 'list') setView('map');
  document.body.classList.add('has-detail');
  $('#listView').hidden = true;
  const v = $('#detailView'); v.hidden = false; $('#panel').scrollTop = 0;
  $('#panel').classList.add('expanded');
  const fc = p.forecast;
  const today = (new Date().getDay() + 6) % 7;
  const am = (val, icn, label) => `<div class="${val === 0 ? 'off' : val == null ? 'unk' : ''}"><span class="ic">${ic(icn, 22)}</span>${label}${val == null ? '?' : ''}</div>`;
  v.innerHTML = `
    <button class="back" id="backBtn">${ic('left', 18)} Назад к списку</button>
    <div class="photo t-${esc(p.type)}" ${p.photo_url ? `style="background-image:url('${esc(p.photo_url)}')"` : ''}>
      ${p.photo_url ? '' : ic('image', 44)}
      ${busyBadge(p.busy_now, 'Сейчас: ')}
      <button class="icon-btn fav" id="favBtn" title="В избранное" style="color:${p.is_favorite ? '#EF4444' : '#0F172A'}">${ic('heart')}</button>
    </div>
    <h1>${esc(p.name)}</h1>
    <div class="muted">${esc(p.type)} · ${esc(p.price_text || '')}</div>
    <div class="muted row" style="margin-top:6px">${ic('pin', 16)} ${esc(p.address || '')}${p.distance ? ' · ' + p.distance : ''}</div>
    <div class="row" style="margin-top:8px">${openLabel(p)}${p.rating ? `<span class="muted">· <span class="stars">★</span> ${p.rating} (${p.reviews})</span>` : ''}</div>
    <div class="actions">
      <button class="btn btn-secondary" id="routeBtn" ${p.lat == null ? 'disabled' : ''}>${ic('route')}Маршрут</button>
      <button class="btn btn-primary" id="hereBtn">${ic('users')}Я здесь</button>
    </div>
    ${p.bookable ? `<button class="btn btn-primary btn-block" id="bookBtn" style="margin-top:8px">${ic('calendar')}Забронировать место</button>` : ''}

    <h2>Удобства</h2>
    <div class="amen-grid">
      ${am(p.wifi, 'wifi', 'Wi-Fi')}${am(p.sockets, 'plug', 'Розетки')}${am(p.quiet, 'quiet', 'Тихо')}${am(p.food, 'food', 'Еда')}
      <div><span class="ic">${ic('price', 22)}</span>${p.is_free === 1 ? 'Бесплатно' : 'Платно'}</div>
    </div>
    ${Object.keys(p.noise_votes || {}).length ? `<p class="muted small">Студенты отмечают: ${Object.entries(p.noise_votes).map(([k, n]) => ({ quiet: 'тихо', normal: 'нормально', loud: 'шумно' }[k] + ' — ' + n)).join(', ')}</p>` : ''}

    <h2>Прогноз загруженности <span class="tag-ai">${ic('sparkles', 14)}AI-прогноз</span></h2>
    ${fc.hours.length ? `
      <div class="chart">${fc.hours.map(h => `<div class="bar ${h.level} ${h.past ? 'past' : ''} ${h.hour === fc.best_hour ? 'best' : ''} ${fc.now && h.hour === fc.now.hour ? 'now' : ''}"
         style="height:${Math.max(6, h.value * 100)}%" title="${h.hour}:00 — ${LEVEL[h.level]}"></div>`).join('')}</div>
      <div class="hours-axis">${fc.hours.map((h, i) => `<span>${i % 2 === 0 ? h.hour : ''}</span>`).join('')}</div>
      ${fc.best_hour != null ? `<div class="best-time">${ic('sparkles', 22)} Лучшее время прийти: <b>${fc.best_hour}:00</b></div>` : ''}
      <p class="muted small">Прогноз учитывает тип места, день недели и отметки «Я здесь» (${fc.based_on_checkins} за 4 недели).</p>`
      : '<p class="muted">Сегодня закрыто.</p>'}

    <h2>Часы работы</h2>
    ${p.hours ? `<div class="hours-list">${p.hours.map((h, i) => `<div class="${i === today ? 'today' : ''}"><span>${h.day}${i === today ? ' (сегодня)' : ''}</span><span style="color:${h.text === 'Выходной' ? '#B91C1C' : 'inherit'}">${h.text}</span></div>`).join('')}</div>`
      : `<p class="muted">${esc(p.hours_text || 'Часы уточнять на месте')}</p>`}
    ${p.notes ? `<div class="note">${esc(p.notes)}</div>` : ''}

    <h2>Отзывы ${p.reviews ? `<span class="muted">(${p.reviews})</span>` : ''}</h2>
    <button class="btn btn-ghost btn-sm" id="reviewBtn">Оставить отзыв</button>
    <div>${reviews.length ? reviews.map(r => `
      <div class="review"><div class="row"><b>${esc(r.user)}</b><span class="stars">${'★'.repeat(r.rating)}${'☆'.repeat(5 - r.rating)}</span><span class="muted small">${esc(r.created_at.slice(0, 10))}</span></div>
      ${r.tags.length ? `<div class="row" style="margin:6px 0">${r.tags.map(t => `<span class="badge none">${esc(t)}</span>`).join('')}</div>` : ''}
      ${r.text ? `<div>${esc(r.text)}</div>` : ''}
      ${r.photo_url ? `<a href="${esc(r.photo_url)}" target="_blank"><img class="review-photo" src="${esc(r.photo_url)}" alt="Фото" loading="lazy"></a>` : ''}
      ${state.user && state.user.id === r.user_id ? `<button class="btn btn-ghost btn-sm review-del" data-del="${r.id}">Удалить мой отзыв</button>` : ''}</div>`).join('') : '<p class="muted">Пока нет отзывов — будьте первым.</p>'}</div>
    <div style="height:24px"></div>`;
  v.scrollIntoView({ block: 'start' }); $('#panel').scrollTop = 0;
  $('#backBtn').onclick = closePlace;
  $('#routeBtn').onclick = () => openRoute(p);
  $('#hereBtn').onclick = () => openCheckin(p);
  $('#reviewBtn').onclick = () => openReview(p);
  v.querySelectorAll('[data-del]').forEach(b => b.onclick = async () => {
    if (b.dataset.confirm !== '1') { b.dataset.confirm = '1'; b.textContent = 'Точно удалить? Нажмите ещё раз'; return; }
    try {
      await api(`/api/reviews/${b.dataset.del}`, { method: 'DELETE' });
      toast('Отзыв удалён'); openPlace(p.id); loadPlaces();
    } catch (e) { toast(e.message); }
  });
  $('#favBtn').onclick = () => toggleFav(p);
  if (p.bookable) $('#bookBtn').onclick = () => openBooking(p);
}

function closePlace() {
  state.selected = null; MapView.highlight(null);
  document.body.classList.remove('has-detail');
  $('#detailView').hidden = true; $('#listView').hidden = false;
  $('#panel').classList.remove('expanded');
  renderList();
}

function openRoute(p) {
  // маршрут в Google Картах (официальный формат ссылки); можно заменить на 2ГИС
  const u = new URL('https://www.google.com/maps/dir/');
  u.searchParams.set('api', '1');
  u.searchParams.set('destination', `${p.lat},${p.lng}`);
  if (state.myPos) u.searchParams.set('origin', `${state.myPos[0]},${state.myPos[1]}`);
  u.searchParams.set('travelmode', 'walking');
  window.open(u.toString(), '_blank', 'noopener');
}

async function toggleFav(p) {
  if (!state.user) return openAuth('login', 'Войдите, чтобы сохранять избранное');
  try {
    await api(`/api/favorites/${p.id}`, { method: p.is_favorite ? 'DELETE' : 'POST' });
    toast(p.is_favorite ? 'Убрано из избранного' : 'Добавлено в избранное');
    openPlace(p.id);
  } catch (e) { toast(e.message); }
}

// ---------------- modal helpers ----------------
function modal(html, onClose) {
  $('#modal').innerHTML = `<button class="icon-btn close" id="mClose">${ic('x')}</button>${html}`;
  $('#modalBg').hidden = false;
  const close = () => { $('#modalBg').hidden = true; onClose && onClose(); };
  $('#mClose').onclick = close;
  $('#modalBg').onclick = e => { if (e.target.id === 'modalBg') close(); };
  return close;
}
const closeModal = () => { $('#modalBg').hidden = true; };

// ---------------- разделы: Карта · Список · Брони · Друзья · Профиль ----------------
const VIEWS = [
  ['map', 'Карта', 'pin', false], ['list', 'Список', 'book', false],
  ['bookings', 'Брони', 'calendar', true], ['friends', 'Друзья', 'users', true], ['profile', 'Профиль', 'user', true],
];
function page(html) {
  $('#pageView').innerHTML = `<div class="page-inner">${html}</div>`;
  $('#pageView').scrollTop = 0;
}
function renderTabs() {
  $('#tabbar').innerHTML = VIEWS.map(([k, label, icn]) =>
    `<button class="tab ${state.view === k ? 'on' : ''}" data-v="${k}">${ic(icn, 20)}<span>${label}</span></button>`).join('');
  $('#tabbar').querySelectorAll('.tab').forEach(b => b.onclick = () => setView(b.dataset.v));
}
async function setView(v) {
  const def = VIEWS.find(x => x[0] === v);
  if (def && def[3] && !state.user) { state.pendingView = v; return openAuth('login', `Войдите, чтобы открыть раздел «${def[1]}»`); }
  closeModal();
  state.view = v;
  document.body.dataset.view = v;
  const isPage = ['bookings', 'friends', 'profile'].includes(v);
  $('#pageView').hidden = !isPage;
  if (v === 'map' || v === 'list') {
    // в «Списке» карточка места открывается на всю ширину, на «Карте» — сбоку/шторкой
    if (v === 'list' && !state.selected) { $('#detailView').hidden = true; $('#listView').hidden = false; }
    if (v === 'map' && !state.selected) $('#panel').classList.remove('expanded');
  }
  renderTabs();
  if (v === 'map') setTimeout(() => MapView.refreshSize(), 50);
  if (v === 'bookings') await openBookings();
  if (v === 'friends') await openFriends();
  if (v === 'profile') openProfile();
}

// ---------------- auth ----------------
function openAuth(tab = 'login', hint = '') {
  const draw = t => {
    modal(`
      <h3>${t === 'login' ? 'Вход' : 'Регистрация'}</h3>
      ${hint ? `<p class="muted">${esc(hint)}</p>` : '<p class="muted">Чтобы бронировать, оставлять отзывы и видеть друзей</p>'}
      <div id="googleBox" class="google-box" hidden><div id="googleBtn"></div><div class="or"><span>или по почте</span></div></div>
      <div class="tabs"><button data-t="login" class="${t === 'login' ? 'on' : ''}">Вход</button><button data-t="register" class="${t === 'register' ? 'on' : ''}">Регистрация</button></div>
      <form id="authForm">
        ${t === 'register' ? '<div class="field"><label>Имя</label><input name="name" required maxlength="60" autocomplete="name"></div>' : ''}
        <div class="field"><label>Почта</label><input name="email" type="email" required autocomplete="email"></div>
        <div class="field"><label>Пароль</label><input name="password" type="password" required minlength="6" autocomplete="${t === 'login' ? 'current-password' : 'new-password'}"></div>
        <div class="err" id="authErr"></div>
        <button class="btn btn-primary btn-block" style="margin-top:18px">${t === 'login' ? 'Войти' : 'Создать аккаунт'}</button>
      </form>`);
    $('#modal').querySelectorAll('.tabs button').forEach(b => b.onclick = () => draw(b.dataset.t));
    renderGoogleButton(t);
    $('#authForm').onsubmit = async e => {
      e.preventDefault();
      const body = Object.fromEntries(new FormData(e.target));
      try {
        const r = await api(`/api/auth/${t}`, { method: 'POST', body });
        state.token = r.token; store.set('ss_token', r.token); state.user = r.user;
        closeModal(); renderTop(); toast(`Привет, ${r.user.name}!`); afterLogin();
      } catch (err) { $('#authErr').textContent = err.message; }
    };
  };
  draw(tab);
}

// ---------- вход через Google ----------
function finishLogin(r) {
  state.token = r.token; store.set('ss_token', r.token); state.user = r.user;
  closeModal(); renderTop(); toast(`Привет, ${r.user.name}!`); afterLogin();
}
async function renderGoogleButton(t) {
  const clientId = state.config && state.config.google_client_id;
  if (!clientId) return; // ключ Google не настроен — кнопку не показываем
  try {
    if (!window.google || !google.accounts) await MapView.loadScript('https://accounts.google.com/gsi/client');
    google.accounts.id.initialize({
      client_id: clientId,
      callback: async resp => {
        try { finishLogin(await api('/api/auth/google', { method: 'POST', body: { credential: resp.credential } })); }
        catch (err) { const e = $('#authErr'); if (e) e.textContent = err.message; else toast(err.message); }
      },
    });
    const box = $('#googleBox'), btn = $('#googleBtn');
    if (!box || !btn) return;
    google.accounts.id.renderButton(btn, {
      theme: 'outline', size: 'large', shape: 'pill', width: Math.min(360, box.parentElement.clientWidth || 320),
      text: t === 'login' ? 'signin_with' : 'signup_with', locale: 'ru',
    });
    box.hidden = false;
  } catch (e) { console.warn('Google вход не загрузился', e); }
}

function logout(silent) {
  state.token = null; state.user = null; store.set('ss_token', null);
  if (state.near === 'home' || state.near === 'study') state.near = null;
  state.filters.favorites = false;
  if (['bookings', 'friends', 'profile'].includes(state.view)) setView('map');
  renderTop(); renderChips(); renderExtraMarkers();
  if (!silent) { toast('Вы вышли'); loadPlaces(); }
}

async function afterLogin() {
  renderChips(); renderTabs();
  if (state.pendingView) { const v = state.pendingView; state.pendingView = null; setView(v); }
  await loadPlaces();
}

// ---------------- profile: дом и учёба ----------------
function openProfile(saved) {
  const u = state.user;
  // блок «Дом» / «Учёба»: что сохранено + поиск адреса + выбор на карте
  const block = (k, title, icn, ph) => {
    const has = u[`${k}_lat`] != null;
    const justSaved = saved === k;
    return `
    <div class="addr-card ${has ? 'ok' : ''} ${justSaved ? 'flash' : ''}">
      <div class="addr-head">${ic(icn, 20)}<b>${title}</b>${has ? `<span class="addr-ok">${ic('check', 14)} Сохранено</span>` : '<span class="muted small">не указано</span>'}</div>
      ${has ? `<div class="addr-label">${esc(u[`${k}_label`] || 'Точка на карте')}</div>
        <div class="row" style="gap:8px;margin-top:8px">
          <button class="btn btn-secondary btn-sm" data-show="${k}">${ic('pin', 16)} Показать на карте</button>
          <button class="btn btn-ghost btn-sm" data-near="${k}">Места ${k === 'home' ? 'ближе к дому' : 'ближе к учёбе'}</button>
        </div>` : ''}
      <div class="addr-edit">
        <div class="row" style="margin-top:10px;gap:8px"><input id="${k}Q" placeholder="${ph}" style="flex:1;height:44px;border:1px solid var(--line);border-radius:12px;padding:0 12px">
          <button class="btn btn-secondary btn-sm" data-g="${k}">Найти</button></div>
        <button class="btn btn-ghost btn-sm" data-pick="${k}" style="margin-top:6px">${ic('pin', 16)} ${has ? 'Изменить на карте' : 'Выбрать на карте'}</button>
        <div id="${k}Res"></div>
      </div>
    </div>`;
  };
  page(`
    <h3>${esc(u.name)}</h3><p class="muted">${esc(u.email)}</p>
    <p class="muted small" style="margin:8px 0 12px">Укажите дом и место учёбы — тогда кнопки «Ближе к дому» и «Ближе к учёбе» покажут места рядом с ними.</p>
    ${block('home', 'Дом', 'home', 'Адрес, например: ул. Токтогула, 100')}
    ${block('study', 'Учёба', 'book', 'Например: Ала-Тоо или Анкара, 1/8')}
    <button class="btn btn-ghost btn-block" id="logoutBtn" style="margin-top:24px">Выйти из аккаунта</button>`);
  $('#logoutBtn').onclick = () => { logout(); setView('map'); };
  const pv = $('#pageView');
  pv.querySelectorAll('[data-pick]').forEach(b => b.onclick = () => startPick(b.dataset.pick));
  pv.querySelectorAll('[data-show]').forEach(b => b.onclick = () => {
    const k = b.dataset.show; setView('map'); setTimeout(() => MapView.center(u[`${k}_lat`], u[`${k}_lng`], 15), 80);
  });
  pv.querySelectorAll('[data-near]').forEach(b => b.onclick = () => { state.near = null; setView('map'); setNear(b.dataset.near); });
  pv.querySelectorAll('input[id$="Q"]').forEach(inp => inp.onkeydown = e => {
    if (e.key === 'Enter') pv.querySelector(`[data-g="${inp.id.slice(0, -1)}"]`).click();
  });
  pv.querySelectorAll('[data-g]').forEach(b => b.onclick = async () => {
    const k = b.dataset.g, q = $(`#${k}Q`).value.trim(), box = $(`#${k}Res`);
    if (!q) { box.innerHTML = '<p class="err">Введите адрес или название места</p>'; return; }
    box.innerHTML = '<p class="muted small" style="margin-top:10px">Ищем…</p>';
    try {
      const res = await api('/api/geocode?q=' + encodeURIComponent(q));
      box.innerHTML = res.length ? `<p class="muted small" style="margin-top:10px">Нажмите на нужный вариант:</p>` + res.map((r, i) =>
        `<button class="geo-opt" data-i="${i}">${ic('pin', 16)}<span>${esc(r.label)}</span></button>`).join('')
        : '<p class="err">Ничего не нашлось. Попробуйте иначе написать адрес или нажмите «Выбрать на карте».</p>';
      box.querySelectorAll('[data-i]').forEach(c => c.onclick = () => {
        const r = res[+c.dataset.i]; savePoint(k, r.lat, r.lng, r.label);
      });
    } catch (e) { box.innerHTML = `<p class="err">${esc(e.message)}</p>`; }
  });
}

function startPick(kind) {
  setView('map');
  state.picking = kind; $('#pickBanner').hidden = false;
  $('#pickBanner').firstChild.textContent = `Нажмите на карту, чтобы выбрать ${kind === 'home' ? 'дом' : 'место учёбы'} `;
}
$('#pickCancel').onclick = () => { state.picking = null; $('#pickBanner').hidden = true; };

async function savePoint(kind, lat, lng, label) {
  if (label === 'Точка на карте') label = `Точка на карте (${(+lat).toFixed(5)}, ${(+lng).toFixed(5)})`;
  try {
    state.user = await api('/api/me', { method: 'PUT', body: { [kind]: { lat, lng, label } } });
    const what = kind === 'home' ? 'Дом' : 'Место учёбы';
    toast(`✓ ${what} сохранён${kind === 'home' ? '' : 'о'}: ${label}`, 3500);
    closeModal(); renderExtraMarkers(); renderChips(); renderTop();
    // возвращаемся в профиль и подсвечиваем сохранённый адрес
    await setView('profile');
    openProfile(kind);
  } catch (e) { toast('Не удалось сохранить: ' + e.message, 4000); }
}

// ---------------- check-in «Я здесь» ----------------
function openCheckin(p) {
  if (!state.user) return openAuth('login', 'Войдите, чтобы отметить загруженность');
  let level = null, noise = null;
  modal(`
    <h3>Сколько сейчас людей?</h3><p class="muted">${esc(p.name)}</p>
    <div class="levels">${['low', 'mid', 'high'].map(k => `<button class="level ${k}" data-l="${k}"><span class="c" style="background:${COLOR[k]}"></span>${LEVEL_SHORT[k]}</button>`).join('')}</div>
    <div class="field"><label>Шум</label><div class="seg">${[['quiet', 'Тихо'], ['normal', 'Нормально'], ['loud', 'Шумно']].map(([k, l]) => `<button class="chip" data-n="${k}">${l}</button>`).join('')}</div></div>
    <p class="muted small">Отметка помогает AI-прогнозу. Друзья увидят, что вы здесь, в течение 3 часов.</p>
    <button class="btn btn-primary btn-block" id="sendHere" disabled>Отправить</button>`);
  $('#modal').querySelectorAll('[data-l]').forEach(b => b.onclick = () => {
    level = b.dataset.l; $('#modal').querySelectorAll('[data-l]').forEach(x => x.classList.toggle('on', x === b)); $('#sendHere').disabled = false;
  });
  $('#modal').querySelectorAll('[data-n]').forEach(b => b.onclick = () => {
    noise = noise === b.dataset.n ? null : b.dataset.n; $('#modal').querySelectorAll('[data-n]').forEach(x => x.classList.toggle('on', x.dataset.n === noise));
  });
  $('#sendHere').onclick = async () => {
    try {
      await api('/api/checkins', { method: 'POST', body: { place_id: p.id, level, noise } });
      modal(`<div class="success"><div class="ok">${ic('check', 36)}</div><h3>Спасибо!</h3><p class="muted">Ваша отметка поможет другим студентам выбрать время для учёбы.</p>
        <button class="btn btn-primary btn-block" id="doneBtn">Готово</button></div>`);
      $('#doneBtn').onclick = () => { closeModal(); openPlace(p.id); loadPlaces(); };
    } catch (e) { toast(e.message); }
  };
}

// ---------------- reviews ----------------
const REVIEW_TAGS = ['Тихо', 'Быстрый Wi-Fi', 'Много розеток', 'Мало розеток', 'Шумно', 'Уютно', 'Дорого'];
function openReview(p) {
  if (!state.user) return openAuth('login', 'Войдите, чтобы оставить отзыв');
  let rating = 0; const tags = new Set();
  modal(`
    <h3>Отзыв</h3><p class="muted">${esc(p.name)}</p>
    <div class="rate-input">${[1, 2, 3, 4, 5].map(i => `<button data-r="${i}">★</button>`).join('')}</div>
    <div class="seg">${REVIEW_TAGS.map(t => `<button class="chip" data-t="${t}">${t}</button>`).join('')}</div>
    <div class="field"><label>Комментарий</label><textarea id="rText" maxlength="1000" placeholder="Что понравилось, что нет?"></textarea></div>
    <div class="field"><label>Фото (необязательно)</label>
      <label class="btn btn-secondary btn-sm photo-pick">📷 Добавить фото<input type="file" id="rPhoto" accept="image/*" hidden></label>
      <img id="rPreview" class="review-photo" hidden alt=""></div>
    <div class="err" id="rErr"></div>
    <button class="btn btn-primary btn-block" id="rSend" style="margin-top:16px">Опубликовать</button>`);
  $('#modal').querySelectorAll('[data-r]').forEach(b => b.onclick = () => {
    rating = +b.dataset.r; $('#modal').querySelectorAll('[data-r]').forEach(x => x.classList.toggle('on', +x.dataset.r <= rating));
  });
  $('#modal').querySelectorAll('[data-t]').forEach(b => b.onclick = () => {
    tags.has(b.dataset.t) ? tags.delete(b.dataset.t) : tags.add(b.dataset.t); b.classList.toggle('on');
  });
  let photo = null;
  $('#rPhoto').onchange = async e => {
    const f = e.target.files[0]; if (!f) return;
    try {
      photo = await shrinkImage(f);
      const pv = $('#rPreview'); pv.src = photo; pv.hidden = false;
    } catch { $('#rErr').textContent = 'Не удалось открыть фото'; }
  };
  $('#rSend').onclick = async () => {
    if (!rating) { $('#rErr').textContent = 'Поставьте оценку'; return; }
    $('#rSend').disabled = true;
    try {
      await api(`/api/places/${p.id}/reviews`, { method: 'POST', body: { rating, text: $('#rText').value, tags: [...tags], photo } });
      closeModal(); toast('Спасибо за отзыв!'); openPlace(p.id); loadPlaces();
    } catch (e) { $('#rErr').textContent = e.message; $('#rSend').disabled = false; }
  };
}

// уменьшаем фото в браузере (до 1280 px, JPEG), чтобы оно весило ~100–300 КБ
function shrinkImage(file, max = 1280) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => {
      const k = Math.min(1, max / Math.max(img.width, img.height));
      const c = document.createElement('canvas');
      c.width = Math.round(img.width * k); c.height = Math.round(img.height * k);
      c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
      URL.revokeObjectURL(img.src);
      resolve(c.toDataURL('image/jpeg', 0.8));
    };
    img.onerror = reject;
    img.src = URL.createObjectURL(file);
  });
}

// ---------------- booking + demo payment ----------------
function openBooking(p) {
  if (!state.user) return openAuth('login', 'Войдите, чтобы забронировать');
  const now = new Date(); const pad = n => String(n).padStart(2, '0');
  const dateStr = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
  const nextHour = Math.min(22, now.getHours() + 1);
  modal(`
    <h3>Бронь места</h3><p class="muted">${esc(p.name)}</p>
    <div class="grid2">
      <div class="field"><label>Дата</label><input id="bDate" type="date" value="${dateStr}" min="${dateStr}"></div>
      <div class="field"><label>Начало</label><select id="bTime">${Array.from({ length: 24 }, (_, h) => `<option ${h === nextHour ? 'selected' : ''}>${pad(h)}:00</option>`).join('')}</select></div>
      <div class="field"><label>Часов</label><select id="bHours">${[1, 2, 3, 4, 5, 6, 8].map(h => `<option ${h === 2 ? 'selected' : ''}>${h}</option>`).join('')}</select></div>
      <div class="field"><label>Человек</label><select id="bPeople">${Array.from({ length: 10 }, (_, i) => `<option>${i + 1}</option>`).join('')}</select></div>
    </div>
    <div style="margin-top:16px" id="bSum"></div>
    ${p.notes && p.notes.includes('примерная') ? '<div class="note">Цена брони примерная — уточняется у коворкинга.</div>' : ''}
    <div class="err" id="bErr"></div>
    <button class="btn btn-primary btn-block" id="bGo" style="margin-top:16px">Перейти к оплате</button>`);
  const sum = () => {
    const h = +$('#bHours').value, ppl = +$('#bPeople').value, total = (p.price_per_hour || 0) * h * ppl;
    $('#bSum').innerHTML = `<div class="total"><span>${p.price_per_hour} сом × ${h} ч × ${ppl} чел.</span><span>${total} сом</span></div>
      <div class="total big"><span>Предоплата 30%</span><span>${Math.round(total * 0.3)} сом</span></div>
      <p class="muted small">Остаток оплачивается на месте.</p>`;
  };
  ['#bHours', '#bPeople'].forEach(s => $(s).onchange = sum); sum();
  $('#bGo').onclick = async () => {
    try {
      const b = await api('/api/bookings', { method: 'POST', body: { place_id: p.id, date: $('#bDate').value, time_from: $('#bTime').value, hours: +$('#bHours').value, people: +$('#bPeople').value } });
      openPayment(b);
    } catch (e) { $('#bErr').textContent = e.message; }
  };
}

function openPayment(b) {
  modal(`
    <h3>Оплата</h3><p class="muted">${esc(b.place)} · ${b.date} в ${b.time_from} · ${b.hours} ч · ${b.people} чел.</p>
    <div class="note">Демо-режим: деньги не списываются. Настоящая оплата подключается через платёжный сервис.</div>
    <div class="field"><label>Номер карты</label><input value="4242 4242 4242 4242" inputmode="numeric"></div>
    <div class="grid2"><div class="field"><label>Срок</label><input value="12/28"></div><div class="field"><label>CVC</label><input value="123"></div></div>
    <div class="total big" style="margin-top:12px"><span>К оплате</span><span>${b.prepay} сом</span></div>
    <div class="err" id="pErr"></div>
    <button class="btn btn-primary btn-block" id="payBtn">Оплатить ${b.prepay} сом</button>`);
  $('#payBtn').onclick = async () => {
    $('#payBtn').disabled = true;
    try {
      const r = await api(`/api/bookings/${b.id}/pay`, { method: 'POST' });
      modal(`<div class="success"><div class="ok">${ic('check', 36)}</div><h3>Бронь подтверждена</h3>
        <p>${esc(r.place)}<br><b>${r.date} в ${r.time_from}</b> · ${r.hours} ч · ${r.people} чел.</p>
        <p class="muted small">Предоплата ${r.prepay} сом · номер брони №${r.id}</p>
        <button class="btn btn-primary btn-block" id="doneBtn">Готово</button></div>`);
      $('#doneBtn').onclick = () => { closeModal(); if (state.view === 'bookings') openBookings(); };
    } catch (e) { $('#pErr').textContent = e.message; $('#payBtn').disabled = false; }
  };
}

async function openBookings() {
  let list = [];
  try { list = await api('/api/bookings'); } catch (e) { return toast(e.message); }
  const st = { awaiting_payment: 'Ждёт оплаты', paid: 'Оплачено', cancelled: 'Отменено' };
  page(`<h3>Мои брони</h3>${list.length ? list.map(b => `
    <div class="friend-row"><div><b>${esc(b.place)}</b><div class="muted small">${b.date} в ${b.time_from} · ${b.hours} ч · ${b.people} чел. · ${st[b.status]}</div></div>
      <div class="row">${b.status === 'awaiting_payment' ? `<button class="btn btn-primary btn-sm" data-pay="${b.id}">Оплатить</button>` : ''}
      ${b.status !== 'cancelled' ? `<button class="btn btn-ghost btn-sm" data-cancel="${b.id}">Отменить</button>` : ''}</div></div>`).join('')
    : '<p class="muted">Броней пока нет. Найдите коворкинг с кнопкой «Забронировать».</p>'}`);
  $('#pageView').querySelectorAll('[data-pay]').forEach(x => x.onclick = () => openPayment(list.find(b => b.id === +x.dataset.pay)));
  $('#pageView').querySelectorAll('[data-cancel]').forEach(x => x.onclick = async () => {
    try { await api(`/api/bookings/${x.dataset.cancel}/cancel`, { method: 'POST' }); toast('Бронь отменена'); openBookings(); } catch (e) { toast(e.message); }
  });
}

// ---------------- friends ----------------
async function openFriends() {
  let f;
  try { f = await api('/api/friends'); } catch (e) { return toast(e.message); }
  const where = await api('/api/friends/checkins').catch(() => []);
  const whereOf = id => where.find(w => w.user_id === id);
  page(`
    <h3>Друзья</h3><p class="muted">Друзья видят только место, где вы отметились кнопкой «Я здесь», и только 3 часа.</p>
    <form id="addF" class="row" style="margin-top:12px"><input name="email" type="email" required placeholder="Почта друга" style="flex:1;height:44px;border:1px solid var(--line);border-radius:12px;padding:0 12px">
      <button class="btn btn-primary btn-sm">Добавить</button></form><div class="err" id="fErr"></div>
    ${f.incoming.length ? `<h2>Заявки</h2>${f.incoming.map(u => `<div class="friend-row"><span><b>${esc(u.name)}</b><br><span class="muted small">${esc(u.email)}</span></span><button class="btn btn-primary btn-sm" data-acc="${u.id}">Принять</button></div>`).join('')}` : ''}
    <h2>Мои друзья</h2>
    ${f.friends.length ? f.friends.map(u => { const w = whereOf(u.id); return `<div class="friend-row"><span><b>${esc(u.name)}</b><br><span class="muted small">${w ? '📍 ' + esc(w.place) : 'Сейчас нигде не отмечен'}</span></span>${w && w.lat != null ? `<button class="btn btn-ghost btn-sm" data-show="${w.place_id}">Показать</button>` : ''}</div>`; }).join('') : '<p class="muted">Пока нет друзей.</p>'}
    ${f.outgoing.length ? `<p class="muted small">Ожидают ответа: ${f.outgoing.map(u => esc(u.name)).join(', ')}</p>` : ''}`);
  $('#addF').onsubmit = async e => {
    e.preventDefault();
    try { await api('/api/friends/request', { method: 'POST', body: { email: new FormData(e.target).get('email') } }); toast('Заявка отправлена'); openFriends(); }
    catch (err) { $('#fErr').textContent = err.message; }
  };
  $('#pageView').querySelectorAll('[data-acc]').forEach(b => b.onclick = async () => {
    try { await api(`/api/friends/${b.dataset.acc}/accept`, { method: 'POST' }); openFriends(); renderExtraMarkers(); } catch (e) { toast(e.message); }
  });
  $('#pageView').querySelectorAll('[data-show]').forEach(b => b.onclick = () => { setView('map'); openPlace(+b.dataset.show); });
}

// ---------------- extra markers: я, дом, учёба, друзья ----------------
async function renderExtraMarkers() {
  if (!MapView.kind) return;
  const items = [];
  if (state.myPos) items.push({ lat: state.myPos[0], lng: state.myPos[1], cls: 'me', title: 'Вы здесь', anchor: [10, 10] });
  if (state.user) {
    if (state.user.home_lat != null) items.push({ lat: state.user.home_lat, lng: state.user.home_lng, cls: 'home-pin', html: '🏠 Дом', anchor: [24, 12] });
    if (state.user.study_lat != null) items.push({ lat: state.user.study_lat, lng: state.user.study_lng, cls: 'home-pin', html: '🎓 Учёба', anchor: [30, 12] });
    const fr = await api('/api/friends/checkins').catch(() => []);
    fr.filter(w => w.lat != null).forEach(w => items.push({ lat: w.lat, lng: w.lng, cls: 'friend-pin', html: esc(w.name.slice(0, 1).toUpperCase()), title: `${w.name} — ${w.place}`, anchor: [17, 58] }));
  }
  MapView.setExtra(items);
}

// ---------------- geolocation ----------------
function locate() {
  return new Promise(resolve => {
    if (!navigator.geolocation) { toast('Геолокация не поддерживается'); return resolve(); }
    navigator.geolocation.getCurrentPosition(pos => {
      state.myPos = [pos.coords.latitude, pos.coords.longitude];
      MapView.center(state.myPos[0], state.myPos[1], 14);
      renderExtraMarkers();
      if (pos.coords.accuracy > 300) toast(`Точность около ${Math.round(pos.coords.accuracy)} м — на телефоне будет точнее`);
      resolve();
    }, () => { toast('Разрешите доступ к геолокации в браузере'); resolve(); },
    { enableHighAccuracy: true, timeout: 15000, maximumAge: 30000 });
  });
}

// ---------------- init ----------------
async function init() {
  renderTop(); renderChips();
  state.config = await api('/api/config').catch(() => ({ twogis_key: '', city_center: [42.8765, 74.6046] }));
  try {
    await MapView.init($('#map'), state.config.city_center, state.config.twogis_key);
  } catch (e) {
    console.error(e);
    $('#map').innerHTML = '<p style="padding:24px;color:#64748B">Карта не загрузилась. Проверьте интернет и ключ 2ГИС. Список мест работает.</p>';
  }
  MapView.onClick = (lat, lng) => {
    if (!state.picking) return;
    const kind = state.picking; state.picking = null; $('#pickBanner').hidden = true;
    savePoint(kind, lat, lng, 'Точка на карте');
  };
  if (state.token) {
    try { state.user = await api('/api/me'); } catch { /* токен устарел */ }
    renderTop(); renderChips();
  }
  await loadPlaces();
  // следим за местоположением: точка обновляется, пока человек идёт
  if (navigator.geolocation) {
    navigator.geolocation.watchPosition(pos => {
      const first = !state.myPos;
      state.myPos = [pos.coords.latitude, pos.coords.longitude];
      renderExtraMarkers();
      if (first) loadPlaces();
    }, () => {}, { enableHighAccuracy: true, maximumAge: 30000, timeout: 20000 });
  }
}

let qTimer;
$('#q').addEventListener('input', e => { clearTimeout(qTimer); qTimer = setTimeout(() => { state.q = e.target.value.trim(); loadPlaces(); }, 300); });
$('#locateBtn').onclick = async () => { await locate(); if (state.myPos) { state.near = 'me'; renderChips(); loadPlaces(); } };
$('#toListBtn').onclick = () => setView('list');
$('#sheetHandle').onclick = () => $('#panel').classList.toggle('expanded');
// пока сайт открыт, раз в 4 минуты «будим» сервер — бесплатный Render засыпает через 15 минут тишины и стирает данные
setInterval(() => fetch('/static/logo-mark.svg?ka=' + Date.now(), { cache: 'no-store' }).catch(() => {}), 4 * 60 * 1000);
init();
