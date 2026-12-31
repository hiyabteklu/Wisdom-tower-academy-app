js = "app/src/main/assets/notes/lecture.js"

def sub(f, a, b, n=1):
    s = open(f).read()
    assert s.count(a) == n, (f, a, s.count(a))
    open(f, "w").write(s.replace(a, b))

# Runs AFTER patch_fast_player.py (it relies on its one-screen page, "looking" stub and data-i).
# 1) no "Back to where it is playing" button: the page never scrolls away from the playback now
sub(js, 'liveBtn = stage.appendChild(button("golive", "Back to where it is playing", function () {',
    'liveBtn = stage.appendChild(button("golive", "", function () {')
sub(js, ".golive{display:none;position:absolute;", ".golive{display:none!important;position:absolute;")

# 2) swipe on the screen = a second progress bar. Vertical drag: up goes forward, down goes back.
#    About 4 seconds of lecture per 10 px at slow drag, and the speed of the finger adds to it.
#    Only the time bar and the label move while dragging; the jump (one cheap redraw of one section) happens on release.
sub(js, '  scroller.addEventListener("click", function () { if (hud.classList.contains("off")) wake(); else if (playing) hide(); });',
    '''  scroller.addEventListener("click", function () { if (hud.classList.contains("off")) wake(); else if (playing) hide(); });
  var sw = null;
  function swipeTime(dy, dt) {
    var fast = Math.min(3, 1 + Math.abs(dy) / Math.max(40, dt) * 1.2);
    return -dy * 0.4 * fast * rate;
  }
  scroller.addEventListener("touchstart", function (e) {
    if (e.touches.length !== 1 || quizEl) { sw = null; return; }
    sw = { y: e.touches[0].clientY, t: Date.now(), base: nowAt(), moved: false, to: 0 };
  }, { passive: true });
  scroller.addEventListener("touchmove", function (e) {
    if (!sw || e.touches.length !== 1) return;
    var dy = e.touches[0].clientY - sw.y;
    if (!sw.moved && Math.abs(dy) < 14) return;
    sw.moved = true;
    dragging = true;
    var all = total();
    sw.to = Math.max(0, Math.min(all - 0.01, sw.base + swipeTime(dy, Date.now() - sw.t)));
    wake();
    progress(sw.to);
    if (e.cancelable) e.preventDefault();
  }, { passive: false });
  function endSwipe(cancel) {
    if (!sw) return;
    var s = sw;
    sw = null;
    if (!s.moved) return;
    dragging = false;
    if (cancel) { progress(); return; }
    seek(beatAt(s.to));
    wake();
  }
  scroller.addEventListener("touchend", function () { endSwipe(false); }, { passive: true });
  scroller.addEventListener("touchcancel", function () { endSwipe(true); }, { passive: true });''')

# the page can never scroll by itself now, so the old "student is scrolling" detector must not fire
sub(js, '  scroller.addEventListener("touchmove", function (e) { if (Math.abs(e.touches[0].clientY - downY) > 14) looking(); }, { passive: true });\n  scroller.addEventListener("wheel", looking, { passive: true });\n', '')

# 3) saved position keeps working: remember(i) is already called on every playAt and seek, and open() resumes from `at`.
#    Reset: restart button / bar to 0 both go through seek(0), which saves position 0. Nothing else to change.
