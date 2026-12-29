/* Dogfight layer for sky_recall.html: typed question, planes stay while answers flip, laser lock, fly-bys, blended worlds. */
(function(){
const tune=new Audio('../backgrounds/lecture_bg_music.mp3');tune.loop=true;tune.volume=.3;
const store=(k,v)=>{try{if(v===undefined)return localStorage.getItem(k);localStorage.setItem(k,v)}catch(e){}return null};
const mk=(tag,css)=>{const e=document.createElement(tag);e.style.cssText=css;return e};
const pill='background:#0f172acc;border:1px solid #7dd3fc77;border-radius:20px;color:#fff;font-size:13px;padding:5px 9px';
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
if(e<1.5){vec2 c=floor(p/5.),f=fract(p/5.);float in_=step(.18,f.x)*step(f.x,.82)*step(.18,f.y)*step(f.y,.82);float top=.6+H(c)*H(c+3.)*11.*(.25+.75*side);return in_*(top+step(.36,f.x)*step(f.x,.6)*step(.36,f.y)*step(f.y,.6)*H(c+7.)*2.);}
if(e<2.5)return .18*sin(p.x*.7+time*1.3)*sin(p.y*.5+time)+.35*N(p*.45+time*.4)+.1*N(p*1.7-time*.8);
if(e<3.5){vec2 c=floor(p/1.5),f=fract(p/1.5)-.5;float g=fbm(p*.05)*4.*side,river=smoothstep(.6,2.2,abs(p.x-5.*sin(p.y*.06)));return river*(g+max(0.,1.-length(f+(vec2(H(c),H(c+9.))-.5)*.4)*2.1)*(1.+1.6*H(c+5.)));}
float r=1.-abs(2.*fbm(p*.045)-1.);return -1.+side*13.*r*r*r+fbm(p*.3)*.5;}
vec3 sun(){return normalize(e<.5?vec3(.5,.45,.7):e<1.5?vec3(.6,.12,.8):vec3(-.5,.4,.75));}
vec3 sky(vec3 d){vec3 top=e<.5?vec3(.18,.42,.75):e<1.5?vec3(.04,.06,.18):vec3(.16,.38,.72),low=e<.5?vec3(.93,.78,.6):e<1.5?vec3(.85,.42,.34):vec3(.72,.84,.93);
vec3 c=mix(low,top,pow(clamp(d.y*2.2,0.,1.),.6));float s=max(dot(d,sun()),0.);c+=vec3(1.,.8,.5)*(pow(s,600.)*2.+pow(s,12.)*.3);
if(d.y>.01){vec2 q=d.xz/(d.y+.08)*1.3+time*.02;float n=fbm(q)+.12*fbm(q*5.),k=smoothstep(.52,.85,n),lit=clamp((n-fbm(q+sun().xz*.15))*3.,0.,1.);c=mix(c,mix(low,vec3(1.),e>.5&&e<1.5?.1:.6+lit),k*.85*smoothstep(.01,.12,d.y));}
if(e>.5&&e<1.5&&d.y>.15){vec2 q=d.xz/(d.y+.3)*90.;c+=step(.985,H(floor(q)))*.6;}return c;}
void main(){vec2 px=vec2(gl_FragCoord.x,res.y-gl_FragCoord.y);vec3 d=normalize(vec3((px.x-res.x*.5)/F,(hor-px.y)/F,1.)),o=vec3(0.,e>.5&&e<1.5?9.:6.5,dist);
d.xz=vec2(d.x*cos(yaw)+d.z*sin(yaw),d.z*cos(yaw)-d.x*sin(yaw));
float t=1.,last=1.;bool hit=false;for(int i=0;i<90;i++){vec3 p=o+d*t;if(p.y<h(p.xz)){hit=true;break;}if(d.y>0.&&p.y>14.)break;last=t;t+=max(.22,t*.032);if(t>130.)break;}
vec3 c=sky(d);if(hit){for(int i=0;i<6;i++){float m=(last+t)*.5;vec3 p=o+d*m;if(p.y<h(p.xz))t=m;else last=m;}
vec3 p=o+d*t,L=sun();float y=h(p.xz),q=.08+t*.004;vec3 n=normalize(vec3(y-h(p.xz+vec2(q,0.)),q,y-h(p.xz+vec2(0.,q))));
float sh=1.;for(int i=1;i<9;i++){vec3 s=p+L*float(i)*float(i)*.18;if(s.y<h(s.xz)){sh=.35;break;}}
float dif=max(dot(n,L),0.)*sh,g=fbm(p.xz*1.7),fine=N(p.xz*11.)-.5,near=exp(-t*.06);vec3 col;
if(e<.5){col=mix(vec3(.62,.36,.17),vec3(.9,.68,.42),g+.04*sin(p.x*6.+p.z*3.+g*8.));col=mix(col,vec3(.35,.24,.16),step(.8,N(p.xz*3.))*.6*near);}
else if(e<1.5){col=mix(vec3(.13,.14,.18),vec3(.32,.33,.4),H(floor(p.xz/5.)));}
else if(e<3.5&&e>2.5){col=mix(vec3(.03,.13,.05),vec3(.24,.4,.13),g);if(y<.05)col=vec3(.08,.3,.4)+.1*N(p.xz*3.+time);}
else col=mix(vec3(.27,.27,.32),vec3(.95,.97,1.),smoothstep(.45,.75,n.y+g*.3));
col*=(vec3(.3,.36,.48)+vec3(1.15,1.,.82)*dif)*(1.+fine*.45*near);
if(e>.5&&e<1.5){vec2 w=vec2((abs(n.x)>.5?p.z:p.x)*2.2,p.y*2.);if(n.y<.6&&p.y>.3&&fract(w.x)>.35&&fract(w.y)>.4&&H(floor(w))>.55)col=mix(vec3(1.,.76,.38),vec3(.6,.85,1.),step(.85,H(floor(w)+4.)));
if(p.y<.15){float lane=abs(mod(p.x+2.5,5.)-2.5);col=vec3(.07)+vec3(1.,.7,.3)*step(lane,.18)*step(.5,fract(p.z*.4))*.9+vec3(1.,.2,.15)*step(abs(lane-.8),.15)*step(.8,fract(p.z*.3+time))*.8;}}
if(e>1.5&&e<2.5){vec3 r=reflect(d,n);r.y=abs(r.y);float fr=.03+.97*pow(1.-max(dot(-d,n),0.),5.);col=mix(vec3(.01,.17,.27),sky(r),fr)+vec3(1.,.85,.6)*pow(max(dot(r,L),0.),120.)*1.5;col=mix(col,vec3(.9),smoothstep(.45,.6,y+fine*.2));}
c=mix(sky(normalize(vec3(d.x,.015,d.z))),col,exp(-t*t*.00016));}
vec2 v=px/res-.5;c*=1.-.35*dot(v,v);gl_FragColor=vec4(pow(c,vec3(.92)),1.);}`;
const land=document.createElement('canvas'),x3=land.getContext('webgl'),old=document.createElement('canvas');let U=null,q3=1;
try{const pr=x3.createProgram();[[x3.VERTEX_SHADER,vs],[x3.FRAGMENT_SHADER,fs]].forEach(([ty,src])=>{const s=x3.createShader(ty);x3.shaderSource(s,src);x3.compileShader(s);x3.attachShader(pr,s)});x3.linkProgram(pr);
if(x3.getProgramParameter(pr,x3.LINK_STATUS)){x3.useProgram(pr);x3.bindBuffer(x3.ARRAY_BUFFER,x3.createBuffer());x3.bufferData(x3.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),x3.STATIC_DRAW);const a=x3.getAttribLocation(pr,'p');x3.enableVertexAttribArray(a);x3.vertexAttribPointer(a,2,x3.FLOAT,false,0,0);U={};['res','time','dist','hor','F','e','yaw'].forEach(n=>U[n]=x3.getUniformLocation(pr,n))}}catch(e){}
let env=0,pending=-1,fade=0,banner=2,slow=0,view=0;
function scene(dt){
if(!U){if(pending>=0){env=pending;pending=-1}const q=g.createLinearGradient(0,0,0,H);q.addColorStop(0,'#2a6fc0');q.addColorStop(.5,'#e8c9a0');q.addColorStop(1,'#3a3022');g.fillStyle=q;g.fillRect(-20,-20,W+40,H+40);return}
slow=slow*.95+dt*.05;if(slow>.034&&q3>.5){q3-=.15;slow=.02}
const k=q3,w=Math.round(W*k),h=Math.round(H*k);if(land.width!==w||land.height!==h){land.width=w;land.height=h;x3.viewport(0,0,w,h)}
const draw=()=>{x3.uniform2f(U.res,w,h);x3.uniform1f(U.time,clock%600);x3.uniform1f(U.dist,dist%3000);x3.uniform1f(U.hor,cy*k);x3.uniform1f(U.F,F*k);x3.uniform1f(U.e,env);x3.uniform1f(U.yaw,view/(F*1.5));x3.drawArrays(x3.TRIANGLES,0,3)};
if(pending>=0){draw();old.width=w;old.height=h;old.getContext('2d').drawImage(land,0,0);env=pending;pending=-1;fade=1}
draw();g.drawImage(land,-8,-8,W+16,H+16);
if(fade>0){fade-=dt/2.4;const a=clamp(fade,0,1);g.globalAlpha=a*a*(3-2*a);g.drawImage(old,-8,-8,W+16,H+16);g.globalAlpha=1}}

/* joystick with a ring inside and four arrows */
J.insertAdjacentHTML('afterbegin','<svg viewBox="0 0 116 116" style="position:absolute;left:0;top:0;width:116px;height:116px;pointer-events:none"><circle cx="58" cy="58" r="33" fill="none" stroke="#bae6fd" stroke-opacity=".45" stroke-width="2"/><g fill="#e0f2fe"><path d="M58 5L69 19H47Z"/><path d="M111 58L97 69V47Z"/><path d="M58 111L47 97H69Z"/><path d="M5 58L19 47V69Z"/></g></svg>');
const arrows=J.querySelectorAll('path'),lit=(a,b)=>[-b,a,b,-a].forEach((v,i)=>{arrows[i].style.fill=v>.25?'#22d3ee':'#e0f2fe';arrows[i].style.opacity=v>.25?1:.65});lit(0,0);
$('k').style.cssText='left:36px;top:36px;width:44px;height:44px';

let ax=0,ay=0,ry=0,vx0=0,goal=-1,lock=-1,near=0,chase=false,born=-1,flip=0,gone={i:-1,at:0},typing=0,nag=0,bit=[],foe=[],qb=200,fly=[],nextFly=1.5;
function knob(a,b){$('k').style.transform=`translate(${a*28}px,${b*28}px)`;lit(a,b)}
function drag(e){const r=J.getBoundingClientRect();let a=(e.clientX-r.left-60)/46,b=(e.clientY-r.top-60)/46;const m=Math.max(1,Math.hypot(a,b));a/=m;b/=m;const n=Math.hypot(a,b),k=n<.1?0:Math.pow((n-.1)/.9,1.3)/n;ax=a*k;ay=b*k;knob(a,b)}
J.onpointerdown=e=>{jid=e.pointerId;goal=-1;J.setPointerCapture(jid);drag(e)};J.onpointermove=e=>{if(e.pointerId===jid)drag(e)};
const settle=dir=>{const list=foe.map((f,i)=>({i,d:f.wx-view}));let c=list.filter(o=>Math.abs(o.d)<W*.2);if(!c.length)c=list.filter(o=>o.d*dir>0);if(!c.length)c=list;goal=c.sort((a,b)=>Math.abs(a.d)-Math.abs(b.d))[0].i};
J.onpointerup=J.onpointercancel=()=>{jid=null;const dir=Math.sign(ax);ax=ay=0;knob(0,0);settle(dir)};
J.style.left='18px';
const round=(txt,size,bottom,bg)=>{const b=mk('button','position:fixed;right:18px;bottom:'+bottom+'px;width:'+size+'px;height:'+size+'px;border-radius:50%;z-index:4;border:2px solid #fff9;background:'+bg+';color:#fff;font-weight:800;touch-action:none;box-shadow:0 6px 14px #0008');b.textContent=txt;document.body.appendChild(b);return b};
const fire=round('FIRE',92,44,'#dc2626dd'),gas=round('CHASE',62,152,'#d97706cc');
gas.onpointerdown=e=>{gas.setPointerCapture(e.pointerId);chase=true};gas.onpointerup=gas.onpointercancel=()=>chase=false;
fire.onpointerdown=()=>{if(state!=='read'||t<.4)return;if(lock<0){nag=1.6;return}aim=lock;state='shot';t=0};

/* planes enter once and then stay; only a destroyed one is replaced, flying back in from the distance */
function layout(){qb=$('q').getBoundingClientRect().bottom;J.style.bottom='44px';const top=qb+50,gap=clamp(H-qb-420,50,100);
foe=[0,1,2,3].map(i=>{let e=Math.min(1,(clock-born)*1.3);if(i===gone.i)e=clamp((clock-gone.at-.35)/.6,0,1);const s=1-Math.pow(1-e,3),wx=[-1.1,-.36,.38,1.12][i]*W+Math.sin(clock*.7+i*2)*9,ty=top+(i%2?gap:gap*.15)+Math.sin(clock*.9+i)*6;return{e,wx,x:W/2+wx-view,y:cy+(ty-cy)*s,s:(.2+.8*s)*(1+near*.14)}});return[top,gap]}
/* the new question is typed out while the card glows, so the change is obvious */
function type(){const s=$('qt'),full=s.textContent,a=document.createTextNode(''),b=mk('span','visibility:hidden');b.textContent=full;s.textContent='';s.append(a,b);let n=0;const step=Math.max(1,Math.ceil(full.length/36));clearInterval(typing);
typing=setInterval(()=>{n+=step;a.textContent=full.slice(0,n);b.textContent=full.slice(n);if(n>=full.length)clearInterval(typing)},28);
const q=$('q');if(q.animate)q.animate([{transform:'scale(1.04)',boxShadow:'0 0 34px 8px #fbbf24'},{transform:'none',boxShadow:'0 12px 30px #0009'}],{duration:800,easing:'ease-out'})}
const intro0=intro;intro=function(){intro0();state='read';t=0;flip=clock;lock=-1;if(born<0)born=clock;const s=layout();if(!ry)ry=s[0]+s[1]*.6;if(jid===null)settle(0);type()};

function burst(x,y,cols,n){for(let i=0;i<n;i++){const a=rnd(0,6.28),v=rnd(50,380);bit.push({x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v,l:rnd(.3,.9),r:rnd(2,9),c:cols[i%cols.length]})}}
function hit(){chosen=aim;const ok=opts[aim].ok,f=foe[aim];state=ok?'pass':'crash';t=0;gone={i:aim,at:clock};burst(f.x,f.y,['#fff7c2','#fb923c','#ef4444','#475569','#1f293799'],100);
if(ok){killed++;best=Math.max(best,++combo);A&&A.sfx('hit')}else{lives--;combo=0;shake=1;A&&A.sfx('wrong');$('l').textContent='\u2665'.repeat(Math.max(0,lives))}}

/* the flag folds shut with the old answer and opens with the new one */
function flag(i){const f=foe[i],o=opts[i],w=W*.31*f.s,h=36*f.s,x=f.x-w/2,y=f.y+30*f.s,end=state==='pass'||state==='crash';
const fold=clamp(end?((state==='pass'?.8:1.7)-t)/.18:(clock-flip)/.3,.03,1);
if(end&&!o.ok)g.globalAlpha=.35;
const col=end?(o.ok?'#22c55e':'#64748b'):i===lock?'#22d3ee':'#f59e0b';
g.strokeStyle='#e2e8f0';g.lineWidth=1.2;g.beginPath();g.moveTo(f.x,f.y+6);g.lineTo(x+8,y);g.moveTo(f.x,f.y+6);g.lineTo(x+w-8,y);g.stroke();
g.save();g.translate(0,y);g.scale(1,fold);g.translate(0,-y);
const wave=k=>Math.sin(clock*7+i+k)*3;g.fillStyle=col;g.beginPath();g.moveTo(x+w-1,y);g.lineTo(x+w+18*f.s,y+wave(0));g.lineTo(x+w+9*f.s,y+h/2+wave(1));g.lineTo(x+w+18*f.s,y+h+wave(2));g.lineTo(x+w-1,y+h);g.fill();
const q=g.createLinearGradient(0,y,0,y+h);q.addColorStop(0,'#ffffff');q.addColorStop(1,'#cbd5e1');g.shadowColor='#000a';g.shadowBlur=10;g.fillStyle=q;g.fillRect(x,y,w,h);g.shadowBlur=0;g.strokeStyle=col;g.lineWidth=i===lock||end&&o.ok?4:2.5;g.strokeRect(x,y,w,h);
let z=14*f.s,l;do{g.font='700 '+z+'px Roboto,sans-serif';l=words(o.w,w-10)}while((l.length*z*1.1>h-6||l.some(s=>g.measureText(s).width>w-10))&&--z>8);
g.fillStyle='#0f172a';g.textAlign='center';g.textBaseline='middle';l.forEach((s,j)=>g.fillText(s,f.x,y+h/2+(j-(l.length-1)/2)*z*1.1,w-8));g.restore();g.globalAlpha=1}
function circle(x,y,r){g.beginPath();g.arc(x,y,r,0,7)}
function glow(x,y,r,col){const q=g.createRadialGradient(x,y,0,x,y,r);q.addColorStop(0,col);q.addColorStop(1,col.slice(0,7)+'00');g.fillStyle=q;g.fillRect(x-r,y-r,r*2,r*2)}
const put=(name,px,py,z,yaw,roll,size)=>craft(M[name],[(px-W/2)*z/F,(cy-py)*z/F,z],yaw,.08,roll,size);
function plane(name,px,py,z,roll,size){if(prog&&M[name])layer(()=>put(name,px,py,z,0,roll,size));else{g.fillStyle=name==='challenger'?'#7fdcff':'#fca5a5';g.beginPath();[[0,-20],[28,12],[0,4],[-28,12]].forEach(p=>g.lineTo(px+p[0],py+p[1]));g.fill()}}
function text(m,y,size,col){g.font='800 '+size+'px Roboto,sans-serif';g.textAlign='center';g.textBaseline='middle';g.lineWidth=4;g.strokeStyle='#000a';g.strokeText(m,W/2,y,W-16);g.fillStyle=col;g.fillText(m,W/2,y,W-16)}

function approach(dt){if((nextFly-=dt)<0){nextFly=rnd(2.2,4);const d=Math.random()<.5?-1:1;fly.push({d,X:d*rnd(2.3,3.4),Y:Math.random()<.5?rnd(1.3,2.6):-rnd(1,1.9),z:60,v:rnd(17,26),name:NAMES[Math.random()*3|0]})}
for(const s of fly){s.z-=s.v*dt;const k=F/s.z,x=W/2+s.X*k,y=cy-s.Y*k;
if(prog&&M[s.name]){layer(()=>craft(M[s.name],[s.X,s.Y,s.z],Math.PI-s.d*.2,0,s.d*clamp((20-s.z)/14,0,.9),1.15));if(s.z>5){glow(x-k*.9,y,k*.14+2,'#ff5050cc');glow(x+k*.9,y,k*.14+2,'#4ade80cc')}}}
fly=fly.filter(s=>s.z>3.5)}

const wing=()=>{const d=Math.random()<.5?-1:1;return{d,x:rnd(-2,2)*W,y:rnd(.26,.5)*H,z:rnd(30,65),v:rnd(25,70),name:NAMES[Math.random()*3|0],roll:0,next:rnd(1,6),ph:rnd(0,6)}};
let war=Array.from({length:8},wing),shots=[],puffs=[],nextShot=1;
function battle(dt){
if((nextShot-=dt)<0){nextShot=rnd(.35,1.1);const a=war[Math.random()*8|0],b=war[Math.random()*8|0];if(a!==b)shots.push({a,b,l:.45});if(Math.random()<.35)puffs.push({x:rnd(-1.5,1.5)*W,y:rnd(.3,.48)*H,l:2})}
puffs=puffs.filter(p=>(p.l-=dt)>0);for(const p of puffs){const x=W/2+p.x-view;glow(x,p.y,8+(2-p.l)*9,'#33303a'+(p.l>1?'aa':'66'));if(p.l>1.75)glow(x,p.y,12,'#ffb04cee')}
for(const s of war){s.x+=s.d*s.v*dt;if((s.next-=dt)<0){s.next=rnd(3,8);s.roll=6.283}s.roll=Math.max(0,s.roll-dt*6);s.px=W/2+s.x-view;s.py=s.y+Math.sin(clock*1.4+s.ph)*10-Math.sin(s.roll/2)*16;if(Math.abs(s.x-view)>W*2.2)Object.assign(s,wing(),{x:view-s.d*W*2});
g.strokeStyle='#ffffff33';g.lineWidth=1;g.beginPath();g.moveTo(s.px-s.d*6,s.py);g.lineTo(s.px-s.d*40,s.py);g.stroke()}
shots=shots.filter(s=>(s.l-=dt)>0);for(const s of shots){const p=1-s.l/.45,at=k=>[s.a.px+(s.b.px-s.a.px)*k,s.a.py+(s.b.py-s.a.py)*k];g.strokeStyle='#fdba74aa';g.lineWidth=1.5;g.beginPath();g.moveTo(...at(p));g.lineTo(...at(Math.max(0,p-.15)));g.stroke()}
if(prog)layer(()=>{for(const s of war)if(M[s.name]&&s.px>-60&&s.px<W+60)put(s.name,s.px,s.py,s.z,s.d*1.35,s.roll,.85)})}

const air=Array.from({length:36},()=>({a:rnd(0,6.28),r:rnd(10,500),v:rnd(.5,1.4)}));
function weather(dt){const col=['#f3d3a066','#bfd4ff77','#ffffff88','#d9f2a077','#ffffffcc'][env];g.strokeStyle=col;g.lineWidth=env===4?3:1.5;g.lineCap='round';for(const p of air){p.r+=p.r*p.v*dt*(chase?2.2:.9)+8*dt;if(p.r>H*.7){p.r=rnd(10,60);p.a=rnd(0,6.28)}const c=Math.cos(p.a),s=Math.sin(p.a),len=env===4?.5:p.r*.05;g.beginPath();g.moveTo(W/2+c*p.r,cy+s*p.r);g.lineTo(W/2+c*(p.r+len),cy+s*(p.r+len));g.stroke()}}

props=wall=debris=traffic=world=function(){};
loop=function(now){const dt=Math.min(.05,(now-last)/1000||0);last=now;clock+=dt;t+=dt;
if(state!=='over'){const[top,gap]=layout();cam=0;
near+=((chase?1:0)-near)*Math.min(1,dt*3);dist+=(chase?16:6)*dt;shake=Math.max(0,shake-dt*2);nag-=dt;fire.style.opacity=state==='read'?1:.3;
vx0+=(ax*W*FEEL[feel][1]-vx0)*(1-Math.exp(-dt*FEEL[feel][2]));
if(jid!==null)view=clamp(view+vx0*dt,-1.3*W,1.3*W);else{vx0=0;if(state==='read'&&goal>=0)view+=(foe[goal].wx-view)*Math.min(1,dt*6)}
if(state==='crash')view+=(foe[opts.findIndex(o=>o.ok)].wx-view)*Math.min(1,dt*5);
const close=foe.reduce((b,f,i)=>Math.abs(f.wx-view)<Math.abs(foe[b].wx-view)?i:b,0);ry+=(foe[close].y+10-ry)*Math.min(1,dt*7);
if(state==='read')lock=foe[close].e>.9&&Math.abs(foe[close].wx-view)<W*.24?close:-1;else if(state!=='shot')lock=-1;
g.save();g.translate(rnd(-8,8)*shake,rnd(-8,8)*shake);scene(dt);
const sunX=W*.78-view;glow(sunX,cy*.55,50,'#fff2c033');[.35,.6,.85].forEach((k,i)=>glow(sunX+(W/2-sunX)*k*1.6,cy*.55+(cy*.45)*k*1.6,10+i*7,'#ffd9a01c'));
battle(dt);
foe.forEach((f,i)=>{if(f.x<-W*.3||f.x>W*1.3||f.e<=0)return;glow(f.x,f.y+2,18*f.s+Math.sin(clock*20+i)*2,'#ffa04099');plane(i%2?'imperial':'spitfire',f.x,f.y,11,Math.sin(clock*.8+i)*.12,.9*f.s);flag(i)});
approach(dt);weather(dt);
if(state==='read')foe.forEach(f=>{const d=f.x<-10?-1:f.x>W+10?1:0;if(!d)return;const x=d<0?14:W-14;g.fillStyle='#f59e0bdd';g.beginPath();g.moveTo(x+d*9,f.y);g.lineTo(x-d*6,f.y-10);g.lineTo(x-d*6,f.y+10);g.fill()});
const sx=W/2+vx0/W*30,sy=clamp(H*.8+(ry-top-gap/2)*.1+ay*26,top+gap+190,H-150);
/* a small sight while searching; on lock, a thin laser from your nose to the target */
if(state==='read'){if(lock>=0){}else{g.strokeStyle='#ffffffcc';g.lineWidth=1.5;circle(W/2,ry+ay*10,7);g.stroke();g.fillStyle='#fff';circle(W/2,ry+ay*10,1.5);g.fill()}}
if(state==='shot'){const f=foe[aim],p=Math.min(1,t/.3);glow(sx,sy-22,26,'#fde047ee');[-22,22].forEach(o=>{const x=sx+o+(f.x-sx-o)*p,y=sy+(f.y-sy)*p;g.strokeStyle='#fde047';g.lineWidth=4;g.beginPath();g.moveTo(x-(f.x-sx-o)*.14,y-(f.y-sy)*.14);g.lineTo(x,y);g.stroke();glow(x,y,11,'#ffffffee')});if(p>=1)hit()}
glow(sx,sy+12,chase?34:21,'#bff3ffee');
plane('challenger',sx,sy,7,-vx0/W*.55,.55);
/* lock beam */
if(state==='read'&&lock>=0){const f=foe[lock],ey=f.y+66*f.s;g.save();g.lineCap='round';[['#ef444455',12],['#ef4444',5],['#ffe4e6',1.8]].forEach(([c,w])=>{g.strokeStyle=c;g.lineWidth=w;g.beginPath();g.moveTo(sx,sy-24);g.lineTo(f.x,ey);g.stroke()});glow(f.x,ey,14,'#ef4444ee');g.restore()}
bit=bit.filter(p=>(p.l-=dt)>0);for(const p of bit){p.x+=p.vx*dt;p.y+=p.vy*dt;p.vy+=240*dt;g.globalAlpha=Math.min(1,p.l*1.5);g.fillStyle=p.c;circle(p.x,p.y,p.r*Math.min(1,p.l));g.fill()}g.globalAlpha=1;g.restore();
const low=qb+14;
if(nag>0)text('Steer onto a ship first',low,15,'#fde047');else if(state==='read'&&qi===0)text('Steer left or right to lock, then FIRE',low,15,'#fff');
if(state==='pass')text(combo>1?'Correct! \u00d7'+combo:'Correct!',low,26,'#4ade80');
if(state==='crash')text('Wrong. Answer: '+opts.find(o=>o.ok).w,low,19,'#fecdd3');
if((banner-=dt)>0&&state==='read'&&qi>0){g.globalAlpha=Math.min(1,banner);text(NAMES_E[env],H*.68,20,'#fff');g.globalAlpha=1}
if((state==='pass'&&t>.8)||(state==='crash'&&t>1.7)){if(state==='pass'){pending=(env+1)%NAMES_E.length;banner=2.4}if(lives<1||++qi>=D.items.length)finish();else intro()}}
requestAnimationFrame(loop)};
intro();
})();
