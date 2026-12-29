/* Flight layer for sky_recall.html: read then fly, free steering, ring tunnels, changing worlds, music. */
(function(){
const tune=new Audio('../backgrounds/lecture_bg_music.mp3');tune.loop=true;tune.volume=.3;
let muted=false;try{muted=localStorage.getItem('wdMute')==='1'}catch(e){}
const mk=(tag,css)=>{const e=document.createElement(tag);e.style.cssText=css;return e};
const btn=mk('button','background:#0f172acc;border:1px solid #7dd3fc77;border-radius:20px;color:#fff;font-size:17px;padding:5px 12px');
function sound(){btn.textContent=muted?'\uD83D\uDD07':'\uD83D\uDD0A';btn.setAttribute('aria-label',muted?'Unmute music':'Mute music');if(muted||document.hidden)tune.pause();else tune.play().catch(()=>{})}
btn.onclick=()=>{muted=!muted;try{localStorage.setItem('wdMute',muted?'1':'0')}catch(e){}sound()};
$('bar').insertBefore(btn,$('l'));document.addEventListener('visibilitychange',sound);sound();

/* worlds */
const E=[
{n:'Desert',sky:['#3d7ec2','#e8c9a0','#ffe3b0'],gr:['#a9672f','#d49a54','#efc27c'],hill:'#c07f45',amp:40},
{n:'City',sky:['#0b1230','#4a3b78','#f08a6c'],gr:['#171a22','#2b303c','#454c5e'],hill:'#1b2038',amp:80},
{n:'Ocean',sky:['#2a6fc0','#8fd0f0','#e8faff'],gr:['#0b4266','#12688f','#2a93b5'],hill:'#3d7290',amp:8},
{n:'Forest',sky:['#4b86c0','#b5d8e8','#f4ead0'],gr:['#132b1a','#24492a','#3c6a38'],hill:'#2f5645',amp:45},
{n:'Snow Peaks',sky:['#23408a','#8fa8da','#f0e0ee'],gr:['#9fb6cf','#d5e3ef','#ffffff'],hill:'#7089ad',amp:95}];
function canvas(n,draw){const e=document.createElement('canvas');e.width=e.height=n;draw(e.getContext('2d'));return e}
function noise(n){const a=Array.from({length:n*n},Math.random),f=t=>t*t*(3-2*t);return(x,y)=>{x*=n/256;y*=n/256;const i=x|0,j=y|0,u=f(x-i),v=f(y-j),q=(p,r)=>a[(p%n)+(r%n)*n];return(q(i,j)*(1-u)+q(i+1,j)*u)*(1-v)+(q(i,j+1)*(1-u)+q(i+1,j+1)*u)*v}}
E.forEach(e=>{const C=e.gr.map(h=>[1,3,5].map(i=>parseInt(h.substr(i,2),16))),n1=noise(5),n2=noise(19),n3=noise(67);e.tile=canvas(256,b=>{const d=b.createImageData(256,256);
for(let y=0;y<256;y++)for(let x=0;x<256;x++){let v=clamp((n1(x,y)*.5+n2(x,y)*.32+n3(x,y)*.18-.5)*1.9+.5,0,1)*2;const k=v<1?0:1;v-=k;const o=(y*256+x)*4,s=Math.random()*14-7;for(let c=0;c<3;c++)d.data[o+c]=C[k][c]*(1-v)+C[k+1][c]*v+s;d.data[o+3]=255}b.putImageData(d,0,0)})});
const shape=(b,c,p)=>{b.fillStyle=c;b.beginPath();p.forEach(v=>b.lineTo(v[0],v[1]));b.fill()};
const cactus=canvas(128,b=>{b.strokeStyle='#2f6b3c';b.lineCap='round';b.lineJoin='round';[[16,[64,122,64,20]],[11,[64,80,36,78,36,46]],[11,[64,66,92,62,92,36]]].forEach(([w,p])=>{b.lineWidth=w;b.beginPath();for(let i=0;i<p.length;i+=2)b.lineTo(p[i],p[i+1]);b.stroke()})});
const pyramid=canvas(128,b=>{shape(b,'#d9a45f',[[4,128],[64,40],[78,128]]);shape(b,'#9c6b38',[[64,40],[124,128],[78,128]])});
const tower=c=>canvas(128,b=>{b.fillStyle=c;b.fillRect(36,8,56,120);for(let y=14;y<122;y+=10)for(let x=42;x<86;x+=11){b.fillStyle=Math.random()<.55?'#ffd57a':'#1b2233';b.fillRect(x,y,6,5)}b.fillStyle='#f43f5e';b.fillRect(62,0,3,8)});
const boat=canvas(128,b=>{shape(b,'#fff',[[62,14],[62,96],[22,96]]);shape(b,'#f97316',[[68,34],[68,96],[100,96]]);shape(b,'#5b3a29',[[14,102],[114,102],[96,124],[32,124]])});
const isle=canvas(128,b=>{b.fillStyle='#e6cc8f';b.beginPath();b.ellipse(64,120,60,9,0,0,7);b.fill();shape(b,'#6b4a2b',[[60,118],[70,44],[76,46],[70,118]]);[[20,56],[36,24],[78,16],[114,36],[112,66]].forEach(p=>shape(b,'#2f8a4c',[[73,44],[(73+p[0])/2,p[1]-10],p,[(73+p[0])/2,(44+p[1])/2+8]]))});
const pine=snow=>canvas(128,b=>{b.fillStyle='#3b2a1c';b.fillRect(60,104,8,24);[[40,110,46],[20,82,36],[4,52,26]].forEach(([top,base,h])=>{shape(b,'#1f4a2e',[[64-h,base],[64,top],[64+h,base]]);shape(b,snow?'#f1f7ff':'#356c42',[[64-h*(snow?.4:1),snow?top+(base-top)*.4:base],[64,top],[64,snow?top+(base-top)*.3:base]])})});
const peak=canvas(128,b=>{shape(b,'#7d92b3',[[0,128],[40,56],[64,8],[92,62],[128,128]]);shape(b,'#566a8c',[[64,8],[92,62],[128,128],[70,128]]);shape(b,'#fff',[[46,44],[64,8],[82,44],[70,40],[62,54],[56,40]])});
E[0].items=[cactus,cactus,pyramid];E[1].items=[tower('#2c3450'),tower('#41385c'),tower('#1f4050')];E[2].items=[boat,isle];E[3].items=[pine(),pine()];E[4].items=[pine(1),peak];

let env=0,wipe=0,banner=2,items=[];
function fill(far){items=Array.from({length:34},()=>item(rnd(8,far)))}
function item(z){const i=Math.random()*3|0;return{z,i,X:(Math.random()<.5?-1:1)*rnd(4,32),h:rnd(2,env===1?11:env===4?9:4)}}
fill(90);
function scene(dt,speed){const e=E[env];
let q=g.createLinearGradient(0,0,0,cy);e.sky.forEach((c,i)=>q.addColorStop(i/2,c));g.fillStyle=q;g.fillRect(-20,-20,W+40,cy+22);
q=g.createRadialGradient(W*.78,cy*.8,4,W*.78,cy*.8,W*.4);q.addColorStop(0,'#fff6d0');q.addColorStop(.12,'#ffe9a888');q.addColorStop(1,'#ffe9a800');g.fillStyle=q;g.fillRect(0,0,W,cy);
g.fillStyle=e.hill;g.beginPath();g.moveTo(-20,cy+2);for(let X=-20;X<=W+30;X+=env===1?22:10){const n=Math.abs(Math.sin(X*.021+env)*.6+Math.sin(X*.067)*.4),h=cy-6-e.amp*(env===4?Math.abs(Math.sin(X*.04)):n);g.lineTo(X,h);if(env===1)g.lineTo(X+19,h)}g.lineTo(W+30,cy+2);g.fill();
for(let y=cy+1;y<H+20;y+=3){const z=6*F/(y-cy),tw=Math.max(256/14*F/z,8),v=((z+dist)*14|0)&255;for(let X=(W/2%tw)-tw;X<W+20;X+=tw)g.drawImage(e.tile,0,v,256,1,X,y,tw+1,3.5)}
q=g.createLinearGradient(0,cy,0,cy+H*.12);q.addColorStop(0,e.sky[2]);q.addColorStop(1,e.sky[2]+'00');g.fillStyle=q;g.fillRect(-20,cy,W+40,H*.12);
items.forEach((o,n)=>{o.z-=speed*dt;if(o.z<4)items[n]=item(rnd(75,95))});
items.slice().sort((a,b)=>b.z-a.z).forEach(o=>{const p=P(o.X,-6,o.z),s=o.h*F/o.z;g.globalAlpha=clamp((95-o.z)/30,0,1);g.drawImage(e.items[o.i%e.items.length],p[0]-s/2,p[1]-s,s,s)});g.globalAlpha=1}

/* ship and controls */
let sx=0,sy=0,vx0=0,vy0=0,prog0=0,R=70,ring=[],bit=[],boost=false,id=null,ox=0,oy=0,ax=0,ay=0;
J.onpointerdown=J.onpointermove=J.onpointerup=J.onpointercancel=null;J.style.pointerEvents='none';J.style.opacity=.55;
const turbo=mk('button','position:fixed;right:18px;bottom:'+(innerHeight*.11)+'px;width:74px;height:74px;border-radius:50%;z-index:4;border:2px solid #fde047;background:#f59e0bbb;color:#fff;font-weight:800;touch-action:none');
turbo.textContent='BOOST';document.body.appendChild(turbo);
turbo.onpointerdown=e=>{e.stopPropagation();turbo.setPointerCapture(e.pointerId);boost=true};turbo.onpointerup=turbo.onpointercancel=()=>boost=false;
function drag(e){let a=(e.clientX-ox)/48,b=(e.clientY-oy)/48;const m=Math.hypot(a,b);if(m>1){ox+=(a-a/m)*48;oy+=(b-b/m)*48;a/=m;b/=m}const k=m<.08?0:.45+.55*Math.min(1,m);ax=a*k;ay=b*k;$('k').style.transform=`translate(${a*40}px,${b*40}px)`}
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

function tunnel(i){const o=opts[i],fly=state==='read'||state==='fly',mine=i===chosen;
let s=.55+.45*prog0*prog0,alpha=1;
if(state==='pass'){if(mine){s=1+t*5;alpha=1-t/.6}else alpha=1-t*3}
if(state==='crash'&&!o.ok&&!mine)alpha=.25;if(alpha<=0)return;
const x1=W/2+(ring[i][0]-W/2)*s,y1=cy+(ring[i][1]-cy)*s,r=R*s*(state==='crash'&&o.ok?1+.06*Math.sin(clock*12):1);
const col=fly?(i===aim?'#22d3ee':'#c4b5fd'):o.ok?'#4ade80':mine?'#fb7185':'#94a3b8';
g.save();g.globalAlpha=alpha;g.strokeStyle=col;
for(let k=5;k>0;k--){const d=1-k*.085;g.globalAlpha=alpha*(1-k*.16);g.lineWidth=2;g.beginPath();g.arc(x1+(W/2-x1)*k*.05,y1+(cy-y1)*k*.05,r*d,0,7);g.stroke()}
g.globalAlpha=alpha;g.fillStyle='#08112ccc';g.beginPath();g.arc(x1,y1,r*.84,0,7);g.fill();
g.shadowColor=col;g.shadowBlur=20;g.lineWidth=i===aim&&fly?9:6;g.beginPath();g.arc(x1,y1,r,0,7);g.stroke();g.shadowBlur=0;
g.setLineDash([6,12]);g.lineDashOffset=-clock*50;g.strokeStyle='#fff';g.lineWidth=2;g.beginPath();g.arc(x1,y1,r*.92,0,7);g.stroke();g.setLineDash([]);
if(!(state==='pass'&&mine)){let f=19,l;do{g.font='700 '+f+'px Roboto,sans-serif';l=words(o.w,r*1.45)}while((l.length*f*1.15>r*1.25||l.some(w=>g.measureText(w).width>r*1.5))&&--f>8);g.fillStyle='#fff';g.textAlign='center';g.textBaseline='middle';l.forEach((w,j)=>g.fillText(w,x1,y1+(j-(l.length-1)/2)*f*1.15,r*1.55))}g.restore()}
function text(m,y,size,col){g.font='800 '+size+'px Roboto,sans-serif';g.textAlign='center';g.textBaseline='middle';g.lineWidth=4;g.strokeStyle='#000a';g.strokeText(m,W/2,y);g.fillStyle=col;g.fillText(m,W/2,y)}

props=wall=debris=traffic=function(){};world=function(){};
loop=function(now){const dt=Math.min(.05,(now-last)/1000||0);last=now;clock+=dt;t+=dt;
if(state!=='over'){layout();cam=0;wz=22;
const k=Math.min(1,dt*16),max=W*1.5,go=state!=='crash';vx0+=((go?ax*max:0)-vx0)*k;vy0+=((go?ay*max:0)-vy0)*k;
sx=clamp(sx+vx0*dt,W*.08,W*.92);sy=clamp(sy+vy0*dt,ring[0][1]-R*.5,H-60);
aim=ring.reduce((b,p,i)=>Math.hypot(sx-p[0],sy-p[1])<Math.hypot(sx-ring[b][0],sy-ring[b][1])?i:b,0);
if(state==='read'&&t>.5&&(Math.hypot(ax,ay)>.2||boost)){state='fly';t=0}
if(state==='fly'){prog0+=dt*(D.speed||1)*(boost?2.8:1)/4.5;if(prog0>=1){prog0=1;arrive()}}
const speed=state==='read'?6:state==='fly'?(boost?55:24):state==='pass'?50:4;dist+=speed*dt;shake=Math.max(0,shake-dt*2);
g.save();g.translate(rnd(-14,14)*shake,rnd(-14,14)*shake);scene(dt,speed);
for(const s of ships){s.z+=s.v*dt;s.x+=s.vx*dt;if(s.z<14||s.z>115){spawn(s);s.z=rnd(30,100)}}layer(()=>{for(const s of ships)if(M[s.name])place3d(s)});
for(let i=0;i<4;i++)if(i!==aim)tunnel(i);tunnel(aim);
const X=(sx-W/2)*SZ/F,Y=(cy-sy)*SZ/F,fl=ctx=>{const r=boost?34:20,q=g.createRadialGradient(sx,sy+8,0,sx,sy+8,r);q.addColorStop(0,boost?'#fde047ee':'#bff3ffee');q.addColorStop(1,'#38bdf800');g.fillStyle=q;g.fillRect(sx-r,sy+8-r,r*2,r*2)};fl();
if(prog&&M.challenger)layer(()=>craft(M.challenger,[X,Y,SZ],vx0/W*.3,-vy0/W*.25,-vx0/W*.55+(state==='crash'?Math.sin(t*22)*Math.max(0,1-t):0),.55));
else shape(g,'#7fdcff',[[sx,sy-24],[sx+30,sy+14],[sx,sy+5],[sx-30,sy+14]]);
bit=bit.filter(p=>(p.l-=dt)>0);for(const p of bit){p.x+=p.vx*dt;p.y+=p.vy*dt;p.vy+=300*dt;g.globalAlpha=Math.min(1,p.l*2);g.fillStyle=p.c;g.beginPath();g.arc(p.x,p.y,p.r*p.l,0,7);g.fill()}g.globalAlpha=1;g.restore();
if(state==='read')text('Read, then drag to fly',H-30,15,'#fff');
if(state==='pass')text(combo>1?'Correct! \u00d7'+combo:'Correct!',cy,34,'#4ade80');
if(state==='crash'){text('Wrong! Follow the green ring',H-30,17,'#fecdd3');if(t<.35){g.fillStyle='rgba(225,29,72,'+(.45-t)+')';g.fillRect(0,0,W,H)}}
if(wipe>0){g.fillStyle='rgba(255,255,255,'+wipe+')';g.fillRect(0,0,W,H);wipe-=dt*2.5}
if((banner-=dt)>0){g.globalAlpha=Math.min(1,banner);text(E[env].n,cy-24,22,'#fff');g.globalAlpha=1}
if((state==='pass'&&t>.65)||(state==='crash'&&t>1.8)){if(state==='pass'){env=(env+1)%E.length;fill(90);wipe=.85;banner=1.8}if(lives<1||++qi>=D.items.length)finish();else intro()}}
requestAnimationFrame(loop)};
intro();
})();
