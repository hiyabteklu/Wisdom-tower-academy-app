/* Dogfight layer for sky_recall.html: answer ships spread around you, a far-off air battle, stick to look, FIRE to shoot. */
(function(){
const tune=new Audio('../backgrounds/lecture_bg_music.mp3');tune.loop=true;tune.volume=.3;
const store=(k,v)=>{try{if(v===undefined)return localStorage.getItem(k);localStorage.setItem(k,v)}catch(e){}return null};
const mk=(tag,css)=>{const e=document.createElement(tag);e.style.cssText=css;return e};
const pill='background:#0f172acc;border:1px solid #7dd3fc77;border-radius:20px;color:#fff;font-size:15px;padding:5px 11px';
let muted=store('wdMute')==='1';const btn=mk('button',pill);
function sound(){btn.textContent=muted?'\uD83D\uDD07':'\uD83D\uDD0A';btn.setAttribute('aria-label',muted?'Unmute music':'Mute music');if(muted||document.hidden)tune.pause();else tune.play().catch(()=>{})}
btn.onclick=()=>{muted=!muted;store('wdMute',muted?'1':'0');sound()};
const FEEL=[['Low',.7,8],['Medium',1.1,12],['High',1.6,18]];let feel=+(store('wdFeel')??1);const fb=mk('button',pill);
const named=()=>fb.textContent='Steer: '+FEEL[feel][0];fb.onclick=()=>{feel=(feel+1)%3;store('wdFeel',feel);named()};named();
$('bar').insertBefore(btn,$('l'));$('bar').insertBefore(fb,$('l'));document.addEventListener('visibilitychange',sound);addEventListener('pointerdown',()=>{if(!muted&&tune.paused)sound()});sound();

/* worlds, drawn by a terrain shader */
const NAMES_E=['Desert','City at Dusk','Ocean','Forest','Snow Mountains'];
const vs='attribute vec2 p;void main(){gl_Position=vec4(p,0.,1.);}';
const fs=`precision highp float;uniform vec2 res;uniform float time,dist,hor,F,e,yaw;
float H(vec2 p){p=fract(p*vec2(.1031,.1030));p+=dot(p,p.yx+33.33);return fract((p.x+p.y)*p.x);}
float N(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(H(i),H(i+vec2(1,0)),f.x),mix(H(i+vec2(0,1)),H(i+1.),f.x),f.y);}
float fbm(vec2 p){float a=.5,s=0.;for(int i=0;i<4;i++){s+=a*N(p);p=p*2.03+7.1;a*=.5;}return s;}
float h(vec2 p){float side=smoothstep(3.,18.,abs(p.x));
if(e<.5){float d=fbm(p*.045);return -1.+side*7.*d*d+.25*(1.-abs(sin(p.x*.5+p.y*.22+d*9.)))*d;}
if(e<1.5){vec2 c=floor(p/5.),f=fract(p/5.);float in_=step(.18,f.x)*step(f.x,.82)*step(.18,f.y)*step(f.y,.82);return in_*(.6+H(c)*H(c+3.)*11.*(.25+.75*side));}
if(e<2.5)return .18*sin(p.x*.7+time*1.3)*sin(p.y*.5+time)+.35*N(p*.45+time*.4);
if(e<3.5){vec2 c=floor(p/1.5),f=fract(p/1.5)-.5;float g=fbm(p*.05)*4.*side;return g+max(0.,1.-length(f+(vec2(H(c),H(c+9.))-.5)*.4)*2.1)*(1.+1.6*H(c+5.));}
float r=1.-abs(2.*fbm(p*.045)-1.);return -1.+side*13.*r*r*r+fbm(p*.3)*.5;}
vec3 sun(){return normalize(e<.5?vec3(.5,.45,.7):e<1.5?vec3(.6,.12,.8):vec3(-.5,.4,.75));}
vec3 sky(vec3 d){vec3 top=e<.5?vec3(.18,.42,.75):e<1.5?vec3(.04,.06,.18):vec3(.16,.38,.72),low=e<.5?vec3(.93,.78,.6):e<1.5?vec3(.85,.42,.34):vec3(.72,.84,.93);
vec3 c=mix(low,top,pow(clamp(d.y*2.2,0.,1.),.6));float s=max(dot(d,sun()),0.);c+=vec3(1.,.8,.5)*(pow(s,600.)*2.+pow(s,12.)*.3);
if(d.y>.01){float k=smoothstep(.48,.78,fbm(d.xz/(d.y+.08)*1.3+time*.02));c=mix(c,mix(low,vec3(1.),e>.5&&e<1.5?.1:.8),k*.8*smoothstep(.01,.12,d.y));}return c;}
void main(){vec2 px=vec2(gl_FragCoord.x,res.y-gl_FragCoord.y);vec3 d=normalize(vec3((px.x-res.x*.5)/F,(hor-px.y)/F,1.)),o=vec3(0.,e>.5&&e<1.5?9.:6.5,dist);
d.xz=vec2(d.x*cos(yaw)+d.z*sin(yaw),d.z*cos(yaw)-d.x*sin(yaw));
float t=1.,last=1.;bool hit=false;for(int i=0;i<90;i++){vec3 p=o+d*t;if(p.y<h(p.xz)){hit=true;break;}if(d.y>0.&&p.y>14.)break;last=t;t+=max(.22,t*.032);if(t>130.)break;}
vec3 c=sky(d);if(hit){for(int i=0;i<6;i++){float m=(last+t)*.5;vec3 p=o+d*m;if(p.y<h(p.xz))t=m;else last=m;}
vec3 p=o+d*t,L=sun();float y=h(p.xz),q=.12+t*.004;vec3 n=normalize(vec3(y-h(p.xz+vec2(q,0.)),q,y-h(p.xz+vec2(0.,q))));
float sh=1.;for(int i=1;i<9;i++){vec3 s=p+L*float(i)*float(i)*.18;if(s.y<h(s.xz)){sh=.35;break;}}
float dif=max(dot(n,L),0.)*sh,g=fbm(p.xz*1.7);vec3 col;
if(e<.5)col=mix(vec3(.62,.36,.17),vec3(.9,.68,.42),g+.04*sin(p.x*6.+p.z*3.+g*8.));
else if(e<1.5){col=mix(vec3(.13,.14,.18),vec3(.32,.33,.4),H(floor(p.xz/5.)));}
else if(e<3.5&&e>2.5)col=mix(vec3(.03,.13,.05),vec3(.2,.36,.12),g);
else col=mix(vec3(.27,.27,.32),vec3(.95,.97,1.),smoothstep(.45,.75,n.y+g*.3));
col*=vec3(.3,.36,.48)+vec3(1.15,1.,.82)*dif;
if(e>.5&&e<1.5){vec2 w=vec2((abs(n.x)>.5?p.z:p.x)*2.2,p.y*2.);if(n.y<.6&&p.y>.3&&fract(w.x)>.35&&fract(w.y)>.4&&H(floor(w))>.55)col=vec3(1.,.76,.38);
if(p.y<.15){float lane=abs(mod(p.x+2.5,5.)-2.5);col=vec3(.07)+vec3(1.,.7,.3)*step(lane,.18)*step(.5,fract(p.z*.4))*.9;}}
if(e>1.5&&e<2.5){vec3 r=reflect(d,n);r.y=abs(r.y);float fr=.03+.97*pow(1.-max(dot(-d,n),0.),5.);col=mix(vec3(.01,.17,.27),sky(r),fr)+vec3(1.,.85,.6)*pow(max(dot(r,L),0.),120.)*1.5;}
c=mix(sky(normalize(vec3(d.x,.015,d.z))),col,exp(-t*t*.00016));}
vec2 v=px/res-.5;c*=1.-.35*dot(v,v);gl_FragColor=vec4(pow(c,vec3(.92)),1.);}`;
const land=document.createElement('canvas'),x3=land.getContext('webgl');let U=null,q3=1;
try{const pr=x3.createProgram();[[x3.VERTEX_SHADER,vs],[x3.FRAGMENT_SHADER,fs]].forEach(([ty,src])=>{const s=x3.createShader(ty);x3.shaderSource(s,src);x3.compileShader(s);x3.attachShader(pr,s)});x3.linkProgram(pr);
if(x3.getProgramParameter(pr,x3.LINK_STATUS)){x3.useProgram(pr);x3.bindBuffer(x3.ARRAY_BUFFER,x3.createBuffer());x3.bufferData(x3.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),x3.STATIC_DRAW);const a=x3.getAttribLocation(pr,'p');x3.enableVertexAttribArray(a);x3.vertexAttribPointer(a,2,x3.FLOAT,false,0,0);U={};['res','time','dist','hor','F','e','yaw'].forEach(n=>U[n]=x3.getUniformLocation(pr,n))}}catch(e){}
let env=0,wipe=0,banner=2,slow=0,view=0;
function scene(dt){
if(!U){const q=g.createLinearGradient(0,0,0,H);q.addColorStop(0,'#2a6fc0');q.addColorStop(.5,'#e8c9a0');q.addColorStop(1,'#3a3022');g.fillStyle=q;g.fillRect(-20,-20,W+40,H+40);return}
slow=slow*.95+dt*.05;if(slow>.034&&q3>.55){q3-=.15;slow=.02}
const k=.8*q3,w=Math.round(W*k),h=Math.round(H*k);if(land.width!==w||land.height!==h){land.width=w;land.height=h;x3.viewport(0,0,w,h)}
x3.uniform2f(U.res,w,h);x3.uniform1f(U.time,clock%600);x3.uniform1f(U.dist,dist%3000);x3.uniform1f(U.hor,cy*k);x3.uniform1f(U.F,F*k);x3.uniform1f(U.e,env);x3.uniform1f(U.yaw,view/(F*1.5));x3.drawArrays(x3.TRIANGLES,0,3);g.drawImage(land,-8,-8,W+16,H+16)}

/* controls: fixed stick on the left, fire and chase on the right */
let ax=0,ay=0,ry=0,vx0=0,vy0=0,lock=-1,near=0,chase=false,born=0,nag=0,bit=[],foe=[],qb=200;
J.onpointerup=J.onpointercancel=()=>{jid=null;ax=ay=0;$('k').style.transform=''};
function drag(e){const r=J.getBoundingClientRect();let a=(e.clientX-r.left-60)/46,b=(e.clientY-r.top-60)/46;const m=Math.max(1,Math.hypot(a,b));a/=m;b/=m;const n=Math.hypot(a,b),k=n<.1?0:Math.pow((n-.1)/.9,1.4)/n;ax=a*k;ay=b*k;$('k').style.transform=`translate(${a*40}px,${b*40}px)`}
J.onpointerdown=e=>{jid=e.pointerId;J.setPointerCapture(jid);drag(e)};J.onpointermove=e=>{if(e.pointerId===jid)drag(e)};
J.style.left='18px';
const round=(txt,size,bottom,bg)=>{const b=mk('button','position:fixed;right:18px;bottom:'+bottom+'px;width:'+size+'px;height:'+size+'px;border-radius:50%;z-index:4;border:2px solid #fff9;background:'+bg+';color:#fff;font-weight:800;touch-action:none;box-shadow:0 6px 14px #0008');b.textContent=txt;document.body.appendChild(b);return b};
const fire=round('FIRE',92,44,'#dc2626dd'),gas=round('CHASE',62,152,'#d97706cc');
gas.onpointerdown=e=>{gas.setPointerCapture(e.pointerId);chase=true};gas.onpointerup=gas.onpointercancel=()=>chase=false;
fire.onpointerdown=()=>{if(state!=='read'||t<.6)return;if(lock<0){nag=1.6;return}aim=lock;state='shot';t=0};

/* the four answer ships sit on a strip much wider than the screen */
function layout(){qb=$('q').getBoundingClientRect().bottom;J.style.bottom='44px';const top=qb+52,gap=clamp(H-qb-300,100,150);
foe=[0,1,2,3].map(i=>{const e=Math.min(1,(clock-born)*1.3),s=1-Math.pow(1-e,3),wx=[-1.1,-.36,.38,1.12][i]*W+Math.sin(clock*.7+i*2)*9;return{wx,x:W/2+wx-view,y:top+(i%2?gap:gap*.15)+Math.sin(clock*.9+i)*6-(1-s)*80,s:(.3+.7*s)*(1+near*.14)}});return[top,gap]}
const intro0=intro;intro=function(){intro0();state='read';t=0;born=clock;lock=-1;const s=layout();if(!ry)ry=s[0]+s[1]*.6};

function burst(x,y,cols,n){for(let i=0;i<n;i++){const a=rnd(0,6.28),v=rnd(50,380);bit.push({x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v,l:rnd(.4,1.2),r:rnd(2,9),c:cols[i%cols.length]})}}
function hit(){chosen=aim;const ok=opts[aim].ok,f=foe[aim];state=ok?'pass':'crash';t=0;burst(f.x,f.y,['#fff7c2','#fb923c','#ef4444','#475569'],90);
if(ok){killed++;best=Math.max(best,++combo);A&&A.sfx('hit')}else{lives--;combo=0;shake=1;A&&A.sfx('wrong');$('l').textContent='\u2665'.repeat(Math.max(0,lives))}}

/* an answer flag towed under its ship: the text panel stays still, only the tail flutters */
function flag(i){const f=foe[i],o=opts[i],w=W*.4*f.s,h=46*f.s,x=f.x-w/2,y=f.y+30*f.s,end=state==='pass'||state==='crash';
if(end&&i===chosen&&!o.ok)g.globalAlpha=Math.max(.35,1-t);else if(end&&!o.ok)g.globalAlpha=.35;
const col=end?(o.ok?'#22c55e':i===chosen?'#ef4444':'#64748b'):i===lock?'#22d3ee':'#f59e0b';
g.strokeStyle='#e2e8f0';g.lineWidth=1.2;g.beginPath();g.moveTo(f.x,f.y+6);g.lineTo(x+8,y);g.moveTo(f.x,f.y+6);g.lineTo(x+w-8,y);g.stroke();
const wave=k=>Math.sin(clock*7+i+k)*3;g.fillStyle=col;g.beginPath();g.moveTo(x+w-1,y);g.lineTo(x+w+18*f.s,y+wave(0));g.lineTo(x+w+9*f.s,y+h/2+wave(1));g.lineTo(x+w+18*f.s,y+h+wave(2));g.lineTo(x+w-1,y+h);g.fill();
g.shadowColor='#000a';g.shadowBlur=10;g.fillStyle='#f8fafc';g.fillRect(x,y,w,h);g.shadowBlur=0;g.strokeStyle=col;g.lineWidth=i===lock||end&&o.ok?5:3;g.strokeRect(x,y,w,h);
let z=17*f.s,l;do{g.font='700 '+z+'px Roboto,sans-serif';l=words(o.w,w-10)}while((l.length*z*1.1>h-6||l.some(s=>g.measureText(s).width>w-10))&&--z>8);
g.fillStyle='#0f172a';g.textAlign='center';g.textBaseline='middle';l.forEach((s,j)=>g.fillText(s,f.x,y+h/2+(j-(l.length-1)/2)*z*1.1,w-8));g.globalAlpha=1}
const put=(name,px,py,z,yaw,roll,size)=>craft(M[name],[(px-W/2)*z/F,(cy-py)*z/F,z],yaw,.08,roll,size);
function plane(name,px,py,z,roll,size){if(prog&&M[name])layer(()=>put(name,px,py,z,0,roll,size));else{g.fillStyle=name==='challenger'?'#7fdcff':'#fca5a5';g.beginPath();[[0,-20],[28,12],[0,4],[-28,12]].forEach(p=>g.lineTo(px+p[0],py+p[1]));g.fill()}}
function circle(x,y,r){g.beginPath();g.arc(x,y,r,0,7)}
function text(m,y,size,col){g.font='800 '+size+'px Roboto,sans-serif';g.textAlign='center';g.textBaseline='middle';g.lineWidth=4;g.strokeStyle='#000a';g.strokeText(m,W/2,y,W-16);g.fillStyle=col;g.fillText(m,W/2,y,W-16)}

/* the far-off battle: small ships weaving and rolling, now and then one sweeps by */
const wing=(close)=>{const d=Math.random()<.5?-1:1;return{d,close,x:close?view-d*W*.9:rnd(-2,2)*W,y:close?(Math.random()<.5?rnd(.3,.38):rnd(.66,.72))*H:rnd(.26,.5)*H,z:close?15:rnd(32,65),v:close?rnd(220,300):rnd(25,70),name:NAMES[Math.random()*3|0],roll:0,next:rnd(1,6),ph:rnd(0,6)}};
let war=Array.from({length:8},()=>wing()),shots=[],nextShot=1,nextPass=4;
function battle(dt){
if((nextPass-=dt)<0){nextPass=rnd(6,10);war.push(wing(true))}
if((nextShot-=dt)<0){nextShot=rnd(.4,1.3);const a=war[Math.random()*8|0],b=war[Math.random()*8|0];if(a!==b)shots.push({a,b,l:.45})}
for(const s of war){s.x+=s.d*s.v*dt;if((s.next-=dt)<0){s.next=rnd(3,8);s.roll=6.283}s.roll=Math.max(0,s.roll-dt*6);
s.px=W/2+s.x-view;s.py=s.y+Math.sin(clock*1.4+s.ph)*(s.close?8:14)-Math.sin(s.roll/2)*16;
if(Math.abs(s.x-view)>W*2.2){if(s.close)s.gone=1;else Object.assign(s,wing(),{x:view-s.d*W*2})}}
war=war.filter(s=>!s.gone);
shots=shots.filter(s=>(s.l-=dt)>0);for(const s of shots){const p=1-s.l/.45,at=k=>[s.a.px+(s.b.px-s.a.px)*k,s.a.py+(s.b.py-s.a.py)*k];g.strokeStyle='#fdba74aa';g.lineWidth=1.5;g.beginPath();g.moveTo(...at(p));g.lineTo(...at(Math.max(0,p-.15)));g.stroke();if(p>.85){g.fillStyle='#fb923c88';circle(s.b.px,s.b.py,(p-.85)*40);g.fill()}}
for(const s of war)if(s.close){g.strokeStyle='#ffffff44';g.lineWidth=2;g.beginPath();g.moveTo(s.px-s.d*14,s.py);g.lineTo(s.px-s.d*90,s.py);g.stroke()}
if(prog)layer(()=>{for(const s of war)if(M[s.name]&&s.px>-60&&s.px<W+60)put(s.name,s.px,s.py,s.z,s.d*1.35,s.roll,.85)})}

props=wall=debris=traffic=world=function(){};
loop=function(now){const dt=Math.min(.05,(now-last)/1000||0);last=now;clock+=dt;t+=dt;
if(state!=='over'){const[top,gap]=layout();cam=0;
near+=((chase?1:0)-near)*Math.min(1,dt*3);dist+=(chase?16:6)*dt;shake=Math.max(0,shake-dt*2);nag-=dt;
const k=1-Math.exp(-dt*FEEL[feel][2]),max=W*FEEL[feel][1];vx0+=(ax*max-vx0)*k;vy0+=(ay*max*.6-vy0)*k;
/* stick left and right turns your view; up and down moves the sight */
view=clamp(view+vx0*dt,-1.35*W,1.35*W);ry=clamp(ry+vy0*dt,top-20,top+gap+60);
if(state==='read'){lock=foe.findIndex(f=>Math.abs(f.x-W/2)<W*.2&&Math.abs(ry-(f.y+22))<gap*.55);
if(lock>=0&&jid===null){const p=Math.min(1,dt*4);view+=(foe[lock].wx-view)*p;ry+=(foe[lock].y+10-ry)*p}}
if(state==='crash')view+=(foe[opts.findIndex(o=>o.ok)].wx-view)*Math.min(1,dt*3);
g.save();g.translate(rnd(-8,8)*shake,rnd(-8,8)*shake);scene(dt);battle(dt);
foe.forEach((f,i)=>{if(f.x<-W*.3||f.x>W*1.3||((state==='pass'||state==='crash')&&i===chosen&&t>.12))return;plane(i%2?'imperial':'spitfire',f.x,f.y,11,Math.sin(clock*.8+i)*.12,.9*f.s);flag(i)});
if(state==='read')foe.forEach(f=>{const d=f.x<-10?-1:f.x>W+10?1:0;if(!d)return;const x=d<0?14:W-14;g.fillStyle='#f59e0bdd';g.beginPath();g.moveTo(x+d*9,f.y);g.lineTo(x-d*6,f.y-10);g.lineTo(x-d*6,f.y+10);g.fill()});
const sx=W/2+vx0/W*30,sy=clamp(H*.76+(ry-top-gap/2)*.22,top+gap+110,H-175);
if(state!=='pass'&&state!=='crash'){g.strokeStyle=lock>=0?'#22d3ee':'#fff';g.lineWidth=2.5;const r=lock>=0?26:18,x=W/2;circle(x,ry,r);g.stroke();g.beginPath();[[1,0],[-1,0],[0,1],[0,-1]].forEach(d=>{g.moveTo(x+d[0]*(r-7),ry+d[1]*(r-7));g.lineTo(x+d[0]*(r+9),ry+d[1]*(r+9))});g.stroke()}
if(state==='shot'){const f=foe[aim],p=Math.min(1,t/.35);[-22,22].forEach(o=>{const x=sx+o+(f.x-sx-o)*p,y=sy+(f.y-sy)*p;g.strokeStyle='#fde047';g.lineWidth=4;g.beginPath();g.moveTo(x-(f.x-sx-o)*.12,y-(f.y-sy)*.12);g.lineTo(x,y);g.stroke();g.fillStyle='#fff';circle(x,y,4);g.fill()});if(p>=1)hit()}
const q=g.createRadialGradient(sx,sy+10,0,sx,sy+10,chase?32:20);q.addColorStop(0,'#bff3ffee');q.addColorStop(1,'#38bdf800');g.fillStyle=q;g.fillRect(sx-32,sy-22,64,64);
plane('challenger',sx,sy,7,-vx0/W*.55,.55);
bit=bit.filter(p=>(p.l-=dt)>0);for(const p of bit){p.x+=p.vx*dt;p.y+=p.vy*dt;p.vy+=240*dt;g.globalAlpha=Math.min(1,p.l*1.5);g.fillStyle=p.c;circle(p.x,p.y,p.r*Math.min(1,p.l));g.fill()}g.globalAlpha=1;g.restore();
const low=qb+14;
if(nag>0)text('Put the sight on a ship first',low,15,'#fde047');else if(state==='read'&&qi===0)text('Look left and right to find all 4, then FIRE',low,15,'#fff');
if(state==='pass')text(combo>1?'Correct! \u00d7'+combo:'Correct!',low,26,'#4ade80');
if(state==='crash')text('Answer: '+opts.find(o=>o.ok).w,low,19,'#4ade80');
if(wipe>0){g.fillStyle='rgba(255,255,255,'+wipe+')';g.fillRect(0,0,W,H);wipe-=dt*2}
if((banner-=dt)>0&&state==='read'&&qi>0){g.globalAlpha=Math.min(1,banner);text(NAMES_E[env],H*.68,20,'#fff');g.globalAlpha=1}
if((state==='pass'&&t>1.2)||(state==='crash'&&t>2.6)){if(state==='pass'){env=(env+1)%NAMES_E.length;wipe=.5;banner=1.8}if(lives<1||++qi>=D.items.length)finish();else intro()}}
requestAnimationFrame(loop)};
intro();
})();
