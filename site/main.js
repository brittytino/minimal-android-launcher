const $ = (id) => document.getElementById(id);

const hour = new Date().getHours();
$('hello').textContent =
  hour < 5 ? "It's late. Shall we sleep?" :
  hour < 12 ? 'Good morning! What matters today?' :
  hour < 18 ? 'Good afternoon! Still on track?' :
  'Good evening! Time to slow down?';

// Same rule as the app: 5 seconds, 2 more for every visit, never over 30.
const waitFor = (visits) => Math.min(30, 5 + visits * 2);
let visits = 0;
let frame = 0;

const show = (fox, title, open, leave) => {
  $('gate-fox').src = `img/fox-${fox}.webp`;
  $('gate-title').textContent = title;
  $('open').textContent = open;
  $('leave').hidden = !leave;
};

const stop = () => {
  cancelAnimationFrame(frame);
  $('gate').classList.remove('waiting');
  $('open').disabled = false;
  $('bar').style.width = '0';
};

$('open').addEventListener('click', () => {
  if ($('open').dataset.ready) {
    delete $('open').dataset.ready;
    stop();
    visits += 1;
    show('worried', 'Same feed as before. Nothing new.', 'Open Feed again', false);
    $('count').textContent = `Opened ${visits} ${visits === 1 ? 'time' : 'times'}. The next wait is ${waitFor(visits)} seconds.`;
    return;
  }
  const seconds = waitFor(visits);
  const start = performance.now();
  show('calm', 'Breathe in with me…', `Ready in ${seconds} s`, true);
  $('gate').classList.add('waiting');
  $('open').disabled = true;
  $('leave').focus();
  const tick = (now) => {
    const passed = (now - start) / 1000;
    $('bar').style.width = `${Math.min(100, (passed / seconds) * 100)}%`;
    if (passed >= seconds) {
      stop();
      show('idle', 'Is Feed what you were looking for?', 'Yes, open it', true);
      $('open').dataset.ready = '1';
      return;
    }
    const line = passed % 4 < 2 ? 'Breathe in with me…' : '…and slowly out';
    if ($('gate-title').textContent !== line) $('gate-title').textContent = line;
    $('open').textContent = `Ready in ${Math.ceil(seconds - passed)} s`;
    frame = requestAnimationFrame(tick);
  };
  frame = requestAnimationFrame(tick);
});

$('leave').addEventListener('click', () => {
  delete $('open').dataset.ready;
  stop();
  show('wave', 'You turned back. I knew you would!', 'Open Feed', false);
  $('open').focus();
});
