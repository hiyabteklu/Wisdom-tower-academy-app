polish = "app/src/main/assets/notes/lecture/zz-polish.js"

def sub(f, a, b, n=1):
    s = open(f).read()
    assert s.count(a) == n, (f, a, s.count(a))
    open(f, "w").write(s.replace(a, b))

# the page now holds only one section, so a beat's place among the page children is no longer its beat number.
# lecture.js puts the number on every beat as data-i; use it for the spoken-line timing and the text lookup.
sub(polish,
    "var live = !beat.classList.contains(\"still\"), i = Array.prototype.indexOf.call(lesson.children, beat);",
    "var live = !beat.classList.contains(\"still\"), i = beat.dataset.i !== undefined ? Number(beat.dataset.i) : Array.prototype.indexOf.call(lesson.children, beat);")
