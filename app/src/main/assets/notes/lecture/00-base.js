/* Base for every kit file in this folder. A kit calls wtKit("name.type", function (items, options) { return svg body; }). */
(function (root) {
  var TYPES = {};
  root.wtKit = function (type, draw) { TYPES[type] = draw; };
  function args(s) {
    var o = { _: [] }, re = /(\w+)=("[^"]*"|\S+)|(\S+)/g, m;
    while ((m = re.exec(s))) if (m[1]) o[m[1]] = m[2].replace(/^"|"$/g, ""); else o._.push(m[3]);
    return o;
  }
  function compile(src) {
    var lines = String(src).split("\n"), out = [], scenes = {}, errors = [], figs = {}, made = 0;
    for (var i = 0; i < lines.length; i++) {
      var l = lines[i].trim(), fig = l.match(/^#@fig\s+(\S+)\s*(.*)$/), step = l.match(/^#@step\s+(\S+)\s+(show|hide|focus|reset)\s*(\S*)$/);
      if (fig && TYPES.hasOwnProperty(fig[1])) {
        var items = [], at = i + 1;
        while (i + 1 < lines.length && /^\s*#@\+/.test(lines[i + 1])) items.push(args(lines[++i].trim().slice(3)));
        try {
          var o = args(fig[2]), name = "lk-" + (++made), id = o.id || name, body = TYPES[fig[1]](items, o);
          figs[id] = (body.match(/data-part="[^"]*"/g) || []).map(function (s) { return s.slice(11, -1); });
          scenes[name] = (function (b) { return function () { return b; }; })('<g data-fig="' + id + '">' + body + "</g>");
          out.push("#@art " + name);
        } catch (e) { errors.push({ line: at, message: fig[1] + ": " + e.message }); }
      } else if (step && figs[step[1]]) {
        if (step[2] !== "reset" && figs[step[1]].indexOf(step[3]) < 0) errors.push({ line: i + 1, message: "no part named " + step[3] });
        else out.push("#@emoji kitstep:" + step.slice(1).join(" "));
      } else out.push(lines[i]);
    }
    return { script: out.join("\n"), scenes: scenes, errors: errors };
  }
  root.wtKitBase = { compile: compile };
  if (!root.wtLectureInit || !root.wtArtScenes) return;
  var init = root.wtLectureInit;
  root.wtLectureInit = function (src) {
    var made = compile(src);
    Object.keys(made.scenes).forEach(function (k) { root.wtArtScenes[k] = made.scenes[k]; });
    init(made.script);
    root.wtKitErrors = (root.wtKitErrors || []).concat(made.errors);
  };
})(typeof window === "undefined" ? globalThis : window);
