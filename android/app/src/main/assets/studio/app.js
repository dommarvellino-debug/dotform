const $ = (s, root = document) => root.querySelector(s);
const $$ = (s, root = document) => [...root.querySelectorAll(s)];
const esc = (s) => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

const PIXEL_PALETTE = ['#dfff4f', '#f4f4f1', '#171a18', '#ff5a4f', '#5fd7c2', '#8e9bff', '#ffb347', '#ff77b7'];
const PIXEL_PRESETS = {
  HEART: [
    '................',
    '..oo......oo....',
    '.####....####...',
    '######..######..',
    '################',
    '################',
    '.##############.',
    '..############..',
    '...##########...',
    '....########....',
    '.....######.....',
    '......####......',
    '.......##.......',
    '................',
    '................',
    '................'
  ],
  SMILE: [
    '................',
    '....########....',
    '..##........##..',
    '.#............#.',
    '.#..##....##..#.',
    '.#..##....##..#.',
    '.#............#.',
    '.#............#.',
    '.#...######...#.',
    '.#..#......#..#.',
    '.#..#......#..#.',
    '.#...######...#.',
    '..##........##..',
    '....########....',
    '................',
    '................'
  ],
  STAR: [
    '................',
    '.......##.......',
    '......####......',
    '......####......',
    '.....######.....',
    '################',
    '.##############.',
    '..############..',
    '...##########...',
    '...##########...',
    '..####..####....',
    '..###....###....',
    '.###......###...',
    '.##........##...',
    '................',
    '................'
  ],
  GHOST: [
    '................',
    '.....######.....',
    '...##########...',
    '..############..',
    '..############..',
    '..##ww####ww##..',
    '..##ww####ww##..',
    '..############..',
    '..############..',
    '..############..',
    '..############..',
    '..############..',
    '..##.##..##.##..',
    '..#.#..##..#.#..',
    '................',
    '................'
  ]
};

const DEFAULTS = {
  type: 'clock',
  size: 'medium',
  accent: '#dfff4f',
  features: { clock: true, date: true, weather: true },
  clock: { format: '24', font: 'mono', align: 'left', seconds: false, blink: true },
  notes: { title: 'Today', body: 'Pick up oat milk\nCall Sam at 4\nWater the plants', showTitle: true },
  calendar: {
    header: true,
    events: [
      { time: '10:00', title: 'Design review' },
      { time: '14:30', title: 'Call Sam' },
      { time: '18:00', title: 'Gym' }
    ]
  },
  timer: { durationMs: 300000, endsAt: 0, remainingMs: 300000, running: false, label: true },
  pixel: { grid: Array(256).fill(''), color: '#dfff4f' }
};

let state = loadState();
let bridgeInfo = {};
try {
  if (window.DotformBridge?.setupJson) bridgeInfo = JSON.parse(window.DotformBridge.setupJson());
} catch (_) {}

function loadState() {
  let saved = {};
  try { saved = JSON.parse(localStorage.getItem('dotform-widget') || '{}') || {}; } catch (_) {}
  const s = structuredClone(DEFAULTS);
  return {
    ...s, ...saved,
    features: { ...s.features, ...(saved.features || {}) },
    clock: { ...s.clock, ...(saved.clock || {}) },
    notes: { ...s.notes, ...(saved.notes || {}) },
    calendar: { ...s.calendar, ...(saved.calendar || {}) },
    timer: { ...s.timer, ...(saved.timer || {}) },
    pixel: { ...s.pixel, ...(saved.pixel || {}) }
  };
}

function save(notify) {
  localStorage.setItem('dotform-widget', JSON.stringify(state));
  if (notify) window.DotformBridge?.save?.(JSON.stringify(state), true);
}

const widget = $('#widget');
const sizeLabel = $('#size-label');
const SIZE_LABELS = { small: 'SMALL – 1 × 1', medium: 'MEDIUM – 2 × 2', large: 'LARGE – 4 × 2' };

