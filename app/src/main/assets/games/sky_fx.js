/* Upgrade layer for sky_recall.html: music, floating answers, hit/miss effects, scenery. */
(function(){
/* music */
const tune=new Audio('../backgrounds/lecture_bg_music.mp3');tune.loop=true;tune.volume=.3;
let muted=false;try{muted=localStorage.getItem('wdMute')==='1'}catch(e){}
const btn=document.createElement('button');btn.style.cssText='background:#0f172acc;border:1px solid #7dd3fc77;border-radius:20px;color:#fff;font-size:17px;padding:5px 12px';
function sound(){btn.textContent=muted?'\uD83D\uDD07':'\uD83D\uDD0A';btn.setAttribute('aria-label',muted?'Unmute music':'Mute music');if(muted||document.hidden)tune.pause();else tune.play().catch(()=>{})}
btn.onclick=()=>{muted=!muted;try{localStorage.setItem('wdMute',muted?'1':'0')}catch(e){}sound()};
$('bar').insertBefore(btn,$('l'));
document.addEventListener('visibilitychange',sound);addEventListener('pointerdown',()=>{if(!muted&&tune.paused)sound()});sound();

/* scenery: natural colours and textured ground */
[['#3f7fc4','#a9d0ee','#f3e3c8'],['#2f6fb8','#8cc2ea','#e4f2fb'],['#27335f','#b06a7c','#ffb270'],['#050a1c','#101c3d','#33456f']].forEach((s,i)=>SKY[i].splice(0,3,...s));
function noise(n,m){const a=Array.from({length:n*m},Math.random),f=t=>t*t*(3-2*t);return(x,y)=>{x*=n/256;y*=m/256;const i=x|0,j=y|0,u=f(x-i),v=f(y-j),q=(p,r)=>a[(p%n)+(r%m)*n];return(q(i,j)*(1-u)+q(i+1,j)*u)*(1-v)+(q(i,j+1)*(1-u)+q(i+1,j+1)*u)*v}}
const rgb=h=>[1,3,5].map(i=>parseInt(h.substr(i,2),16));
tiles.forEach((e,z)=>{const b=e.getContext('2d'),d=b.createImageData(256,256),sea=z===0,n1=noise(4,sea?16:4),n2=noise(16,sea?64:16),n3=noise(64,sea?128:64),C=[rgb(B[z][3]),rgb(B[z][1]),rgb(B[z][2])];
for(let y=0;y<256;y++)for(let x=0;x<256;x++){let v=clamp((n1(x,y)*.5+n2(x,y)*.32+n3(x,y)*.18-.5)*1.9+.5,0,1)*2;const k=v<1?0:1;v-=k;const g0=Math.random()*14-7,o=(y*256+x)*4;for(let c=0;c<3;c++)d.data[o+c]=C[k][c]*(1-v)+C[k+1][c]*v+g0;d.data[o+3]=255}
b.putImageData(d,0,0)});
function sprite(draw){const e=document.createElement('canvas');e.width=e.height=128;draw(e.getContext('2d'));return e}
const pine=sprite(b=>{b.fillStyle='#3b2a1c';b.fillRect(60,100,8,28);for(let i=0;i<420;i++){const y=rnd(4,114),half=y*.34,x=64+rnd(-half,half);b.strokeStyle=x<60?'#3f7048':x<72?'#2a5436':'#173524';b.lineWidth=rnd(2,4);b.beginPath();b.moveTo(x,y);b.lineTo(x+(x-64)*.22,y+rnd(5,11));b.stroke()}});
const peak=sprite(b=>{const P2=(c,p)=>{b.fillStyle=c;b.beginPath();p.forEach(v=>b.lineTo(v[0],v[1]));b.fill()};P2('#7488a3',[[0,128],[28,70],[44,58],[64,6],[82,44],[96,54],[128,128]]);P2('#4d5f7c',[[64,6],[82,44],[96,54],[128,128],[72,128],[70,60]]);P2('#f7fbff',[[47,48],[64,6],[82,44],[74,40],[69,56],[62,38],[55,52]])});
const thing0=thing;thing=function(o){if(o.z!=='pine'&&o.z!=='peak')return thing0(o);const z=o.d-dist,p=P(o.X,-6,z),k=F/z,w=o.w*k*1.2,h=o.h*k;if(p[0]+w<0||p[0]-w>W)return;g.globalAlpha=clamp((95-z)/30,0,1);if(o.z==='pine'){g.fillStyle='#0004';g.beginPath();g.ellipse(p[0]+w*.2,p[1],w*.5,h*.07,0,0,7);g.fill()}g.drawImage(o.z==='pine'?pine:peak,p[0]-w/2,p[1]-h,w,h);g.globalAlpha=1};
const shade=noise(4,4);
const world0=world;world=function(){world0();
let q=g.createRadialGradient(W*.78-cam*3,cy*.75,4,W*.78-cam*3,cy*.75,W*.55);q.addColorStop(0,'#fff2c855');q.addColorStop(1,'#fff2c800');g.fillStyle=q;g.fillRect(0,0,W,cy+H*.1);
for(let i=0;i<5;i++){const z=((i*19-dist)%95+95)%95+6,p=P((shade(i*51,i*90)-.5)*30,-6,z),r=6*F/z;g.fillStyle='#00000022';g.beginPath();g.ellipse(p[0],p[1],r,r*.18,0,0,7);g.fill()}
q=g.createRadialGradient(W/2,H*.55,H*.25,W/2,H*.55,H*.75);q.addColorStop(0,'#0000');q.addColorStop(1,'#0008');g.fillStyle=q;g.fillRect(-20,-20,W+40,H+40)};

/* floating answers */
let fx=[],was=0;
const lane=i=>(i+.5)*W/4,high=i=>cy-H*.075+Math.sin(clock*2+i*1.7)*7;
function burst(x,y,cols,n,shard){for(let i=0;i<n;i++){const a=rnd(0,6.28),v=rnd(60,shard?330:420);fx.push({x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v-90,life:rnd(.6,1.5),r:rnd(3,shard?13:7),a,c:cols[i%cols.length],shard})}}
impact=function(){chosen=aim;const ok=opts[aim].ok;state=ok?'pass':'crash';t=0;bits=[];const x0=lane(aim),y0=high(aim);
if(ok){killed++;best=Math.max(best,++combo);A&&A.sfx('hit');burst(x0,y0,['#4ade80','#fde047','#fff','#22d3ee'],90)}
else{lives--;combo=0;shake=1.6;A&&A.sfx('wrong');$('l').textContent='\u2665'.repeat(Math.max(0,lives));burst(x0,y0,['#fb7185','#f97316','#475569','#fecdd3'],70,1)}};
function hex(w,h){g.beginPath();[[-w/2,0],[-w/2+14,-h/2],[w/2-14,-h/2],[w/2,0],[w/2-14,h/2],[-w/2+14,h/2]].forEach(p=>g.lineTo(p[0],p[1]));g.closePath()}
function orb(o,i){const hit=i===chosen,fly=state==='fly';if(!fly&&hit&&(state==='crash'||t>.25))return;
const near=fly?clamp((FAR-wz)/(FAR-HIT),0,1):1,on=fly&&i===aim,s=.82+.18*near+(on?.06:0),w=W/4-8,h=96,x=lane(i),y=high(i);
const col=fly?(on?'#22d3ee':'#c4b5fd'):o.ok?'#4ade80':'#64748b';
g.save();g.translate(x,y);g.globalAlpha=!fly&&!o.ok?.35:1;
let q=g.createLinearGradient(0,h/2,0,h/2+60);q.addColorStop(0,col+'88');q.addColorStop(1,col+'00');g.fillStyle=q;g.beginPath();g.moveTo(-8,h/2);g.lineTo(8,h/2);g.lineTo(w*.3,h/2+60);g.lineTo(-w*.3,h/2+60);g.fill();
g.scale(s,s);g.shadowColor=col;g.shadowBlur=on?28:14;q=g.createLinearGradient(0,-h/2,0,h/2);q.addColorStop(0,'#2b3b6bf2');q.addColorStop(1,'#0a1024f2');hex(w,h);g.fillStyle=q;g.fill();g.strokeStyle=col;g.lineWidth=on?3.5:2;g.stroke();g.shadowBlur=0;
g.setLineDash([10,8]);g.lineDashOffset=-clock*30;g.lineWidth=1.5;g.beginPath();g.ellipse(0,h/2+9,w*.38,6,0,0,7);g.stroke();g.setLineDash([]);
let fs=18,lines;do{g.font='700 '+fs+'px Roboto,sans-serif';lines=words(o.w,w-18)}while((lines.length*fs*1.15>h-14||lines.some(l=>g.measureText(l).width>w-18))&&--fs>8);
g.fillStyle='#fff';g.textAlign='center';g.textBaseline='middle';lines.forEach((l,j)=>g.fillText(l,0,(j-(lines.length-1)/2)*fs*1.15,w-16));g.restore()}
function effects(){const dt=Math.min(.05,clock-was);was=clock;
if(state!=='fly'&&chosen>=0){const x0=lane(chosen),y0=high(chosen),ok=state==='pass',c=ok?'#4ade80':'#fb7185';
if(t<.22){const p=P(x,SY,SZ);g.strokeStyle=c;g.lineWidth=7*(1-t/.22)+2;g.beginPath();g.moveTo(p[0],p[1]);g.lineTo(x0,y0);g.stroke()}
for(let i=0;i<3;i++){const k=t*1.8-i*.18;if(k>0&&k<1){g.globalAlpha=1-k;g.strokeStyle=c;g.lineWidth=8*(1-k)+1;g.beginPath();g.arc(x0,y0,k*W*.6,0,7);g.stroke()}}
if(!ok&&t<.6){g.strokeStyle='#fff';g.lineWidth=2;g.globalAlpha=1-t/.6;for(let i=0;i<7;i++){g.beginPath();g.moveTo(x0,y0);for(let j=1;j<5;j++)g.lineTo(x0+Math.cos(i*.9)*j*26+rnd(-9,9),y0+Math.sin(i*.9)*j*26+rnd(-9,9));g.stroke()}g.fillStyle='#e11d48';g.globalAlpha=.35*(1-t/.6);g.fillRect(-20,-20,W+40,H+40)}
g.globalAlpha=1;g.fillStyle=c;g.strokeStyle='#000a';g.lineWidth=5;g.font='900 '+Math.round(30+10*Math.max(0,1-t*4))+'px Roboto,sans-serif';g.textAlign='center';g.textBaseline='middle';const msg=ok?(combo>1?'Correct! \u00d7'+combo:'Correct!'):'Wrong!';g.strokeText(msg,W/2,cy+H*.06);g.fillText(msg,W/2,cy+H*.06)}
fx=fx.filter(p=>(p.life-=dt)>0);for(const p of fx){p.vy+=420*dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.a+=7*dt;g.globalAlpha=clamp(p.life*1.6,0,1);g.fillStyle=p.c;g.save();g.translate(p.x,p.y);g.rotate(p.a);g.beginPath();const n=p.shard?3:8;for(let i=0;i<n;i++){const r=p.shard||i%2===0?p.r:p.r*.4,a=i*6.283/n;g.lineTo(Math.cos(a)*r,Math.sin(a)*r)}g.fill();g.restore()}g.globalAlpha=1}
wall=function(){};
const traffic0=traffic;traffic=function(front){traffic0(front);if(front){opts.forEach(orb);effects()}};
})();
