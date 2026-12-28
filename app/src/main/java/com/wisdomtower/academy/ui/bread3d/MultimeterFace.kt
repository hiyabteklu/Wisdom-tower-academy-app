package com.wisdomtower.academy.ui.bread3d

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

/*
 * Shows assets/multimeter.html and adds behaviour on top of it.
 * Pass the measured value in [reading]. [onMode] reports the dial position.
 * The dial angle to mode mapping is read off the printed face; check it.
 */
private const val METER_JS = """
(function () {
  if (window.meter) return;
  var css = document.createElement('style');
  css.textContent = 'html,body{background:transparent!important;overflow:hidden}.hint{display:none}' +
    '.stage{min-height:0;padding:0;display:block}.instrument{width:100vw!important;filter:none!important}svg{touch-action:none}';
  document.head.appendChild(css);
  var angles = [0,29,57,86,102,116,139,155,172,187,203,220,240,272,297,322];
  var modes = ['OFF','DCV_600m','DCV','NCV','ACV_750','ACV_600','ACV','uA','mA_6','mA_60','A20','TEMP','HZ','DIODE','OHM','OHM_60M'];
  var units = ['','mV','V','','V','V','V','uA','mA','mA','A','\u00B0C','Hz','V','\u03A9','M\u03A9'];
  var svg = document.querySelector('svg');
  var knob = document.querySelector('#selector-knob');
  var handle = knob.querySelector('g');
  handle.removeAttribute('filter');
  svg.setAttribute('viewBox', '0 148 885 1279');
  var lcd = document.querySelector('text[font-size="132"]');
  var unit = document.querySelector('text[x="493"][y="344"]');
  var dc = document.querySelector('text[x="254"][y="458"]');
  var pos = 2, value = '0.000', held = false, range = 0, ac = false, stats = null;

  function draw() {
    var off = pos === 0;
    handle.setAttribute('transform', 'rotate(' + angles[pos] + ' 443 866)');
    knob.setAttribute('aria-valuenow', pos);
    var shown = value;
    if (stats && range) shown = String(range === 1 ? stats[1] : stats[0]);
    if (!held) lcd.textContent = off ? '' : shown;
    unit.textContent = off ? '' : units[pos];
    dc.textContent = off ? '' : (ac || modes[pos].indexOf('ACV') === 0 ? 'AC' : 'DC');
    var glyphs = lcd.parentNode.querySelectorAll('path');
    glyphs.forEach(function (p) { p.style.display = off ? 'none' : ''; });
  }
  function select(i) {
    if (i === pos) return;
    pos = i; held = false; ac = false; stats = null; range = 0;
    if (navigator.vibrate) navigator.vibrate(8);
    draw();
    Meter.mode(modes[pos]);
  }
  function angleOf(e) {
    var p = svg.createSVGPoint();
    p.x = e.clientX; p.y = e.clientY;
    var q = p.matrixTransform(svg.getScreenCTM().inverse());
    return (Math.atan2(q.x - 443, 866 - q.y) * 180 / Math.PI + 360) % 360;
  }
  function nearest(a) {
    var best = 0, gap = 999;
    angles.forEach(function (d, i) {
      var g = Math.abs((a - d + 540) % 360 - 180);
      if (g < gap) { gap = g; best = i; }
    });
    return best;
  }
  var dragging = false, turned = false, sx = 0, sy = 0, last = 0, acc = 0;
  function dist(e) {
    var p = svg.createSVGPoint();
    p.x = e.clientX; p.y = e.clientY;
    var q = p.matrixTransform(svg.getScreenCTM().inverse());
    return Math.hypot(q.x - 443, q.y - 866);
  }
  svg.addEventListener('pointerdown', function (e) {
    if (dist(e) > 200) return;
    dragging = true; turned = false; sx = e.clientX; sy = e.clientY;
    last = angleOf(e); acc = angles[pos];
    svg.setPointerCapture(e.pointerId);
  });
  svg.addEventListener('pointermove', function (e) {
    if (!dragging || (!turned && Math.hypot(e.clientX - sx, e.clientY - sy) < 5)) return;
    turned = true;
    var a = angleOf(e), d = (a - last + 540) % 360 - 180;
    last = a;
    if (dist(e) < 25) return;
    acc = (acc + d + 360) % 360;
    select(nearest(acc));
    handle.setAttribute('transform', 'rotate(' + acc + ' 443 866)');
  });
  svg.addEventListener('pointerup', function () {
    if (dragging && !turned) select((pos + 1) % angles.length);
    dragging = false; draw();
  });
  svg.addEventListener('pointercancel', function () { dragging = false; draw(); });

  function press(id, action) {
    document.getElementById(id).addEventListener('click', function () {
      if (pos === 0) return;
      action(); draw();
    });
  }
  press('button-hold', function () { held = !held; });
  press('button-select', function () { ac = !ac; Meter.mode(modes[pos] + (ac ? ':AC' : '')); });
  press('button-max-min', function () {
    range = (range + 1) % 3;
    var n = parseFloat(value);
    if (range && !stats && !isNaN(n)) stats = [n, n];
    if (!range) stats = null;
  });

  var timer = 0;
  window.meter = {
    set: function (v) {
      value = v;
      var n = parseFloat(v);
      if (stats && !isNaN(n)) stats = [Math.min(stats[0], n), Math.max(stats[1], n)];
      if (!timer) timer = setTimeout(function () { timer = 0; draw(); }, 250);
    }
  };
  draw();
  Meter.mode(modes[pos]);
})();
"""

private class MeterBridge(private val view: WebView, private val report: () -> (String) -> Unit) {
    @JavascriptInterface
    fun mode(name: String) {
        view.post { report()(name) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun MultimeterFace(reading: String, modifier: Modifier = Modifier, onMode: (String) -> Unit = {}) {
    val mode by rememberUpdatedState(onMode)
    val value by rememberUpdatedState(reading)
    fun push(view: WebView) = view.evaluateJavascript("window.meter && meter.set(${JSONObject.quote(value)})", null)

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(Color.TRANSPARENT)
                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                settings.javaScriptEnabled = true
                settings.offscreenPreRaster = true
                addJavascriptInterface(MeterBridge(this) { mode }, "Meter")
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript(METER_JS) { push(view) }
                    }
                }
                loadUrl("file:///android_asset/multimeter.html")
            }
        },
        update = { view ->
            reading.let { push(view) }
        },
        onRelease = { it.destroy() }
    )
}
