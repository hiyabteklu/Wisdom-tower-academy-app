/* Extra banner skills: drawing, icons, charts, motion. Plugs into banner.html. */
(function(){
var R=window.wtReg,S=window.wtSkills={},B=window.wtBg={};
function show(o){return Object.assign({opacity:1},o)}
function hide(o){return Object.assign({opacity:0},o)}
var none=show({transform:'none'});
R.IN.drop=[hide({transform:'translateY(-200%) scaleY(1.4)'}),show({transform:'translateY(8%) scaleY(.85)'}),none];
R.IN.elastic=[hide({transform:'scaleX(.2)'}),show({transform:'scaleX(1.25)'}),show({transform:'scaleX(.9)'}),none];
R.IN.blur=[hide({filter:'blur(12px)'}),show({filter:'blur(0)'})];
R.IN.glitch=[hide({transform:'translateX(-8%) skewX(20deg)'}),show({transform:'translateX(6%) skewX(-15deg)'}),hide({transform:'translateX(-3%)'}),none];
R.IN.swipe=[{clipPath:'inset(0 0 0 100%)'},{clipPath:'inset(0 0 0 0)'}];
R.LOOP.heartbeat=[{transform:'scale(1)'},{transform:'scale(1.15)'},{transform:'scale(1)'},{transform:'scale(1.1)'},{transform:'scale(1)'},{transform:'scale(1)'}];
R.LOOP.wobble=[{transform:'skewX(0)'},{transform:'skewX(8deg)'},{transform:'skewX(-6deg)'},{transform:'skewX(0)'}];
R.LOOP.blink=[{opacity:1},{opacity:.25},{opacity:1}];
R.LOOP.orbit=[0,1,2,3,4,5,6,7,8].map(function(i){var a=i*Math.PI/4;return{transform:'translate('+Math.cos(a)*20+'%,'+Math.sin(a)*20+'%)'}});
R.TRANS.blinds=[{clipPath:'inset(50% 0 50% 0)'},{clipPath:'inset(0 0 0 0)'}];
R.TRANS.diamond=[{clipPath:'polygon(50% 50%,50% 50%,50% 50%,50% 50%)'},{clipPath:'polygon(50% -60%,160% 50%,50% 160%,-60% 50%)'}];
R.TRANS.flip=[{transform:'perspective(600px) rotateY(90deg)'},{transform:'none'}];
R.TRANS.blur=R.IN.blur;

var ICONS={
 book:'M12 22Q30 14 50 24Q70 14 88 22V78Q70 70 50 80Q30 70 12 78ZM50 24V80',
 bulb:'M38 66C38 54 24 50 24 34C24 20 36 10 50 10S76 20 76 34C76 50 62 54 62 66ZM40 76H60M43 86H57',
 rocket:'M50 8C68 22 70 48 62 68H38C30 48 32 22 50 8ZM38 52L22 74L38 68M62 52L78 74L62 68M45 76L50 92L55 76M50 32a7 7 0 1 0 .1 0',
 cap:'M6 36L50 18L94 36L50 54ZM24 45V68Q50 84 76 68V45M94 36V66',
 trophy:'M30 14H70V38C70 52 62 60 50 60S30 52 30 38ZM30 22H16C16 38 22 44 32 44M70 22H84C84 38 78 44 68 44M50 60V76M32 86H68M40 76H60',
 check:'M18 54L40 76L84 24',
 star:'M50 8L62 38L94 40L69 61L78 92L50 74L22 92L31 61L6 40L38 38Z',
 atom:'M50 50m-42 0a42 16 0 1 0 84 0a42 16 0 1 0 -84 0M29 14C39 8 62 33 74 62S82 92 71 86S38 67 26 38S18 20 29 14M71 14C61 8 38 33 26 62S18 92 29 86S62 67 74 38S82 20 71 14',
 chip:'M28 28H72V72H28ZM40 40H60V60H40ZM38 28V12M50 28V12M62 28V12M38 72V88M50 72V88M62 72V88M28 38H12M28 50H12M28 62H12M72 38H88M72 50H88M72 62H88'
};

/* Draws d stroke by stroke, with an optional pen tip that follows the line. */
function sketch(box,d,vw,vh,it,a){
 var w=a.W*a.num(it.w,30)/100,s=a.svg('svg',{viewBox:'0 0 '+vw+' '+vh,width:w,height:w*vh/vw},box),t=a.num(it.draw,1.6);
 s.style.overflow='visible';
 var p=a.svg('path',{d:d,fill:'none',stroke:it.accent||a.accent,'stroke-width':a.num(it.stroke,3),'stroke-linecap':'round','stroke-linejoin':'round',pathLength:1},s);
 if(a.still)return;
 p.style.strokeDasharray=1;a.anim(p,[{strokeDashoffset:1},{strokeDashoffset:0}],{duration:t*1000,delay:a.delay});
 if(it.pen){var tip=a.svg('circle',{r:vw/40,fill:'#fff',opacity:0},s);
  var m=a.svg('animateMotion',{path:d,dur:t+'s',begin:a.delay/1000+'s',fill:'freeze'},tip);
  a.svg('set',{attributeName:'opacity',to:1,begin:a.delay/1000+'s',dur:t+'s'},tip)}
}
S.sketch=function(box,it,a){sketch(box,String(it.d||''),a.num(it.vw,100),a.num(it.vh,100),it,a)};
S.symbol=function(box,it,a){sketch(box,ICONS[it.name]||ICONS.star,100,100,it,a)};
S.underline=function(box,it,a){sketch(box,'M3 12Q30 5 55 10T97 7M12 17Q50 12 88 15',100,20,it,a)};
S.circled=function(box,it,a){sketch(box,'M52 4C20 2 3 14 4 27S30 49 56 47S98 36 96 22S74 3 40 7',100,50,it,a)};
S.curve=function(box,it,a){sketch(box,'M4 46C20 6 66 2 92 34M92 34L76 31M92 34L90 17',100,50,it,a)};
S.graph=function(box,it,a){
 var v=(it.values||[10,30,22,55,48,90]).slice(0,12).map(Number),max=Math.max.apply(null,v.concat(1));
 var d=v.map(function(n,i){return(i?'L':'M')+(6+i*92/Math.max(1,v.length-1))+' '+(54-n/max*48)}).join('');
 sketch(box,'M4 2V56H100'+d,100,60,it,a)};
S.ring=function(box,it,a){
 var p=Math.max(0,Math.min(100,a.num(it.value,75)));
 var w=a.W*a.num(it.w,22)/100,s=a.svg('svg',{viewBox:'0 0 100 100',width:w,height:w},box);
 var base={cx:50,cy:50,r:42,fill:'none','stroke-width':10,pathLength:100};
 a.svg('circle',Object.assign({stroke:'#ffffff26'},base),s);
 var c=a.svg('circle',Object.assign({stroke:it.accent||a.accent,'stroke-linecap':'round',transform:'rotate(-90 50 50)'},base),s);
 c.style.strokeDasharray='100';c.style.strokeDashoffset=100-p;
 if(!a.still)a.anim(c,[{strokeDashoffset:100},{strokeDashoffset:100-p}],{duration:1500,delay:a.delay});
 var t=a.svg('text',{x:50,y:59,'text-anchor':'middle',fill:'#fff','font-size':24,'font-weight':800},s);t.textContent=it.text==null?p+'%':String(it.text)};
function rows(box,list,a,gap,style){
 box.style.textAlign='left';
 list.slice(0,6).forEach(function(x,i){var n=a.el('div','',box);style(n,String(x),i);
  if(!a.still)a.anim(n,R.IN['slide-left'],{duration:450,delay:a.delay+i*gap})})}
S.checklist=function(box,it,a){rows(box,it.items||[],a,500,function(n,x){
 var tick=a.el('b','',n);tick.textContent='\u2713  ';tick.style.color=it.accent||a.accent;a.el('span','',n).textContent=x;n.style.margin='.2em 0'})};
S.chat=function(box,it,a){box.style.width=a.W*a.num(it.w,70)/100+'px';rows(box,it.messages||[],a,1100,function(n,x,i){
 n.style.display='flex';n.style.justifyContent=i%2?'flex-end':'flex-start';n.style.margin='.3em 0';
 var b=a.el('span','box',n);b.textContent=x;b.style.background=i%2?(it.accent||'#0e7490'):'#1f2937'})};
S.timeline=function(box,it,a){box.style.display='flex';box.style.width=a.W*a.num(it.w,86)/100+'px';
 (it.steps||[]).slice(0,5).forEach(function(x,i){var n=a.el('div','',box);n.style.cssText='flex:1;text-align:center;border-top:3px solid '+(it.accent||a.accent)+';padding-top:.5em';
  n.textContent='\u25CF '+x;if(!a.still)a.anim(n,R.IN.swipe,{duration:500,delay:a.delay+i*600})})};
S.stamp=function(box,it,a){var n=a.el('div','box',box);n.textContent=String(it.text||'NEW');var c=it.accent||'#f43f5e';
 n.style.cssText='color:'+c+';border:4px double '+c+';transform:rotate(-12deg)'};

function dots(bg,c,a,count,css,frames,time){for(var i=0;i<count;i++){var p=a.el('i','',bg);
 p.style.cssText=css(i,c[1+i%(c.length-1||1)]||'#fff');
 a.anim(p,frames(i),{duration:time(i),iterations:Infinity,delay:-i*170})}}
B.stars=function(bg,c,a){dots(bg,c,a,45,function(i,k){return'left:'+(i*53)%100+'%;top:'+(i*29)%100+'%;width:'+(1+i%3)+'px;height:'+(1+i%3)+'px;background:#fff'},
 function(){return[{opacity:.1},{opacity:1},{opacity:.1}]},function(i){return 1200+i%5*400})};
B.rain=function(bg,c,a){dots(bg,c,a,30,function(i,k){return'left:'+(i*31)%100+'%;top:-20%;width:2px;height:14%;border-radius:2px;background:linear-gradient(transparent,'+k+')'},
 function(){return[{transform:'translateY(0)'},{transform:'translateY('+a.H*1.4+'px)'}]},function(i){return 1100+i%6*250})};
B.bubbles=function(bg,c,a){dots(bg,c,a,16,function(i,k){var d=8+i%5*7;return'left:'+(i*43)%100+'%;bottom:-20%;width:'+d+'px;height:'+d+'px;border:1px solid '+k+';opacity:.6'},
 function(){return[{transform:'translateY(0)'},{transform:'translateY(-'+a.H*1.4+'px)'}]},function(i){return 4000+i%5*900})};
B.rays=function(bg,c,a){var p=a.el('i','',bg),d=a.W*1.5;
 p.style.cssText='left:50%;top:50%;margin:-'+d/2+'px;width:'+d+'px;height:'+d+'px;opacity:.18;background:repeating-conic-gradient('+(c[1]||'#22d3ee')+' 0 8deg,transparent 8deg 20deg)';
 a.anim(p,[{transform:'rotate(0)'},{transform:'rotate(360deg)'}],{duration:24000,iterations:Infinity})};
})();
