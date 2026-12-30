# Stage commands (animation)

```
#@stage ID [upgrade]
#@part NAME KIND key=value
#@do ID verb part key=value ; verb part
```

Canvas 300 by 220. `upgrade` hides the older #@fx and #@on lines that follow (until the next title, section, figure or drawing), so older apps still show them.

Kinds: path (d), circle (radius), ellipse (rx ry), box (w h round), tri, text, cap, coil, swarm (on=path or area="x y w h", n, size, mode=flow).

Keys: x y s r, color, fill, width, soft=1 (shading), label lx ly font ink, group, hidden=1, in=PARENT (joint), on=path with t=0..1 (travel).

Verbs: show, hide, focus a,b (alone clears), run, stop, to (x y s r a t d color), loop (x y s r per spin; `loop part` stops), say part text="..", cam x y w h (`cam` alone resets). Add after=seconds to delay.

Colours: gold cyan pink green violet white grey red orange blue brown skin dark teal.

## Engine 2 (app versionCode 8 and later; older apps draw nothing for these)

- `draw part [dur=1.5]` traces a path, shape, plot or vector.
- `plot fn=sine|cosine|square|triangle|decay|rise|line|parabola x y w amp cycles ph speed`: x,y is the left end of the zero line. Tween amp, cycles, ph with `to`. speed (cycles per second) travels while running.
- `vector x y vx vy`: arrow in canvas pixels (vy negative is up). Tween with `to`.
- `field type=spread|source|rotation|vortex|uniform|shear|saddle|charges|wires x y k ang q="x,y,q;..." area="x y w h" gap dots`: arrows and particles computed from the formula. `run` moves the particles.
- `probe of=FIELD x y radius mode=flux|circ ratio=1`: live net outflow or circulation round a circle. Tween x, y, radius.
- `paddle of=FIELD x y`: turns at half the local curl while running.
- 50 canvas px = 1 unit. Declare the field before its probe and paddle.

Also fixed: `loop part t=1 per=4` now travels along `on=` continuously, `focus` accepts part names, and `on=` parts no longer offset twice.
