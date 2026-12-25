// Accès navigateur que Kotlin appelle (voir Bridge.kt) : SQLite, OCR, stockage des packs.
const PACK_CACHE = 'cartel-packs';
const packUrl = id => new URL(`./installed-packs/${id}`, document.baseURI).href;

function openDatabase(sqlite3, bytes) {
  const { capi, wasm, oo1 } = sqlite3;
  const db = new oo1.DB(':memory:');
  const pointer = wasm.allocFromTypedArray(new Uint8Array(bytes.buffer, bytes.byteOffset, bytes.byteLength));
  // SQLite devient propriétaire de la mémoire et la libère à la fermeture.
  const rc = capi.sqlite3_deserialize(db.pointer, 'main', pointer, bytes.byteLength, bytes.byteLength,
    capi.SQLITE_DESERIALIZE_FREEONCLOSE | capi.SQLITE_DESERIALIZE_RESIZEABLE);
  db.checkRc(rc);
  return {
    close: () => db.close(),
    prepare: sql => {
      const statement = db.prepare(sql);
      return {
        bindText: (i, value) => { statement.bind(i, value); },
        bindNumber: (i, value) => { statement.bind(i, value); },
        bindNull: i => { statement.bind(i, null); },
        getText: i => statement.getString(i),
        getNumber: i => statement.getFloat(i),
        isNull: i => statement.get(i) === null,
        step: () => statement.step(),
        close: () => { statement.finalize(); },
      };
    },
  };
}

let ocrWorker;

function startOcr() {
  ocrWorker ??= (async () => {
    const { default: Tesseract } = await import('./vendor/tesseract/tesseract.esm.min.js');
    const base = new URL('./vendor/tesseract/', document.baseURI).href;
    return Tesseract.createWorker(['fra', 'eng'], 1, {
      workerPath: `${base}worker.min.js`,
      corePath: `${base}core`,
      langPath: `${base}lang`,
      // Le service worker garde déjà les données de langue.
      cacheMethod: 'none',
    });
  })().catch(error => { ocrWorker = undefined; throw error; });
  return ocrWorker;
}

async function recognize(image, left, top, right, bottom, scale) {
  const worker = await startOcr();

  const bitmap = await createImageBitmap(new Blob([image]));
  const canvas = document.createElement('canvas');
  const cropWidth = bitmap.width * (right - left);
  const cropHeight = bitmap.height * (bottom - top);
  // Safari iOS refuse les canvas de plus de 16,7 millions de pixels.
  const fit = Math.min(scale, Math.sqrt(16_000_000 / (cropWidth * cropHeight)));
  canvas.width = Math.round(cropWidth * fit);
  canvas.height = Math.round(cropHeight * fit);
  canvas.getContext('2d').drawImage(bitmap, bitmap.width * left, bitmap.height * top, cropWidth, cropHeight,
    0, 0, canvas.width, canvas.height);
  bitmap.close();

  const { data } = await worker.recognize(canvas, {}, { text: false, blocks: true });
  const lines = (data.blocks ?? []).flatMap(b => b.paragraphs).flatMap(p => p.lines).map(line => ({
    text: line.text.trim(),
    left: line.bbox.x0 / canvas.width,
    top: line.bbox.y0 / canvas.height,
    right: line.bbox.x1 / canvas.width,
    bottom: line.bbox.y1 / canvas.height,
    confidence: line.confidence / 100,
  }));
  return { lines, width: canvas.width, height: canvas.height };
}

async function loadPacks() {
  const cache = await caches.open(PACK_CACHE);
  return Promise.all((await cache.keys()).map(async request => ({
    id: request.url.split('/').pop(),
    bytes: new Int8Array(await (await cache.match(request)).arrayBuffer()),
  })));
}

async function savePack(id, bytes) {
  // Demande au navigateur de ne pas effacer les packs quand la place manque.
  await navigator.storage?.persist?.();
  await (await caches.open(PACK_CACHE)).put(packUrl(id), new Response(bytes));
  // Lance l'OCR une fois en ligne : le service worker garde alors son moteur, et le scan marchera hors ligne.
  startOcr().catch(() => {});
}

async function deletePack(id) {
  await (await caches.open(PACK_CACHE)).delete(packUrl(id));
}

async function download(url) {
  const response = await fetch(new URL(url, document.baseURI));
  if (!response.ok) throw new Error(`HTTP ${response.status}`);
  return new Int8Array(await response.arrayBuffer());
}

export async function createBridge() {
  const { default: init } = await import('./vendor/sqlite/index.mjs');
  const sqlite3 = await init();
  return {
    openDatabase: bytes => openDatabase(sqlite3, bytes),
    recognize, loadPacks, savePack, deletePack, download,
  };
}
