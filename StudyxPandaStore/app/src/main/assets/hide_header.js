(function () {
  // Hides the website's own top header so the page starts right under the app title bar.
  if (window.__pandaHdr) return;
  window.__pandaHdr = true;

  var VARS = ['--header-height', '--navbar-height', '--nav-height', '--topbar-height', '--top-bar-height',
              '--app-header-height', '--header-h', '--navbar-h', '--appbar-height', '--toolbar-height'];
  var HINT = 'header,[role="banner"],nav,[class*="header" i],[class*="navbar" i],[class*="topbar" i],' +
             '[class*="top-bar" i],[class*="appbar" i],[class*="app-bar" i],[class*="toolbar" i],' +
             '[id*="header" i],[id*="navbar" i],[id*="topbar" i]';
  var hiddenEl = null;

  function vw() { return window.innerWidth || document.documentElement.clientWidth; }
  function vh() { return window.innerHeight || document.documentElement.clientHeight; }

  // Shape of a top header: full width, not too tall, touching the top edge, no real page content inside
  function qualifies(e) {
    if (!e || e === document.body || e === document.documentElement) return false;
    var r = e.getBoundingClientRect();
    if (r.height < 28 || r.height > vh() * 0.3) return false;
    if (r.width < vw() * 0.6) return false;
    if (r.top > 12 || r.top < -4) return false;
    var cs = getComputedStyle(e);
    if (cs.display === 'none' || cs.visibility === 'hidden') return false;
    if (e.querySelector('main, video, canvas, iframe, textarea')) return false;
    if (e.getElementsByTagName('*').length > 160) return false;
    return true;
  }

  function findHeader() {
    var best = null, bestH = 0, i, e, r, k;
    // 1) whatever sits on the top edge and is fixed / sticky / absolute / <header> / <nav>
    var xs = [vw() / 2, vw() * 0.2, vw() * 0.8];
    for (k = 0; k < xs.length; k++) {
      var stack = document.elementsFromPoint ? document.elementsFromPoint(xs[k], 6) : [];
      for (i = 0; i < stack.length; i++) {
        e = stack[i];
        if (!qualifies(e)) continue;
        var p = getComputedStyle(e).position, tag = e.tagName;
        if (!(p === 'fixed' || p === 'sticky' || p === 'absolute' || tag === 'HEADER' || tag === 'NAV')) continue;
        r = e.getBoundingClientRect();
        if (r.height > bestH + 1) { best = e; bestH = r.height; }
      }
    }
    // 2) header-like names (works for normal static headers too)
    var cand = document.querySelectorAll(HINT);
    var lim = Math.min(cand.length, 400);
    for (i = 0; i < lim; i++) {
      e = cand[i];
      if (!qualifies(e)) continue;
      r = e.getBoundingClientRect();
      if (r.height > bestH + 1) { best = e; bestH = r.height; }
    }
    return best;
  }

  // Remove the space the old header was using (padding, margin, sticky offsets, CSS variables)
  function fixOffsets(h) {
    var root = document.documentElement;
    for (var v = 0; v < VARS.length; v++) root.style.setProperty(VARS[v], '0px');
    var list = [document.documentElement, document.body];
    var all = document.querySelectorAll('body *');
    var lim = Math.min(all.length, 1500);
    for (var i = 0; i < lim; i++) list.push(all[i]);
    for (var j = 0; j < list.length; j++) {
      var e = list[j];
      var cs = getComputedStyle(e);
      if ((cs.position === 'sticky' || cs.position === 'fixed') && Math.abs(parseFloat(cs.top) - h) <= 8) {
        e.style.setProperty('top', '0px', 'important');
      }
      var r = e.getBoundingClientRect();
      if (r.top < h + 40 && r.top > -h) {
        var pt = parseFloat(cs.paddingTop), mt = parseFloat(cs.marginTop);
        if (pt >= h * 0.7 && pt <= h * 1.6) e.style.setProperty('padding-top', '0px', 'important');
        if (mt >= h * 0.7 && mt <= h * 1.6) e.style.setProperty('margin-top', '0px', 'important');
      }
    }
    try { window.dispatchEvent(new Event('resize')); } catch (e2) { /* ignore */ }
  }

  var giveUp = 0, done = false;
  // true when the page itself can be scrolled by the finger
  function pageScrollable() {
    var de = document.documentElement, b = document.body;
    var sh = Math.max(de.scrollHeight, b ? b.scrollHeight : 0);
    var ov = getComputedStyle(de).overflowY + ' ' + (b ? getComputedStyle(b).overflowY : '');
    return sh > vh() + 40 && ov.indexOf('hidden') < 0;
  }

  function run() {
    try {
      if (done) return;
      // already hidden and still in the page -> do nothing (never hide the content bars below it)
      if (hiddenEl && document.documentElement.contains(hiddenEl) && hiddenEl.style.display === 'none') return;
      var hd = findHeader();
      if (!hd) return;
      var h = hd.getBoundingClientRect().height;
      var before = pageScrollable();
      hd.style.setProperty('display', 'none', 'important');
      // SAFETY: if hiding this element made a scrollable page stop scrolling, it was not
      // a plain header -> put it back and leave the page alone (fixes "can't scroll" sites)
      if (before && !pageScrollable()) {
        hd.style.removeProperty('display');
        giveUp++;
        if (giveUp > 2) done = true;
        return;
      }
      hiddenEl = hd;
      fixOffsets(h);
    } catch (e) { /* ignore */ }
  }

  var timer = null;
  function later() {
    if (timer) clearTimeout(timer);
    timer = setTimeout(run, 300);
  }

  run();
  var n = 0;
  var iv = setInterval(function () { run(); if (++n > 20) clearInterval(iv); }, 400);
  try {
    new MutationObserver(later).observe(document.documentElement, { childList: true, subtree: true });
  } catch (e) { /* ignore */ }
})();