function fmtTime(now) {
  let h = now.getHours();
  const m = String(now.getMinutes()).padStart(2, '0');
  const sec = String(now.getSeconds()).padStart(2, '0');
  let suffix = '';
  if (state.clock.format === '12') {
    suffix = h >= 12 ? ' PM' : ' AM';
    h = h % 12 || 12;
  }
  const hh = state.clock.format === '12' ? String(h) : String(h).padStart(2, '0');
  return { hh, mm: m, ss: sec, suffix };
}

function fmtDate(now) {
  return now.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' }).toUpperCase();
}

function fmtCountdown(ms) {
  const total = Math.max(0, Math.ceil(ms / 1000));
  const m = String(Math.floor(total / 60)).padStart(2, '0');
  const s = String(total % 60).padStart(2, '0');
  return { mm: m, ss: s };
}

function pixelDataUrl(grid) {
  const c = document.createElement('canvas');
  c.width = c.height = 16;
  const ctx = c.getContext('2d');
  grid.forEach((color, i) => {
    if (!color) return;
    ctx.fillStyle = color;
    ctx.fillRect(i % 16, Math.floor(i / 16), 1, 1);
  });
  return c.toDataURL();
}

function render() {
  document.documentElement.style.setProperty('--accent', state.accent);
  widget.dataset.type = state.type;
  widget.dataset.size = state.size;
  widget.classList.toggle('center', state.clock.align === 'center');
  sizeLabel.textContent = SIZE_LABELS[state.size] || SIZE_LABELS.medium;

  let html = '';
  if (state.type === 'clock') html = clockHTML();
  else if (state.type === 'notes') html = notesHTML();
  else if (state.type === 'calendar') html = calendarHTML();
  else if (state.type === 'timer') html = timerHTML();
  else if (state.type === 'pixel') html = pixelHTML();
  widget.innerHTML = html + '<div class="widget-grid" aria-hidden="true"></div>';
  tick();
}

function clockHTML() {
  const parts = [];
  if (state.features.date) parts.push(`<div class="widget-top"><span id="widget-date">${esc(fmtDate(new Date()))}</span><span class="live-dot"></span></div>`);
  if (state.features.clock) {
    const font = state.clock.font === 'mono' ? '' : ' ' + state.clock.font;
    parts.push(`<div class="widget-time${font}" id="widget-time"></div>`);
  }
  if (state.features.weather) {
    const weather = bridgeInfo.weather || '24°  PARTLY CLOUDY';
    parts.push(`<div class="widget-bottom"><span id="widget-weather">${esc(weather)}</span><span class="sun-icon">☀</span></div>`);
  }
  if (!state.features.clock) parts.push('<div></div>');
  return parts.join('');
}

function notesHTML() {
  const title = state.notes.showTitle
    ? `<div class="widget-notes-head"><span>${esc(state.notes.title || 'NOTES')}</span><span class="live-dot"></span></div>`
    : '<div></div>';
  return title + `<div class="widget-notes-body">${esc(state.notes.body || '')}</div>`;
}

function calendarHTML() {
  const now = new Date();
  const header = state.calendar.header
    ? `<div class="widget-cal-head"><span>${esc(fmtDate(now))}</span><b>${esc(String(now.getFullYear()))}</b></div>`
    : '';
  const events = (state.calendar.events || []).slice(0, state.size === 'small' ? 2 : state.size === 'large' ? 5 : 3);
  const rows = events.length
    ? events.map(e => `<div class="widget-event"><em>${esc(e.time || '--:--')}</em><span>${esc(e.title || 'Untitled')}</span></div>`).join('')
    : '<div class="widget-event none">NO EVENTS</div>';
  return header + `<div class="widget-events">${rows}</div>`;
}

function timerHTML() {
  const label = state.timer.label ? '<div class="widget-timer-label">COUNTDOWN</div>' : '<div></div>';
  return `${label}<div class="widget-timer-value" id="widget-timer"></div><div class="widget-timer-bar"><i id="widget-timer-bar"></i></div>`;
}

