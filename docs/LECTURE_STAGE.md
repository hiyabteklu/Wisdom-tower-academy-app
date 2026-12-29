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
