/* Step actions: #@step fig label|value part "text"   #@step fig move part dx dy   #@step fig flow part
 * Each becomes a "show" step (so the part name is still checked) plus a hidden marker read here. */
(function (root) {
  var LINE = /^\s*#@step\s+(\S+)\s+(label|value|move|flow)\s+(\S+)\s*(.*)$/;
  function compile(src) {
    var out = [], check = [], errors = [];
    String(src).split("\n").forEach(function (line, i) {
      var m = line.match(LINE);
      if (!m) { out.push(line); check.push(line); return; }
      var rest = m[4].trim().replace(/^"(.*)"$/, "$1");
      var wrong = (m[2] === "label" || m[2] === "value") ? (!rest && m[2] + " needs text") :
        m[2] === "move" ? (!/^-?\d+\s+-?\d+$/.test(rest) && "move needs two numbers") : (rest && "flow takes no extra words");
      if (wrong) { errors.push({ line: i + 1, message: wrong }); out.push(""); check.push(""); return; }
      var show = "#@step " + m[1] + " show " + m[3];
      check.push(show);
      out.push(show, "#@emoji kitact:" + [m[1], m[2], m[3], rest].join(" "));
    });
    return { script: out.join("\n"), check: check.join("\n"), errors: errors };
  }
  root.wtActions = { compile: compile };
  if (!root.wtLectureInit || root.wtActionsReady) return;
  root.wtActionsReady = true;

  var lesson = null;
  function apply(spec) {
    var w = spec.split(" "), rest = w.slice(3).join(" ");
    Array.prototype.forEach.call(lesson.querySelectorAll("[data-fig]"), function (fig) {
      if (fig.getAttribute("data-fig") !== w[0]) return;
      Array.prototype.forEach.call(fig.querySelectorAll("[data-part]"), function (p) {
        if (p.getAttribute("data-part") !== w[2]) return;
        if (w[1] === "move") {
          p.style.transition = "transform .8s ease";
          p.style.transform = "translate(" + w[3] + "px," + w[4] + "px)";
        } else if (w[1] === "flow") {
          Array.prototype.forEach.call(p.querySelectorAll("path"), function (line) {
            line.style.animation = "none";
            line.style.strokeDasharray = "6 4";
            if (line.animate) line.animate([{ strokeDashoffset: 20 }, { strokeDashoffset: 0 }], { duration: 700, iterations: Infinity });
          });
        } else if (w[1] === "value" && p.querySelector("text")) {
          p.querySelector("text").textContent = rest;
        } else {
          var tag = p.querySelector("text[data-tag]");
          if (!tag) {
            var box = p.getBBox();
            tag = document.createElementNS("http://www.w3.org/2000/svg", "text");
            tag.setAttribute("data-tag", "1");
            tag.setAttribute("x", Math.max(30, Math.min(270, box.x + box.width / 2)));
            tag.setAttribute("y", Math.max(10, box.y - 4));
            tag.setAttribute("text-anchor", "middle");
            tag.setAttribute("font-size", "10");
            tag.setAttribute("font-weight", "700");
            tag.setAttribute("fill", "#fde047");
            p.appendChild(tag);
          }
          tag.textContent = rest;
        }
      });
    });
  }
  function seen(node) {
    if (node.nodeType !== 1 || !node.classList.contains("emoji") || node.textContent.indexOf("kitact:") !== 0) return;
    node.style.setProperty("display", "none", "important");
    apply(node.textContent.slice(7));
  }
  var init = root.wtLectureInit;
  root.wtLectureInit = function (src) {
    var made = compile(src);
    init(made.script);
    root.wtKitErrors = (root.wtKitErrors || []).concat(made.errors);
    var host = document.getElementById("wtlecture");
    if (!lesson && host && host.shadowRoot) {
      lesson = host.shadowRoot.querySelector(".lesson");
      new MutationObserver(function (changes) {
        changes.forEach(function (c) { Array.prototype.forEach.call(c.addedNodes, seen); });
      }).observe(lesson, { childList: true, subtree: true });
    }
  };
})(typeof window === "undefined" ? globalThis : window);
