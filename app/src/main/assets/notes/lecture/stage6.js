/* Stage engine 6: emoji actors. Docs: docs/LECTURE_STAGE6.md. Needs stage3.js.
 * #@part cat emoji sym=🐱 x=60 y=150 size=40 ... then #@do ID to cat x=200 s=1.5 ; to cat key="0:60,150,1,0;2:200,100,1.5,20;4:260,150,1,0" ; to cat t=1 (travel its path=)
 * An emoji is an actor: it keeps its place, can be scaled, turned, faded, moved along a path or through timed keyframes,
 * flipped, bounced, shaken, and can say a short caption. Emoji are drawn as text, so no image files are needed. */
(function (root) {
  if (root.wtStage6 || !root.wtStage3) return;
  var S3 = root.wtStage3, NS = "http://www.w3.org/2000/svg", has = Object.prototype.hasOwnProperty;
  function num(v, d) { return v !== undefined && isFinite(+v) ? +v : d; }
  function el(tag, at, g) { var e = document.createElementNS(NS, tag); for (var k in at) e.setAttribute(k, at[k]); g.appendChild(e); return e; }
  /* the characters that are allowed: any emoji, nothing that could become markup */
  function clean(s) { return String(s || "").replace(/[<>&"'\\\/]/g, "").slice(0, 16); }
  /* "t:x,y,scale,turn,opacity;..." sorted by time; missing values keep the one before */
  function keys(s) {
    var out = [];
    String(s || "").split(";").forEach(function (k) {
      var m = k.split(":"); if (m.length !== 2) return;
      var t = +m[0], v = m[1].split(",").map(Number); if (!isFinite(t) || v.length < 2 || !v.slice(0, 2).every(isFinite)) return;
      out.push({ t: t, x: v[0], y: v[1], s: isFinite(v[2]) ? v[2] : null, r: isFinite(v[3]) ? v[3] : null, o: isFinite(v[4]) ? v[4] : null });
    });
    out.sort(function (a, b) { return a.t - b.t; });
    var dflt = { s: 1, r: 0, o: 1 };
    out.forEach(function (k, i) { ["s", "r", "o"].forEach(function (f) { if (k[f] === null) k[f] = i ? out[i - 1][f] : dflt[f]; }); });
    return out;
  }
  function ease(u, kind) { u = Math.max(0, Math.min(1, u)); return kind === "linear" ? u : kind === "in" ? u * u : kind === "out" ? 1 - (1 - u) * (1 - u) : kind === "bounce" ? 1 - Math.abs(Math.cos(u * 3 * Math.PI)) * (1 - u) : u * u * (3 - 2 * u); }
  function at(ks, t, kind) {
    if (!ks.length) return null;
    if (t <= ks[0].t) return ks[0];
    var last = ks[ks.length - 1]; if (t >= last.t) return last;
    for (var i = 1; i < ks.length; i++) if (t <= ks[i].t) {
      var a = ks[i - 1], b = ks[i], u = ease((t - a.t) / Math.max(1e-6, b.t - a.t), kind);
      function mix(p, q, d) { return (p === null || q === null ? d : p + (q - p) * u); }
      return { x: a.x + (b.x - a.x) * u, y: a.y + (b.y - a.y) * u, s: mix(a.s, b.s, 1), r: mix(a.r, b.r, 0), o: mix(a.o, b.o, 1) };
    }
    return last;
  }
  function actor(p, g) {
    var sym = clean(p.sym) || "\u2753", size = num(p.size, 36), road = null, ks = keys(p.key), kind = p.ease || "smooth";
    var t = el("text", { "font-size": size, "text-anchor": "middle", "dominant-baseline": "central" }, g);
    t.textContent = sym;
    if (p.on && /^[MmLlHhVvCcSsQqTtAaZz0-9 .,\-]+$/.test(p.on)) road = el("path", { d: p.on, fill: "none", stroke: "none" }, g);
    var cap = el("text", { "font-size": 10, "font-weight": 700, "text-anchor": "middle", fill: "#e2e8f0", y: size * 0.75 }, g);
    cap.textContent = p.say || "";
    /* draw(cur, time): cur.t is the keyframe clock or the path position; cur.run plays the keyframes on its own clock */
    return { line: null, draw: function (s, time) {
      var X = 0, Y = 0, sc = 1, rot = 0, op = 1, flip = p.flip === "1" ? -1 : 1;
      if (ks.length) {
        var clock = s.run > 0 ? (p.loop === "1" ? time % Math.max(0.1, ks[ks.length - 1].t) : time) : s.t, k = at(ks, clock, kind);
        X = k.x; Y = k.y; sc = k.s; rot = k.r; op = k.o;
      } else if (road) {
        var L = road.getTotalLength(), q = road.getPointAtLength(Math.max(0, Math.min(1, s.t)) * L), q2 = road.getPointAtLength(Math.max(0, Math.min(1, s.t) * L - 1));
        X = q.x; Y = q.y; if (p.face === "1") rot = Math.atan2(q.y - q2.y, q.x - q2.x) * 180 / Math.PI;
      }
      /* bounce and shake are small repeating moves on top of the place */
      if (p.bounce) Y -= Math.abs(Math.sin(time * 6.283 / Math.max(0.2, num(p.bounce, 1)))) * num(p.height, 14);
      if (p.shake) X += Math.sin(time * 40) * num(p.shake, 2);
      if (p.pulse) sc *= 1 + Math.sin(time * 6.283 / Math.max(0.2, num(p.pulse, 1))) * 0.12;
      if (p.spin) rot += 360 * time / num(p.spin, 4);
      t.setAttribute("transform", "translate(" + X.toFixed(1) + " " + Y.toFixed(1) + ") rotate(" + rot.toFixed(1) + ") scale(" + (sc * flip).toFixed(3) + " " + sc.toFixed(3) + ")");
      t.setAttribute("opacity", Math.max(0, Math.min(1, op)).toFixed(2));
      cap.setAttribute("x", X.toFixed(1)); cap.setAttribute("y", (Y + size * 0.75 * sc).toFixed(1)); cap.textContent = p.say || "";
    }, live: false, continuous: !!(p.bounce || p.shake || p.pulse || p.spin || ks.length) };
  }
  root.wtStage6 = { actor: actor, keys: keys, at: at };
  S3.kinds.emoji = actor;
})(typeof window === "undefined" ? globalThis : window);
