(function () {
  'use strict';
  try {
    var HW_MOTION = __HW_MOTION__, HW_LIGHT = __HW_LIGHT__, HW_USB = __HW_USB__, HW_SERIAL = __HW_SERIAL__, HW_HID = __HW_HID__, HW_NFC = __HW_NFC__;
    var WEBGL = __WEBGL__, FP = __FP__, RTC = __RTC__, HIDE_IP = __HIDE_IP__, TZ = __TZ__, HDR = __HDR__, DNT = __DNT__, BG = __BG__, REF = '__REF__';
    var AUTOPLAY_DEF = __AUTOPLAY__, AP_OV = __AP_OV__;
    var DESK = !/Mobile/i.test(navigator.userAgent);
    var autoplayAllowed = (function () {
      try {
        var h = (location.hostname || '').toLowerCase();
        for (var k in AP_OV) {
          if (h === k || h.endsWith('.' + k)) return !!AP_OV[k];
        }
      } catch (e) {}
      return !!AUTOPLAY_DEF;
    })();
    var seed = (__SEED__) >>> 0;
    function rnd() { seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0; return seed / 4294967296; }
    function def(o, k, v) {
      try { Object.defineProperty(o, k, { get: function () { return v; }, configurable: true }); } catch (e) {}
    }
    var N = Navigator.prototype;

    document.addEventListener('touchstart', function (e) {
      var a = e.target && e.target.closest ? e.target.closest('a[href]') : null;
      window.__brLT = a ? (a.innerText || a.textContent || '').trim() : '';
    }, { capture: true, passive: true });

    if (DNT) {
      def(N, 'doNotTrack', '1');
      def(N, 'globalPrivacyControl', true);
    }

    // Pelacakan media di semua frame: status putar, ukuran video, kontrol putar dan jeda.
    var MP = '__brm:', CP = '__brc:';
    var isTop = window === window.top;
    var reg = [], held = [], seen = {}, timer = 0;
    var fid = Math.random().toString(36).slice(2, 8);
    var live = function (e) { return !e.paused && !e.ended && e.readyState > 2; };
    var allMedia = function () {
      var l = [].slice.call(document.querySelectorAll('video,audio'));
      for (var i = 0; i < reg.length; i++) { if (l.indexOf(reg[i]) < 0) l.push(reg[i]); }
      return l;
    };
    var localPlaying = function () { return allMedia().some(live); };
    var localDims = function () {
      var a = 0, b = 0, da = null, db = null;
      allMedia().forEach(function (e) {
        if (e.tagName !== 'VIDEO' || !(e.videoWidth > 0)) return;
        var ar = e.videoWidth * e.videoHeight, d = [e.videoWidth, e.videoHeight];
        if (live(e) && ar > a) { a = ar; da = d; }
        if (ar > b) { b = ar; db = d; }
      });
      return da || db;
    };
    var report = function () {
      if (isTop) return;
      var d = localDims();
      try { parent.postMessage(MP + fid + ':' + (localPlaying() ? '1' : '0') + ':' + (d ? d[0] + 'x' + d[1] : ''), '*'); } catch (x) {}
    };
    var arm = function () {
      if (!isTop && !timer) { timer = setInterval(report, 1500); report(); }
    };
    // Jeda yang bukan dari pengguna atau situs dicatat, lalu dilanjutkan bila tidak sedang menelepon.
    var cut = [], hold = 0, userAt = 0;
    var onCut = function (ev) {
      var e = ev.target, n = Date.now();
      if (!e || e.ended || e.readyState === 0 || n - (e.__brPaused || 0) < 500 || n - userAt < 1000 || n - hold < 2000) return;
      e.__brCutAt = n;
      e.__brIn = e.isConnected;
      if (cut.indexOf(e) < 0) cut.push(e);
    };
    var watch = function (e) {
      if (BG && e && !e.__brWatch) { e.__brWatch = 1; e.addEventListener('pause', onCut); }
    };
    if (BG) {
      try {
        ['touchstart', 'touchend', 'click', 'keydown'].forEach(function (t) {
          window.addEventListener(t, function (ev) { if (ev.isTrusted) userAt = Date.now(); }, { capture: true, passive: true });
        });
        var opa = HTMLMediaElement.prototype.pause;
        HTMLMediaElement.prototype.pause = function () {
          this.__brPaused = Date.now();
          var i = cut.indexOf(this);
          if (i >= 0) cut.splice(i, 1);
          return opa.apply(this, arguments);
        };
        document.addEventListener('playing', function (ev) { watch(ev.target); }, true);
      } catch (e) {}
    }
    var ctl = function (cmd) {
      var l = allMedia();
      if (cmd === 'resume') {
        var now = Date.now();
        cut = cut.filter(function (e) { return e.paused && !e.ended && (!e.__brIn || e.isConnected); });
        cut.forEach(function (e) {
          if (now - e.__brCutAt < 500) return;
          e.__brUserPlayed = true;
          try { var p = e.play(); if (p && p.catch) p.catch(function () {}); } catch (x) {}
        });
        if (isTop && !Object.keys(seen).length) return;
      } else if (cmd === 'pause') {
        cut = [];
        hold = Date.now();
        l.forEach(function (e) {
          if (!e.paused) { try { e.pause(); } catch (x) {} if (held.indexOf(e) < 0) held.push(e); }
        });
      } else {
        var go = held.slice();
        held = [];
        if (!go.length) {
          l.some(function (e) {
            if (e.paused && !e.ended && e.currentTime > 0) { go.push(e); return true; }
            return false;
          });
        }
        go.forEach(function (e) {
          e.__brUserPlayed = true;
          try { var p = e.play(); if (p && p.catch) p.catch(function () {}); } catch (x) {}
        });
      }
      var f = document.querySelectorAll('iframe,frame');
      for (var i = 0; i < f.length; i++) { try { f[i].contentWindow.postMessage(CP + cmd, '*'); } catch (x) {} }
    };
    var lastTapTime = 0, tapStartX = 0, tapStartY = 0, tapMoved = false;
    if (!autoplayAllowed) {
      try {
        Object.defineProperty(HTMLMediaElement.prototype, 'autoplay', {
          get: function () { return false; },
          set: function () {},
          configurable: true
        });
      } catch (e) {}
      var markTap = function (e) { if (!e || e.isTrusted) lastTapTime = Date.now(); };
      window.addEventListener('click', markTap, true);
      window.addEventListener('keydown', function (e) {
        if (!e.isTrusted) return;
        var k = e.key || '';
        if (k === 'Enter' || k === ' ' || k === 'Spacebar' || k === 'MediaPlayPause') lastTapTime = Date.now();
      }, true);
      window.addEventListener('touchstart', function (e) {
        if (!e.isTrusted || !e.touches || !e.touches[0]) return;
        tapMoved = false;
        tapStartX = e.touches[0].clientX;
        tapStartY = e.touches[0].clientY;
      }, { capture: true, passive: true });
      window.addEventListener('touchmove', function (e) {
        if (!e.touches || !e.touches[0]) return;
        if (Math.abs(e.touches[0].clientX - tapStartX) > 12 || Math.abs(e.touches[0].clientY - tapStartY) > 12) tapMoved = true;
      }, { capture: true, passive: true });
      window.addEventListener('touchend', function (e) {
        if (e.isTrusted && !tapMoved) lastTapTime = Date.now();
      }, { capture: true, passive: true });
      var killAuto = function (el) {
        try { if (el && el.hasAttribute && el.hasAttribute('autoplay')) el.removeAttribute('autoplay'); } catch (x) {}
      };
      document.addEventListener('loadstart', function (e) {
        if (e.target && (e.target.tagName === 'VIDEO' || e.target.tagName === 'AUDIO')) {
          e.target.__brUserPlayed = false;
          killAuto(e.target);
        }
      }, true);
      document.addEventListener('ended', function (e) {
        if (e.target && (e.target.tagName === 'VIDEO' || e.target.tagName === 'AUDIO')) e.target.__brUserPlayed = false;
      }, true);
      document.addEventListener('play', function (e) {
        var el = e.target;
        if (!el || (el.tagName !== 'VIDEO' && el.tagName !== 'AUDIO')) return;
        killAuto(el);
        if (!el.__brUserPlayed && Date.now() - lastTapTime > 2500) {
          try { el.pause(); } catch (x) {}
        } else {
          el.__brUserPlayed = true;
        }
      }, true);
    }
    try {
      var op = HTMLMediaElement.prototype.play;
      HTMLMediaElement.prototype.play = function () {
        if (!autoplayAllowed) {
          if (!this.__brUserPlayed && Date.now() - lastTapTime > 2500) {
            try { this.pause(); } catch (x) {}
            return Promise.reject(new DOMException('play() blocked by autoplay setting', 'NotAllowedError'));
          }
          this.__brUserPlayed = true;
        }
        watch(this);
        if (reg.indexOf(this) < 0) { reg.push(this); if (reg.length > 20) reg.shift(); }
        arm();
        return op.apply(this, arguments);
      };
    } catch (e) {}
    window.addEventListener('playing', arm, true);
    window.addEventListener('message', function (e) {
      var d = e.data;
      if (typeof d !== 'string') return;
      if (d.indexOf(MP) === 0) {
        e.stopImmediatePropagation();
        if (isTop) {
          var p = d.split(':');
          seen[p[1]] = { v: p[2] === '1', d: p[3] || '', t: Date.now() };
        } else {
          try { parent.postMessage(d, '*'); } catch (x) {}
        }
      } else if (d.indexOf(CP) === 0) {
        e.stopImmediatePropagation();
        ctl(d.slice(CP.length));
      }
    }, true);
    if (isTop) {
      window.__brPlaying = function () {
        if (localPlaying()) return true;
        var now = Date.now();
        for (var k in seen) { if (seen[k].v && now - seen[k].t < 5000) return true; }
        return false;
      };
      window.__brDims = function () {
        var d = localDims();
        if (d) return d[0] + ',' + d[1];
        var now = Date.now();
        for (var k in seen) {
          if (seen[k].d && now - seen[k].t < 5000) return seen[k].d.replace('x', ',');
        }
        return '';
      };
      window.__brCtl = ctl;
      window.__brResume = function () { ctl('resume'); };
    }

    // Simpan dan pulihkan posisi video 60 detik ke atas per alamat halaman dan durasi.
    try {
      var here = function () { return '__brv:' + location.href.split('#')[0]; };
      var read = function (k) { try { return JSON.parse(sessionStorage.getItem(k) || '{}'); } catch (e) { return {}; } };
      var seekOnce = function (e) {
        var v = e.target;
        if (!v || v.tagName !== 'VIDEO' || !(v.duration >= 60) || !isFinite(v.duration)) return;
        var mark = here() + '|' + Math.round(v.duration);
        if (v.__brMark === mark) return;
        v.__brMark = mark;
        v.__brUrl = here();
        var t = read(here())[Math.round(v.duration)];
        if (t > 3 && t < v.duration - 5 && v.currentTime < 3) { try { v.currentTime = t; } catch (x) {} }
      };
      ['loadedmetadata', 'durationchange', 'canplay'].forEach(function (n) { document.addEventListener(n, seekOnce, true); });
      document.addEventListener('timeupdate', function (e) {
        var v = e.target;
        if (!v || v.tagName !== 'VIDEO' || !v.__brUrl || !(v.duration >= 60) || !(v.currentTime > 3)) return;
        var now = Date.now();
        if (now - (v.__brSaved || 0) < 1000) return;
        v.__brSaved = now;
        var map = read(v.__brUrl);
        map[Math.round(v.duration)] = v.currentTime;
        try { sessionStorage.setItem(v.__brUrl, JSON.stringify(map)); } catch (x) {}
      }, true);
    } catch (e) {}

    // Simpan dan pulihkan posisi scroll saat kembali atau maju.
    if (isTop) {
      try {
        var SK = '__brpos:' + location.href.split('#')[0];
        var st = { y: 0 };
        var saved = null;
        var restoring = true;
        var tSave = 0;
        var flush = function () {
          tSave = 0;
          try { sessionStorage.setItem(SK, JSON.stringify(st)); } catch (e) {}
        };
        var later = function () { if (!tSave) tSave = setTimeout(flush, 400); };
        window.addEventListener('scroll', function () {
          if (restoring) return;
          st.y = Math.round(window.scrollY || document.documentElement.scrollTop || 0);
          later();
        }, { passive: true, capture: true });
        setTimeout(function () {
          var nav = (performance.getEntriesByType && performance.getEntriesByType('navigation')[0]) || {};
          if (nav.type === 'back_forward') {
            try { saved = JSON.parse(sessionStorage.getItem(SK) || 'null'); } catch (e) {}
          }
          if (!saved) { restoring = false; return; }
          st = { y: saved.y || 0 };
          if (!(saved.y > 20)) { restoring = false; return; }
          try { history.scrollRestoration = 'manual'; } catch (e) {}
          var stop = false, tries = 0, steady = 0;
          var userStop = function () { stop = true; };
          ['touchstart', 'wheel', 'keydown'].forEach(function (ev) {
            window.addEventListener(ev, userStop, { passive: true, once: true });
          });
          var iv = setInterval(function () {
            tries++;
            if (stop || tries > 40) { clearInterval(iv); restoring = false; return; }
            var de = document.documentElement;
            var h = Math.max(de ? de.scrollHeight : 0, document.body ? document.body.scrollHeight : 0);
            if (h >= saved.y + window.innerHeight - 4) {
              if (Math.abs((window.scrollY || 0) - saved.y) > 4) { steady = 0; window.scrollTo(0, saved.y); }
              else if (++steady > 3) { clearInterval(iv); restoring = false; }
            }
          }, 150);
        }, 60);
      } catch (e) {}
    }

    // Jaga sisi pendek layar minimal 720 piksel pada layar asli 720 ke atas.
    (function () {
      if (DESK) return;
      var NATIVE = __PX__, MINPX = 720;
      if (!(NATIVE >= MINPX)) return;
      var dpr = window.devicePixelRatio || 1;
      var side = Math.min(screen.width, screen.height) || 0;
      if (side && side * dpr < MINPX - 1) def(window, 'devicePixelRatio', MINPX / side);
    })();


    // Samarkan toString fungsi pengganti.
    var masked = new WeakMap();
    try {
      var oft = Function.prototype.toString;
      Function.prototype.toString = function () {
        return masked.has(this) ? masked.get(this) : oft.call(this);
      };
      masked.set(Function.prototype.toString, 'function toString() { [native code] }');
    } catch (e) {}
    var nat = function (fn, name) { try { masked.set(fn, 'function ' + name + '() { [native code] }'); } catch (e) {} return fn; };

    // Tahan Blob dan nama unduhan halaman, lalu kirim per potongan ke aplikasi.
    try {
      var blobs = new Map(), names = new Map(), held = {};
      var key = function (u) { return u.length + u.slice(-80); };
      var note = function (a) {
        if (a && a.download && /^(blob|data|filesystem):/.test(a.href)) names.set(key(a.href), a.download);
      };
      var ourl = URL.createObjectURL, orev = URL.revokeObjectURL;
      URL.createObjectURL = nat(function (o) {
        var u = ourl.apply(URL, arguments);
        if (o instanceof Blob) blobs.set(u, o);
        return u;
      }, 'createObjectURL');
      URL.revokeObjectURL = nat(function (u) {
        setTimeout(function () { blobs.delete(u); }, 10000);
        return orev.apply(URL, arguments);
      }, 'revokeObjectURL');
      var AP = HTMLAnchorElement.prototype;
      ['click', 'dispatchEvent'].forEach(function (n) {
        var f = AP[n];
        AP[n] = nat(function () { note(this); return f.apply(this, arguments); }, n);
      });
      addEventListener('click', function (e) { note(e.target && e.target.closest && e.target.closest('a[download]')); }, true);

      var Reader = FileReader, slice = Blob.prototype.slice;
      var read = function (b) {
        return new Promise(function (ok, no) {
          var f = new Reader();
          f.onload = function () { ok(f.result.slice(f.result.indexOf(',') + 1)); };
          f.onerror = no;
          f.readAsDataURL(b);
        });
      };
      var grab = function (u, id) {
        var app = window['__BRIDGE__'];
        var got = function (b) { held[id] = b; app.dlInfo(id, names.get(key(u)) || b.name || '', b.type, String(b.size)); };
        var fail = function () { app.dlEnd(id, false); };
        if (blobs.has(u)) got(blobs.get(u));
        else if (u.indexOf('filesystem:') === 0) webkitResolveLocalFileSystemURL(u, function (e) { e.file(got, fail); }, fail);
        else fetch(u).then(function (r) { return r.blob(); }).then(got, fail);
      };
      var push = async function (id) {
        var app = window['__BRIDGE__'], b = held[id], ok = !!b;
        try {
          for (var p = 0; ok && p < b.size; p += 524288) ok = app.dlWrite(id, await read(slice.call(b, p, p + 524288)));
        } catch (e) { ok = false; }
        delete held[id];
        app.dlEnd(id, ok);
      };
      var dl = function (m) {
        var o = 'null';
        try { o = new URL(m[1].replace(/^(blob|filesystem):/, '')).origin; } catch (e) {}
        if (o !== location.origin) {
          for (var i = 0; i < frames.length; i++) try { frames[i].postMessage({ brDl: m }, o); } catch (e) {}
        } else if (m[0] === 'send') push(m[2]);
        else grab(m[1], m[2]);
      };
      addEventListener('message', function (e) {
        if (window !== top && e.source === parent && e.data && e.data.brDl) dl(e.data.brDl);
      });
      Object.defineProperty(window, '__brDl', { value: dl });
      Object.defineProperty(window, '__brName', { value: function (k) { return names.get(k) || ''; } });
    } catch (e) {}

    if (!HW_MOTION) {
      // Tutup sensor gerak dan orientasi.
      ['DeviceMotionEvent', 'DeviceOrientationEvent', 'DeviceMotionEventAcceleration', 'DeviceMotionEventRotationRate',
       'Accelerometer', 'LinearAccelerationSensor', 'GravitySensor', 'Gyroscope', 'Magnetometer',
       'AbsoluteOrientationSensor', 'RelativeOrientationSensor', 'IdleDetector'
      ].forEach(function (n) { try { def(window, n, undefined); } catch (e) {} });
      ['ondevicemotion', 'ondeviceorientation', 'ondeviceorientationabsolute'].forEach(function (n) {
        try { def(window, n, null); } catch (e) {}
      });
      try {
        var oae = EventTarget.prototype.addEventListener;
        EventTarget.prototype.addEventListener = nat(function (type) {
          if (type === 'devicemotion' || type === 'deviceorientation' || type === 'deviceorientationabsolute') return;
          return oae.apply(this, arguments);
        }, 'addEventListener');
      } catch (e) {}
    }
    if (!HW_LIGHT) {
      try { def(window, 'AmbientLightSensor', undefined); } catch (e) {}
    }
    if (!HW_MOTION && !HW_LIGHT) {
      try { def(window, 'Sensor', undefined); } catch (e) {}
    }
    if (!HW_USB) { try { def(N, 'usb', undefined); } catch (e) {} }
    if (!HW_SERIAL) { try { def(N, 'serial', undefined); } catch (e) {} }
    if (!HW_HID) { try { def(N, 'hid', undefined); } catch (e) {} }
    if (!HW_NFC) { try { def(N, 'nfc', undefined); } catch (e) {} }

    if (BG) {
      var vis = function (n, v) {
        try {
          var g = nat(function () { return v; }, 'get ' + n);
          Object.defineProperty(Document.prototype, n, { get: g, configurable: true });
        } catch (e) {}
      };
      vis('hidden', false);
      vis('webkitHidden', false);
      vis('visibilityState', 'visible');
      vis('webkitVisibilityState', 'visible');
      try { Document.prototype.hasFocus = nat(function () { return true; }, 'hasFocus'); } catch (e) {}
      var stopEv = function (e) {
        if (e.target === window || e.target === document) e.stopImmediatePropagation();
      };
      ['visibilitychange', 'webkitvisibilitychange', 'pagehide', 'blur', 'freeze', 'resume'].forEach(function (t) {
        window.addEventListener(t, stopEv, true);
        document.addEventListener(t, stopEv, true);
      });
    }

    if (HDR) {
      var addMeta = function () {
        var r = document.head || document.documentElement;
        if (!r) return false;
        var m = document.createElement('meta');
        m.name = 'referrer';
        m.content = REF;
        r.appendChild(m);
        return true;
      };
      if (!addMeta()) {
        var mo = new MutationObserver(function () { if (addMeta()) mo.disconnect(); });
        mo.observe(document, { childList: true, subtree: true });
      }
    }

    if (!WEBGL) {
      // Matikan WebGL.
      var blockCtx = function (proto) {
        if (!proto || !proto.getContext) return;
        var gc = proto.getContext;
        proto.getContext = function (type) {
          if (typeof type === 'string' && /webgl/i.test(type)) return null;
          return gc.apply(this, arguments);
        };
      };
      try { blockCtx(HTMLCanvasElement.prototype); } catch (e) {}
      try { if (window.OffscreenCanvas) blockCtx(OffscreenCanvas.prototype); } catch (e) {}
      try { def(window, 'WebGLRenderingContext', undefined); } catch (e) {}
      try { def(window, 'WebGL2RenderingContext', undefined); } catch (e) {}
    }

    if (FP) {
      def(N, 'hardwareConcurrency', 4);
      def(N, 'deviceMemory', 4);
      def(N, 'languages', Object.freeze(['en-US', 'en']));
      def(N, 'language', 'en-US');
      def(N, 'platform', DESK ? 'Linux x86_64' : 'Linux armv81');
      def(N, 'connection', undefined);
      def(N, 'getBattery', undefined);

      if ('userAgentData' in navigator) {
        var cm = /Chrome\/(\d+)/.exec(navigator.userAgent);
        var cv = cm ? cm[1] : '120';
        var brands = [{ brand: 'Chromium', version: cv }, { brand: 'Not.A/Brand', version: '99' }];
        def(N, 'userAgentData', {
          brands: brands, mobile: !DESK, platform: DESK ? 'Linux' : 'Android',
          getHighEntropyValues: function () {
            return Promise.resolve({
              brands: brands, mobile: !DESK, platform: DESK ? 'Linux' : 'Android', platformVersion: '10.0.0',
              architecture: '', bitness: '', model: '', uaFullVersion: cv + '.0.0.0',
              fullVersionList: brands, wow64: false
            });
          },
          toJSON: function () { return { brands: brands, mobile: !DESK, platform: DESK ? 'Linux' : 'Android' }; }
        });
      }

      var gid = CanvasRenderingContext2D.prototype.getImageData;
      var noise = function (img) {
        var d = img.data;
        for (var i = 0; i < d.length; i += 4 * 61) { d[i] = d[i] ^ ((rnd() * 2) | 0); }
        return img;
      };
      CanvasRenderingContext2D.prototype.getImageData = function () {
        var r = gid.apply(this, arguments);
        try { noise(r); } catch (e) {}
        return r;
      };
      var noisyCopy = function (cv0) {
        if (cv0.width * cv0.height > 4000000 || cv0.width === 0 || cv0.height === 0) return null;
        var c = document.createElement('canvas');
        c.width = cv0.width; c.height = cv0.height;
        var x = c.getContext('2d');
        x.drawImage(cv0, 0, 0);
        x.putImageData(noise(gid.call(x, 0, 0, c.width, c.height)), 0, 0);
        return c;
      };
      var tdu = HTMLCanvasElement.prototype.toDataURL;
      HTMLCanvasElement.prototype.toDataURL = function () {
        try { var c = noisyCopy(this); if (c) return tdu.apply(c, arguments); } catch (e) {}
        return tdu.apply(this, arguments);
      };
      var tb = HTMLCanvasElement.prototype.toBlob;
      HTMLCanvasElement.prototype.toBlob = function () {
        try { var c = noisyCopy(this); if (c) return tb.apply(c, arguments); } catch (e) {}
        return tb.apply(this, arguments);
      };

      [window.WebGLRenderingContext, window.WebGL2RenderingContext].forEach(function (C) {
        if (!C) return;
        var gp = C.prototype.getParameter;
        C.prototype.getParameter = function (p) {
          if (p === 37445) return 'Google Inc.';
          if (p === 37446) return 'ANGLE (Generic Renderer)';
          return gp.apply(this, arguments);
        };
      });
    }

    if (TZ) {
      Date.prototype.getTimezoneOffset = function () { return 0; };
      var ro = Intl.DateTimeFormat.prototype.resolvedOptions;
      Intl.DateTimeFormat.prototype.resolvedOptions = function () {
        var r = ro.apply(this, arguments);
        r.timeZone = 'UTC';
        return r;
      };
    }

    if (DESK && isTop) {
      try {
        def(N, 'maxTouchPoints', 0);
        if (window.Screen && Screen.prototype) {
          def(Screen.prototype, 'width', 1280);
          def(Screen.prototype, 'availWidth', 1280);
          def(Screen.prototype, 'height', 800);
          def(Screen.prototype, 'availHeight', 800);
        }
        if (window.matchMedia) {
          var omm = window.matchMedia.bind(window);
          window.matchMedia = function (q) {
            var r = omm(q);
            if (typeof q === 'string') {
              var ql = q.toLowerCase();
              var ov = null;
              if (/\(\s*pointer\s*:\s*coarse\s*\)/.test(ql) || /\(\s*hover\s*:\s*none\s*\)/.test(ql)) ov = false;
              else if (/\(\s*pointer\s*:\s*fine\s*\)/.test(ql) || /\(\s*hover\s*:\s*hover\s*\)/.test(ql)) ov = true;
              if (ov !== null) {
                return {
                  matches: ov, media: q, onchange: null,
                  addListener: function () {}, removeListener: function () {},
                  addEventListener: function () {}, removeEventListener: function () {}, dispatchEvent: function () { return false; }
                };
              }
            }
            return r;
          };
        }
        var busyVp = false;
        var fixVp = function () {
          if (busyVp) return;
          busyVp = true;
          try {
            var metas = document.querySelectorAll('meta[name="viewport"]');
            if (metas.length) {
              for (var i = 0; i < metas.length; i++) {
                var c = metas[i].getAttribute('content') || '';
                if (c.trim() !== 'width=1200' && (/device-width/i.test(c) || !/width\s*=\s*\d+/i.test(c))) {
                  metas[i].setAttribute('content', 'width=1200');
                }
              }
            } else {
              var r = document.head || document.documentElement;
              if (r) {
                var m = document.createElement('meta');
                m.name = 'viewport';
                m.content = 'width=1200';
                r.appendChild(m);
              }
            }
          } finally { busyVp = false; }
        };
        fixVp();
        document.addEventListener('DOMContentLoaded', fixVp, true);
        var vpObs = new MutationObserver(fixVp);
        vpObs.observe(document.documentElement || document, { childList: true, subtree: true, attributes: true, attributeFilter: ['content'] });
      } catch (e) {}
    }

    if (RTC) {
      ['RTCPeerConnection', 'webkitRTCPeerConnection', 'RTCDataChannel', 'RTCSessionDescription', 'RTCIceCandidate'].forEach(function (k) {
        try { Object.defineProperty(window, k, { value: undefined, configurable: true, writable: true }); } catch (e) {}
      });
    }

    if (HIDE_IP) {
      try {
        if (navigator.sendBeacon) navigator.sendBeacon = function () { return false; };
        var dropPing = function () {
          document.querySelectorAll('a[ping]').forEach(function (a) { a.removeAttribute('ping'); });
          document.querySelectorAll('link[rel~="prefetch"],link[rel~="dns-prefetch"],link[rel~="prerender"]').forEach(function (l) { l.remove(); });
        };
        dropPing();
        document.addEventListener('DOMContentLoaded', dropPing, true);
        var ipHeaders = /^(x-forwarded-for|forwarded|client-ip|x-real-ip|x-client-ip|true-client-ip|via)$/i;
        if (window.XMLHttpRequest) {
          var oxhr = XMLHttpRequest.prototype.setRequestHeader;
          XMLHttpRequest.prototype.setRequestHeader = function (k, v) {
            if (ipHeaders.test(String(k))) return;
            return oxhr.apply(this, arguments);
          };
        }
        if (window.fetch) {
          var ofetch = window.fetch;
          window.fetch = function (input, init) {
            if (init && init.headers && typeof init.headers === 'object' && !(init.headers instanceof Headers)) {
              for (var k in init.headers) { if (ipHeaders.test(k)) delete init.headers[k]; }
            }
            return ofetch.apply(this, arguments);
          };
        }
      } catch (e) {}
    }
  } catch (e) {}
})();