function pixelHTML() {
  return `<div class="widget-pixel"><img src="${pixelDataUrl(state.pixel.grid)}" alt="Pixel art" /><span class="widget-pixel-caption">DOTFORM / PIXEL</span></div>`;
}

function tick() {
  if (state.type === 'clock' && state.features.clock) {
    const el = $('#widget-time');
    if (!el) return;
    const t = fmtTime(new Date());
    const sec = state.clock.seconds ? `<span class="seconds">${t.ss}</span>` : '';
    el.innerHTML = `${esc(t.hh)}<span class="colon${state.clock.blink ? ' blink' : ''}">:</span>${esc(t.mm)}${sec}${esc(t.suffix)}`;
  } else if (state.type === 'timer') {
    const remaining = state.timer.running ? Math.max(0, state.timer.endsAt - Date.now()) : state.timer.remainingMs;
    const c = fmtCountdown(remaining);
    const el = $('#widget-timer');
    if (el) el.innerHTML = `${c.mm}<span class="colon">:</span>${c.ss}`;
    const bar = $('#widget-timer-bar');
    if (bar) bar.style.width = `${Math.min(100, 100 * remaining / Math.max(1, state.timer.durationMs))}%`;
  }
}

function syncControls() {
  $$('.type-option').forEach(b => b.classList.toggle('selected', b.dataset.type === state.type));
  $$('.type-panel').forEach(p => { p.hidden = p.dataset.panel !== state.type; });
  $$('.size-option').forEach(b => b.classList.toggle('selected', b.dataset.size === state.size));
  $$('.swatch').forEach(b => b.classList.toggle('active', b.dataset.color === state.accent));
  $$('.swatch').forEach(b => b.style.setProperty('--swatch', b.dataset.color));
  $$('[data-feature]').forEach(i => { i.checked = !!state.features[i.dataset.feature]; });
  $$('[data-clock-format]').forEach(b => b.classList.toggle('selected', b.dataset.clockFormat === state.clock.format));
  $$('[data-clock-font]').forEach(b => b.classList.toggle('selected', b.dataset.clockFont === state.clock.font));
  $$('[data-clock-align]').forEach(b => b.classList.toggle('selected', b.dataset.clockAlign === state.clock.align));
  $$('[data-clock-option]').forEach(i => { i.checked = !!state.clock[i.dataset.clockOption]; });
  $('#note-title').value = state.notes.title;
  $('#note-body').value = state.notes.body;
  $('[data-note-option="title"]').checked = !!state.notes.showTitle;
  $('[data-calendar-option="header"]').checked = !!state.calendar.header;
  $('#timer-min').value = Math.floor(state.timer.durationMs / 60000);
  $('#timer-sec').value = Math.floor(state.timer.durationMs % 60000 / 1000);
  $('[data-timer-option="label"]').checked = !!state.timer.label;
  renderEvents();
  renderPixelEditor();
  render();
}

function renderEvents() {
  const list = $('#event-list');
  list.innerHTML = '';
  state.calendar.events.forEach((ev, idx) => {
    const row = document.createElement('div');
    row.className = 'event-row';
    row.innerHTML = `<input type="text" value="${esc(ev.time)}" aria-label="Event time" /><input type="text" value="${esc(ev.title)}" aria-label="Event title" /><button aria-label="Remove event">×</button>`;
    const [timeInput, titleInput, removeBtn] = $$('input,button', row);
    timeInput.addEventListener('input', () => { state.calendar.events[idx].time = timeInput.value; save(); render(); });
    titleInput.addEventListener('input', () => { state.calendar.events[idx].title = titleInput.value; save(); render(); });
    removeBtn.addEventListener('click', () => { state.calendar.events.splice(idx, 1); save(); syncControls(); });
    list.appendChild(row);
  });
}

