
"use strict";

const CONFIG = {
  madani: { id:"madani", name:"Madinah 1405H", shortName:"Madani 1405H", pages:604, file:"./qpcv1-35.csv" },
  indopak: { id:"indopak", name:"Indo-Pak Qudratullah", shortName:"Qudratullah 15L", pages:610, file:"./indpak-20.csv" }
};

const SURAH_NAMES = ["","الفاتحة","البقرة","آل عمران","النساء","المائدة","الأنعام","الأعراف","الأنفال","التوبة","يونس","هود","يوسف","الرعد","إبراهيم","الحجر","النحل","الإسراء","الكهف","مريم","طه","الأنبياء","الحج","المؤمنون","النور","الفرقان","الشعراء","النمل","القصص","العنكبوت","الروم","لقمان","السجدة","الأحزاب","سبأ","فاطر","يس","الصافات","ص","الزمر","غافر","فصلت","الشورى","الزخرف","الدخان","الجاثية","الأحقاف","محمد","الفتح","الحجرات","ق","الذاريات","الطور","النجم","القمر","الرحمن","الواقعة","الحديد","المجادلة","الحشر","الممتحنة","الصف","الجمعة","المنافقون","التغابن","الطلاق","التحريم","الملك","القلم","الحاقة","المعارج","نوح","الجن","المزمل","المدثر","القيامة","الإنسان","المرسلات","النبأ","النازعات","عبس","التكوير","الانفطار","المطففين","الانشقاق","البروج","الطارق","الأعلى","الغاشية","الفجر","البلد","الشمس","الليل","الضحى","الشرح","التين","العلق","القدر","البينة","الزلزلة","العاديات","القارعة","التكاثر","العصر","الهمزة","الفيل","قريش","الماعون","الكوثر","الكافرون","النصر","المسد","الإخلاص","الفلق","الناس"];
const SURAH_AYAH_COUNT = [0,7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6];
function surahAyahCount(n) { return SURAH_AYAH_COUNT[n] || 0; }

const DEFAULT_SETTINGS = {
  institution: { name:"NOORUL HIDAYA HIFZUL QURAN COLLEGE", runBy:"Noorul Hidaya Islamic Center", address:"", phone:"", teacher:"", department:"Hifz Department" },
  reader: { defaultMushaf:"madani", defaultPage:1, fontScale:1.18, zoomScale:1 },
  lesson: { start:"optional", end:"required", showBracketsForOtherCategories:false },
  categories: [
    { id:"sabaq", name:"سبق", label:"New Lesson" },
    { id:"juz", name:"جزء سبق", label:"Juz" },
    { id:"amokhta", name:"أموخته سبق", label:"Old Lesson" }
  ],
  report: { title:"HIFZ PROGRESS REPORT", dateFormat:"DD-MM-YYYY", teacherSignature:true },
  audio: { reciter:"Alafasy_128kbps", enabled:false },
  language: "en"
};

const State = {
  settings: structuredClone(DEFAULT_SETTINGS),
  students: [], assignments: [], lessons: [], marks: [], drawings: [],
  currentStudentId: null, currentMushaf: "madani", currentPage: 1,
  currentTool: "underline", currentLessonId: null, selectedLessonDate: new Date().toISOString().slice(0,10),
  lastBoundary: null, currentAyah: null,
  quranReady: false, syncRunning: false,
  defaultCategoryId: null,
  undoStack: [],
  renderToken: 0,
  renderLock: false
};

const U = {
  id: p => p + "_" + Date.now() + "_" + Math.random().toString(36).slice(2,9),
  today: () => { const d = new Date(); return d.getFullYear() + "-" + String(d.getMonth()+1).padStart(2,"0") + "-" + String(d.getDate()).padStart(2,"0"); },
  ar: n => String(n).replace(/\d/g, d => "٠١٢٣٤٥٦٧٨٩"[d]),
  esc: v => String(v ?? "").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;"),
  sleep: (ms=0) => new Promise(r => setTimeout(r, ms)),
  isJalalah(t) {
    if (!t) return false;
    let x = t.replace(/[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640\u06E5\u06E6]/g,"").trim();
    x = x.replace(/[ٱإأآء]/g,"ا");
    x = x.replace(/^(و|ف|ب|ت|ك|ل|لل)?(الله|لله|اللهم)$/,"$2");
    return x === "الله" || x === "لله" || x === "اللهم";
  },
  date(v) {
    if (!v) return "";
    if (State.settings.report.dateFormat === "YYYY-MM-DD") return v;
    const p = v.split("-");
    return p.length === 3 ? p[2]+"-"+p[1]+"-"+p[0] : v;
  },
  toast(msg) {
    const t = document.getElementById("toast");
    if (!t) return;
    t.textContent = msg;
    t.classList.add("show");
    clearTimeout(this._t);
    this._t = setTimeout(() => t.classList.remove("show"), 2300);
  }
};

/* ===== DB ===== */
const DB = {
  db: null, name: "AlHalaqah_Pro_v3",
  init() {
    return new Promise((res, rej) => {
      const r = indexedDB.open(this.name, 2);
      r.onupgradeneeded = e => {
        const d = e.target.result;
        if (!d.objectStoreNames.contains("page_lines")) {
          const s = d.createObjectStore("page_lines", { keyPath:["mushaf","page","line"] });
          s.createIndex("mp",["mushaf","page"]);
        }
        if (!d.objectStoreNames.contains("words")) d.createObjectStore("words", { keyPath:"id" });
        if (!d.objectStoreNames.contains("fonts")) d.createObjectStore("fonts", { keyPath:"name" });
        if (!d.objectStoreNames.contains("students")) d.createObjectStore("students", { keyPath:"id" });
        if (!d.objectStoreNames.contains("assignments")) d.createObjectStore("assignments", { keyPath:"id" });
        if (!d.objectStoreNames.contains("page_states")) d.createObjectStore("page_states", { keyPath:"id" });
        if (!d.objectStoreNames.contains("lessons")) d.createObjectStore("lessons", { keyPath:"id" });
        if (!d.objectStoreNames.contains("marks")) d.createObjectStore("marks", { keyPath:"id" });
        if (!d.objectStoreNames.contains("drawings")) {
          const s = d.createObjectStore("drawings", { keyPath:"id" });
          s.createIndex("spm", ["studentId","mushafId","page"]);
        }
        if (!d.objectStoreNames.contains("settings")) d.createObjectStore("settings", { keyPath:"id" });
        if (!d.objectStoreNames.contains("meta")) d.createObjectStore("meta", { keyPath:"key" });
      };
      r.onsuccess = () => { this.db = r.result; res(); };
      r.onerror = () => rej(r.error);
    });
  },
  get(s,k) { return new Promise(res => { try { const tx = this.db.transaction(s,"readonly"); const r = tx.objectStore(s).get(k); r.onsuccess = () => res(r.result || null); r.onerror = () => res(null); } catch(e){ res(null);} }); },
  put(s,v) { return new Promise((res,rej) => { try { const tx = this.db.transaction(s,"readwrite"); tx.objectStore(s).put(v); tx.oncomplete = () => { res(); PersistentData.scheduleBackup(s); }; tx.onerror = () => rej(tx.error); } catch(e){ rej(e);} }); },
  putMany(s,arr) { if (!arr?.length) return Promise.resolve(); return new Promise((res,rej) => { try { const tx = this.db.transaction(s,"readwrite"); const st = tx.objectStore(s); for (const v of arr) st.put(v); tx.oncomplete = () => { res(); PersistentData.scheduleBackup(s); }; tx.onerror = () => rej(tx.error); } catch(e){ rej(e);} }); },
  del(s,k) { return new Promise(res => { try { const tx = this.db.transaction(s,"readwrite"); tx.objectStore(s).delete(k); tx.oncomplete = () => { res(); PersistentData.scheduleBackup(s); }; tx.onerror = res; } catch(e){ res();} }); },
  all(s) { return new Promise(res => { try { const tx = this.db.transaction(s,"readonly"); const r = tx.objectStore(s).getAll(); r.onsuccess = () => res(r.result || []); r.onerror = () => res([]); } catch(e){ res([]);} }); },
  clear(s) { return new Promise(res => { try { const tx = this.db.transaction(s,"readwrite"); tx.objectStore(s).clear(); tx.oncomplete = res; tx.onerror = res; } catch(e){ res();} }); },
  wordsRange(first,last) {
    if (!first || !last || first > last) return Promise.resolve([]);
    return new Promise((res,rej) => {
      const tx = this.db.transaction("words","readonly");
      const st = tx.objectStore("words");
      const range = IDBKeyRange.bound(first,last);
      const out = [];
      const r = st.openCursor(range);
      r.onsuccess = e => { const c = e.target.result; if (!c) { out.sort((a,b)=>a.id-b.id); res(out); return; } out.push(c.value); c.continue(); };
      r.onerror = () => rej(r.error);
    });
  },
  layoutLines(mushaf,page) {
    return new Promise(res => {
      const tx = this.db.transaction("page_lines","readonly");
      const r = tx.objectStore("page_lines").index("mp").getAll(IDBKeyRange.only([mushaf,page]));
      r.onsuccess = () => { const a = r.result || []; a.sort((x,y)=>x.line-y.line); res(a); };
      r.onerror = () => res([]);
    });
  },
  drawingsByPage(studentId, mushaf, page) {
    return new Promise(res => {
      try {
        const tx = this.db.transaction("drawings","readonly");
        const idx = tx.objectStore("drawings").index("spm");
        const r = idx.getAll(IDBKeyRange.only([studentId, mushaf, page]));
        r.onsuccess = () => res(r.result || []);
        r.onerror = () => res([]);
      } catch(e){ res([]); }
    });
  }
};

/* ===== CSV ===== */
function clean(v) { let t = String(v ?? "").trim(); if (t.length >= 2 && ((t[0]==="'" && t.endsWith("'")) || (t[0]==='"' && t.endsWith('"')))) t = t.slice(1,-1); return t; }

