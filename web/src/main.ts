const img = document.getElementById('frame') as HTMLImageElement;
const stats = document.getElementById('stats') as HTMLSpanElement;

// A dummy base64 sample (1x1 png) will be replaced by a real saved frame later
const sample =
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGNgYAAAAAMAASsJTYQAAAAASUVORK5CYII=';

let fps = 0;
let last = performance.now();

function update() {
  const now = performance.now();
  const dt = now - last;
  if (dt >= 1000) {
    stats.textContent = `FPS: ${fps}  Res: 640x480`;
    fps = 0;
    last = now;
  }
  fps++;
}

function showFrame(b64: string) {
  img.src = `data:image/png;base64,${b64}`;
}

showFrame(sample);
setInterval(update, 16);