function renderPixelEditor() {
  const grid = $('#pixel-grid');
  grid.innerHTML = '';
  state.pixel.grid.forEach((color, i) => {
    const cell = document.createElement('div');
    cell.className = 'pixel-cell';
    cell.style.background = color || 'transparent';
    cell.dataset.index = i;
    grid.appendChild(cell);
  });
  const palette = $('#pixel-palette');
  if (!palette.children.length) {
    PIXEL_PALETTE.forEach(color => {
      const b = document.createElement('button');
      b.className = 'pixel-swatch' + (color === state.pixel.color ? ' active' : '');
      b.style.background = color;
      b.title = color;
      b.setAttribute('aria-label', 'Color ' + color);
      b.addEventListener('click', () => {
        state.pixel.color = color;
        $$('.pixel-swatch', palette).forEach(x => x.classList.toggle('active', x === b));
      });
      palette.appendChild(b);
    });
  }
  const presets = $('#pixel-presets');
  if (!presets.children.length) {
    Object.keys(PIXEL_PRESETS).forEach(name => {
      const b = document.createElement('button');
      b.className = 'ghost-button';
      b.textContent = name;
      b.addEventListener('click', () => {
        const map = { '#': state.pixel.color, w: '#f4f4f1', o: '#f4f4f1' };
        state.pixel.grid = PIXEL_PRESETS[name].join('').split('').map(ch => map[ch] || '');
        save(); renderPixelEditor(); render();
      });
      presets.appendChild(b);
    });
  }
}

let painting = false;
$('#pixel-grid').addEventListener('pointerdown', e => {
  const cell = e.target.closest('.pixel-cell');
  if (!cell) return;
  painting = true;
  const i = +cell.dataset.index;
  state.pixel.grid[i] = state.pixel.grid[i] === state.pixel.color ? '' : state.pixel.color;
  cell.style.background = state.pixel.grid[i] || 'transparent';
  save(); render();
});
$('#pixel-grid').addEventListener('pointerover', e => {
  if (!painting) return;
  const cell = e.target.closest('.pixel-cell');
  if (!cell) return;
  const i = +cell.dataset.index;
  if (state.pixel.grid[i] !== state.pixel.color) {
    state.pixel.grid[i] = state.pixel.color;
    cell.style.background = state.pixel.color;
    save(); render();
  }
});
window.addEventListener('pointerup', () => { painting = false; });
$('#pixel-clear').addEventListener('click', () => {
  state.pixel.grid = Array(256).fill('');
  save(); renderPixelEditor(); render();
});
$('#pixel-upload').addEventListener('click', () => $('#pixel-file').click());
$('#pixel-file').addEventListener('change', e => {
  const file = e.target.files?.[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    const img = new Image();
    img.onload = () => {
      const c = document.createElement('canvas');
      c.width = c.height = 16;
      const ctx = c.getContext('2d');
      ctx.imageSmoothingEnabled = false;
      const side = Math.min(img.width, img.height);
      ctx.drawImage(img, (img.width - side) / 2, (img.height - side) / 2, side, side, 0, 0, 16, 16);
      const data = ctx.getImageData(0, 0, 16, 16).data;
      const hex = n => n.toString(16).padStart(2, '0');
      state.pixel.grid = [];
      for (let i = 0; i < data.length; i += 4) {
        state.pixel.grid.push(data[i + 3] < 64 ? '' : `#${hex(data[i])}${hex(data[i + 1])}${hex(data[i + 2])}`);
      }
      save(); renderPixelEditor(); render();
    };
    img.src = reader.result;
  };
  reader.readAsDataURL(file);
  e.target.value = '';
});