/* ===== Ingest ===== */
const Ingest = {
  async run() {
    const meta = await DB.get("meta","csv_ready");
    if (meta?.val) {
      await this.migrateAyahMarkers();
      // Existing users must go straight to the app. Missing fonts are retried
      // quietly in the background; never hold the home screen behind a splash.
      State.quranReady = true;
      await this.updateFontUI();
      const splash = document.getElementById("splash");
      if (splash) splash.style.display = "none";
      return;
    }
    const status = document.getElementById("splashStatus");
    const bar = document.getElementById("splashBar");
    try {
      status.textContent = "Ingesting Madani layout…"; bar.style.width = "15%";
      await this.layout("madani", CONFIG.madani.file);
      status.textContent = "Ingesting Indo-Pak layout…"; bar.style.width = "35%";
      await this.layout("indopak", CONFIG.indopak.file);
      status.textContent = "Ingesting word registry…"; bar.style.width = "55%";
      await this.words(p => { bar.style.width = (55 + p*0.4) + "%"; status.textContent = "Writing words: " + Math.round(p) + "%"; });
      status.textContent = "Preparing fonts…";
      // Indo-Pak font is bundled locally; do not require a network fetch during first launch.
      await DB.put("meta", { key:"csv_ready", val:true });
      bar.style.width = "100%";
      status.textContent = "Quran data ready. Preparing page fonts…";
      State.quranReady = true;
      this.updateFontUI();
      // Core Quran data is ready: open the app immediately. Page fonts
      // continue preparing in the background and resume on a later online launch.
      const splash = document.getElementById("splash");
      if (splash) splash.style.display = "none";
      // All 604 QCF page fonts are packaged locally; no bulk download is needed.
    } catch (e) {
      console.error(e);
      status.textContent = "Error: " + e.message;
      document.getElementById("splashActions").innerHTML = '<button class="btn btn-gold" onclick="location.reload()">Retry</button>';
    }
  },
  async migrateAyahMarkers() {
    const version = await DB.get("meta", "ayah_marker_metadata_v1");
    if (version?.val) return;
    try {
      const response = await fetch("./word.csv");
      if (!response.ok) throw new Error("Could not load bundled ayah marker registry");
      const lines = (await response.text()).split(/\r?\n/);
      const markerIds = new Set();
      for (const line of lines) {
        const row = line.trim();
        if (!row || !/^\d+,/.test(row)) continue;
        const cols = row.split(",").map(x => x.trim().replace(/^[\'"]|[\'"]$/g, ""));
        if (cols[12] === "1") markerIds.add(Number(cols[3]));
      }
      if (!markerIds.size) throw new Error("Ayah marker records were not found");
      const existing = await DB.all("words");
      const updates = existing.filter(w => markerIds.has(Number(w.id)) && !w.isAyahMarker)
        .map(w => ({ ...w, isAyahMarker:true }));
      for (let i = 0; i < updates.length; i += 1000) await DB.putMany("words", updates.slice(i, i + 1000));
      await DB.put("meta", { key:"ayah_marker_metadata_v1", val:true });
    } catch (error) {
      console.warn("Ayah marker metadata migration will retry next launch:", error);
    }
  },
  async layout(mushaf, url) {
    const r = await fetch(url);
    const text = await r.text();
    const lines = text.split(/\r?\n/);
    const recs = [];
    for (const l of lines) {
      const s = l.trim();
      if (!s || s.startsWith("page,") || s.startsWith("!") || s.includes("drive.google")) continue;
      const p = s.split(",").map(x=>x.trim().replace(/^['"]|['"]$/g,""));
      if (p.length < 5) continue;
      const pg = Number(p[0]), ln = Number(p[1]);
      if (!pg || !ln) continue;
      recs.push({ mushaf, page:pg, line:ln, type:p[2], is_centered:p[3]==="1", start:p[4]?Number(p[4]):null, end:p[5]?Number(p[5]):null });
    }
    await DB.putMany("page_lines", recs);
  },
  async words(onProgress) {
    const r = await fetch("./word.csv");
    const text = await r.text();
    const lines = text.split(/\r?\n/);
    const total = lines.length;
    let batch = [], done = 0;
    for (const l of lines) {
      const s = l.trim();
      if (!s || !/^\d+,/.test(s)) continue;
      const p = s.split(",").map(x=>x.trim().replace(/^['"]|['"]$/g,""));
      if (p.length < 8) continue;
      const id = Number(p[3]);
      if (!id) continue;
      batch.push({ id, surah:Number(p[0]), ayah:Number(p[1]), uthmani:p[4]||"", indopak:p[6]||p[5]||p[4]||"", dk_indopak:p[7]||p[6]||p[4]||"", qpc_v1:p[8]||p[4]||"", isAyahMarker:p[12]==="1" });
      if (batch.length >= 4000) { await DB.putMany("words", batch); done += batch.length; batch = []; onProgress?.(done/total*100); await U.sleep(); }
    }
    if (batch.length) await DB.putMany("words", batch);
  },
  async font(name, url) {
    const ex = await DB.get("fonts", name);
    if (ex?.data) return;
    try { const r = await fetch(url); if (r.ok) { const buf = await r.arrayBuffer(); await DB.put("fonts", { name, data:buf }); } } catch (e) {}
  },
  async updateFontUI() {
    const b = document.getElementById("fontBar");
    const c = document.getElementById("fontCount");
    const status = document.getElementById("fontStatus");
    if (b) b.style.width = "100%";
    if (c) c.textContent = "604 / 604 (100%)";
    if (status) status.textContent = "All 604 page-specific QCF fonts are bundled in this app.";
  },
  async autoResumeFonts() {
    // The complete QCF V1 font set is packaged under www/fonts/qcf-v1.
    // Fonts.page() loads each page font locally; no CDN download is required.
    await this.updateFontUI();
  }
};

const Fonts = {
  loaded: new Set(),
  async page(pageNum, isIndo) {
    if (isIndo) return "'DigitalKhatt IndoPak','Noto Nastaliq Urdu','Amiri',serif";
    const name = "QCF_P" + pageNum;
    if (this.loaded.has(name)) return name;
    // Prefer the pre-downloaded font packaged in www/fonts/qcf-v1.
    // This path is bundled in the APK and works without network access.
    try {
      const localUrl = "./fonts/qcf-v1/p" + pageNum + ".woff2";
      const localResponse = await fetch(localUrl);
      if (localResponse.ok) {
        const localBuffer = await localResponse.arrayBuffer();
        const localFace = new FontFace(name, localBuffer);
        await localFace.load();
        document.fonts.add(localFace);
        this.loaded.add(name);
        return name;
      }
    } catch (e) {}
    const rec = await DB.get("fonts", "p" + pageNum);
    if (rec?.data) { try { const f = new FontFace(name, rec.data); await f.load(); document.fonts.add(f); this.loaded.add(name); return name; } catch (e) {} }
    return "'DigitalKhatt Old Madina','Amiri',serif";
  }
};

/* ===== PWA ===== */
const PWA = {
  deferredPrompt: null,
  swRegistration: null,
  initialized: false,
  async init() {
    if (this.initialized) return;
    this.initialized = true;
    if (!window.Capacitor?.isNativePlatform?.() && 'serviceWorker' in navigator) {
      try {
        this.swRegistration = await navigator.serviceWorker.register('sw.js', { scope: './' });
        this.updateSwState('Active ✅');
        this.watchForUpdates();
      } catch (err) { this.updateSwState('Failed ❌'); }
    } else { this.updateSwState('Not Supported'); }

    window.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      this.deferredPrompt = e;
      if (!localStorage.getItem('pwa_banner_dismissed')) {
        setTimeout(() => this.showBanner(), 1500);
      }
      this.updateInstallState('Ready to Install');
    });
    window.addEventListener('appinstalled', () => {
      this.deferredPrompt = null;
      this.hideBanner();
      this.updateInstallState('Installed ✅');
      U.toast('App installed 🎉');
    });
    const standalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
    this.updateDisplayMode(standalone ? 'Standalone 📱' : 'Browser 🌐');
    this.updateInstallState(standalone ? 'Installed ✅' : 'Not Installed');
    window.matchMedia('(display-mode: standalone)').addEventListener('change', (e) => {
      this.updateDisplayMode(e.matches ? 'Standalone 📱' : 'Browser 🌐');
      this.updateInstallState(e.matches ? 'Installed ✅' : 'Not Installed');
    });
    const updateNet = () => {
      const badge = document.getElementById('offlineBadge');
      if (!navigator.onLine) badge?.classList.add('show');
      else badge?.classList.remove('show');
    };
    window.addEventListener('online', updateNet);
    window.addEventListener('offline', updateNet);
    updateNet();
    setTimeout(() => this.updateCacheInfo(), 2000);
  },
  showBanner() {
    const b = document.getElementById('pwaInstallBanner');
    if (!b) return;
    if (window.matchMedia('(display-mode: standalone)').matches) return;
    b.classList.add('show');
  },
  hideBanner() { document.getElementById('pwaInstallBanner')?.classList.remove('show'); },
  dismissBanner() { this.hideBanner(); localStorage.setItem('pwa_banner_dismissed', '1'); },
  async triggerInstall() {
    if (!this.deferredPrompt) {
      this.hideBanner();
      alert('ഇൻസ്റ്റാൾ ചെയ്യാൻ:\n\n1. Chrome menu (⋮)\n2. "Install app" / "Add to Home screen"\n3. Confirm');
      return;
    }
    try {
      this.deferredPrompt.prompt();
      const { outcome } = await this.deferredPrompt.userChoice;
      if (outcome === 'accepted') { this.hideBanner(); U.toast('Installing…'); }
      this.deferredPrompt = null;
    } catch (e) {}
  },
  showInstall() {
    if (window.matchMedia('(display-mode: standalone)').matches) { U.toast('Already installed ✅'); return; }
    if (this.deferredPrompt) this.triggerInstall();
    else alert('ഇൻസ്റ്റാൾ ചെയ്യാൻ:\n\n1. Chrome menu (⋮)\n2. "Install app" / "Add to Home screen"\n3. Confirm');
  },
  updateSwState(txt) { const el = document.getElementById('pwaSwState'); if (el) el.textContent = txt; },
  updateInstallState(txt) {
    const e1 = document.getElementById('pwaInstallState');
    const e2 = document.getElementById('installStateText');
    if (e1) e1.textContent = txt;
    if (e2) e2.textContent = txt;
  },
  updateDisplayMode(txt) { const el = document.getElementById('pwaDisplayMode'); if (el) el.textContent = txt; },
  async updateCacheInfo() {
    try {
      const keys = await caches.keys();
      const total = (await Promise.all(keys.map(async k => (await (await caches.open(k)).keys()).length))).reduce((a,b)=>a+b,0);
      const el = document.getElementById('pwaCacheState');
      if (el) el.textContent = total + ' files';
    } catch (e) {}
  },
  watchForUpdates() {
    if (!this.swRegistration) return;
    this.swRegistration.addEventListener('updatefound', () => {
      const nw = this.swRegistration.installing;
      if (!nw) return;
      nw.addEventListener('statechange', () => {
        if (nw.state === 'installed' && navigator.serviceWorker.controller) {
          document.getElementById('updateToast')?.classList.add('show');
        }
      });
    });
    let refreshing = false;
    navigator.serviceWorker.addEventListener('controllerchange', () => {
      if (refreshing) return;
      refreshing = true;
      window.location.reload();
    });
  },
  applyUpdate() {
    document.getElementById('updateToast')?.classList.remove('show');
    if (this.swRegistration?.waiting) this.swRegistration.waiting.postMessage('SKIP_WAITING');
    else window.location.reload();
  },
  async clearAppCache() {
    if (!confirm('App cache clear ചെയ്യണോ?')) return;
    try {
      const keys = await caches.keys();
      for (const k of keys) if (k.startsWith('alhalaqah-')) await caches.delete(k);
      U.toast('Cache cleared. Reloading…');
      setTimeout(() => location.reload(), 800);
    } catch (e) { U.toast('Failed'); }
  }
};
window.PWA = PWA;

/* ===== Lightweight offline interface localization =====
   Quran text and user-entered content are deliberately excluded. */
const I18n = {
  dictionaries: {
    ml: {
      "Settings":"ക്രമീകരണങ്ങൾ","Students":"വിദ്യാർത്ഥികൾ","Mushaf Display":"മുസ്ഹഫ് ക്രമീകരണം","Institution":"സ്ഥാപനം","Lesson Categories":"പാഠ വിഭാഗങ്ങൾ","Report Settings":"റിപ്പോർട്ട് ക്രമീകരണം","Audio Settings":"ഓഡിയോ ക്രമീകരണം","Data & Sync":"ഡാറ്റയും സിങ്കും","Language":"ഭാഷ","About Al-Halaqah":"ആപ്പിനെക്കുറിച്ച്",
      "Student Management":"വിദ്യാർത്ഥി നിയന്ത്രണം","Add New Student":"പുതിയ വിദ്യാർത്ഥിയെ ചേർക്കുക","Institution Information":"സ്ഥാപന വിവരങ്ങൾ","Institution Name":"സ്ഥാപനത്തിന്റെ പേര്","Run By":"നടത്തുന്നത്","Address":"വിലാസം","Phone":"ഫോൺ","Teacher":"അധ്യാപകൻ","Department":"വിഭാഗം","Save Institution":"സ്ഥാപന വിവരങ്ങൾ സംരക്ഷിക്കുക",
      "Lesson Categories":"പാഠ വിഭാഗങ്ങൾ","Add as many as needed.":"ആവശ്യാനുസരണം പാഠ വിഭാഗങ്ങൾ ചേർക്കാം.","Arabic Name":"അറബി പേര്","Display Label":"പ്രദർശന പേര്","Add Category":"വിഭാഗം ചേർക്കുക","Lesson Behaviour":"പാഠ ക്രമീകരണം","Show lesson brackets for other categories":"മറ്റ് പാഠങ്ങളിലും അടയാളങ്ങൾ കാണിക്കുക","Lesson Start":"പാഠത്തിന്റെ ആരംഭം","Lesson End":"പാഠത്തിന്റെ അവസാനം","Save Lesson Settings":"പാഠ ക്രമീകരണങ്ങൾ സംരക്ഷിക്കുക",
      "Report Title":"റിപ്പോർട്ട് തലക്കെട്ട്","Date Format":"തീയതി രൂപം","Teacher Signature":"അധ്യാപകന്റെ ഒപ്പ്","Save Report Settings":"റിപ്പോർട്ട് ക്രമീകരണങ്ങൾ സംരക്ഷിക്കുക","Reciter":"ഖാരിഅ്","Save Audio Settings":"ഓഡിയോ ക്രമീകരണം സംരക്ഷിക്കുക",
      "App Language":"ആപ്പിന്റെ ഭാഷ","Choose the language used for the application interface. Quran text remains unchanged.":"ആപ്പിന്റെ മെനുകളും നിയന്ത്രണങ്ങളും കാണിക്കേണ്ട ഭാഷ തിരഞ്ഞെടുക്കുക. ഖുർആൻ എഴുത്തിൽ മാറ്റമുണ്ടാകില്ല.","Default language":"സ്വതവേയുള്ള ഭാഷ","Malayalam":"മലയാളം","Arabic · Right-to-left interface":"അറബി · വലത്തുനിന്ന് ഇടത്തോട്ട്","Save":"സംരക്ഷിക്കുക","Cancel":"റദ്ദാക്കുക","Remove":"നീക്കം ചെയ്യുക","Back":"തിരികെ","Next":"അടുത്തത്","Previous":"മുമ്പത്തേത്","Audio":"ഓഡിയോ","Data":"ഡാറ്റ",
      "Quran Font Size":"ഖുർആൻ അക്ഷര വലിപ്പം","Mushaf Page Zoom":"മുസ്ഹഫ് പേജ് സൂം","Save Display Settings":"പ്രദർശന ക്രമീകരണങ്ങൾ സംരക്ഷിക്കുക","Reset page zoom":"സൂം പുനഃസജ്ജമാക്കുക","Reset to Recommended Size":"ശുപാർശ ചെയ്ത വലിപ്പത്തിലേക്ക് മാറ്റുക","Tablet Layout":"ടാബ്‌ലെറ്റ് ക്രമീകരണം",
      "Progress Report":"പുരോഗതി റിപ്പോർട്ട്","Lesson History":"പാഠ ചരിത്രം","Backup":"ബാക്കപ്പ്","Restore":"പുനഃസ്ഥാപിക്കുക","About":"വിവരം","Features":"സവിശേഷതകൾ","Technical":"സാങ്കേതിക വിവരങ്ങൾ",
      "Quran font size can be changed. This setting is saved on this device and preserves the 15-line Mushaf layout.":"ഖുർആൻ അക്ഷരങ്ങളുടെ വലിപ്പം മാറ്റാം. ഈ ക്രമീകരണം ഈ ഉപകരണത്തിൽ സൂക്ഷിക്കും; 15 വരികളുടെ Mushaf ക്രമം നിലനിർത്തും.",
      "Please make dua for those who built this app.":"ഇത് ഉണ്ടാക്കിയവർക്ക് ദുആ ചെയ്യുക 🤲",
      "This web application is useful for those who memorize, learn and teach the Quran.":"ഖുർആൻ മനപ്പാഠമാക്കുന്നവർക്കും ഖുർആൻ പഠിക്കുന്നവർക്കും പഠിപ്പിക്കുന്നവർക്കും ഉപകാരപ്പെടുന്ന ഒരു വെബ് ആപ്ലിക്കേഷൻ ആണ് ഇത്.",
      "Let us know your suggestions and complaints.":"നിർദ്ദേശങ്ങളും പരാതികളും ഞങ്ങളെ അറിയിക്കുക.",
      "Add as many as needed.":"ആവശ്യാനുസരണം പാഠ വിഭാഗങ്ങൾ ചേർക്കാം.",
      "Choose a language for the application interface. Quran text remains unchanged.":"ആപ്പിന്റെ മെനുകളും നിയന്ത്രണങ്ങളും കാണിക്കേണ്ട ഭാഷ തിരഞ്ഞെടുക്കുക. ഖുർആൻ എഴുത്തിൽ മാറ്റമുണ്ടാകില്ല.",
      "The selected language is saved on this device. Arabic interface direction changes to RTL; Quran page layout and Quran text are preserved.":"തിരഞ്ഞെടുത്ത ഭാഷ ഈ ഉപകരണത്തിൽ സൂക്ഷിക്കും. അറബി തിരഞ്ഞെടുത്താൽ ഇന്റർഫേസ് RTL ആകും; മുസ്ഹഫ് പേജ് രൂപവും ഖുർആൻ എഴുത്തും അതേപടി നിലനിർത്തും.",
      "Add student":"വിദ്യാർത്ഥിയെ ചേർക്കുക","Student photo":"വിദ്യാർത്ഥിയുടെ ഫോട്ടോ","Photo is stored with the student record and included in backups.":"ഫോട്ടോ വിദ്യാർത്ഥിയുടെ രേഖയോടൊപ്പം സൂക്ഷിക്കുകയും ബാക്കപ്പിൽ ഉൾപ്പെടുത്തുകയും ചെയ്യും.",
      "The last read point is automatically filled from the last Ayah marker tapped.":"അവസാനം തിരഞ്ഞെടുത്ത ആയത്ത് അടയാളത്തിൽ നിന്ന് അവസാന വായനാ സ്ഥാനം സ്വയം പൂരിപ്പിക്കും.",
      "Set up HifzTrack folders":"HifzTrack ഫോൾഡറുകൾ സജ്ജമാക്കുക","Offline audio folder not checked yet.":"ഓഫ്‌ലൈൻ ഓഡിയോ ഫോൾഡർ ഇതുവരെ പരിശോധിച്ചിട്ടില്ല.",
      "Select a parent folder once; HifzTrack/Audio, Backup, StudentPhotos, Reports and Database will be created automatically.":"ഒരു പാരന്റ് ഫോൾഡർ ഒരിക്കൽ തിരഞ്ഞെടുക്കുക; HifzTrack/Audio, Backup, StudentPhotos, Reports, Database എന്നിവ സ്വയം സൃഷ്ടിക്കും.",
      "The QCF page fonts are bundled with this application. No separate font download or setup is required.":"QCF പേജ് ഫോണ്ടുകൾ ഈ ആപ്പിൽ ഉൾപ്പെടുത്തിയിട്ടുണ്ട്. പ്രത്യേകം ഫോണ്ട് ഡൗൺലോഡ് ചെയ്യേണ്ടതില്ല.",
      "This app works completely offline.":"ഈ ആപ്പ് പൂർണ്ണമായും ഓഫ്‌ലൈനായി പ്രവർത്തിക്കുന്നു.",
      "Offline Mode":"ഓഫ്‌ലൈൻ മോഡ്","New version available":"പുതിയ പതിപ്പ് ലഭ്യമാണ്","Update":"അപ്‌ഡേറ്റ്","Install":"ഇൻസ്റ്റാൾ","Swipe to turn pages · Pinch to zoom":"പേജ് മാറ്റാൻ സ്വൈപ്പ് ചെയ്യുക · സൂം ചെയ്യാൻ രണ്ട് വിരലുകൾ ഉപയോഗിക്കുക",
      "Underline":"അടിവര","Select":"തിരഞ്ഞെടുക്കുക","Marking Tool":"അടയാള ഉപകരണം","Highlight":"ഹൈലൈറ്റ്","Ghalat (Error)":"തെറ്റ്","Tajweed":"തജ്‌വീദ്","Pencil (Free Draw)":"പെൻസിൽ","Pencil Eraser":"പെൻസിൽ മായ്ക്കൽ","Switch Student":"വിദ്യാർത്ഥിയെ മാറ്റുക","Manage Students":"വിദ്യാർത്ഥികളെ നിയന്ത്രിക്കുക","Lesson Category":"പാഠ വിഭാഗം","Add / Edit Categories":"വിഭാഗം ചേർക്കുക / തിരുത്തുക","Undo Last Mark":"അവസാന അടയാളം പിൻവലിക്കുക","Clear Page Marks":"ഈ പേജിലെ അടയാളങ്ങൾ നീക്കുക","Clear Page Pencil":"ഈ പേജിലെ പെൻസിൽ വരകൾ നീക്കുക","Play this Ayah":"ഈ ആയത്ത് കേൾക്കുക","Start lesson here":"ഇവിടെ നിന്ന് പാഠം തുടങ്ങുക","End lesson here":"ഇവിടെ പാഠം അവസാനിപ്പിക്കുക","Current Student":"നിലവിലെ വിദ്യാർത്ഥി","No student":"വിദ്യാർത്ഥിയില്ല","First Page":"ആദ്യ പേജ്","Go to Page":"പേജിലേക്ക് പോകുക","Switch Mushaf":"മുസ്ഹഫ് മാറ്റുക","Batch Download / Sync":"ഒറ്റത്തവണ ഡൗൺലോഡ് / സിങ്ക്","About":"വിവരം","Portrait: one Mushaf page with larger readable area. Landscape: two-page spread on wide screens. Student, Date, Lesson selectors remain in the top bar.":"നിവർന്ന നിലയിൽ ഒരു മുസ്ഹഫ് പേജ് വലുതായി കാണിക്കും. തിരശ്ചീന നിലയിൽ വിശാല സ്ക്രീനുകളിൽ രണ്ട് പേജുകൾ കാണിക്കും. വിദ്യാർത്ഥി, തീയതി, പാഠം എന്നിവ മുകളിലുണ്ടാകും.",
      "Save Display Settings":"പ്രദർശന ക്രമീകരണങ്ങൾ സംരക്ഷിക്കുക","Offline Audio Folder":"ഓഫ്‌ലൈൻ ഓഡിയോ ഫോൾഡർ","Quran Data — Batch Sync":"ഖുർആൻ ഡാറ്റ — ബാച്ച് സിങ്ക്","Batch Download":"ഒറ്റത്തവണ ഡൗൺലോഡ്","Clear Cache":"കാഷെ നീക്കുക","Permanent Backup & Restore":"സ്ഥിരമായ ബാക്കപ്പ്, പുനഃസ്ഥാപിക്കൽ","Backup now":"ഇപ്പോൾ ബാക്കപ്പ് ചെയ്യുക","Import":"ഇറക്കുമതി","Application":"ആപ്ലിക്കേഷൻ","Native Android application · Offline resources bundled":"നേറ്റീവ് ആൻഡ്രോയിഡ് ആപ്പ് · ഓഫ്‌ലൈൻ വിഭവങ്ങൾ ഉൾപ്പെടുത്തിയിരിക്കുന്നു",
      "Roll No":"റോൾ നമ്പർ","Name *":"പേര് *","Class / Batch":"ക്ലാസ് / ബാച്ച്","Primary Mushaf":"പ്രധാന മുസ്ഹഫ്","Optional Second Mushaf":"രണ്ടാമത്തെ മുസ്ഹഫ് (ഐച്ഛികം)","Student Photo":"വിദ്യാർത്ഥിയുടെ ഫോട്ടോ","Remove Photo":"ഫോട്ടോ നീക്കുക","Notes":"കുറിപ്പുകൾ","Save Student":"വിദ്യാർത്ഥിയെ സംരക്ഷിക്കുക","End Lesson — Record":"പാഠം അവസാനിപ്പിക്കുക — രേഖപ്പെടുത്തുക","Last read point is auto-filled from the last Ayah marker tapped.":"അവസാനം തിരഞ്ഞെടുത്ത ആയത്ത് അടയാളത്തിൽ നിന്ന് അവസാന വായനാ സ്ഥാനം സ്വയം പൂരിപ്പിക്കും.","From Surah":"സൂറത്ത് മുതൽ","From Ayah":"ആയത്ത് മുതൽ","From Page":"പേജ് മുതൽ","To Surah":"സൂറത്ത് വരെ","To Ayah":"ആയത്ത് വരെ","To Page":"പേജ് വരെ","Save Lesson":"പാഠം സംരക്ഷിക്കുക","Start Lesson":"പാഠം ആരംഭിക്കുക","Current Month":"നിലവിലെ മാസം","Current Week":"നിലവിലെ ആഴ്ച","Custom Range":"ഇഷ്ടാനുസൃത കാലയളവ്","All Records":"എല്ലാ രേഖകളും","Save as PDF":"PDF ആയി സംരക്ഷിക്കുക"
    },
    ar: {
      "Settings":"الإعدادات","Students":"الطلاب","Mushaf Display":"إعدادات المصحف","Institution":"المؤسسة","Lesson Categories":"فئات الدروس","Report Settings":"إعدادات التقرير","Audio Settings":"إعدادات الصوت","Data & Sync":"البيانات والمزامنة","Language":"اللغة","About Al-Halaqah":"حول الحلقة",
      "Student Management":"إدارة الطلاب","Add New Student":"إضافة طالب جديد","Institution Information":"معلومات المؤسسة","Institution Name":"اسم المؤسسة","Run By":"بإدارة","Address":"العنوان","Phone":"الهاتف","Teacher":"المعلم","Department":"القسم","Save Institution":"حفظ معلومات المؤسسة",
      "Add as many as needed.":"يمكنك إضافة الفئات حسب الحاجة.","Arabic Name":"الاسم بالعربية","Display Label":"اسم العرض","Add Category":"إضافة فئة","Lesson Behaviour":"إعدادات الدرس","Show lesson brackets for other categories":"إظهار علامات الدرس للفئات الأخرى","Lesson Start":"بداية الدرس","Lesson End":"نهاية الدرس","Save Lesson Settings":"حفظ إعدادات الدرس",
      "Report Title":"عنوان التقرير","Date Format":"تنسيق التاريخ","Teacher Signature":"توقيع المعلم","Save Report Settings":"حفظ إعدادات التقرير","Reciter":"القارئ","Save Audio Settings":"حفظ إعدادات الصوت",
      "App Language":"لغة التطبيق","Choose the language used for the application interface. Quran text remains unchanged.":"اختر لغة واجهة التطبيق. يبقى نص القرآن الكريم دون تغيير.","Default language":"اللغة الافتراضية","Malayalam":"المالايالامية","Arabic · Right-to-left interface":"العربية · واجهة من اليمين إلى اليسار","Save":"حفظ","Cancel":"إلغاء","Remove":"حذف","Back":"رجوع","Next":"التالي","Previous":"السابق","Audio":"الصوت","Data":"البيانات",
      "Quran Font Size":"حجم خط القرآن","Mushaf Page Zoom":"تكبير صفحة المصحف","Save Display Settings":"حفظ إعدادات العرض","Reset page zoom":"إعادة ضبط التكبير","Reset to Recommended Size":"استعادة الحجم المقترح","Tablet Layout":"تخطيط الجهاز اللوحي",
      "Progress Report":"تقرير التقدم","Lesson History":"سجل الدروس","Backup":"نسخ احتياطي","Restore":"استعادة","About":"حول","Features":"الميزات","Technical":"معلومات تقنية",
      "Offline Mode":"وضع عدم الاتصال","New version available":"يتوفر إصدار جديد","Update":"تحديث","Install":"تثبيت","Swipe to turn pages · Pinch to zoom":"اسحب لتقليب الصفحات · قرّب إصبعين للتكبير",
      "Underline":"تسطير","Select":"تحديد","Marking Tool":"أداة التحديد","Highlight":"تمييز","Ghalat (Error)":"خطأ","Tajweed":"التجويد","Pencil (Free Draw)":"قلم حر","Pencil Eraser":"ممحاة القلم","Switch Student":"تغيير الطالب","Manage Students":"إدارة الطلاب","Lesson Category":"فئة الدرس","Add / Edit Categories":"إضافة / تعديل الفئات","Undo Last Mark":"التراجع عن آخر علامة","Clear Page Marks":"مسح علامات الصفحة","Clear Page Pencil":"مسح رسومات الصفحة","Play this Ayah":"تشغيل هذه الآية","Start lesson here":"بدء الدرس من هنا","End lesson here":"إنهاء الدرس هنا","Current Student":"الطالب الحالي","No student":"لا يوجد طالب","First Page":"الصفحة الأولى","Go to Page":"الانتقال إلى صفحة","Switch Mushaf":"تغيير المصحف","Batch Download / Sync":"تنزيل / مزامنة دفعة واحدة","Portrait: one Mushaf page with larger readable area. Landscape: two-page spread on wide screens. Student, Date, Lesson selectors remain in the top bar.":"في الوضع العمودي تظهر صفحة واحدة بحجم أوضح، وفي الوضع الأفقي تظهر صفحتان على الشاشات الواسعة. تبقى اختيارات الطالب والتاريخ والدرس في الشريط العلوي.",
      "Offline Audio Folder":"مجلد الصوت دون اتصال","Quran Data — Batch Sync":"بيانات القرآن — مزامنة جماعية","Batch Download":"تنزيل جماعي","Clear Cache":"مسح ذاكرة التخزين المؤقت","Permanent Backup & Restore":"النسخ الاحتياطي والاستعادة الدائمة","Backup now":"نسخ احتياطي الآن","Import":"استيراد","Application":"التطبيق","Native Android application · Offline resources bundled":"تطبيق أندرويد أصلي · الموارد غير المتصلة مضمّنة",
      "Roll No":"رقم الطالب","Name *":"الاسم *","Class / Batch":"الصف / المجموعة","Primary Mushaf":"المصحف الأساسي","Optional Second Mushaf":"مصحف ثانٍ اختياري","Student Photo":"صورة الطالب","Remove Photo":"إزالة الصورة","Notes":"ملاحظات","Save Student":"حفظ الطالب","End Lesson — Record":"إنهاء الدرس — تسجيل","Last read point is auto-filled from the last Ayah marker tapped.":"يتم ملء آخر موضع قراءة تلقائياً من آخر علامة آية تم النقر عليها.","From Surah":"من السورة","From Ayah":"من الآية","From Page":"من الصفحة","To Surah":"إلى السورة","To Ayah":"إلى الآية","To Page":"إلى الصفحة","Save Lesson":"حفظ الدرس","Start Lesson":"بدء الدرس","Current Month":"الشهر الحالي","Current Week":"الأسبوع الحالي","Custom Range":"نطاق مخصص","All Records":"كل السجلات","Save as PDF":"حفظ بصيغة PDF"
    }
  },
  language() { return State.settings?.language || "en"; },
  translate(value, lang=this.language()) {
    if (!value) return value;
    const trimmed = value.trim();
    for (const dict of Object.values(this.dictionaries)) {
      const english = Object.keys(dict).find(key => dict[key] === trimmed);
      if (english) {
        const target = lang === "en" ? english : (this.dictionaries[lang]?.[english] || english);
        return value.replace(trimmed, target);
      }
    }
    if (lang === "en") return value;
    const dict = this.dictionaries[lang] || {};
    const translated = dict[trimmed];
    if (!translated) return value;
    return value.replace(trimmed, translated);
  },
  apply() {
    const lang = this.language();
    const root = document.documentElement;
    root.lang = lang === "ml" ? "ml" : lang;
    root.dir = lang === "ar" ? "rtl" : "ltr";
    const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
    const nodes = [];
    while (walker.nextNode()) nodes.push(walker.currentNode);
    for (const node of nodes) {
      const parent = node.parentElement;
      if (!parent || parent.closest(".mushaf-sheet,[data-quran-text],script,style")) continue;
      const translated = this.translate(node.nodeValue, lang);
      if (translated !== node.nodeValue) node.nodeValue = translated;
    }
    document.querySelectorAll("[placeholder],[title],[aria-label]").forEach(el => {
      for (const attr of ["placeholder","title","aria-label"]) {
        const value = el.getAttribute(attr);
        if (value) { const translated = this.translate(value, lang); if (translated !== value) el.setAttribute(attr, translated); }
      }
    });
    document.querySelectorAll('input[name="appLanguage"]').forEach(input => input.checked = input.value === lang);
  },
  async change(lang) {
    if (!["en","ml","ar"].includes(lang)) return;
    State.settings.language = lang;
    await Settings.save();
    this.apply();
    U.toast(lang === "ml" ? "ഭാഷ മാറ്റി" : lang === "ar" ? "تم تغيير اللغة" : "Language updated");
  },
  start() {
    this.apply();
    if (this.observer) this.observer.disconnect();
    this.observer = new MutationObserver(() => {
      if (this.pending) return;
      this.pending = true;
      requestAnimationFrame(() => { this.pending = false; this.apply(); });
    });
    this.observer.observe(document.body, {subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:["placeholder","title","aria-label"]});
  }
};

/* ===== Settings ===== */
const Settings = {
  async load() {
    const s = await DB.get("settings","app");
    if (s?.value) State.settings = this.merge(structuredClone(DEFAULT_SETTINGS), s.value);
    this.render();
  },
  merge(base, custom) {
    const out = structuredClone(base);
    for (const k of Object.keys(custom || {})) {
      if (custom[k] && typeof custom[k] === "object" && !Array.isArray(custom[k])) out[k] = this.merge(out[k] || {}, custom[k]);
      else out[k] = custom[k];
    }
    return out;
  },
  async save() { await DB.put("settings", { id:"app", value:State.settings }); },
  open(tab = "students") {
    document.getElementById("sheetScrim").classList.add("open");
    this.tab(tab);
    if (tab === "students") Students.renderList();
    if (tab === "reader") this.renderFont();
    if (tab === "data") { Ingest.updateFontUI(); PWA.updateCacheInfo(); }
  },
  closeSheet(e) { if (e && e.target !== e.currentTarget) return; document.getElementById("sheetScrim").classList.remove("open"); },
  tab(name) {
    document.querySelectorAll(".sheet-tab").forEach(t => t.classList.toggle("active", t.dataset.tab === name));
    document.querySelectorAll(".tab-pane").forEach(p => p.classList.toggle("active", p.dataset.pane === name));
    const titles = { students:"Students", reader:"Mushaf Display", institution:"Institution", categories:"Lesson Categories", report:"Report Settings", audio:"Audio Settings", data:"Data & Sync", language:"Language", about:"About Al-Halaqah" };
    document.getElementById("sheetTitle").textContent = titles[name] || "Settings";
    if (name === "categories") {
      const option = document.getElementById("showBracketsForOtherCategories");
      if (option) option.checked = State.settings.lesson?.showBracketsForOtherCategories === true;
    }
    if (name === "language") I18n.apply();
  },
  renderFont() {
    const value = Number(State.settings.reader?.fontScale || 1.18);
    const slider = document.getElementById("quranFontScale");
    if (slider) slider.value = String(value);
    const label = document.getElementById("quranFontScaleValue");
    if (label) label.textContent = Math.round(value * 100) + "%";
    this.applyFont(value);
  },
  applyFont(value) {
    const scale = Math.max(0.90, Math.min(1.50, Number(value) || 1.18));
    document.documentElement.style.setProperty("--quran-font-scale", String(scale));
    const label = document.getElementById("quranFontScaleValue");
    if (label) label.textContent = Math.round(scale * 100) + "%";
    return scale;
  },
  previewFont(value) { this.applyFont(value); },
  async saveFont(value) {
    const scale = this.applyFont(value);
    State.settings.reader = State.settings.reader || {};
    State.settings.reader.fontScale = scale;
    await this.save();
    const slider = document.getElementById("quranFontScale");
    if (slider) slider.value = String(scale);
    U.toast("Quran font size saved: " + Math.round(scale * 100) + "%");
    if (State.quranReady) await Reader.render();
  },
  adjustFont(delta) {
    const slider = document.getElementById("quranFontScale");
    const current = Number(slider?.value || State.settings.reader?.fontScale || 1.18);
    const next = Math.max(0.90, Math.min(1.50, Math.round((current + delta) * 100) / 100));
    if (slider) slider.value = String(next);
    this.previewFont(next);
    this.saveFont(next);
  },
  resetFont() { const slider = document.getElementById("quranFontScale"); if (slider) slider.value = "1.18"; this.saveFont(1.18); },
  previewZoom(value) {
    const scale = Math.max(0.75, Math.min(1.80, Number(value) || 1));
    const label = document.getElementById("readerZoomScaleValue");
    if (label) label.textContent = Math.round(scale * 100) + "%";
    Reader.setZoom(scale);
  },
  async saveZoom(value) {
    const scale = Math.max(0.75, Math.min(1.80, Number(value) || 1));
    State.settings.reader = State.settings.reader || {};
    State.settings.reader.zoomScale = scale;
    Reader.setZoom(scale);
    await this.save();
    U.toast("Mushaf zoom saved: " + Math.round(scale * 100) + "%");
  },
  adjustZoom(delta) {
    const slider = document.getElementById("readerZoomScale");
    const current = Number(slider?.value || State.settings.reader?.zoomScale || 1);
    const next = Math.max(0.75, Math.min(1.80, Math.round((current + delta) * 100) / 100));
    if (slider) slider.value = String(next);
    this.previewZoom(next);
    this.saveZoom(next);
  },
  resetZoom() {
    const slider = document.getElementById("readerZoomScale");
    if (slider) slider.value = "1";
    this.saveZoom(1);
  },
  render() {
    const s = State.settings;
    const $ = id => document.getElementById(id);
    if ($("instName")) $("instName").value = s.institution.name || "";
    if ($("instRunBy")) $("instRunBy").value = s.institution.runBy || "";
    if ($("instAddress")) $("instAddress").value = s.institution.address || "";
    if ($("instPhone")) $("instPhone").value = s.institution.phone || "";
    if ($("instTeacher")) $("instTeacher").value = s.institution.teacher || "";
    if ($("instDepartment")) $("instDepartment").value = s.institution.department || "";
    if ($("repTitle")) $("repTitle").value = s.report.title || "";
    if ($("repDateFormat")) $("repDateFormat").value = s.report.dateFormat || "DD-MM-YYYY";
    if ($("repTeacherSig")) $("repTeacherSig").value = s.report.teacherSignature ? "yes" : "no";
    if ($("lessonStartMode")) $("lessonStartMode").value = s.lesson.start || "optional";
    if ($("lessonEndMode")) $("lessonEndMode").value = s.lesson.end || "required";
    if ($("audioReciter")) $("audioReciter").value = s.audio.reciter || "Alafasy_128kbps";
    if (s.language && !["en","ml","ar"].includes(s.language)) s.language = "en";
    this.renderCategories();
    this.applyFont(s.reader?.fontScale || 1.18);
    const zoom = Number(s.reader?.zoomScale || 1);
    const zoomSlider = $("readerZoomScale");
    if (zoomSlider) zoomSlider.value = String(zoom);
    const zoomLabel = $("readerZoomScaleValue");
    if (zoomLabel) zoomLabel.textContent = Math.round(zoom * 100) + "%";
    Reader.setZoom(zoom);
  },
  renderCategories() {
    const box = document.getElementById("categoryList");
    if (!box) return;
    box.innerHTML = State.settings.categories.map(c =>
      '<div class="cat-item"><div><span class="name">' + U.esc(c.name) + '</span><span class="label">' + U.esc(c.label) + '</span></div>' +
      '<button class="btn btn-danger" style="padding:5px 9px;font-size:11px;" onclick="Settings.removeCategory(\'' + c.id + '\')">Remove</button></div>'
    ).join("");
  },
  async saveInstitution() {
    const $ = id => document.getElementById(id);
    State.settings.institution = { name:$("instName").value.trim(), runBy:$("instRunBy").value.trim(), address:$("instAddress").value.trim(), phone:$("instPhone").value.trim(), teacher:$("instTeacher").value.trim(), department:$("instDepartment").value.trim() };
    await this.save();
    document.getElementById("brandName").textContent = State.settings.institution.name || "Al-Halaqah";
    U.toast("Institution saved");
  },
  async saveReport() {
    const $ = id => document.getElementById(id);
    State.settings.report.title = $("repTitle").value.trim();
    State.settings.report.dateFormat = $("repDateFormat").value;
    State.settings.report.teacherSignature = $("repTeacherSig").value === "yes";
    await this.save();
    U.toast("Report saved");
  },
  async saveLessonSettings() {
    State.settings.lesson.start = document.getElementById("lessonStartMode").value;
    State.settings.lesson.end = document.getElementById("lessonEndMode").value;
    State.settings.lesson.showBracketsForOtherCategories = !!document.getElementById("showBracketsForOtherCategories")?.checked;
    await this.save();
    Reader.applyLessonBoundariesToSheet("Right");
    Reader.applyLessonBoundariesToSheet("Left");
    U.toast("Lesson settings saved");
  },
  async saveAudio() {
    State.settings.audio.reciter = document.getElementById("audioReciter").value;
    await this.save();
    U.toast("Audio saved");
  },
  async addCategory() {
    const ar = document.getElementById("newCatArabic").value.trim();
    const lb = document.getElementById("newCatLabel").value.trim();
    if (!ar) { U.toast("Arabic name required"); return; }
    State.settings.categories.push({ id:U.id("cat"), name:ar, label:lb || ar });
    await this.save();
    document.getElementById("newCatArabic").value = "";
    document.getElementById("newCatLabel").value = "";
    this.renderCategories();
    Menus.buildLessonMenu();
    U.toast("Added");
  },
  async removeCategory(id) {
    if (State.settings.categories.length <= 1) { U.toast("At least one required"); return; }
    State.settings.categories = State.settings.categories.filter(c => c.id !== id);
    const fallbackId = State.settings.categories[0]?.id || null;
    for (const student of State.students) {
      if (student.defaultCategoryId === id) {
        student.defaultCategoryId = fallbackId;
        await DB.put("students", student);
      }
    }
    if (State.defaultCategoryId === id) State.defaultCategoryId = fallbackId;
    await this.save();
    this.renderCategories();
    Menus.updateLessonPill();
    Menus.buildLessonMenu();
  }
};

/* ===== Menus ===== */
const Menus = {
  closeAll() { document.querySelectorAll(".menu").forEach(m => m.classList.remove("open")); },
  positionAt(menu, anchor, align = "left") {
    const r = anchor.getBoundingClientRect();
    menu.style.left = "auto"; menu.style.right = "auto";
    let x = align === "right" ? (r.right - 220) : r.left;
    if (x + 220 > window.innerWidth) x = window.innerWidth - 230;
    if (x < 8) x = 8;
    let y = r.bottom + 6;
    if (y + 300 > window.innerHeight) y = Math.max(8, r.top - 300);
    menu.style.left = x + "px";
    menu.style.top = y + "px";
  },
  toggleTools(e) {
    e.stopPropagation();
    const m = document.getElementById("toolsMenu");
    const wasOpen = m.classList.contains("open");
    this.closeAll();
    if (wasOpen) return;
    this.updateToolMenu();
    m.classList.add("open");
    this.positionAt(m, e.currentTarget, "left");
  },
  toggleStudent(e) {
    e.stopPropagation();
    const m = document.getElementById("studentMenu");
    const wasOpen = m.classList.contains("open");
    this.closeAll();
    if (wasOpen) return;
    this.buildStudentMenu();
    m.classList.add("open");
    this.positionAt(m, e.currentTarget, "right");
  },
  toggleLesson(e) {
    e.stopPropagation();
    const m = document.getElementById("lessonMenu");
    const wasOpen = m.classList.contains("open");
    this.closeAll();
    if (wasOpen) return;
    this.buildLessonMenu();
    m.classList.add("open");
    this.positionAt(m, e.currentTarget, "right");
  },
  toggleMore(e) {
    e.stopPropagation();
    const m = document.getElementById("moreMenu");
    const wasOpen = m.classList.contains("open");
    this.closeAll();
    if (wasOpen) return;
    m.classList.add("open");
    this.positionAt(m, e.currentTarget, "right");
  },
  updateToolMenu() {
    const t = State.currentTool;
    ["tm-underline","tm-highlight","tm-ghalat","tm-tajweed","tm-select","tm-pencil"].forEach(id => document.getElementById(id)?.classList.remove("active"));
    const map = { underline:"tm-underline", highlight:"tm-highlight", ghalat:"tm-ghalat", tajweed:"tm-tajweed", select:"tm-select", pencil:"tm-pencil" };
    if (map[t]) document.getElementById(map[t])?.classList.add("active");
  },
  buildStudentMenu() {
    const list = document.getElementById("studentMenuList");
    list.innerHTML = State.students.map(s => {
      const active = s.id === State.currentStudentId;
      return '<button class="menu-item ' + (active ? "active" : "") + '" onclick="Menus.closeAll(); Students.select(\'' + s.id + '\')">' +
        '<span class="ico">' + (active ? "✓" : "👤") + '</span>' +
        '<span>' + U.esc(s.name) + '</span>' +
        '<span class="meta">' + U.esc(s.roll || "") + '</span></button>';
    }).join("");
  },
  buildLessonMenu() {
    const list = document.getElementById("lessonMenuList");
    const cur = Students.current();
    const activeId = cur?.defaultCategoryId || State.defaultCategoryId || State.settings.categories[0]?.id;
    list.innerHTML = State.settings.categories.map(c => {
      const active = c.id === activeId;
      return '<button class="menu-item ' + (active ? "active" : "") + '" onclick="Menus.closeAll(); Students.setDefaultCategory(\'' + c.id + '\')">' +
        '<span class="ico">' + (active ? "✓" : "○") + '</span>' +
        '<span class="ar" style="font-family:Amiri,serif;font-size:14px;">' + U.esc(c.name) + '</span>' +
        '<span class="meta">' + U.esc(c.label) + '</span></button>';
    }).join("");
  },
  updateLessonPill() {
    const cur = Students.current();
    const activeId = cur?.defaultCategoryId || State.defaultCategoryId || State.settings.categories[0]?.id;
    const cat = State.settings.categories.find(c => c.id === activeId);
    const el = document.getElementById("lessonPillAr");
    if (el) el.textContent = cat ? cat.name : "—";
  },
  updateStudentPill() {
    const s = Students.current();
    const el = document.getElementById("studentPillText");
    if (el) el.textContent = s ? s.name : "Student";
  }
};
document.addEventListener("click", e => {
  if (!e.target.closest(".menu") && !e.target.closest(".pill-btn") && !e.target.closest(".dock-btn")) {
    Menus.closeAll();
  }
});

/* ===== Students ===== */
const Students = {
  async load() {
    State.students = await DB.all("students");
    State.assignments = await DB.all("assignments");
    const saved = localStorage.getItem("alh_student");
    if (saved && State.students.some(s => s.id === saved)) State.currentStudentId = saved;
    else if (State.students.length) State.currentStudentId = State.students[0].id;
    this.renderList();
    this.updateBadge();
    Menus.updateStudentPill();
    Menus.updateLessonPill();
  },
  current() { return State.students.find(s => s.id === State.currentStudentId); },
  assignedMushafs(id) { return State.assignments.filter(a => a.studentId === id).map(a => a.mushafId); },
  renderList() {
    const box = document.getElementById("studentList");
    if (!box) return;
    if (!State.students.length) {
      box.innerHTML = '<div style="padding:12px;color:var(--text-3);font-size:12px;">No students yet.</div>';
      return;
    }
    box.innerHTML = State.students.map(s => {
      const active = s.id === State.currentStudentId;
      return '<div class="student-card ' + (active ? "active" : "") + '" onclick="Students.select(\'' + s.id + '\')">' +
        (s.photoData ? '<img class="student-avatar" alt="" src="' + s.photoData + '" style="object-fit:cover;">' : '<div class="student-avatar">' + U.esc((s.name||"?")[0].toUpperCase()) + '</div>') +
        '<div class="student-info"><b>' + U.esc(s.name) + '</b>' +
        '<small>Roll ' + U.esc(s.roll||"-") + ' · ' + U.esc(CONFIG[s.mushafId]?.shortName || "-") + '</small></div>' +
        '<div class="student-actions">' +
        '<button class="btn btn-ghost" style="padding:5px 8px;font-size:11px;" onclick="event.stopPropagation();Students.edit(\'' + s.id + '\')">✎</button>' +
        '<button class="btn btn-danger" style="padding:5px 8px;font-size:11px;" onclick="event.stopPropagation();Students.remove(\'' + s.id + '\')">🗑</button>' +
        '</div></div>';
    }).join("");
  },
  updateBadge() {
    const c = this.current();
    const d = document.getElementById("drawerStudent");
    if (d) d.innerHTML = c
      ? '<b style="color:var(--gold-400);">' + U.esc(c.name) + '</b><br>Roll: ' + U.esc(c.roll||"-") + '<br>Mushaf: ' + U.esc(CONFIG[c.mushafId]?.shortName || "-")
      : "No student selected";
  },
  openAdd() {
    document.getElementById("studentModalTitle").textContent = "Add Student";
    delete document.getElementById("studentModal").dataset.editId;
    document.getElementById("stuRoll").value = "";
    document.getElementById("stuName").value = "";
    document.getElementById("stuClass").value = "";
    document.getElementById("stuMushaf").value = State.settings.reader.defaultMushaf || "madani";
    document.getElementById("stuMushaf2").value = "";
    document.getElementById("stuNotes").value = "";
    document.getElementById("stuPhotoFile").value = "";
    this._photoData = null;
    this.previewPhoto("");
    document.getElementById("studentModal").classList.add("open");
  },
  edit(id) {
    const s = State.students.find(x => x.id === id);
    if (!s) return;
    document.getElementById("studentModalTitle").textContent = "Edit Student";
    document.getElementById("studentModal").dataset.editId = id;
    document.getElementById("stuRoll").value = s.roll || "";
    document.getElementById("stuName").value = s.name || "";
    document.getElementById("stuClass").value = s.className || "";
    document.getElementById("stuMushaf").value = s.mushafId || "madani";
    const assigned = this.assignedMushafs(id);
    const second = assigned.find(m => m !== (s.mushafId || "madani"));
    document.getElementById("stuMushaf2").value = second || "";
    document.getElementById("stuNotes").value = s.notes || "";
    document.getElementById("stuPhotoFile").value = "";
    this._photoData = null;
    this.previewPhoto(s.photoData || "");
    document.getElementById("studentModal").classList.add("open");
  },
  previewPhoto(data) {
    const img = document.getElementById("stuPhotoPreview");
    if (!img) return;
    img.src = data || "";
    img.style.display = data ? "block" : "none";
  },
  removePhoto() {
    this._photoData = "";
    const input = document.getElementById("stuPhotoFile");
    if (input) input.value = "";
    this.previewPhoto("");
  },
  async readPhoto(file) {
    if (!file) return null;
    if (!file.type || !file.type.startsWith("image/")) throw new Error("Please select an image file.");
    if (file.size > 8 * 1024 * 1024) throw new Error("Photo must be 8 MB or smaller.");
    const dataUrl = await new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(reader.result);
      reader.onerror = () => reject(new Error("Could not read selected photo."));
      reader.readAsDataURL(file);
    });
    return dataUrl;
  },
  async save() {
    const m = document.getElementById("studentModal");
    const editId = m.dataset.editId || null;
    const name = document.getElementById("stuName").value.trim();
    if (!name) { U.toast("Name required"); return; }
    const primary = document.getElementById("stuMushaf").value;
    const second = document.getElementById("stuMushaf2").value;
    const old = editId ? State.students.find(s => s.id === editId) : null;
    const photoInput = document.getElementById("stuPhotoFile");
    let photoData = old?.photoData || "";
    try {
      if (photoInput?.files?.[0]) photoData = await this.readPhoto(photoInput.files[0]);
      else if (this._photoData === "") photoData = "";
    } catch (e) { U.toast(e.message || "Photo could not be saved"); return; }
    const stu = {
      id: editId || U.id("stu"),
      roll: document.getElementById("stuRoll").value.trim(),
      name,
      className: document.getElementById("stuClass").value.trim(),
      notes: document.getElementById("stuNotes").value.trim(),
      photoData,
      mushafId: primary,
      defaultCategoryId: old?.defaultCategoryId || State.settings.categories[0]?.id || null,
      createdAt: old?.createdAt || new Date().toISOString()
    };
    await DB.put("students", stu);
    const oldA = State.assignments.filter(a => a.studentId === stu.id);
    for (const a of oldA) await DB.del("assignments", a.id);
    const arr = [{ id:stu.id + "_" + primary, studentId:stu.id, mushafId:primary, primary:true }];
    if (second && second !== primary) arr.push({ id:stu.id + "_" + second, studentId:stu.id, mushafId:second, primary:false });
    await DB.putMany("assignments", arr);
    await this.load();
    UI.closeModal("studentModal");
    if (!editId) await this.select(stu.id);
    U.toast("Saved");
  },
  async select(id) {
    const s = State.students.find(x => x.id === id);
    if (!s) return;
    State.currentStudentId = id;
    localStorage.setItem("alh_student", id);
    State.currentMushaf = s.mushafId || "madani";
    const ps = await DB.get("page_states", id + "_" + State.currentMushaf);
    State.currentPage = ps?.page || 1;
    State.defaultCategoryId = s.defaultCategoryId || State.settings.categories[0]?.id || null;
    await Marks.load();
    this.renderList();
    this.updateBadge();
    Menus.updateStudentPill();
    Menus.updateLessonPill();
    Reader.sync();
    await Reader.render();
    Settings.closeSheet();
    U.toast(s.name + " selected");
  },
  async remove(id) {
    const s = State.students.find(x => x.id === id);
    if (!s) return;
    if (!confirm("Delete " + s.name + "?")) return;
    for (const store of ["students","assignments","page_states","lessons","marks","drawings"]) {
      const recs = await DB.all(store);
      for (const r of recs) if (r.studentId === id || (store === "students" && r.id === id)) await DB.del(store, r.id);
    }
    if (State.currentStudentId === id) { State.currentStudentId = null; State.currentMushaf = State.settings.reader.defaultMushaf; State.currentPage = 1; }
    await this.load();
    await Reader.render();
    U.toast("Deleted");
  },
  async setDefaultCategory(catId) {
    const s = this.current();
    if (!s) return;
    s.defaultCategoryId = catId;
    await DB.put("students", s);
    State.defaultCategoryId = catId;
    Menus.updateLessonPill();
    U.toast("Category set");
  }
};

/* ===== Marks ===== */
const Marks = {
  async load() { State.marks = await DB.all("marks"); },
  setTool(t) {
    State.currentTool = t;
    if (t === "pencil") { Pencil.setActive(true); return; }
    else Pencil.setActive(false);
    const btn = document.getElementById("toolBtn");
    const icon = document.getElementById("toolBtnIcon");
    const label = document.getElementById("toolBtnLabel");
    const eraserBtn = document.getElementById("eraserBtn");
    const pencilBtn = document.getElementById("pencilBtn");
    const map = {
      underline:{ icon:"_", label:"Underline" },
      highlight:{ icon:"🖍", label:"Highlight" },
      ghalat:{ icon:"🔴", label:"Ghalat" },
      tajweed:{ icon:"🟡", label:"Tajweed" },
      select:{ icon:"👆", label:"Select" },
      eraser:{ icon:"🧹", label:"Eraser" }
    };
    if (map[t]) {
      if (icon) icon.textContent = map[t].icon;
      if (label) label.textContent = map[t].label;
    }
    btn?.classList.toggle("active", t !== "eraser");
    document.getElementById("selectBtn")?.classList.toggle("active", t === "select");

    eraserBtn?.classList.toggle("danger-on", t === "eraser");
    pencilBtn?.classList.remove("pencil-on");
    Menus.updateToolMenu();
    Menus.closeAll();
  },
  async toggle(wordId, verseKey, page) {
    if (!State.currentStudentId) { U.toast("Select a student first"); return; }
    if (State.currentTool === "eraser") {
      const ex = State.marks.filter(m => m.studentId === State.currentStudentId && m.mushafId === State.currentMushaf && m.wordNumberAll === wordId);
      if (!ex.length) return;
      for (const m of ex) {
        State.undoStack.push({ kind:"restore", rec:{ ...m } });
        await DB.del("marks", m.id);
      }
      await this.load();
      Reader.patchWord(wordId);
      return;
    }
    if (State.currentTool === "select" || State.currentTool === "pencil") return;
    const existing = State.marks.find(m => m.studentId === State.currentStudentId && m.mushafId === State.currentMushaf && m.wordNumberAll === wordId);
    if (existing) {
      if (existing.type === State.currentTool) {
        State.undoStack.push({ kind:"restore", rec:{ ...existing } });
        await DB.del("marks", existing.id);
      } else {
        State.undoStack.push({ kind:"restore", rec:{ ...existing } });
        existing.type = State.currentTool;
        existing.updatedAt = new Date().toISOString();
        await DB.put("marks", existing);
      }
    } else {
      const rec = {
        id: U.id("mark"),
        studentId: State.currentStudentId,
        mushafId: State.currentMushaf,
        page: page || State.currentPage,
        wordNumberAll: wordId,
        verseKey,
        type: State.currentTool,
        lessonId: State.currentLessonId || null,
        createdAt: new Date().toISOString()
      };
      await DB.put("marks", rec);
      State.undoStack.push({ kind:"delete", id:rec.id });
    }
    await this.load();
    Reader.patchWord(wordId);
  },
  async undo() {
    const last = State.undoStack.pop();
    if (!last) { U.toast("Nothing to undo"); return; }
    try {
      let wordId = null;
      if (last.kind === "delete") {
        const m = State.marks.find(x => x.id === last.id);
        wordId = m?.wordNumberAll;
        await DB.del("marks", last.id);
      } else if (last.kind === "restore") {
        wordId = last.rec.wordNumberAll;
        await DB.put("marks", last.rec);
      }
      await this.load();
      if (wordId) Reader.patchWord(wordId);
      U.toast("Undone");
    } catch (e) { U.toast("Undo failed"); }
  },
  async clearPage() {
    if (!State.currentStudentId) return;
    if (!confirm("Clear all marks on this page?")) return;
    const list = State.marks.filter(m => m.studentId === State.currentStudentId && m.mushafId === State.currentMushaf && m.page === State.currentPage);
    for (const m of list) await DB.del("marks", m.id);
    await this.load();
    Reader.patchAll();
    U.toast("Cleared");
  }
};

/* ===== Pencil ===== */
const Pencil = {
  active: false,
  drawing: false,
  erasing: false,
  ctxRight: null,
  ctxLeft: null,
  currentPageRight: null,
  currentPageLeft: null,
  currentStroke: null,
  saveTimer: null,

  init() {
    const setup = (canvasId, side) => {
      const c = document.getElementById(canvasId);
      if (!c) return null;
      const parent = c.parentElement;
      const resize = () => {
        const rect = parent.getBoundingClientRect();
        const dpr = window.devicePixelRatio || 1;
        c.width = Math.round(rect.width * dpr);
        c.height = Math.round(rect.height * dpr);
        c.style.width = rect.width + 'px';
        c.style.height = rect.height + 'px';
        const ctx = c.getContext('2d');
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        return ctx;
      };
      const ctx = resize();
      window.addEventListener('resize', () => { resize(); this.redraw(side); });

      // Pointer events (supports mouse + touch + stylus)
      const getPos = (e) => {
        const r = c.getBoundingClientRect();
        return { x: e.clientX - r.left, y: e.clientY - r.top };
      };
      const start = (e) => {
        if (!this.active) return;
        if (!State.currentStudentId) { U.toast("Select a student"); return; }
        e.preventDefault();
        e.stopPropagation();
        c.setPointerCapture?.(e.pointerId);
        const p = getPos(e);
        this.drawing = true;
        this.currentStroke = {
          side,
          studentId: State.currentStudentId,
          mushafId: State.currentMushaf,
          page: side === 'right' ? this.currentPageRight : this.currentPageLeft,
          erase: this.erasing,
          color: this.erasing ? '#ffffff' : '#2563eb',
          width: this.erasing ? 22 : 3,
          points: [p]
        };
        this.drawSegment(ctx, p, p, this.currentStroke);
      };
      const move = (e) => {
        if (!this.drawing || !this.currentStroke) return;
        if (this.currentStroke.side !== side) return;
        e.preventDefault();
        const p = getPos(e);
        const prev = this.currentStroke.points[this.currentStroke.points.length - 1];
        this.currentStroke.points.push(p);
        this.drawSegment(ctx, prev, p, this.currentStroke);
      };
      const end = async (e) => {
        if (!this.drawing) return;
        e.preventDefault();
        this.drawing = false;
        if (this.currentStroke && this.currentStroke.points.length > 1) {
          // Save stroke
          const rec = {
            id: U.id("drw"),
            ...this.currentStroke,
            points: this.currentStroke.points,
            createdAt: new Date().toISOString()
          };
          State.drawings.push(rec);
          DB.put("drawings", rec).catch(() => {});
        }
        this.currentStroke = null;
        clearTimeout(this.saveTimer);
        this.saveTimer = setTimeout(() => DB.put("settings", { id:"app", value:State.settings }), 500);
      };

      c.addEventListener('pointerdown', start);
      c.addEventListener('pointermove', move);
      c.addEventListener('pointerup', end);
      c.addEventListener('pointercancel', end);
      c.addEventListener('pointerleave', end);
      return ctx;
    };

    this.ctxRight = setup('pencilRight', 'right');
    this.ctxLeft = setup('pencilLeft', 'left');
  },

  setActive(on) {
    this.active = !!on;
    if (!this.active) this.erasing = false;
    const cR = document.getElementById('pencilRight');
    const cL = document.getElementById('pencilLeft');
    if (cR) cR.classList.toggle('active', this.active);
    if (cL) cL.classList.toggle('active', this.active);
    const pBtn = document.getElementById('pencilBtn');
    if (pBtn) pBtn.classList.toggle('pencil-on', this.active);
    if (this.active) { State.currentTool = 'pencil'; Menus.updateToolMenu(); Menus.closeAll(); U.toast('Pencil mode'); }
    else if (State.currentTool === 'pencil') State.currentTool = 'underline';
    this.syncCursor();
  },

  setErase(on) {
    this.erasing = !!on;
    if (this.erasing && !this.active) this.setActive(true);
    this.syncCursor();
    U.toast(this.erasing ? 'Pencil eraser' : 'Pencil draw');
  },

  syncCursor() {
    const cursor = this.erasing ? 'cell' : 'crosshair';
    ['pencilRight','pencilLeft'].forEach(id => {
      const c = document.getElementById(id);
      if (c) c.style.cursor = cursor;
    });
  },

  toggle() { this.setActive(!this.active); },

  drawSegment(ctx, p1, p2, stroke) {
    if (!ctx) return;
    ctx.save();
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.strokeStyle = stroke.erase ? 'rgba(255,255,255,1)' : stroke.color;
    ctx.lineWidth = stroke.width;
    ctx.globalAlpha = stroke.erase ? 1 : 0.85;
    if (stroke.erase) {
      ctx.globalCompositeOperation = 'destination-out';
    } else {
      ctx.globalCompositeOperation = 'source-over';
    }
    ctx.beginPath();
    ctx.moveTo(p1.x, p1.y);
    ctx.lineTo(p2.x, p2.y);
    ctx.stroke();
    ctx.restore();
  },

  async loadPage(pageNum, side) {
    if (side === 'right') this.currentPageRight = pageNum;
    else this.currentPageLeft = pageNum;
    await this.redraw(side);
  },

  async redraw(side) {
    const ctx = side === 'right' ? this.ctxRight : this.ctxLeft;
    const canvas = document.getElementById(side === 'right' ? 'pencilRight' : 'pencilLeft');
    if (!ctx || !canvas) return;
    const pageNum = side === 'right' ? this.currentPageRight : this.currentPageLeft;
    const dpr = window.devicePixelRatio || 1;
    // clear
    ctx.save();
    ctx.setTransform(1,0,0,1,0,0);
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    ctx.restore();
    if (!State.currentStudentId || !pageNum) return;
    const strokes = State.drawings.filter(d =>
      d.studentId === State.currentStudentId &&
      d.mushafId === State.currentMushaf &&
      d.page === pageNum &&
      d.side === side
    );
    for (const s of strokes) {
      const pts = s.points || [];
      for (let i = 1; i < pts.length; i++) {
        this.drawSegment(ctx, pts[i-1], pts[i], s);
      }
    }
  },

  async loadAll() {
    State.drawings = await DB.all("drawings");
  },

  async loadPageFromDB(studentId, mushaf, page) {
    const list = await DB.drawingsByPage(studentId, mushaf, page);
    return list;
  },

  async clearPage() {
    if (!State.currentStudentId) return;
    if (!confirm("Clear pencil drawings on this page?")) return;
    const list = State.drawings.filter(d =>
      d.studentId === State.currentStudentId &&
      d.mushafId === State.currentMushaf &&
      (d.page === State.currentPage || d.page === State.currentPage + 1)
    );
    for (const d of list) await DB.del("drawings", d.id);
    State.drawings = State.drawings.filter(d => !list.includes(d));
    await this.redraw('right');
    await this.redraw('left');
    U.toast("Pencil cleared");
  }
};

/* ===== Lesson ===== */
const Lesson = {
  async load() { State.lessons = await DB.all("lessons"); },
  active() {
    const studentId = State.currentStudentId;
    if (!studentId) return null;
    const current = State.currentLessonId
      ? State.lessons.find(l => l.id === State.currentLessonId && l.studentId === studentId && !l.endedAt)
      : null;
    if (current) return current;
    return State.lessons
      .filter(l => l.studentId === studentId && !l.endedAt)
      .sort((a,b) => String(b.startedAt || b.createdAt || "").localeCompare(String(a.startedAt || a.createdAt || "")))[0] || null;
  },
  async startAt(boundary) {
    const student = Students.current();
    if (!student || !boundary?.surah || !boundary?.ayah || !boundary?.page) {
      U.toast("Select a student and a valid lesson start location.");
      return false;
    }
    const active = this.active();
    const now = new Date().toISOString();
    const categoryId = active?.categoryId || State.defaultCategoryId || State.settings.categories[0]?.id || "";
    const category = State.settings.categories.find(c => c.id === categoryId);
    const lesson = {
      ...(active || {}),
      id: active?.id || U.id("lesson"),
      studentId: student.id,
      mushafId: active?.mushafId || State.currentMushaf,
      categoryId,
      categoryName: active?.categoryName || category?.name || categoryId,
      categoryLabel: active?.categoryLabel || category?.label || "",
      lessonDate: active?.lessonDate || State.selectedLessonDate || U.today(),
      startedDate: active?.startedDate || State.selectedLessonDate || U.today(),
      fromSurah: boundary.surah,
      fromAyah: Number(boundary.ayah) || null,
      fromPage: Number(boundary.page) || null,
      toSurah: active?.toSurah || "",
      toAyah: active?.toAyah || null,
      toPage: active?.toPage || null,
      startedAt: active?.startedAt || now,
      endedAt: null,
      createdAt: active?.createdAt || now
    };
    await DB.put("lessons", lesson);
    State.currentLessonId = lesson.id;
    State.lastBoundary = null;
    await this.load();
    if (student.defaultCategoryId !== categoryId) {
      student.defaultCategoryId = categoryId;
      await DB.put("students", student);
      State.defaultCategoryId = categoryId;
      Menus.updateLessonPill();
    }
    return true;
  },
  fillCategories(sel) {
    if (!sel) return;
    sel.innerHTML = State.settings.categories.map(c => '<option value="' + c.id + '">' + U.esc(c.name) + ' — ' + U.esc(c.label) + '</option>').join("");
  },
  fillMushafs(sel) {
    if (!sel) return;
    const s = Students.current();
    const assigned = s ? Students.assignedMushafs(s.id) : [];
    sel.innerHTML = assigned.map(m => '<option value="' + m + '">' + U.esc(CONFIG[m]?.name || m) + '</option>').join("");
  },
  async saveStart() {
    const s = Students.current();
    if (!s) return;
    const catId = document.getElementById("lesStartCategory").value;
    const cat = State.settings.categories.find(c => c.id === catId);
    const lesson = {
      id: U.id("lesson"),
      studentId: s.id,
      mushafId: State.currentMushaf,
      categoryId: catId,
      categoryName: cat?.name || catId,
      categoryLabel: cat?.label || "",
      lessonDate: State.selectedLessonDate || U.today(),
      startedDate: State.selectedLessonDate || U.today(),
      fromSurah: document.getElementById("lesStartSurah").value.trim(),
      fromAyah: Number(document.getElementById("lesStartAyah").value) || null,
      fromPage: Number(document.getElementById("lesStartPage").value) || null,
      toSurah: "", toAyah: null, toPage: null,
      startedAt: new Date().toISOString(),
      endedAt: null,
      createdAt: new Date().toISOString()
    };
    await DB.put("lessons", lesson);
    State.currentLessonId = lesson.id;
    await this.load();
    if (s.defaultCategoryId !== catId) { s.defaultCategoryId = catId; await DB.put("students", s); State.defaultCategoryId = catId; Menus.updateLessonPill(); }
    UI.closeModal("lessonStartModal");
    U.toast("Lesson started");
  },
  endDialog() {
    const s = Students.current();
    if (!s) { U.toast("Select a student first"); return; }
    this.fillCategories(document.getElementById("lesCategory"));
    this.fillMushafs(document.getElementById("lesMushaf"));
    document.getElementById("lesCategory").value = State.defaultCategoryId || State.settings.categories[0].id;
    document.getElementById("lesMushaf").value = State.currentMushaf;
    const active = this.active();
    if (active) State.currentLessonId = active.id;
    const b = State.lastBoundary;
    // Preserve the explicitly selected lesson start; last tapped ayah is the end boundary.
    document.getElementById("lesFromSurah").value = active?.fromSurah || "";
    document.getElementById("lesFromAyah").value = active?.fromAyah || "";
    document.getElementById("lesFromPage").value = active?.fromPage || State.currentPage;
    document.getElementById("lesToSurah").value = b?.surah || "";
    document.getElementById("lesToAyah").value = b?.ayah || "";
    document.getElementById("lesToPage").value = b?.page || State.currentPage;
    document.getElementById("lessonModal").classList.add("open");
  },
  async saveEnd() {
    const s = Students.current();
    if (!s) return;
    const catId = document.getElementById("lesCategory").value;
    const cat = State.settings.categories.find(c => c.id === catId);
    const active = this.active();
    const lesson = {
      id: State.currentLessonId || U.id("lesson"),
      studentId: s.id,
      mushafId: document.getElementById("lesMushaf").value,
      categoryId: catId,
      categoryName: cat?.name || catId,
      categoryLabel: cat?.label || "",
      lessonDate: active?.lessonDate || active?.startedDate || State.selectedLessonDate || U.today(),
      startedDate: active?.startedDate || active?.lessonDate || State.selectedLessonDate || U.today(),
      endedDate: State.selectedLessonDate || U.today(),
      fromSurah: document.getElementById("lesFromSurah").value.trim() || active?.fromSurah || "",
      fromAyah: Number(document.getElementById("lesFromAyah").value) || active?.fromAyah || null,
      fromPage: Number(document.getElementById("lesFromPage").value) || active?.fromPage || null,
      toSurah: document.getElementById("lesToSurah").value.trim() || State.lastBoundary?.surah || "",
      toAyah: Number(document.getElementById("lesToAyah").value) || State.lastBoundary?.ayah || null,
      toPage: Number(document.getElementById("lesToPage").value) || State.lastBoundary?.page || null,
      startedAt: active?.startedAt || null,
      endedAt: new Date().toISOString(),
      createdAt: active?.createdAt || new Date().toISOString()
    };
    await DB.put("lessons", lesson);
    State.currentLessonId = null;
    State.lastBoundary = null;
    await this.load();
    if (s.defaultCategoryId !== catId) { s.defaultCategoryId = catId; await DB.put("students", s); State.defaultCategoryId = catId; Menus.updateLessonPill(); }
    UI.closeModal("lessonModal");
    U.toast("Lesson saved");
  }
};

const Lessons = {
  async open() {
    await Lesson.load();
    const s = Students.current();
    document.getElementById("historyTitle").textContent = s ? s.name + " — Lesson History" : "Lesson History";
    const rows = State.lessons.filter(l => l.studentId === State.currentStudentId).sort((a,b) => (b.lessonDate||"").localeCompare(a.lessonDate||""));
    document.getElementById("historyBody").innerHTML = rows.length
      ? '<table style="width:100%;border-collapse:collapse;font-size:12px;">' +
        '<thead><tr style="background:var(--surface-2);">' +
        '<th style="padding:10px;text-align:left;border-bottom:1px solid var(--border-1);">Date</th>' +
        '<th style="padding:10px;text-align:left;border-bottom:1px solid var(--border-1);">Lesson</th>' +
        '<th style="padding:10px;text-align:left;border-bottom:1px solid var(--border-1);">From</th>' +
        '<th style="padding:10px;text-align:left;border-bottom:1px solid var(--border-1);">To</th>' +
        '</tr></thead><tbody>' +
        rows.map(l => '<tr style="border-bottom:1px solid var(--border-1);">' +
          '<td style="padding:10px;">' + U.date(l.lessonDate) + '</td>' +
          '<td style="padding:10px;"><b style="font-family:Amiri,serif;direction:rtl;display:inline-block;">' + U.esc(l.categoryName) + '</b><br><small style="color:var(--text-3);">' + U.esc(l.categoryLabel) + '</small></td>' +
          '<td style="padding:10px;">' + U.esc(l.fromSurah || "-") + ' ' + (l.fromAyah ? "Ayah " + l.fromAyah : "") + '<br><small>Page ' + (l.fromPage || "-") + '</small></td>' +
          '<td style="padding:10px;">' + U.esc(l.toSurah || "-") + ' ' + (l.toAyah ? "Ayah " + l.toAyah : "") + '<br><small>Page ' + (l.toPage || "-") + '</small></td>' +
          '</tr>').join("") +
        '</tbody></table>'
      : '<div style="padding:22px;text-align:center;color:var(--text-3);">No lessons yet.</div>';
    document.getElementById("historyModal").classList.add("open");
  }
};

/* ===== Audio ===== */
const AudioPlayer = {
  el: null,
  native() { return window.Capacitor?.Plugins?.OfflineAudio || null; },
  async chooseOfflineFolder() {
    await PersistentData.chooseFolder();
    await this.refreshOfflineStatus();
  },
  async refreshOfflineStatus() {
    const plugin = this.native();
    const status = document.getElementById("offlineAudioStatus");
    if (!plugin) { if (status) status.textContent = "Offline playback is available in the Android APK."; return; }
    try {
      const storage = PersistentData.plugin();
      const root = storage ? await storage.getStatus() : null;
      if (root?.configured && root.audioUri) await plugin.setFolder({ uri:root.audioUri });
      const result = await plugin.getStatus();
      if (status) status.textContent = result?.configured
        ? "HifzTrack/Audio is ready. Copy MP3 files directly into this folder."
        : "Set up the HifzTrack storage folder in Data settings first.";
    } catch (e) { if (status) status.textContent = "Offline audio status unavailable."; }
  },
  async play(verseKey, force = false) {
    if (!force && !State.settings.audio?.enabled) return false;
    const [surah, ayah] = String(verseKey).split(":").map(Number);
    if (!surah || !ayah) return false;
    const plugin = this.native();
    if (!plugin) { U.toast("Offline audio playback is available in the Android APK."); return false; }
    try {
      const status = await plugin.getStatus();
      if (!status?.configured) {
        U.toast("ആദ്യം Settings → Data വഴി HifzTrack ഫോൾഡർ സജ്ജീകരിക്കുക.");
        return false;
      }
      const result = await plugin.playAyah({ surah, ayah, reciter:State.settings.audio?.reciter || "Alafasy_128kbps" });
      if (result?.played) return true;
      if (result?.reason === "not_found") U.toast("ഈ ആയത്തിന്റെ MP3 HifzTrack/Audio-ൽ ലഭ്യമല്ല.");
      else if (result?.reason === "timing_not_found") U.toast("ഈ ആയത്തിന് ആവശ്യമായ timing ഡാറ്റ ലഭ്യമല്ല.");
      else if (result?.reason === "timing_not_supported") U.toast("ഈ reciter-ന്റെ സൂറത്ത് MP3-യ്ക്ക് timing ലഭ്യമല്ല; per-ayah MP3 ഉപയോഗിക്കുക.");
      else if (result?.reason === "no_folder") U.toast("ആദ്യം Settings → Data വഴി HifzTrack ഫോൾഡർ സജ്ജീകരിക്കുക.");
      else U.toast("Audio playback failed: " + (result?.reason || "unknown error"));
      return false;
    } catch (e) {
      console.warn("Native offline audio unavailable", e);
      U.toast("ഓഡിയോ പ്ലേ ചെയ്യാനായില്ല. Audio ഫോൾഡറിന്റെ അനുമതിയും MP3 ഫയലും പരിശോധിക്കുക.");
      return false;
    }
  },
  async toggle() {
    const next = !State.settings.audio.enabled;
    State.settings.audio.enabled = next;
    this.syncUI();
    try {
      await Settings.save();
      if (!next) {
        const plugin = this.native();
        if (plugin) await plugin.stop();
      }
      U.toast("Audio " + (next ? "ON — ആയത്തിൽ സ്പർശിക്കുമ്പോൾ പ്ലേ ചെയ്യും" : "OFF"));
    } catch (e) {
      State.settings.audio.enabled = !next;
      this.syncUI();
      U.toast("Audio setting save ചെയ്യാനായില്ല.");
    }
  },
  syncUI() {
    const enabled = !!State.settings.audio?.enabled;
    const btn = document.getElementById("audioBtn");
    if (btn) {
      btn.textContent = enabled ? "🔊" : "🔇";
      btn.classList.toggle("audio-on", enabled);
      btn.setAttribute("aria-pressed", enabled ? "true" : "false");
      btn.title = enabled ? "Audio ON — tap an ayah to play" : "Audio OFF";
    }
  }
};

/* ===== Ayah Action ===== */
const AyahAction = {
  current: null,
  open(e, el, verseKey) {
    e.stopPropagation();
    const [s,a] = verseKey.split(":").map(Number);
    this.current = { verseKey, surah:s, ayah:a, page:State.currentPage, el };
    State.currentAyah = verseKey;
    const m = document.getElementById("ayahMenu");
    Menus.closeAll();
    m.classList.add("open");
    Menus.positionAt(m, el, "left");
  },
  close() { document.getElementById("ayahMenu").classList.remove("open"); },
  play() { if (this.current) AudioPlayer.play(this.current.verseKey, true); this.close(); },
  async startFrom() {
    if (!this.current) return;
    const c = this.current;
    const boundary = { surah:SURAH_NAMES[c.surah], ayah:c.ayah, page:c.page };
    const saved = await Lesson.startAt(boundary);
    if (!saved) return;
    document.querySelectorAll(".ayah-mark").forEach(el => el.classList.remove("lesson-start"));
    Reader.applyLessonBoundariesToSheet("Right");
    Reader.applyLessonBoundariesToSheet("Left");
    U.toast("Lesson start saved: " + boundary.surah + " · " + boundary.ayah);
    this.close();
  },
  endAt() {
    if (!this.current) return;
    const c = this.current;
    if (!Lesson.active()) {
      U.toast("ആദ്യം ‘Start lesson here’ തിരഞ്ഞെടുക്കുക.");
      this.close();
      return;
    }
    State.lastBoundary = { surah:SURAH_NAMES[c.surah], ayah:c.ayah, page:c.page };
    document.querySelectorAll(".ayah-mark").forEach(el => el.classList.remove("lesson-end"));
    Reader.applyLessonBoundariesToSheet("Right");
    Reader.applyLessonBoundariesToSheet("Left");
    U.toast("End: " + SURAH_NAMES[c.surah] + " · " + c.ayah);
    this.close();
    setTimeout(() => Lesson.endDialog(), 250);
  }
};

/* ===== Reader (with patch optimization) ===== */
const Reader = {
  isSpread() { return window.innerWidth > 1000 && window.innerWidth > window.innerHeight; },
  async changeMushaf(id) {
    const s = Students.current();
    if (s) {
      const assigned = Students.assignedMushafs(s.id);
      if (!assigned.includes(id)) { U.toast("Not assigned to this student"); return; }
    }
    State.currentMushaf = id;
    const ps = s ? await DB.get("page_states", s.id + "_" + id) : null;
    State.currentPage = ps?.page || 1;
    await this.saveState();
    this.sync();
    await this.render();
  },
  async go(v, turnDirection = null) {
    let p = Number(v);
    if (!Number.isFinite(p)) p = 1;
    const max = CONFIG[State.currentMushaf].pages;
    p = Math.max(1, Math.min(max, Math.floor(p)));
    State.currentPage = p;
    this.pendingTurnDirection = turnDirection;
    await this.saveState();
    this.sync();
    await this.render();
  },
  prev() { if (State.currentPage > 1) this.go(State.currentPage - 1, "prev"); },
  next() { if (State.currentPage < CONFIG[State.currentMushaf].pages) this.go(State.currentPage + 1, "next"); },
  zoom(delta) {
    const current = Number(document.getElementById("stage").dataset.zoom || 1);
    const next = Math.max(0.75, Math.min(1.8, Math.round((current + delta) * 100) / 100));
    this.setZoom(next);
  },
  resetZoom() { this.setZoom(1); },
  setZoom(value) {
    const stage = document.getElementById("stage");
    const nav = document.querySelector(".zoom-reset");
    stage.dataset.zoom = String(value);
    stage.style.setProperty("--reader-zoom", String(value));
    if (nav) nav.textContent = Math.round(value * 100) + "%";
    const slider = document.getElementById("readerZoomScale");
    const label = document.getElementById("readerZoomScaleValue");
    if (slider) slider.value = String(value);
    if (label) label.textContent = Math.round(value * 100) + "%";
  },
  jump() {
    const max = CONFIG[State.currentMushaf].pages;
    const v = prompt("Page (1 - " + max + ")", State.currentPage);
    if (v !== null) this.go(v);
  },
  async saveState() {
    if (!State.currentStudentId) return;
    await DB.put("page_states", { id:State.currentStudentId + "_" + State.currentMushaf, studentId:State.currentStudentId, mushafId:State.currentMushaf, page:State.currentPage, updatedAt:new Date().toISOString() });
  },
  sync() {
    const el = document.getElementById("pageIndicator");
    if (el) el.textContent = String(State.currentPage);
    this.syncNavSelectors();
  },
  _navIndex: null,
  async buildNavIndex() {
    if (this._navIndex) return this._navIndex;
    const [words, lines] = await Promise.all([DB.all("words"), DB.all("page_lines")]);
    const firstWord = new Map();
    for (const w of words) {
      const key = w.surah + ":" + w.ayah;
      if (!firstWord.has(key) || w.id < firstWord.get(key)) firstWord.set(key, w.id);
    }
    const pageRanges = { madani:[], indopak:[] };
    for (const line of lines) if (line.start && line.end) pageRanges[line.mushaf]?.push({page:line.page,start:line.start,end:line.end});
    for (const mushaf of Object.keys(pageRanges)) pageRanges[mushaf].sort((a,b)=>a.page-b.page || a.start-b.start);
    const findPage = (mushaf, wordId) => {
      if (!wordId) return 1;
      const hit = pageRanges[mushaf].find(x => wordId >= x.start && wordId <= x.end);
      return hit?.page || 1;
    };
    this._navIndex = { firstWord, findPage };
    return this._navIndex;
  },
  async goSurah(value) {
    const n = Number(value);
    if (!n) return;
    const idx = await this.buildNavIndex();
    await this.go(idx.findPage(State.currentMushaf, idx.firstWord.get(n + ":1")));
  },
  async goJuz(value) {
    const n = Number(value);
    if (!n) return;
    const starts = [[1,1],[2,142],[2,253],[3,93],[4,24],[4,148],[5,82],[6,111],[7,88],[8,41],[9,93],[11,6],[12,53],[15,1],[17,1],[18,75],[21,1],[23,1],[25,21],[27,56],[29,46],[33,31],[36,28],[39,32],[41,47],[46,1],[51,31],[58,1],[67,1],[78,1]];
    const [surah,ayah] = starts[n-1] || [1,1];
    const idx = await this.buildNavIndex();
    await this.go(idx.findPage(State.currentMushaf, idx.firstWord.get(surah + ":" + ayah)));
  },
  syncNavSelectors() {
    const surah = document.getElementById("surahJump");
    const juz = document.getElementById("juzJump");
    if (surah && !surah.dataset.ready) {
      surah.innerHTML = '<option value="">سورة</option>' + SURAH_NAMES.slice(1).map((name,i)=>'<option value="' + (i+1) + '">' + U.ar(i+1) + ' · ' + name + '</option>').join("");
      surah.dataset.ready = "1";
    }
    if (juz && !juz.dataset.ready) {
      const juzNames = ["الم","سيقول السفهاء","تلك الرسل","لن تنالوا البر","والمحصنات","لا يحب الله","وإذا سمعوا","ولو أننا","قال الملأ","واعلموا","يعتذرون","وما من دابة","وما أبرئ","ربما","سبحان الذي","قال ألم","اقترب للناس","قد أفلح","وقال الذين","أمن خلق","اتل ما أوحي","ومن يقنت","وما لي","فمن أظلم","إليه يرد","حم","قال فما خطبكم","قد سمع الله","تبارك الذي","عمّ"];
      juz.innerHTML = '<option value="">جزء</option>' + juzNames.map((name,i)=>'<option value="' + (i+1) + '">' + U.ar(i+1) + ' · ' + name + '</option>').join("");
      juz.dataset.ready = "1";
    }
    if (surah) surah.value = "";
    if (juz) juz.value = "";
  },
  async renderWords(words, fontName, isIndo, isQcf, pageNum) {
    let html = "";
    for (const w of words) {
      if (!w) continue;
      const text = isIndo ? (w.dk_indopak || w.indopak || w.uthmani || "") : (isQcf ? (w.qpc_v1 || w.uthmani) : w.uthmani);
      if (!text) continue;
      const isJ = U.isJalalah(w.uthmani || w.indopak || "");
      const verseKey = w.surah + ":" + w.ayah;
      let cls = "word ayah-mark";
      if (isJ) cls += " jalalah";
      if (w.isAyahMarker) cls += " ayah-number-marker";
      const style = isQcf ? "font-family:'" + fontName + "','Amiri',serif;" : "";
      html += '<span class="' + cls + '" style="' + style + '" ' +
        'data-word="' + w.id + '" data-verse="' + verseKey + '" data-ayah-marker="' + (w.isAyahMarker ? "1" : "0") + '" data-page="' + pageNum + '" ' +
        'onclick="Reader.wordClick(event, this)">' + U.esc(text) + '</span>';
    }
    return html;
  },
  async renderSheet(pageNum, side) {
    const box = document.getElementById("lines" + side);
    if (!box) return;
    const isIndo = State.currentMushaf === "indopak";
    const fontName = await Fonts.page(pageNum, isIndo);
    const isQcf = !isIndo && fontName.startsWith("QCF_P");
    const lines = await DB.layoutLines(State.currentMushaf, pageNum);
    const map = new Map(lines.map(l => [l.line, l]));
    let detectedSurah = null;
    const frag = document.createDocumentFragment();

    for (let n = 1; n <= 15; n++) {
      const row = document.createElement("div");
      row.className = "qline";
      const l = map.get(n);
      if (!l) { row.innerHTML = "&nbsp;"; }
      else if (l.type === "surah_name") {
        const sn = l.start || 1;
        detectedSurah = sn;
        row.classList.add("centered");
        const ayahCount = surahAyahCount(sn);
        row.innerHTML =
          '<div class="surah-head">' +
          '<span class="meta">ترتيبها ' + U.ar(sn) + '</span>' +
          '<span class="sep">·</span>' +
          '<span class="title">سُورَةُ ' + (SURAH_NAMES[sn] || "") + '</span>' +
          '<span class="sep">·</span>' +
          '<span class="meta">' + U.ar(ayahCount) + ' آية</span>' +
          '</div>';
      } else if (l.type === "basmallah") {
        row.classList.add("centered");
        row.innerHTML = '<div class="bismillah">بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ</div>';
      } else {
        if (l.is_centered) row.classList.add("centered");
        if (l.start && l.end) {
          const words = await DB.wordsRange(l.start, l.end);
          if (!l.is_centered && words.length <= 5) row.classList.add("centered");
          for (const w of words) if (!detectedSurah && w.surah) detectedSurah = w.surah;
          row.innerHTML = await this.renderWords(words, fontName, isIndo, isQcf, pageNum);
        } else {
          row.innerHTML = "&nbsp;";
        }
      }
      frag.appendChild(row);
    }
    box.innerHTML = "";
    box.appendChild(frag);

    // Apply word marks and the persisted lesson boundaries after every page render.
    this.applyMarksToSheet(side);
    this.applyLessonBoundariesToSheet(side);

    const pre = side.toLowerCase();
    const sLbl = document.getElementById(pre + "SurahLbl");
    if (sLbl) sLbl.textContent = detectedSurah ? "سورة " + (SURAH_NAMES[detectedSurah] || "") : "سورة --";
    const pEl = document.getElementById(pre + "PageNum");
    if (pEl) pEl.textContent = U.ar(pageNum);
    const tEl = document.getElementById(pre + "Tag");
    if (tEl) tEl.textContent = CONFIG[State.currentMushaf].shortName;

    // Pencil: load drawings for this page
    await Pencil.loadPage(pageNum, side);
  },

  applyMarksToSheet(side) {
    const box = document.getElementById("lines" + side);
    if (!box) return;
    const words = box.querySelectorAll('.word');
    const markMap = new Map();
    for (const m of State.marks) {
      if (m.studentId === State.currentStudentId && m.mushafId === State.currentMushaf) {
        markMap.set(String(m.wordNumberAll), m.type);
      }
    }
    words.forEach(el => {
      const wid = el.dataset.word;
      const type = markMap.get(wid);
      el.classList.remove('mark-underline','mark-ghalat','mark-tajweed');
      el.style.background = '';
      el.style.boxShadow = '';
      if (type === 'underline') el.classList.add('mark-underline');
      else if (type === 'ghalat') el.classList.add('mark-ghalat');
      else if (type === 'tajweed') el.classList.add('mark-tajweed');
      else if (type === 'highlight') el.style.background = 'rgba(244,196,48,0.5)';
    });
  },

  applyLessonBoundariesToSheet(side) {
    const box = document.getElementById("lines" + side);
    if (!box) return;
    box.querySelectorAll(".lesson-start-edge, .lesson-end-edge").forEach(el =>
      el.classList.remove("lesson-start-edge", "lesson-end-edge")
    );
    const shouldShow = lesson => {
      if (!lesson) return false;
      const newLesson = lesson.categoryId === "sabaq" || lesson.categoryName === "سبق";
      return newLesson || State.settings.lesson?.showBracketsForOtherCategories === true;
    };
    const markAyah = (surahName, ayah, edgeClass) => {
      const surahNumber = SURAH_NAMES.indexOf(String(surahName || ""));
      const ayahNumber = Number(ayah);
      if (surahNumber < 1 || ayahNumber < 1) return;
      const key = surahNumber + ":" + ayahNumber;
      const words = Array.from(box.querySelectorAll('.word[data-verse="' + key + '"]'));
      if (!words.length) return;
      (edgeClass === "lesson-start-edge" ? words[0] : words[words.length - 1]).classList.add(edgeClass);
    };
    const active = Lesson.active();
    if (active && active.studentId === State.currentStudentId && active.mushafId === State.currentMushaf && shouldShow(active)) {
      markAyah(active.fromSurah, active.fromAyah, "lesson-start-edge");
      if (active.toSurah && active.toAyah) markAyah(active.toSurah, active.toAyah, "lesson-end-edge");
    } else {
      const completed = State.lessons
        .filter(l => l.studentId === State.currentStudentId && l.mushafId === State.currentMushaf && (l.lessonDate || l.endedDate) === State.selectedLessonDate && l.endedAt && shouldShow(l))
        .sort((a, b) => String(b.endedAt).localeCompare(String(a.endedAt)))[0];
      if (completed) {
        markAyah(completed.fromSurah, completed.fromAyah, "lesson-start-edge");
        markAyah(completed.toSurah, completed.toAyah, "lesson-end-edge");
      }
    }
    if (State.lastBoundary && shouldShow(active)) markAyah(State.lastBoundary.surah, State.lastBoundary.ayah, "lesson-end-edge");
  },

  patchWord(wordId) {
    const sheets = ['Right','Left'];
    for (const side of sheets) {
      const el = document.querySelector('#lines' + side + ' .word[data-word="' + wordId + '"]');
      if (el) {
        const m = State.marks.find(x => x.studentId === State.currentStudentId && x.mushafId === State.currentMushaf && x.wordNumberAll === wordId);
        el.classList.remove('mark-underline','mark-ghalat','mark-tajweed');
        el.style.background = '';
        el.style.boxShadow = '';
        if (m) {
          if (m.type === 'underline') el.classList.add('mark-underline');
          else if (m.type === 'ghalat') el.classList.add('mark-ghalat');
          else if (m.type === 'tajweed') el.classList.add('mark-tajweed');
          else if (m.type === 'highlight') el.style.background = 'rgba(244,196,48,0.5)';
        }
      }
    }
  },

  patchAll() {
    this.applyMarksToSheet('Right');
    this.applyMarksToSheet('Left');
  },

  async render() {
    // Render lock to prevent flicker & overlapping renders
    if (State.renderLock) {
      State.renderToken++;
      await U.sleep(30);
    }
    State.renderLock = true;
    const myToken = ++State.renderToken;
    try {
      const spread = this.isSpread();
      const stage = document.getElementById("stage");
      stage.classList.toggle("qudratullah-mode", State.currentMushaf === "indopak");
      stage.classList.toggle("madani-mode", State.currentMushaf === "madani");
      let r = State.currentPage, l = null;
      if (spread) {
        r = State.currentPage % 2 === 1 ? State.currentPage : State.currentPage - 1;
        l = r + 1;
        const ok = l <= CONFIG[State.currentMushaf].pages;
        document.getElementById("sheetLeft").style.display = ok ? "flex" : "none";
      } else {
        document.getElementById("sheetLeft").style.display = "none";
      }
      // Keep the current Mushaf page number only; navigation is handled by the adjacent ‹ and › buttons.
      document.getElementById("pageIndicator").textContent = String(r);

      await this.renderSheet(r, "Right");
      if (myToken !== State.renderToken) return;
      if (spread && l <= CONFIG[State.currentMushaf].pages) {
        await this.renderSheet(l, "Left");
      }
      if (myToken !== State.renderToken) return;
      if (this.pendingTurnDirection) {
        const direction = this.pendingTurnDirection;
        this.pendingTurnDirection = null;
        const spreadEl = document.getElementById("bookSpread");
        if (spreadEl) {
          spreadEl.classList.remove("page-turn-next", "page-turn-prev");
          void spreadEl.offsetWidth;
          spreadEl.classList.add(direction === "next" ? "page-turn-next" : "page-turn-prev");
          clearTimeout(this.turnAnimationTimer);
          this.turnAnimationTimer = setTimeout(() => spreadEl.classList.remove("page-turn-next", "page-turn-prev"), 380);
        }
      }
    } finally {
      if (myToken === State.renderToken) State.renderLock = false;
    }
  },

  async wordClick(e, el) {
    e.stopPropagation();
    if (Pencil.active) return; // don't intercept while drawing
    const wordId = Number(el.dataset.word);
    const verse = el.dataset.verse;
    State.currentAyah = verse;
    const tool = State.currentTool;
    // Audio is an independent master switch: when ON, play the touched ayah
    // without disabling the currently selected underline/highlight/other tool.
    if (State.settings.audio?.enabled) AudioPlayer.play(verse);
    if (tool === "underline" || tool === "ghalat" || tool === "tajweed" || tool === "highlight" || tool === "eraser") {
      await Marks.toggle(wordId, verse, Number(el.dataset.page) || State.currentPage);
      return;
    }
    AyahAction.open(e, el, verse);
  }
};

/* ===== Report ===== */
const Report = {
  open() {
    this.populateStudents();
    // Start the report on the date selected in the Mushaf toolbar; users can still choose week/month/all/custom.
    const selectedDate = State.selectedLessonDate || U.today();
    document.getElementById("repRange").value = "custom";
    document.getElementById("repFrom").value = selectedDate;
    document.getElementById("repTo").value = selectedDate;
    document.getElementById("reportScreen").classList.add("open");
    this.render();
  },
  close() { document.getElementById("reportScreen").classList.remove("open"); },
  populateStudents() {
    const sel = document.getElementById("repStudent");
    sel.innerHTML = '<option value="all">All Students (combined)</option><option value="all-separate">All Students (separate PDFs)</option>' + State.students.map(s => '<option value="' + s.id + '">' + U.esc(s.name) + '</option>').join("");
    if (State.currentStudentId) sel.value = State.currentStudentId;
  },
  range() {
    const t = document.getElementById("repRange").value;
    if (t === "all") return { from:null, to:null };
    if (t === "custom") return { from:document.getElementById("repFrom").value, to:document.getElementById("repTo").value };
    const now = new Date();
    if (t === "month") { const fmt = d => d.getFullYear() + "-" + String(d.getMonth()+1).padStart(2,"0") + "-" + String(d.getDate()).padStart(2,"0"); return { from:fmt(new Date(now.getFullYear(), now.getMonth(), 1)), to:fmt(new Date(now.getFullYear(), now.getMonth()+1, 0)) }; }
    const d = new Date(now);
    const day = d.getDay();
    d.setDate(d.getDate() + (day === 0 ? -6 : 1 - day));
    const fmt = v => v.getFullYear() + "-" + String(v.getMonth()+1).padStart(2,"0") + "-" + String(v.getDate()).padStart(2,"0");
    const from = fmt(d);
    d.setDate(d.getDate() + 6);
    return { from, to:fmt(d) };
  },
  async render() {
    const t = document.getElementById("repRange").value;
    document.getElementById("repFrom").classList.toggle("hidden", t !== "custom");
    document.getElementById("repTo").classList.toggle("hidden", t !== "custom");
    const selId = document.getElementById("repStudent").value;
    const rng = this.range();
    let lessons = State.lessons.slice();
    if (selId !== "all" && selId !== "all-separate") lessons = lessons.filter(l => l.studentId === selId);
    lessons = lessons.filter(l => {
      const startDate = l.startedDate || l.lessonDate || (l.startedAt || "").slice(0,10);
      const endDate = l.endedDate || (l.endedAt || "").slice(0,10) || startDate;
      return (!rng.from || endDate >= rng.from) && (!rng.to || startDate <= rng.to);
    });
    lessons.sort((a,b) => (a.lessonDate||"").localeCompare(b.lessonDate||""));
    const student = State.students.find(s => s.id === selId);
    const cats = State.settings.categories;
    const grouped = {};
    lessons.forEach(l => {
      const date = l.startedDate || l.lessonDate || (l.startedAt || "").slice(0,10);
      (grouped[date] = grouped[date] || []).push(l);
    });
    const dates = Object.keys(grouped).sort();
    const headerCells = cats.map(c => '<th><div class="ar">' + U.esc(c.name) + '</div><div class="ml">' + U.esc(c.label) + '</div></th>').join("");
    const body = dates.map(date => {
      const cells = cats.map(c => {
        const entries = grouped[date].filter(l => l.categoryId === c.id);
        if (!entries.length) return "<td>—</td>";
        return "<td>" + entries.map(l => {
          const start = (l.fromSurah || "—") + (l.fromAyah ? " · " + l.fromAyah : "");
          const end = l.endedAt ? (l.toSurah || "—") + (l.toAyah ? " · " + l.toAyah : "") : "Not completed";
          return '<div class="entry">' +
            '<div class="entry-surah"><small>From</small> ' + U.esc(start) + '</div>' +
            '<span class="entry-page">Page ' + U.esc(l.fromPage || "—") + '</span>' +
            '<div class="entry-surah" style="margin-top:4px;"><small>To</small> ' + U.esc(end) + '</div>' +
            '<span class="entry-page">Page ' + U.esc(l.endedAt ? (l.toPage || "—") : "—") + '</span>' +
            '</div>';
        }).join("") + "</td>";
      }).join("");
      return "<tr><td>" + U.date(date) + "</td>" + cells + "</tr>";
    }).join("");
    const marks = State.marks.filter(m => (selId === "all" || selId === "all-separate" || m.studentId === selId) && (!rng.from || (m.createdAt || "").slice(0,10) >= rng.from) && (!rng.to || (m.createdAt || "").slice(0,10) <= rng.to));
    const ghalat = marks.filter(m => m.type === "ghalat").length;
    const tajweed = marks.filter(m => m.type === "tajweed").length;
    const pages = new Set(lessons.map(l => l.studentId + "_" + l.mushafId + "_" + (l.toPage || l.fromPage))).size;
    const period = rng.from ? U.date(rng.from) + (rng.to ? " — " + U.date(rng.to) : "") : "All Records";
    const inst = State.settings.institution;
    document.getElementById("reportPaper").innerHTML =
      '<div class="r-header">' +
      '<div class="r-inst">' + U.esc(inst.name) + '</div>' +
      (inst.runBy ? '<div class="r-run">Run by: ' + U.esc(inst.runBy) + '</div>' : "") +
      (inst.department ? '<div class="r-dept">' + U.esc(inst.department) + '</div>' : "") +
      '<div class="r-title">' + U.esc(State.settings.report.title) + '</div></div>' +
      '<div class="r-info">' +
      (student?.photoData ? '<img class="r-student-photo" src="' + student.photoData + '" alt="Student photo">' : "") +
      '<div><b>Roll No:</b> ' + (student ? U.esc(student.roll || "-") : "All") + '</div>' +
      '<div><b>Name:</b> ' + (student ? U.esc(student.name) : "All Students") + '</div>' +
      '<div><b>Class:</b> ' + (student ? U.esc(student.className || "-") : "-") + '</div>' +
      '<div><b>Mushaf:</b> ' + (student ? U.esc(CONFIG[student.mushafId]?.name || "-") : "All") + '</div>' +
      '<div><b>Period:</b> ' + period + '</div>' +
      '<div><b>Generated:</b> ' + U.date(U.today()) + '</div></div>' +
      '<table><thead><tr><th>Date</th>' + headerCells + '</tr></thead><tbody>' +
      (body || '<tr><td colspan="' + (cats.length + 1) + '" style="padding:30px;color:#888;">No records.</td></tr>') +
      '</tbody></table>' +
      '<div class="summary">' +
      '<div class="sum-box"><b>' + lessons.length + '</b><span>Lessons</span></div>' +
      '<div class="sum-box"><b>' + pages + '</b><span>Pages</span></div>' +
      '<div class="sum-box"><b>' + ghalat + '</b><span>Ghalat</span></div>' +
      '<div class="sum-box"><b>' + tajweed + '</b><span>Tajweed</span></div></div>' +
      (State.settings.report.teacherSignature ?
        '<div class="signs">' +
        '<div class="sign">Teacher' + (inst.teacher ? '<br>' + U.esc(inst.teacher) : "") + '</div>' +
        '<div class="sign">' + U.esc(inst.department || "Hifz Department") + '</div></div>' : "");
  },
  async print() {
    const sel = document.getElementById("repStudent");
    const selected = sel.value;
    const nativePdf = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.ReportPrinter;
    if (!nativePdf || typeof nativePdf.savePdf !== "function") {
      U.toast("Native PDF saving is available in the Android APK.");
      return;
    }
    const ids = selected === "all-separate" ? State.students.map(st => st.id) : [selected];
    if (!ids.length) { U.toast("No students are available."); return; }
    const rng = this.range();
    const original = selected;
    const categories = (State.settings.categories || []).map(c => ({ id:c.id, name:c.name || "", label:c.label || "" }));
    const makeReport = (id) => {
      const student = State.students.find(st => st.id === id);
      const lessons = State.lessons.filter(l =>
        (id === "all" || l.studentId === id) &&
        (!rng.from || (l.endedDate || (l.endedAt || "").slice(0,10) || l.lessonDate) >= rng.from) &&
        (!rng.to || (l.startedDate || l.lessonDate) <= rng.to)
      ).slice().sort((a,b) => (a.lessonDate || "").localeCompare(b.lessonDate || ""));
      const marks = State.marks.filter(m => (id === "all" || m.studentId === id) && (!rng.from || (m.createdAt || "").slice(0,10) >= rng.from) && (!rng.to || (m.createdAt || "").slice(0,10) <= rng.to));
      const pages = new Set(lessons.map(l => l.studentId + "_" + l.mushafId + "_" + (l.toPage || l.fromPage))).size;
      return {
        institution: State.settings.institution.name || "",
        runBy: State.settings.institution.runBy || "",
        reportTitle: State.settings.report.title || "Hifz Progress Report",
        studentName: student ? student.name : "All Students",
        roll: student ? (student.roll || "-") : "All",
        className: student ? (student.className || "-") : "-",
        mushaf: student ? (CONFIG[student.mushafId]?.name || "-") : "All",
        period: rng.from ? U.date(rng.from) + (rng.to ? " — " + U.date(rng.to) : "") : "All Records",
        generated: U.date(U.today()),
        categories,
        lessons: lessons.map(l => ({
          date:U.date(l.startedDate || l.lessonDate || ""),
          categoryId:l.categoryId || "",
          categoryName:l.categoryName || (categories.find(c => c.id === l.categoryId)?.label || l.categoryId || ""),
          fromSurah:l.fromSurah || "-",
          fromAyah:l.fromAyah || "",
          toSurah:l.toSurah || l.fromSurah || "-",
          toAyah:l.toAyah || l.fromAyah || "",
          fromPage:l.fromPage || "-",
          toPage:l.toPage || l.fromPage || "-",
          startedAt:l.startedAt || "",
          endedAt:l.endedAt || "",
          startedDate:l.startedDate || l.lessonDate || "",
          endedDate:l.endedDate || (l.endedAt || "").slice(0,10),
          started:(l.fromSurah || "-") + (l.fromAyah ? " · " + l.fromAyah : "") + " · Page " + (l.fromPage || "-") + (l.startedAt ? " · " + new Date(l.startedAt).toLocaleTimeString([], {hour:"2-digit",minute:"2-digit"}) : ""),
          ended:l.endedAt ? (l.toSurah || "-") + (l.toAyah ? " · " + l.toAyah : "") + " · Page " + (l.toPage || "-") + " · " + new Date(l.endedAt).toLocaleTimeString([], {hour:"2-digit",minute:"2-digit"}) : "Not completed",
          status:l.endedAt ? "Completed" : "In progress"
        })),
        summary: {
          lessons:lessons.length,
          pages,
          ghalat:marks.filter(m => m.type === "ghalat").length,
          tajweed:marks.filter(m => m.type === "tajweed").length
        },
        teacherSignature: !!State.settings.report.teacherSignature,
        teacher: State.settings.institution.teacher || "",
        department: State.settings.institution.department || "Hifz Department"
      };
    };
    try {
      for (let i = 0; i < ids.length; i++) {
        const id = ids[i];
        const report = makeReport(id);
        if (!report.lessons.length) {
          if (ids.length === 1) throw new Error("ഈ കാലയളവിൽ റിപ്പോർട്ട് ചെയ്യാനുള്ള പാഠരേഖകളില്ല.");
          continue;
        }
        const student = State.students.find(st => st.id === id);
        const title = "Hifz Report - " + (student ? student.name : "All Students");
        const result = await nativePdf.savePdf({ title, report });
        if (result && result.cancelled) break;
        if (!result || result.saved !== true || !result.bytes) throw new Error("PDF ഫയൽ സേവ് ചെയ്തതായി സ്ഥിരീകരിക്കാൻ കഴിഞ്ഞില്ല.");
      }
      U.toast(selected === "all-separate" ? "വിദ്യാർത്ഥികളുടെ PDF-കൾ സേവ് ചെയ്തു." : "PDF വിജയകരമായി സേവ് ചെയ്തു.");
    } catch (e) {
      console.error(e);
      U.toast("PDF സേവ് ചെയ്യാനായില്ല: " + (e.message || e));
    } finally {
      sel.value = original;
      await this.render();
    }
  }
};

/* ===== Persistent user data ===== */
const PersistentData = {
  plugin() {
    return window.Capacitor?.Plugins?.PersistentData || null;
  },
  _backupTimer: null,
  _restoring: false,
  scheduleBackup(store) {
    if (this._restoring || !this.plugin()) return;
    if (!["students","assignments","page_states","lessons","marks","drawings","settings"].includes(store)) return;
    clearTimeout(this._backupTimer);
    this._backupTimer = setTimeout(() => this.backupNow(), 2500);
  },
  async setupIfNeeded() {
    const p = this.plugin();
    if (!p) return;
    try {
      const status = await p.getStatus();
      if (status?.configured) return;
      U.toast("സ്ഥിരമായ HifzTrack ഫോൾഡർ സജ്ജീകരിക്കാൻ ഒരു സ്ഥലം തിരഞ്ഞെടുക്കുക.");
      const selected = await this.chooseFolder();
      if (selected) localStorage.setItem("hifz_storage_setup_attempted", "1");
    } catch (e) { console.warn("Storage setup check failed", e); }
  },
  async chooseFolder() {
    const p = this.plugin();
    if (!p) { U.toast("Permanent folder access is available in the Android app."); return; }
    try {
      const r = await p.chooseFolder();
      if (r?.selected) {
        const audio = AudioPlayer.native();
        if (audio && r.audioUri) await audio.setFolder({ uri:r.audioUri });
        const el = document.getElementById("persistentStorageStatus");
        if (el) el.textContent = "HifzTrack folders created. Checking for an existing backup…";
        const restored = await this.restoreIfEmpty();
        if (restored) {
          await App.reload();
          if (el) el.textContent = "Previous data restored. Automatic backups are enabled.";
        } else {
          await this.backupNow();
          if (el) el.textContent = "HifzTrack folders ready. Automatic backups are enabled.";
        }
        await AudioPlayer.refreshOfflineStatus();
        return true;
      }
      return false;
    } catch (e) { U.toast("Folder selection failed: " + (e.message || e)); return false; }
  },
  async payload() {
    return {
      app:"Al-Halaqah", schemaVersion:1, exportedAt:new Date().toISOString(),
      settings:State.settings,
      students:await DB.all("students"),
      assignments:await DB.all("assignments"),
      page_states:await DB.all("page_states"),
      lessons:await DB.all("lessons"),
      marks:await DB.all("marks"),
      drawings:await DB.all("drawings")
    };
  },
  async backupNow() {
    const p = this.plugin();
    if (!p) { await Sync.backup(); return; }
    try {
      const data = await this.payload();
      const photos = data.students.filter(s => s.photoData).map(s => ({ id:s.id, name:"student_" + String(s.id).replace(/[^a-z0-9_-]/gi,"_") + ".jpg", dataUrl:s.photoData }));
      const result = await p.saveBackup({ json:JSON.stringify(data), photos:JSON.stringify(photos) });
      if (!result?.saved) throw new Error("Backup was not confirmed.");
      U.toast("Permanent backup saved");
    } catch (e) { console.error(e); U.toast("Backup failed: " + (e.message || e)); }
  },
  async restoreIfEmpty() {
    const p = this.plugin();
    if (!p) return false;
    try {
      const existingStudents = await DB.all("students");
      const hasUserRecords = (await DB.all("lessons")).length || (await DB.all("marks")).length || (await DB.all("drawings")).length;
      const onlyEmptyStarter = existingStudents.length === 1 && existingStudents[0].id === "stu_default" && !hasUserRecords;
      if (existingStudents.length && !onlyEmptyStarter) return false;
      const r = await p.readLatestBackup();
      if (!r?.found || !r.json) return false;
      const data = JSON.parse(r.json);
      if (!data || data.app !== "Al-Halaqah" || !Array.isArray(data.students)) throw new Error("Backup format is invalid.");
      this._restoring = true;
      try {
        if (onlyEmptyStarter) {
          for (const st of ["students","assignments","page_states"]) await DB.clear(st);
        }
        if (data.settings) { State.settings = Settings.merge(structuredClone(DEFAULT_SETTINGS), data.settings); await DB.put("settings", { id:"app", value:State.settings }); }
        for (const st of ["students","assignments","page_states","lessons","marks","drawings"]) {
          if (Array.isArray(data[st])) {
            await DB.clear(st);
            await DB.putMany(st, data[st]);
          }
        }
      } finally { this._restoring = false; }
      U.toast("Previous data restored from permanent folder");
      return true;
    } catch (e) { console.error(e); U.toast("Previous backup could not be restored"); return false; }
  }
};

/* ===== Sync ===== */
const Sync = {
  async download() {
    if (State.syncRunning) { U.toast("Already running"); return; }
    State.syncRunning = true;
    try {
      document.getElementById("splash").style.display = "flex";
      await DB.clear("page_lines");
      await DB.clear("words");
      await DB.del("meta", "csv_ready");
      await Ingest.run();
      await Reader.render();
    } catch (e) { console.error(e); U.toast("Download failed"); }
    finally { State.syncRunning = false; }
  },
  async clearQuran() {
    if (!confirm("Clear Quran data?")) return;
    await DB.clear("page_lines");
    await DB.clear("words");
    await DB.del("meta", "csv_ready");
    State.quranReady = false;
    U.toast("Cleared");
  },
  async backup() {
    const data = await PersistentData.payload();
    const blob = new Blob([JSON.stringify(data, null, 2)], { type:"application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url; a.download = "al-halaqah-backup-" + U.today() + ".json";
    a.click(); URL.revokeObjectURL(url);
    U.toast("Backup exported");
  },
  restore() {
    const inp = document.createElement("input");
    inp.type = "file"; inp.accept = ".json";
    inp.onchange = async () => {
      const file = inp.files[0];
      if (!file) return;
      try {
        const data = JSON.parse(await file.text());
        if (data.settings) { State.settings = Settings.merge(structuredClone(DEFAULT_SETTINGS), data.settings); await Settings.save(); }
        for (const st of ["students","assignments","page_states","lessons","marks","drawings"]) {
          if (!Array.isArray(data[st])) continue;
          await DB.clear(st);
          await DB.putMany(st, data[st]);
        }
        await App.reload();
        U.toast("Restored");
      } catch (e) { console.error(e); alert("Restore failed: " + e.message); }
    };
    inp.click();
  }
};

/* ===== UI ===== */
const UI = {
  async toggleFullscreen() {
    const active = document.body.classList.contains("app-fullscreen");
    const immersive = window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.ImmersiveMode;
    if (active) {
      document.body.classList.remove("app-fullscreen");
      try { if (immersive) await immersive.setEnabled({ enabled:false }); } catch (e) {}
      try { if (document.fullscreenElement && document.exitFullscreen) await document.exitFullscreen(); } catch (e) {}
      return;
    }
    document.body.classList.add("app-fullscreen");
    try { if (immersive) await immersive.setEnabled({ enabled:true }); } catch (e) {}
    try {
      if (document.documentElement.requestFullscreen) await document.documentElement.requestFullscreen();
    } catch (e) {
      // CSS and native immersive modes are used where supported by the Android host.
    }
    setTimeout(async () => { if (State.quranReady) await Reader.render(); }, 150);
  },
  openDrawer() { document.getElementById("drawer").classList.add("open"); document.getElementById("drawerScrim").classList.add("open"); },
  closeDrawer() { document.getElementById("drawer").classList.remove("open"); document.getElementById("drawerScrim").classList.remove("open"); },
  closeModal(id) { document.getElementById(id).classList.remove("open"); }
};

/* ===== App ===== */
const App = {
  async init() {
    PWA.init();
    await DB.init();
    await Ingest.run();
    await PersistentData.restoreIfEmpty();
    await Settings.load();
    await AudioPlayer.refreshOfflineStatus();
    await Students.load();
    await Lesson.load();
    const activeLesson = Lesson.active();
    State.currentLessonId = activeLesson?.id || null;
    await Marks.load();
    await Pencil.loadAll();

    if (!State.students.length) {
      const s = { id:"stu_default", roll:"", name:"Hafidh Student", className:"", notes:"", mushafId:"madani", defaultCategoryId:State.settings.categories[0]?.id || null, createdAt:new Date().toISOString() };
      await DB.put("students", s);
      await DB.put("assignments", { id:s.id + "_madani", studentId:s.id, mushafId:"madani", primary:true });
      await Students.load();
    }

    const s = Students.current();
    if (s) {
      State.currentStudentId = s.id;
      State.currentMushaf = s.mushafId || "madani";
      const ps = await DB.get("page_states", s.id + "_" + State.currentMushaf);
      State.currentPage = ps?.page || 1;
      State.defaultCategoryId = s.defaultCategoryId || State.settings.categories[0]?.id;
      // Resume an unfinished lesson after app restart so its original start is not lost.
      const activeLesson = State.lessons
        .filter(l => l.studentId === s.id && !l.endedAt)
        .sort((x,y) => (y.startedAt || y.createdAt || "").localeCompare(x.startedAt || x.createdAt || ""))[0];
      State.currentLessonId = activeLesson?.id || null;
    }

    // Initialize the lesson date picker once during app startup (not in Institution settings).
    const photoPicker = document.getElementById("stuPhotoFile");
    if (photoPicker) photoPicker.addEventListener("change", async () => {
      try {
        const data = await Students.readPhoto(photoPicker.files?.[0]);
        Students._photoData = data || null;
        Students.previewPhoto(data || "");
      } catch (e) { photoPicker.value = ""; U.toast(e.message || "Photo could not be loaded"); }
    });

    const datePicker = document.getElementById("lessonDatePicker");
    State.selectedLessonDate = U.today();
    if (datePicker) {
      datePicker.value = State.selectedLessonDate;
      datePicker.addEventListener("change", () => {
        State.selectedLessonDate = datePicker.value || U.today();
        U.toast("Lesson date: " + U.date(State.selectedLessonDate));
      });
    }

    document.getElementById("brandName").textContent = State.settings.institution.name || "Al-Halaqah";
    Reader.sync();
    Reader.setZoom(State.settings.reader?.zoomScale || 1);
    Students.updateBadge();
    Menus.updateStudentPill();
    Menus.updateLessonPill();
    AudioPlayer.syncUI();
    Marks.setTool("underline");

    // Pencil init after layout
    setTimeout(() => {
      Pencil.init();
    }, 300);

    if (State.quranReady) await Reader.render();

    let resizeTimer;
    window.addEventListener("resize", () => {
      clearTimeout(resizeTimer);
      resizeTimer = setTimeout(async () => {
        if (Pencil.ctxRight || Pencil.ctxLeft) {
          // canvases auto-resize on their own listener
        }
        if (State.quranReady) await Reader.render();
      }, 250);
    });
    // Touch gestures: one deliberate horizontal swipe turns exactly one page.
    const readerStage = document.getElementById("stage");
    let touchStartX = 0, touchStartY = 0, touchStartId = null;
    let touchStartDistance = 0, pinchStartZoom = 1, gesturePinched = false;
    let horizontalSwipe = false, pageSwipeBusy = false;
    const touchDistance = (a,b) => Math.hypot(a.clientX-b.clientX, a.clientY-b.clientY);
    const resetTouchGesture = () => {
      touchStartX = 0; touchStartY = 0; touchStartId = null;
      touchStartDistance = 0; gesturePinched = false; horizontalSwipe = false;
    };
    readerStage.addEventListener("touchstart", e => {
      if (Pencil.active) return;
      if (e.touches.length >= 2) {
        gesturePinched = true; horizontalSwipe = false; touchStartId = null;
        touchStartDistance = touchDistance(e.touches[0], e.touches[1]);
        pinchStartZoom = Number(readerStage.dataset.zoom || 1);
        return;
      }
      if (e.touches.length === 1) {
        const t = e.touches[0];
        touchStartX = t.clientX; touchStartY = t.clientY;
        touchStartId = t.identifier; horizontalSwipe = false;
      }
    }, {passive:true});
    readerStage.addEventListener("touchmove", e => {
      if (Pencil.active) return;
      if (gesturePinched && e.touches.length >= 2 && touchStartDistance) {
        const distance = touchDistance(e.touches[0], e.touches[1]);
        const next = Math.max(0.75, Math.min(1.8, Math.round(pinchStartZoom * distance / touchStartDistance * 100) / 100));
        Reader.setZoom(next); e.preventDefault(); return;
      }
      if (e.touches.length !== 1 || touchStartId === null) return;
      const t = Array.from(e.touches).find(x => x.identifier === touchStartId);
      if (!t) return;
      const dx = t.clientX - touchStartX, dy = t.clientY - touchStartY;
      if (Math.abs(dx) > 12 && Math.abs(dx) > Math.abs(dy) * 1.15) {
        horizontalSwipe = true; e.preventDefault();
      }
    }, {passive:false});
    readerStage.addEventListener("touchend", e => {
      if (gesturePinched) { if (e.touches.length === 0) resetTouchGesture(); return; }
      const ended = Array.from(e.changedTouches).find(t => t.identifier === touchStartId);
      if (!ended) { if (e.touches.length === 0) resetTouchGesture(); return; }
      const dx = ended.clientX - touchStartX, dy = ended.clientY - touchStartY;
      const shouldTurn = horizontalSwipe && Math.abs(dx) >= 75 && Math.abs(dx) > Math.abs(dy) * 1.35;
      resetTouchGesture();
      if (!shouldTurn || pageSwipeBusy || Pencil.active) return;
      pageSwipeBusy = true;
      if (dx < 0) Reader.next(); else Reader.prev();
      setTimeout(() => { pageSwipeBusy = false; }, 430);
    }, {passive:true});
    readerStage.addEventListener("touchcancel", resetTouchGesture, {passive:true});

    document.addEventListener("keydown", e => {
      const tag = e.target.tagName;
      if (tag === "INPUT" || tag === "SELECT" || tag === "TEXTAREA") return;
      if (e.key === "ArrowRight") Reader.prev();
      if (e.key === "ArrowLeft") Reader.next();
      if (e.key === "Escape") Menus.closeAll();
    });
    // First launch: ask once for a public parent folder, then create HifzTrack and its subfolders.
    setTimeout(() => PersistentData.setupIfNeeded(), 900);
  },
  async reload() {
    await Settings.load();
    await Students.load();
    await Lesson.load();
    await Marks.load();
    await Pencil.loadAll();
    const s = Students.current();
    if (s) {
      State.currentMushaf = s.mushafId || State.settings.reader.defaultMushaf;
      const ps = await DB.get("page_states", s.id + "_" + State.currentMushaf);
      State.currentPage = ps?.page || 1;
    }
    document.getElementById("brandName").textContent = State.settings.institution.name || "Al-Halaqah";
    Reader.sync();
    Menus.updateStudentPill();
    Menus.updateLessonPill();
    AudioPlayer.syncUI();
    I18n.start();
    if (State.quranReady) await Reader.render();
  }
};

const bootHifzTrack = async () => {
  try { await App.init(); }
  catch (e) {
    console.error(e);
    document.getElementById("splash").style.display = "flex";
    document.getElementById("splashStatus").textContent = "Init failed: " + e.message;
    document.getElementById("splashActions").innerHTML = '<button class="btn btn-gold" onclick="location.reload()">Retry</button>';
  }
};
if (document.readyState === "loading") window.addEventListener("DOMContentLoaded", bootHifzTrack, { once: true });
else bootHifzTrack();