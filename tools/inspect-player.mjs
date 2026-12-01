const port = Number(process.argv[2] || 9223);
const mode = process.argv[3] || 'state';
if (!Number.isInteger(port) || !['state', 'pause', 'play', 'fullscreen', 'crash'].includes(mode)) {
  throw new Error('Usage: node tools/inspect-player.mjs [port] [state|pause|play|fullscreen|crash]');
}
const pages = await (await fetch(`http://127.0.0.1:${port}/json`)).json();
const page = pages.find(item => {
  try {
    const url = new URL(item.url);
    return url.hostname === 'player.bilibili.com' ||
      (url.hostname === 'www.bilibili.com' && url.pathname.startsWith('/blackboard/webplayer/'));
  } catch { return false; }
});
if (!page) throw new Error('No Bilibili player WebView found.');
const socket = new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve, reject) => {
  socket.addEventListener('open', resolve, { once: true });
  socket.addEventListener('error', reject, { once: true });
});
let requestId = 0;
function evaluate(expression) {
  const id = ++requestId;
  return new Promise((resolve, reject) => {
    const timeout = setTimeout(() => {
      socket.removeEventListener('message', onMessage);
      reject(new Error('Player inspection timed out.'));
    }, 10000);
    function onMessage(event) {
      const message = JSON.parse(event.data);
      if (message.id !== id) return;
      clearTimeout(timeout);
      socket.removeEventListener('message', onMessage);
      if (message.error || message.result?.exceptionDetails) reject(new Error('Player evaluation failed.'));
      else resolve(message.result.result.value);
    }
    socket.addEventListener('message', onMessage);
    socket.send(JSON.stringify({ id, method: 'Runtime.evaluate', params: {
      expression, returnByValue: true, awaitPromise: true, userGesture: true
    } }));
  });
}
try {
  if (mode === 'crash') {
    socket.send(JSON.stringify({ id: ++requestId, method: 'Page.crash' }));
    await new Promise(resolve => setTimeout(resolve, 1500));
    console.log(JSON.stringify({ rendererCrashRequested: true }));
  } else {
  if (mode === 'pause') await evaluate("document.querySelector('video').pause()");
  if (mode === 'play') await evaluate("document.querySelector('video').play()");
  if (mode === 'fullscreen') await evaluate("document.querySelector('video').requestFullscreen()");
  if (mode !== 'state') await new Promise(resolve => setTimeout(resolve, 1000));
  // Print playback state only; never expose cookies or signed media URLs.
  const result = await evaluate(`(function(){
    var v=document.querySelector('video');if(!v)return {video:false};
    return {video:true,time:v.currentTime,duration:v.duration,rate:v.playbackRate,paused:v.paused,
      bvid:new URL(location.href).searchParams.get('bvid'),page:new URL(location.href).searchParams.get('page'),
      ready:v.readyState,width:v.videoWidth,height:v.videoHeight,fullscreen:!!document.fullscreenElement,
      prefs:window.__biliTextPrefs,tracks:Array.from(v.textTracks||[]).map(t=>t.mode)};
  })()`);
  console.log(JSON.stringify(result));
  }
} finally {
  socket.close();
}
