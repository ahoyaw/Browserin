(function () {
  if (window.__brPick) { try { window.__brPick.stop(); } catch (e) {} }
  var hl = document.createElement('div');
  hl.style.cssText = 'position:fixed;z-index:2147483647;pointer-events:none;border:2px solid #E53935;background:rgba(229,57,53,.25);display:none;box-sizing:border-box';
  document.documentElement.appendChild(hl);
  var cur = null;

  function okName(c) { return /^[A-Za-z_][\w-]*$/.test(c); }

  function sel(el) {
    var path = [];
    var e = el;
    while (e && e.nodeType === 1 && e !== document.body && e !== document.documentElement && path.length < 5) {
      var s = e.tagName.toLowerCase();
      if (e.id && okName(e.id)) { path.unshift('#' + e.id); break; }
      var cls = (typeof e.className === 'string' && e.className.trim())
        ? e.className.trim().split(/\s+/).filter(okName).slice(0, 2) : [];
      if (cls.length) s += '.' + cls.join('.');
      var p = e.parentElement;
      if (p) {
        var same = [].filter.call(p.children, function (x) { return x.tagName === e.tagName; });
        if (same.length > 1 && !cls.length) s += ':nth-of-type(' + (same.indexOf(e) + 1) + ')';
      }
      path.unshift(s);
      try { if (document.querySelectorAll(path.join(' > ')).length === 1) break; } catch (err) {}
      e = p;
    }
    return path.join(' > ');
  }

  function mark() {
    if (!cur) { hl.style.display = 'none'; return; }
    var r = cur.getBoundingClientRect();
    hl.style.display = 'block';
    hl.style.left = r.left + 'px';
    hl.style.top = r.top + 'px';
    hl.style.width = r.width + 'px';
    hl.style.height = r.height + 'px';
  }

  function onClick(e) {
    e.preventDefault();
    e.stopPropagation();
    e.stopImmediatePropagation();
    var t = e.target;
    if (t === document.body || t === document.documentElement || t === hl) { cur = null; } else { cur = t; }
    mark();
  }

  document.addEventListener('click', onClick, true);
  window.addEventListener('scroll', mark, true);
  window.addEventListener('resize', mark);

  window.__brPick = {
    get: function () {
      if (!cur) return '';
      var s = sel(cur), n = 0;
      try { n = document.querySelectorAll(s).length; } catch (e) {}
      return JSON.stringify({ s: s, n: n });
    },
    up: function () {
      var p = cur && cur.parentElement;
      if (p && p !== document.body && p !== document.documentElement) { cur = p; mark(); }
    },
    down: function () {
      if (cur && cur.firstElementChild) { cur = cur.firstElementChild; mark(); }
    },
    preview: function (css) {
      var o = document.getElementById('__br_prev');
      if (o && o.parentNode) o.parentNode.removeChild(o);
      if (!css) return;
      var st = document.createElement('style');
      st.id = '__br_prev';
      st.textContent = css + '{display:none!important}';
      (document.head || document.documentElement).appendChild(st);
    },
    stop: function () {
      var o = document.getElementById('__br_prev');
      if (o && o.parentNode) o.parentNode.removeChild(o);
      document.removeEventListener('click', onClick, true);
      window.removeEventListener('scroll', mark, true);
      window.removeEventListener('resize', mark);
      if (hl.parentNode) hl.parentNode.removeChild(hl);
      window.__brPick = null;
    }
  };
})();
