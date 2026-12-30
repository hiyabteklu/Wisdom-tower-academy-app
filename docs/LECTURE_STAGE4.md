# Stage engine 4 (`assets/notes/lecture/stage4.js`)

General physics and freeform drawing. Needs `stage3.js` and a new build. The script gives the law; the engine solves it. Nothing is hard-coded per topic.

## sim: any mechanics, orbit, spring, charge, pendulum
`#@part s sim x=150 y=110 bodies="a:0,1,1,2,0;b:-1,0,2" ...` Body is `name:x,y,mass,vx,vy` in units (50 px = 1 unit, y up).
Keys: `force="a: -4*x, -9.8*m"` (fx,fy formulas of x y vx vy m t and any const), `consts="K=3,G=9.8"`, `link="a-b spring k L damp; a-ground rod L; a-b gravity G; a-b coulomb K"` (ground point: add gx gy), `g=` gravity, `drag=`, `walls=1 box="-3 -2 3 2" bounce=0.9`, `pin="a"`, `trail=1`, `vectors=1`, `names=1`.
`run` starts it, `to s k=1` restarts it. Checked here: spring and pendulum period, circular orbit, projectile range.

## Drawing
- `shape pts="0,0 50,0 25,40" closed=1 fill=gold dash=1`
- `curve fx="cos(u)" fy="sin(u)" u=0..6.28 arrow=1` (any parametric curve; formulas use u x a k t p)
- `arrows fx="2" fy="1" scale=30 text="F"` (vector from formulas; animate with `to a= k=`)
- `mark type=arc|dim|brace text="" ang= radius= w=`
- `table rows="V,I;1,2;2,4" cw rh` (`to t=n` shows n rows)