function setTimerDuration() {
  const min = Math.max(0, Math.min(99, +$('#timer-min').value || 0));
  const sec = Math.max(0, Math.min(59, +$('#timer-sec').value || 0));
  state.timer.durationMs = (min * 60 + sec) * 1000;
  state.timer.remainingMs = state.timer.durationMs;
  state.timer.running = false;
  state.timer.endsAt = 0;
  save(); render();
}
$('#timer-min').addEventListener('change', setTimerDuration);
$('#timer-sec').addEventListener('change', setTimerDuration);
$('#timer-start').addEventListener('click', () => {
  if (!state.timer.running) {
    const base = state.timer.remainingMs > 0 ? state.timer.remainingMs : state.timer.durationMs;
    state.timer.endsAt = Date.now() + base;
    state.timer.running = true;
    save(); render();
  }
});
$('#timer-pause').addEventListener('click', () => {
  if (state.timer.running) {
    state.timer.remainingMs = Math.max(0, state.timer.endsAt - Date.now());
    state.timer.running = false;
    save(); render();
  }
});
$('#timer-reset').addEventListener('click', () => {
  state.timer.remainingMs = state.timer.durationMs;
  state.timer.running = false;
  state.timer.endsAt = 0;
  save(); render();
});

$$('.type-option').forEach(button => button.addEventListener('click', () => {
  state.type = button.dataset.type;
  save();
  if (state.type === 'calendar') window.DotformBridge?.requestCalendar?.();
  syncControls();
}));
$$('.size-option').forEach(button => button.addEventListener('click', () => { state.size = button.dataset.size; save(); syncControls(); }));
$$('.swatch').forEach(button => button.addEventListener('click', () => { state.accent = button.dataset.color; save(); syncControls(); }));
$$('[data-feature]').forEach(input => input.addEventListener('change', () => { state.features[input.dataset.feature] = input.checked; save(); render(); }));
$$('[data-clock-format],[data-clock-font],[data-clock-align]').forEach(button => button.addEventListener('click', () => {
  if (button.dataset.clockFormat) state.clock.format = button.dataset.clockFormat;
  if (button.dataset.clockFont) state.clock.font = button.dataset.clockFont;
  if (button.dataset.clockAlign) state.clock.align = button.dataset.clockAlign;
  save(); syncControls();
}));
$$('[data-clock-option]').forEach(input => input.addEventListener('change', () => { state.clock[input.dataset.clockOption] = input.checked; save(); render(); }));
$('#note-title').addEventListener('input', e => { state.notes.title = e.target.value; save(); render(); });
$('#note-body').addEventListener('input', e => { state.notes.body = e.target.value; save(); render(); });
$('[data-note-option="title"]').addEventListener('change', e => { state.notes.showTitle = e.target.checked; save(); render(); });
$('[data-calendar-option="header"]').addEventListener('change', e => { state.calendar.header = e.target.checked; save(); render(); });
$('#add-event').addEventListener('click', () => {
  if (state.calendar.events.length >= 6) return;
  state.calendar.events.push({ time: '09:00', title: 'New event' });
  save(); renderEvents(); render();
});
$('[data-timer-option="label"]').addEventListener('change', e => { state.timer.label = e.target.checked; save(); render(); });

$('#add-widget').addEventListener('click', () => {
  save(true);
  const toast = $('#toast');
  toast.textContent = window.DotformBridge ? 'Widget design saved to your phone' : 'Widget design saved in this browser';
  toast.classList.add('show');
  setTimeout(() => toast.classList.remove('show'), 2200);
});
$('#add-widget-phone').addEventListener('click', () => {
  if (window.DotformBridge?.addWidget) {
    window.DotformBridge.addWidget();
  } else {
    const toast = $('#toast');
    toast.textContent = 'Add it from your home screen: long-press → Widgets → Dotform';
    toast.classList.add('show');
    setTimeout(() => toast.classList.remove('show'), 2200);
  }
});

syncControls();
setInterval(() => {
  tick();
  if (state.type === 'clock' && state.features.date) {
    const d = $('#widget-date');
    if (d && d.textContent !== fmtDate(new Date())) d.textContent = fmtDate(new Date());
  }
}, 250);
