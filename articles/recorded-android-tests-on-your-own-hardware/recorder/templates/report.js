if (location.protocol === 'file:') document.querySelector('.file-note').hidden = false;
const dialog = document.getElementById('clip-dialog');
const clipVideo = dialog.querySelector('video');
const stackDialog = document.getElementById('stack-dialog');
const copyButton = stackDialog.querySelector('.copy');
copyButton.addEventListener('click', () => {
  navigator.clipboard.writeText(stackDialog.querySelector('pre').textContent)
    .then(() => { copyButton.textContent = 'Copied'; })
    .catch(() => { copyButton.textContent = 'Copy failed'; });
});
document.addEventListener('click', (e) => {
  const stack = e.target.closest('[data-stack]');
  if (stack) {
    document.getElementById('stack-title').textContent = stack.dataset.title;
    stackDialog.querySelector('pre').textContent = stack.nextElementSibling.content.textContent;
    copyButton.textContent = 'Copy';
    stackDialog.showModal();
    return;
  }
  const clip = e.target.closest('[data-clip]');
  if (clip) {
    e.preventDefault();
    dialog.querySelector('.clip-title').textContent = clip.dataset.title;
    clipVideo.src = clip.getAttribute('href');
    dialog.showModal();
    clipVideo.play().catch(() => {});
    return;
  }
  const seek = e.target.closest('[data-seek]');
  if (seek) {
    e.preventDefault();
    const video = document.getElementById(seek.dataset.video);
    const start = Number(seek.dataset.start);
    video.dataset.startAt = seek.dataset.start;
    video.dataset.stopAt = seek.dataset.end;
    document.querySelectorAll('tr.playing').forEach((row) => row.classList.remove('playing'));
    seek.closest('tr').classList.add('playing');
    const go = () => { video.currentTime = start; video.play().catch(() => {}); };
    if (video.readyState >= 1) go(); else video.addEventListener('loadedmetadata', go, { once: true });
    video.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }
});
document.querySelectorAll('video[data-full]').forEach((video) => {
  video.addEventListener('timeupdate', () => {
    if (video.dataset.stopAt && video.currentTime >= Number(video.dataset.stopAt)) {
      video.pause();
      delete video.dataset.stopAt;
    }
  });
  video.addEventListener('seeking', () => {  // seeking outside the test's range plays on freely
    const t = video.currentTime;
    if (video.dataset.stopAt && (t < Number(video.dataset.startAt) - 0.5 || t > Number(video.dataset.stopAt))) {
      delete video.dataset.stopAt;
    }
  });
});
const stopClip = () => { clipVideo.pause(); clipVideo.removeAttribute('src'); clipVideo.load(); };
dialog.addEventListener('close', stopClip);
dialog.addEventListener('cancel', stopClip);  // Escape
dialog.querySelector('form').addEventListener('submit', stopClip);  // Close button
