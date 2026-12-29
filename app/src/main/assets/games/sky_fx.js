/* Flight layer for sky_recall.html: raymarched worlds, metal tunnels, adjustable steering, music. */
(function(){
const tune=new Audio('../backgrounds/lecture_bg_music.mp3');tune.loop=true;tune.volume=.3;
const store=(k,v)=>{try{if(v===undefined)return localStorage.getItem(k);localStorage.setItem(k,v)}catch(e){}return null};
const mk=(tag,css)=>{const e=document.createElement(tag);e.style.cssText=css;return e};
const pill='background:#0f172acc;border:1px solid #7dd3fc77;border-radius:20px;color:#fff;font-size:15px;padding:5px 11px';
let muted=store('wdMute')==='1';const btn=mk('button',pill);
function sound(){btn.textContent=muted?'\uD83D\uDD07':'\uD83D\uDD0A';btn.setAttribute('aria-label',muted?'Unmute music':'Mute music');if(muted||document.hidden)tune.pause();else tune.play().catch(()=>{})}
btn.onclick=()=>{muted=!muted;store('wdMute',muted?'1':'0');sound()};
/* steering feel: top speed, smoothing, thumb travel */
const FEEL=[['Low',.85,8,62],['Medium',1.25,12,52],['High',1.8,18,42]];let feel=+(store('wdFeel')??1);const fb=mk('button',pill);
const named=()=>fb.textContent='Steer: '+FEEL[feel][0];fb.onclick=()=>{feel=(feel+1)%3;store('wdFeel',feel);named()};named();
$('bar').insertBefore(btn,$('l'));$('bar').insertBefore(fb,$('l'));document.addEventListener('visibilitychange',sound);sound();

/* worlds, drawn by a terrain shader at reduced resolution */
const NAMES_E=['Desert','City at Dusk','Ocean','Forest','Snow Mountains'];
const vs='attribute vec2 p;void main(){gl_Position=vec4(p,0.,1.);}';
const fs=`precision highp float;uniform vec2 res;uniform float time,dist,hor,F,e;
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
if(p.y<.15){float lane=abs(mod(p.x+2.5,5.)-2.5);col=vec3(.07)+vec3(1.,.7,.3)*step(lane,.18)*step(.5,fract(p.z*.4+time*(H(floor(p.xx/5.))-.5)*3.))*.9;}}
if(e>1.5&&e<2.5){vec3 r=reflect(d,n);r.y=abs(r.y);float fr=.03+.97*pow(1.-max(dot(-d,n),0.),5.);col=mix(vec3(.01,.17,.27),sky(r),fr)+vec3(1.,.85,.6)*pow(max(dot(r,L),0.),120.)*1.5;}
c=mix(sky(normalize(vec3(d.x,.015,d.z))),col,exp(-t*t*.00016));}
vec2 v=px/res-.5;c*=1.-.35*dot(v,v);gl_FragColor=vec4(pow(c,vec3(.92)),1.);}`;
const land=document.createElement('canvas'),x3=land.getContext('webgl');let U=null,q3=1;
try{const pr=x3.createProgram();[[x3.VERTEX_SHADER,vs],[x3.FRAGMENT_SHADER,fs]].forEach(([ty,src])=>{const s=x3.createShader(ty);x3.shaderSource(s,src);x3.compileShader(s);x3.attachShader(pr,s)});x3.linkProgram(pr);
if(x3.getProgramParameter(pr,x3.LINK_STATUS)){x3.useProgram(pr);x3.bindBuffer(x3.ARRAY_BUFFER,x3.createBuffer());x3.bufferData(x3.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),x3.STATIC_DRAW);const a=x3.getAttribLocation(pr,'p');x3.enableVertexAttribArray(a);x3.vertexAttribPointer(a,2,x3.FLOAT,false,0,0);U={};['res','time','dist','hor','F','e'].forEach(n=>U[n]=x3.getUniformLocation(pr,n))}}catch(e){}
let env=0,wipe=0,banner=2,slow=0;
function scene(dt){
if(!U){const q=g.createLinearGradient(0,0,0,H);q.addColorStop(0,'#2a6fc0');q.addColorStop(.5,'#e8c9a0');q.addColorStop(1,'#3a3022');g.fillStyle=q;g.fillRect(-20,-20,W+40,H+40);return}
/* lower the resolution on slow phones */
slow=slow*.95+dt*.05;if(slow>.034&&q3>.55){q3-=.15;slow=.02}
const k=.55*q3,w=Math.round(W*k),h=Math.round(H*k);if(land.width!==w||land.height!==h){land.width=w;land.height=h;x3.viewport(0,0,w,h)}
x3.uniform2f(U.res,w,h);x3.uniform1f(U.time,clock%600);x3.uniform1f(U.dist,dist%3000);x3.uniform1f(U.hor,cy*k);x3.uniform1f(U.F,F*k);x3.uniform1f(U.e,env);x3.drawArrays(x3.TRIANGLES,0,3);g.drawImage(land,-14,-14,W+28,H+28)}

/* ship and controls */
let sx=0,sy=0,vx0=0,vy0=0,prog0=0,R=70,ring=[],bit=[],boost=false,id=null,ox=0,oy=0,ax=0,ay=0;
J.onpointerdown=J.onpointermove=J.onpointerup=J.onpointercancel=null;J.style.pointerEvents='none';J.style.opacity=.55;
const turbo=mk('button','position:fixed;right:18px;bottom:'+(innerHeight*.11)+'px;width:74px;height:74px;border-radius:50%;z-index:4;border:2px solid #fde047;background:#f59e0bbb;color:#fff;font-weight:800;touch-action:none');
turbo.textContent='BOOST';document.body.appendChild(turbo);
turbo.onpointerdown=e=>{e.stopPropagation();turbo.setPointerCapture(e.pointerId);boost=true};turbo.onpointerup=turbo.onpointercancel=()=>boost=false;
function drag(e){const T=FEEL[feel][3];let a=(e.clientX-ox)/T,b=(e.clientY-oy)/T;const m=Math.hypot(a,b);if(m>1){ox+=(a-a/m)*T;oy+=(b-b/m)*T;a/=m;b/=m}
/* dead zone, then a soft curve: small moves are fine control, full push is fast */
const n=Math.min(1,m),k=n<.1?0:Math.pow((n-.1)/.9,1.5)/n;ax=a*k;ay=b*k;$('k').style.transform=`translate(${a*40}px,${b*40}px)`}
addEventListener('pointerdown',e=>{if(!muted&&tune.paused)sound();if(e.target.closest('button')||id!==null)return;id=e.pointerId;ox=e.clientX;oy=e.clientY;J.style.left=ox-60+'px';J.style.top=oy-60+'px';J.style.bottom='auto';J.style.opacity=1});
addEventListener('pointermove',e=>{if(e.pointerId===id)drag(e)});
const lift=e=>{if(e.pointerId!==id)return;id=null;ax=ay=0;$('k').style.transform='';J.style.opacity=.55};
addEventListener('pointerup',lift);addEventListener('pointercancel',lift);

function layout(){const qb=$('q').getBoundingClientRect().bottom;R=Math.min(W*.22,(H-qb-150)/4.5);const y=qb+R+14;ring=[0,1,2,3].map(i=>[W*(i%2?.74:.26),y+(i>1?R*2+12:0)]);return Math.min(H-60,y+R*3+50)}
const intro0=intro;intro=function(){intro0();state='read';t=0;prog0=0;boost=false;const home=layout();if(!sx){sx=W/2;sy=home}const s=$('q');if(s.animate)s.animate([{opacity:0,transform:'translateY(-30px)'},{opacity:1,transform:'none'}],{duration:280,easing:'ease-out'})};

function burst(x1,y1,cols){for(let i=0;i<70;i++){const a=rnd(0,6.28),v=rnd(80,420);bit.push({x:x1,y:y1,vx:Math.cos(a)*v,vy:Math.sin(a)*v,l:rnd(.4,1),r:rnd(3,8),c:cols[i%cols.length]})}}
function arrive(){chosen=aim;const ok=opts[aim].ok;state=ok?'pass':'crash';t=0;
if(ok){killed++;best=Math.max(best,++combo);A&&A.sfx('hit');burst(ring[aim][0],ring[aim][1],['#4ade80','#fde047','#fff'])}
else{lives--;combo=0;shake=1.5;A&&A.sfx('wrong');$('l').textContent='\u2665'.repeat(Math.max(0,lives));burst(sx,sy,['#fb7185','#f97316','#64748b'])}}

function circle(x,y,r){g.beginPath();g.arc(x,y,r,0,7)}
function metal(x,y,r){const q=g.createLinearGradient(x-r,y-r,x+r,y+r);['#f8fafc','#64748b','#1e293b','#cbd5e1','#334155'].forEach((c,i)=>q.addColorStop(i/4,c));return q}
/* a solid steel tube: ribs going back into the dark, lit rim in front */
function tunnel(i){const o=opts[i],fly=state==='read'||state==='fly',mine=i===chosen;
let s=.55+.45*prog0*prog0,alpha=1;
if(state==='pass'){if(mine){s=1+t*t*14;alpha=1-t/.65}else alpha=1-t*3}
if(state==='crash'&&!o.ok&&!mine)alpha=.25;if(alpha<=0)return;
const x1=W/2+(ring[i][0]-W/2)*s,y1=cy+(ring[i][1]-cy)*s,r=R*s,at=k=>[x1+(W/2-x1)*k,y1+(cy-y1)*k,r*(1-k*1.3)];
const col=fly?(i===aim?'#22d3ee':'#fbbf24'):o.ok?'#4ade80':mine?'#fb7185':'#94a3b8';
g.save();g.globalAlpha=alpha;
for(let n=7;n>0;n--){const[a,b,c]=at(n*.045);g.fillStyle=n%2?'#111a2b':'#1b2740';circle(a,b,c);g.fill();g.strokeStyle=metal(a,b,c);g.lineWidth=Math.max(1,r*.045);g.globalAlpha=alpha*(1-n*.09);g.stroke();g.globalAlpha=alpha}
const[a,b,c]=at(.33);let q=g.createRadialGradient(a,b,0,a,b,c);q.addColorStop(0,col);q.addColorStop(1,'#0000');g.fillStyle=q;circle(a,b,c);g.fill();
g.shadowColor='#000a';g.shadowBlur=18;g.shadowOffsetY=10;g.strokeStyle=metal(x1,y1,r);g.lineWidth=r*.19;circle(x1,y1,r);g.stroke();g.shadowBlur=0;g.shadowOffsetY=0;
g.strokeStyle='#0f172a';g.lineWidth=1.5;circle(x1,y1,r*1.095);g.stroke();circle(x1,y1,r*.905);g.stroke();
for(let n=0;n<12;n++){const u=n*.5236;g.fillStyle='#0f172a';circle(x1+Math.cos(u)*r*1.04,y1+Math.sin(u)*r*1.04,r*.022);g.fill()}
g.strokeStyle=col;g.shadowColor=col;g.shadowBlur=i===aim&&fly?22:10;g.lineWidth=r*(i===aim&&fly?.075:.045);g.setLineDash([r*.32,r*.2]);g.lineDashOffset=-clock*r*.6;circle(x1,y1,r*.95);g.stroke();g.setLineDash([]);g.shadowBlur=0;
if(!(state==='pass'&&mine)){g.fillStyle='#020617b0';circle(x1,y1,r*.8);g.fill();let f=19,l;do{g.font='700 '+f+'px Roboto,sans-serif';l=words(o.w,r*1.4)}while((l.length*f*1.15>r*1.2||l.some(w=>g.measureText(w).width>r*1.45))&&--f>8);g.fillStyle='#fff';g.textAlign='center';g.textBaseline='middle';l.forEach((w,j)=>g.fillText(w,x1,y1+(j-(l.length-1)/2)*f*1.15,r*1.5))}g.restore()}
function text(m,y,size,col){g.font='800 '+size+'px Roboto,sans-serif';g.textAlign='center';g.textBaseline='middle';g.lineWidth=4;g.strokeStyle='#000a';g.strokeText(m,W/2,y);g.fillStyle=col;g.fillText(m,W/2,y)}

props=wall=debris=traffic=world=function(){};
loop=function(now){const dt=Math.min(.05,(now-last)/1000||0);last=now;clock+=dt;t+=dt;
if(state!=='over'){layout();cam=0;wz=22;
const k=1-Math.exp(-dt*FEEL[feel][2]),max=W*FEEL[feel][1],go=state!=='crash';vx0+=((go?ax*max:0)-vx0)*k;vy0+=((go?ay*max:0)-vy0)*k;
sx=clamp(sx+vx0*dt,W*.08,W*.92);sy=clamp(sy+vy0*dt,ring[0][1]-R*.5,H-60);
aim=ring.reduce((b,p,i)=>Math.hypot(sx-p[0],sy-p[1])<Math.hypot(sx-ring[b][0],sy-ring[b][1])?i:b,0);
if(state==='read'&&t>.5&&(Math.hypot(ax,ay)>.15||boost)){state='fly';t=0}
if(state==='fly'){prog0+=dt*(D.speed||1)*(boost?2.6:1)/4.8;if(prog0>=1){prog0=1;arrive()}}
dist+=(state==='read'?3:state==='fly'?(boost?26:11):state==='pass'?30:2)*dt;shake=Math.max(0,shake-dt*2);
g.save();g.translate(rnd(-12,12)*shake,rnd(-12,12)*shake);scene(dt);
for(const s of ships){s.z+=s.v*dt;s.x+=s.vx*dt;if(s.z<14||s.z>115){spawn(s);s.z=rnd(30,100)}}layer(()=>{for(const s of ships)if(M[s.name])place3d(s)});
for(let i=0;i<4;i++)if(i!==aim)tunnel(i);tunnel(aim);
const X=(sx-W/2)*SZ/F,Y=(cy-sy)*SZ/F,r=boost?34:20,q=g.createRadialGradient(sx,sy+8,0,sx,sy+8,r);q.addColorStop(0,boost?'#fde047ee':'#bff3ffee');q.addColorStop(1,'#38bdf800');g.fillStyle=q;g.fillRect(sx-r,sy+8-r,r*2,r*2);
if(prog&&M.challenger)layer(()=>craft(M.challenger,[X,Y,SZ],vx0/W*.3,-vy0/W*.25,-vx0/W*.55+(state==='crash'?Math.sin(t*22)*Math.max(0,1-t):0),.55));
else{g.fillStyle='#7fdcff';g.beginPath();[[sx,sy-24],[sx+30,sy+14],[sx,sy+5],[sx-30,sy+14]].forEach(p=>g.lineTo(p[0],p[1]));g.fill()}
bit=bit.filter(p=>(p.l-=dt)>0);for(const p of bit){p.x+=p.vx*dt;p.y+=p.vy*dt;p.vy+=300*dt;g.globalAlpha=Math.min(1,p.l*2);g.fillStyle=p.c;circle(p.x,p.y,p.r*p.l);g.fill()}g.globalAlpha=1;g.restore();
if(state==='read')text('Read, then drag to fly',H-30,15,'#fff');
if(state==='pass')text(combo>1?'Correct! \u00d7'+combo:'Correct!',cy,34,'#4ade80');
if(state==='crash'){text('Wrong! Follow the green tunnel',H-30,17,'#fecdd3');if(t<.35){g.fillStyle='rgba(225,29,72,'+(.45-t)+')';g.fillRect(0,0,W,H)}}
if(wipe>0){g.fillStyle='rgba(255,255,255,'+wipe+')';g.fillRect(0,0,W,H);wipe-=dt*2.5}
if((banner-=dt)>0){g.globalAlpha=Math.min(1,banner);text(NAMES_E[env],cy-24,22,'#fff');g.globalAlpha=1}
if((state==='pass'&&t>.65)||(state==='crash'&&t>1.8)){if(state==='pass'){env=(env+1)%NAMES_E.length;wipe=.85;banner=1.8}if(lives<1||++qi>=D.items.length)finish();else intro()}}
requestAnimationFrame(loop)};
intro();
})();
