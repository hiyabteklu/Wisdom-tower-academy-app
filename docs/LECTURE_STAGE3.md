# Stage engine 3 (`assets/notes/lecture/stage3.js`)

Extra `#@part` kinds for `#@stage`. Needs a new app build. `to`, `draw`, `run`, `show`, `hide` work as before.
Animate with `to`: `a k t ph ang radius cycles x y s r`. Formulas use `x a k t p pi e`, `+ - * / ^`, `sin cos tan exp ln log sqrt abs sign floor atan step sinc`. No spaces needed; write `2*x`, not `2x`.

| Kind | Keys |
|---|---|
| graph | x y (bottom left), w h, xr=0..10, yr=-1..1, xl yl |
| func | same box and ranges, f="a*sin(k*x+p)", g= for a parametric curve (x=f, y=g, u=0..6.28), shade=0..3, rect=1 (cycles = rectangles), dot=1, tangent=1 (at x=t) |
| solid | shape=axes, vector (q="1,1,0;0,1,1"), cube, sphere, cylinder, surface (f uses x z), helix, emwave; size, tilt, ang, speed |
| phasor | radius, ang, speed, wave=1, w, cycles |
| symbol | type=resistor inductor capacitor battery vsource acsource isource diode zener led lamp ground switch npn pnp nmos pmos opamp and or not nand nor xor; turn with r= |
| readout | f, pre, unit, places |

```
#@stage d1
#@part ax graph x=40 y=190 xr=0..6 yr=0..36 xl=x yl=y
#@part c func x=40 y=190 xr=0..6 yr=0..36 f=x^2 tangent=1 t=1 color=gold
#@do d1 draw ax
#@do d1 draw c dur=2
#@do d1 to c t=5
```
