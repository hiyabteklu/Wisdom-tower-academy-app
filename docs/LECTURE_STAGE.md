# Stage commands (animation only)

Content and speech rules stay in the content manual. Older apps show nothing for these commands, so publish only after the update is out.

```
#@stage ID
#@part NAME KIND key=value
#@do ID verb part key=value ; verb part
#@draw none
Spoken line.
```

Canvas 300 by 220. Put each `#@do` directly above the line it illustrates.

| Kind | Keys |
|---|---|
| path | d |
| box | x y w h |
| tri, coil, cap | x y; coil and cap take of=SWARM for glow and signs |
| text | x y label |
| swarm | on=path, n (30 at most), mode=flow (default swings to and fro) |

All parts: color, group, label, lx, ly, hidden=1.

| Verb | Effect |
|---|---|
| show, hide | fade a part in or out |
| focus a,b | dim other groups; `focus` alone clears |
| run, stop | start or stop a swarm |
| to part x= y= s= a= d= | move, scale, set swing size, or morph a path |
| after=N | delay an action by N seconds |

Use a stage when parts move, change or interact. Keep kit figures for tables and lists.
