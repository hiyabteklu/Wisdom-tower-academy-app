import sys
p = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/assets/notes/lecture.js"
s = open(p, encoding="utf-8").read()

def sub(old, new):
    global s
    assert s.count(old) == 1, (s.count(old), old[:60])
    s = s.replace(old, new)

# 1. an answer (right or wrong) resumes the lecture by itself
sub('''    var d = el("div", "choices");
    b.choices.forEach(function (o) {
      o = o.trim();
      var right = o[0] === "*";
      var btn = d.appendChild(el("button", "", o.replace(/^\\*/, "")));
      btn.onclick = function (e) {
        e.stopPropagation();
        btn.className = right ? "right" : "bad";
        sound(right ? "win" : "wrong");
        say(right ? "Correct. Press play to continue." : "Not this one. Try again.");
      };
    });''', '''    var d = el("div", "choices"), answered = false, correct = [];
    b.choices.forEach(function (o) {
      o = o.trim();
      var right = o[0] === "*";
      var btn = d.appendChild(el("button", "", o.replace(/^\\*/, "")));
      if (right) correct.push(btn);
      btn.onclick = function (e) {
        e.stopPropagation();
        if (answered) return;
        answered = true;
        btn.className = right ? "right" : "bad";
        correct.forEach(function (c) { c.className = "right"; });
        sound(right ? "win" : "wrong");
        /* an old question the student scrolled back to does not move the lecture */
        if (beats[at] !== b || ended) return;
        halt();
        flush();
        waiting = true;
        setPlaying(false);
        say(right ? "Correct!" : "Not this one. The right answer is in green.");
        timer = setTimeout(resume, 1800);
      };
    });''')

# 2. pause (also: app hidden, Voice button, close) cancels the countdown
sub('''  function pause() {
    if (!playing) return;''', '''  function pause() {
    if (!playing) {
      if (waiting) { halt(); say("Press play to continue."); }
      return;
    }''')

# 3. no answer in 10 seconds: carry on
sub('''      say("Your turn: pick an answer, then press play.");
      return;
    }
    if (at < beats.length - 1) return playAt(at + 1);
    flush();''', '''      say("Your turn: pick an answer. The lecture continues in 10 seconds.");
      timer = setTimeout(resume, 10000);
      return;
    }
    if (at < beats.length - 1) return playAt(at + 1);
    finish();
  }
  /* go on after a question */
  function resume() {
    if (at < beats.length - 1) return playAt(at + 1, true);
    waiting = false;
    finish();
  }
  function finish() {
    flush();''')
open(p, "w", encoding="utf-8").write(s)
