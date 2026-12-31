/* Breathing pauses: a short rest after each spoken line, a little longer before a new topic or subtopic.
 * Sentence pauses inside a line are made by NaturalVoice.kt. */
(function () {
  if (window.wtPace || !window.wtLectureInit) return;
  window.wtPace = true;
  var LINE_MS = 600, TITLE_MS = 900, headings = [], turn = 0;

  /* lecture-fx.js already holds wtVoiceDone behind a getter, so this wraps that one */
  var inner = Object.getOwnPropertyDescriptor(window, "wtVoiceDone") || {};
  var plain = window.wtVoiceDone;
  Object.defineProperty(window, "wtVoiceDone", {
    configurable: true,
    set: function (fn) {
      turn++;
      if (inner.set) inner.set(fn); else plain = fn;
    },
    get: function () {
      var fn = inner.get ? inner.get() : plain;
      return fn && function (id, ok) {
        if (!ok) return fn(id, ok);
        var mine = turn;
        /* a seek or replay during the pause starts a new turn, and the old one is dropped */
        setTimeout(function () { if (mine === turn) fn(id, ok); }, pause());
      };
    }
  });

  function pause() {
    var host = document.getElementById("wtlecture");
    if (!host || !host.shadowRoot) return LINE_MS;
    var kids = host.shadowRoot.querySelectorAll(".lesson > .beat"), last = kids[kids.length - 1];
    var now = last && last.dataset.i !== undefined ? Number(last.dataset.i) : kids.length - 1;
    return headings[now + 1] ? TITLE_MS : LINE_MS;
  }

  var init = window.wtLectureInit;
  window.wtLectureInit = function (src) {
    var heading = false;
    headings = [];
    String(src).split("\n").forEach(function (raw) {
      var l = raw.trim();
      if (/^#@(title|section)\b/.test(l)) heading = true;
      else if (/^@ask\b/.test(l) || (l && l[0] !== "#" && !/^@(show|draw)\b/.test(l))) {
        headings.push(heading);
        heading = false;
      }
    });
    init(src);
  };
})();
