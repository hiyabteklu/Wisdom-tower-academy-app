# Stage engine 7

`#@part ID KIND x= y= key=value`, then `#@do ID run part` (repeats) or `#@do ID to part t=1` (one pass).

| Kind | Keys (x y is the lower left of the graph) |
|---|---|
| transient | type=rc/rl/rlc volt res cap ind w h |
| ac | res ind cap freq w h (x y = left end of zero line) |
| bjt | vcc rc beta ib swing (uA) w h |
| unitcircle | size w (x y = circle centre) |
| medium | mode=transverse/long amp w |

Values are plain numbers in SI units; `cap=0.000001` is 1 uF. Not yet viewed on a phone.
