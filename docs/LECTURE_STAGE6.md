# Stage engine 6: emoji actors (`assets/notes/lecture/stage6.js`)

An emoji is a character on the stage. It stays until hidden, and it can move, grow, turn, fade and follow a path. Any emoji is allowed. Needs `stage3.js` and a new build.

`#@part cat emoji sym=🐱 x=0 y=0 size=36 say="cat"`

## Move it
- Keyframes: `key="time:x,y,scale,turn,opacity;..."` in seconds, canvas pixels. Missing scale, turn or opacity default to 1, 0, 1 or keep the one before. Example: `key="0:40,150;2:200,100,1.5,20;4:260,150,1,0,0"`.
- Play them with `run` (own clock) or scrub with `to cat t=2`. `loop=1` repeats. `ease=smooth|linear|in|out|bounce`.
- Path: `on="M20 150 Q150 20 280 150"`, then `to cat t=1` travels it. `face=1` turns the emoji along the path.

## Behaviours (repeat while it is on stage)
`bounce=1` (seconds per hop) `height=14`, `shake=3`, `pulse=1`, `spin=4` (seconds per turn), `flip=1` mirrors it. `say="words"` shows a caption under it.
Show and hide with `show` and `hide`, as with any part.

## Not verified
Keyframe and path maths were tested here. I did not see an emoji render on a phone, and emoji look different on each Android version.
The older `#@emoji` big pop-up is unchanged.
