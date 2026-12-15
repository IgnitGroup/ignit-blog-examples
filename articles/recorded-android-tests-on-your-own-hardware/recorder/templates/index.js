const ORDER = ['passed', 'failed', 'error', 'crashed', 'ignored'];
const FAILED = ['failed', 'error', 'crashed'];
const $ = (id) => document.getElementById(id);

function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  for (const c of children.flat()) if (c != null) node.append(c);
  return node;
}
function pills(counts) {
  return el('div', { className: 'counts' },
    Object.entries(counts)
      .sort((a, b) => ORDER.indexOf(a[0]) - ORDER.indexOf(b[0]))
      .map(([s, n]) => el('span', { className: 'pill ' + s }, `${n} ${s}`)));
}
function when(iso) {
  if (!iso) return '–';
  if (!/([+-]\d\d:\d\d|Z)$/.test(iso)) return iso.replace('T', ' ').slice(0, 16);  // no time zone stored
  return new Date(iso).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
}
function testCell(test) {
  const [cls, method] = test.split('#');
  return el('td', {}, el('div', {}, method), el('div', { className: 'test-class' }, cls));
}

function lastFailed(f) {
  const date = f.started ? when(f.started) : f.run;
  return el('td', {},
    el('div', {}, f.report ? el('a', { href: f.report }, date) : date),
    el('div', { className: 'muted', style: 'font-size:12px' }, f.device));
}

function render(data) {
  const results = data.runs.reduce((n, r) => n + Object.values(r.counts).reduce((a, b) => a + b, 0), 0);
  $('stats').replaceChildren(...[
    [data.runs.length, 'run', 'runs'], [data.devices, 'device', 'devices'],
    [results, 'test result', 'test results'],
    [data.unstable.length, 'test failed at least once', 'tests failed at least once'],
  ].map(([n, one, many]) => el('span', { className: 'stat' },
    el('b', {}, String(n)), el('span', { className: 'muted' }, n === 1 ? one : many))));

  $('runs').replaceChildren(...data.runs.map((r) => el('tr', {},
    el('td', {},
      el('div', {}, r.report ? el('a', { href: r.report }, r.name) : r.name),
      el('div', { className: 'muted', style: 'font-size:12px' }, when(r.started))),
    el('td', {}, el('div', { className: 'devices' },
      r.devices.map((d) => el('span', { className: 'chip' + (d.failed ? ' bad' : '') }, d.name)))),
    el('td', {}, pills(r.counts), el('div', { className: 'warns' }, r.warnings.map((w) => el('div', {}, w)))),
    el('td', { className: 'num' }, r.duration == null ? '–' : `${Math.round(r.duration)} s`),
    el('td', { className: 'muted' }, r.mode || '–'))));
  $('no-runs').hidden = data.runs.length > 0;

  $('unstable').replaceChildren(...data.unstable.map((t) => el('tr', {},
    testCell(t.test),
    el('td', { className: 'num' }, el('b', {}, String(t.failed)), ` of ${t.runs}`),
    el('td', {}, t.failed === t.runs ? 'fails every time' : 'flaky'),
    el('td', {}, Object.entries(t.where).sort().map(([d, n]) => `${d} (${n})`).join(', ')),
    lastFailed(t.last_failed))));
  $('unstable-table').hidden = !data.unstable.length;
  $('no-unstable').hidden = !!data.unstable.length;
  $('updated').textContent = 'Updated ' + new Date().toLocaleTimeString();
}

async function load() {
  try {
    const res = await fetch('runs.json', { cache: 'no-store' });
    if (!res.ok) throw new Error(res.status);
    render(await res.json());
    $('error').hidden = true;
  } catch (e) {
    $('error').hidden = false;
  }
}

if (location.protocol === 'file:') {
  $('file-note').hidden = false;  // runs.json comes from the server, so there is nothing to load
} else {
  load();
  // New runs appear on their own while the page is open.
  setInterval(() => { if (document.visibilityState === 'visible') load(); }, 10000);
  document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible') load(); });
}
