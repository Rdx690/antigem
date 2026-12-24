package ai.antigem.data.vfx

/**
 * The animation maker: a self-contained animated canvas film (the same theme art the video
 * renderer draws, but live in the browser) from one prompt — rain, fire, galaxy, ocean waves,
 * neon grid, aurora, gold sparkles, nature petals, dark fog or love hearts, with an animated title.
 */
object VfxAnimationEngine {

    fun themeId(theme: VfxTheme): String = theme.name.lowercase()

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&#39;")

    fun html(prompt: String): String {
        val theme = VfxPrompt.theme(prompt)
        val title = escapeHtml(VfxPrompt.title(prompt))
        val flavour = escapeHtml(VfxPrompt.flavourWord(prompt))
        return TEMPLATE
            .replace("%%TITLE%%", title)
            .replace("%%FLAVOUR%%", flavour)
            .replace("%%THEME%%", themeId(theme))
    }

    private const val TEMPLATE = """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<title>%%TITLE%%</title>
<style>
 html,body{margin:0;padding:0;height:100%;background:#050816;overflow:hidden;font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif}
 #stage{position:fixed;inset:0}
 canvas{position:absolute;inset:0;width:100%;height:100%;display:block}
 .titleWrap{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;pointer-events:none;text-align:center;padding:0 18px}
 h1{color:#fff;font-size:clamp(28px,7vw,58px);margin:0;letter-spacing:1px;text-shadow:0 0 26px rgba(255,255,255,.55),0 4px 18px rgba(0,0,0,.6);animation:rise 1.1s cubic-bezier(.2,.8,.2,1) both}
 .sub{color:#e2e8f0;font-size:clamp(14px,3.4vw,20px);opacity:0;animation:rise 1s .55s cubic-bezier(.2,.8,.2,1) forwards;text-shadow:0 2px 10px rgba(0,0,0,.7)}
 .foot{position:absolute;left:0;right:0;bottom:18px;text-align:center;color:rgba(255,255,255,.75);font-size:12px;letter-spacing:2px;opacity:0;animation:rise 1s 1s forwards}
 @keyframes rise{from{opacity:0;transform:translateY(26px) scale(.96)}to{opacity:1;transform:translateY(0) scale(1)}}
 #replay{position:absolute;right:16px;bottom:44px;background:rgba(255,255,255,.14);color:#fff;border:1px solid rgba(255,255,255,.4);border-radius:999px;padding:10px 18px;font-size:14px;cursor:pointer;backdrop-filter:blur(6px)}
</style></head><body>
<div id="stage">
 <canvas id="cv"></canvas>
 <div class="titleWrap"><div><h1 id="ttl">%%TITLE%%</h1><div class="sub" id="sub">%%FLAVOUR%%</div></div></div>
 <div class="foot">VFX AI STUDIO · ANIMATION</div>
 <button id="replay">⟳ Replay</button>
</div>
<script>
var THEME='%%THEME%%';
var cv=document.getElementById('cv'),ctx=cv.getContext('2d');
var W=0,H=0,DPR=Math.min(2,window.devicePixelRatio||1);
var parts=[],t0=performance.now(),burstT=0;
function resize(){W=innerWidth;H=innerHeight;cv.width=W*DPR;cv.height=H*DPR;ctx.setTransform(DPR,0,0,DPR,0,0);seed();}
function seed(){parts=[];var n=110;
 var palette={rain:['#7dd3fc','#bae6fd','#ffffff'],fire:['#fb923c','#facc15','#f87171','#ffffff'],galaxy:['#c4b5fd','#f9a8d4','#ffffff','#93c5fd'],ocean:['#5eead4','#7dd3fc','#ffffff'],neon:['#f472b6','#22d3ee','#a78bfa'],nature:['#86efac','#f9a8d4','#fde68a'],gold:['#fbbf24','#fde68a','#ffffff'],dark:['#cbd5e1','#94a3b8','#e2e8f0'],love:['#fda4af','#f9a8d4','#fff1f2'],aurora:['#6ee7b7','#a78bfa','#67e8f9','#f9a8d4']};
 var cols=palette[THEME]||palette.aurora;
 for(var i=0;i<n;i++){parts.push({x:Math.random()*W,y:Math.random()*H,s:.6+Math.random()*2.6,vx:(Math.random()-.5)*.5,vy:(Math.random()-.5)*.5,
  c:cols[(Math.random()*cols.length)|0],ph:Math.random()*6.28,sp:.5+Math.random()*2,rot:Math.random()*6.28,vr:(Math.random()-.5)*.04});}}
function sky(){var g;
 if(THEME==='fire'){g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#1a0505');g.addColorStop(.6,'#3b0a06');g.addColorStop(1,'#7c2d12');}
 else if(THEME==='ocean'){g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#0c4a6e');g.addColorStop(1,'#164e63');}
 else if(THEME==='neon'){g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#2e1065');g.addColorStop(.55,'#701a44');g.addColorStop(1,'#0f0a2e');}
 else if(THEME==='gold'){g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#451a03');g.addColorStop(1,'#78350f');}
 else if(THEME==='dark'){g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#020617');g.addColorStop(1,'#1e293b');}
 else if(THEME==='love'){g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#500724');g.addColorStop(1,'#831843');}
 else if(THEME==='nature'){g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#052e16');g.addColorStop(1,'#14532d');}
 else if(THEME==='rain'){g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#082f49');g.addColorStop(1,'#0c4a6e');}
 else{g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'#0b1026');g.addColorStop(.6,'#131b3a');g.addColorStop(1,'#06281f');}
 ctx.fillStyle=g;ctx.fillRect(0,0,W,H);}
function wave(baseY,amp,len,speed,color,alpha){ctx.fillStyle=color;ctx.globalAlpha=alpha;ctx.beginPath();ctx.moveTo(0,H);
 for(var x=0;x<=W;x+=8){var y=baseY+Math.sin(x/len+speed)*amp;ctx.lineTo(x,y);}
 ctx.lineTo(W,H);ctx.closePath();ctx.fill();ctx.globalAlpha=1;}
function heart(x,y,s,color,alpha){ctx.fillStyle=color;ctx.globalAlpha=alpha;ctx.beginPath();
 ctx.moveTo(x,y+s*.9);ctx.bezierCurveTo(x-s*1.4,y+s*.1,x-s*.7,y-s*.9,x,y-s*.25);
 ctx.bezierCurveTo(x+s*.7,y-s*.9,x+s*1.4,y+s*.1,x,y+s*.9);ctx.fill();ctx.globalAlpha=1;}
function sparkle(x,y,s,color,alpha){ctx.strokeStyle=color;ctx.globalAlpha=alpha;ctx.lineWidth=1.6;ctx.beginPath();
 ctx.moveTo(x-s,y);ctx.lineTo(x+s,y);ctx.moveTo(x,y-s);ctx.lineTo(x,y+s);ctx.stroke();ctx.globalAlpha=1;}
function draw(t){var time=(t-t0)/1000;sky();
 var i,p;
 // soft centre glow, breathing
 var pulse=.75+.25*Math.sin(time*.9);
 var rg=ctx.createRadialGradient(W/2,H*.46,10,W/2,H*.46,Math.max(W,H)*.42);
 rg.addColorStop(0,'rgba(255,255,255,'+(.13*pulse)+')');rg.addColorStop(1,'rgba(255,255,255,0)');
 ctx.fillStyle=rg;ctx.fillRect(0,0,W,H);
 if(THEME==='neon'){ // synthwave sun + grid
  var horizon=H*.62;var sg=ctx.createLinearGradient(0,horizon-160,0,horizon);
  sg.addColorStop(0,'#f59e0b');sg.addColorStop(.55,'#ec4899');sg.addColorStop(1,'#8b5cf6');
  ctx.fillStyle=sg;ctx.beginPath();ctx.arc(W/2,horizon,Math.min(W,H)*.24,Math.PI,0);ctx.fill();
  ctx.strokeStyle='rgba(34,211,238,.55)';ctx.lineWidth=1.4;
  for(var gy=0;gy<9;gy++){var yy=horizon+Math.pow(gy/8,1.8)*(H-horizon);ctx.beginPath();ctx.moveTo(0,yy);ctx.lineTo(W,yy);ctx.stroke();}
  for(var gx=-8;gx<=8;gx++){ctx.beginPath();ctx.moveTo(W/2+gx*18,horizon);ctx.lineTo(W/2+gx*W*.16,H);ctx.stroke();}}
 if(THEME==='aurora'){for(var b=0;b<3;b++){wave(H*.22+b*46,26+b*8,190-b*40,time*(.25+b*.12),'rgba(52,211,153,.20)',1);wave(H*.30+b*40,20+b*7,150-b*30,-time*.2+b,'rgba(167,139,250,.16)',1);}}
 if(THEME==='ocean'){for(var w2=0;w2<3;w2++){wave(H*(.66+w2*.11),8+w2*4,120,time*(.7+w2*.25),'rgba(45,212,191,.35)',1);}}
 if(THEME==='dark'){ctx.fillStyle='rgba(226,232,240,.9)';ctx.beginPath();ctx.arc(W*.78,H*.2,26,0,6.29);ctx.fill();
  for(var f=0;f<5;f++){var fx=((f*W*.24+time*22*(f%2?1:-1))%(W+260)+W+260)%(W+260)-130;var fy=H*(.55+f*.09);
   ctx.fillStyle='rgba(203,213,225,.10)';ctx.beginPath();ctx.ellipse(fx,fy,150,26,0,0,6.29);ctx.fill();}}
 for(i=0;i<parts.length;i++){p=parts[i];p.ph+=.02;
  if(THEME==='rain'){p.y+=9*p.sp*.5;p.x-=1.6;if(p.y>H+10){p.y=-10;p.x=Math.random()*(W+100);}
   ctx.strokeStyle=p.c;ctx.globalAlpha=.55;ctx.lineWidth=1.2;ctx.beginPath();ctx.moveTo(p.x,p.y);ctx.lineTo(p.x-5,p.y+16*p.sp);ctx.stroke();ctx.globalAlpha=1;continue;}
  if(THEME==='fire'){p.y-=p.sp*1.1;p.x+=Math.sin(time*3+p.ph)*.7;if(p.y<-12){p.y=H+12;p.x=Math.random()*W;}
   ctx.fillStyle=p.c;ctx.globalAlpha=.5+.4*Math.sin(time*6+p.ph);ctx.beginPath();ctx.arc(p.x,p.y,p.s*1.5,0,6.29);ctx.fill();ctx.globalAlpha=1;continue;}
  if(THEME==='galaxy'){p.x+=p.vx*.3+Math.sin(time+p.ph)*.15;p.y+=p.vy*.3;
   ctx.fillStyle=p.c;ctx.globalAlpha=.45+.55*Math.abs(Math.sin(time*p.sp+p.ph));ctx.beginPath();ctx.arc(p.x,p.y,p.s,0,6.29);ctx.fill();ctx.globalAlpha=1;continue;}
  if(THEME==='ocean'){p.y-=p.sp*.45;p.x+=Math.sin(time*2+p.ph)*.4;if(p.y<-12){p.y=H*.7;p.x=Math.random()*W;}
   ctx.strokeStyle=p.c;ctx.globalAlpha=.6;ctx.beginPath();ctx.arc(p.x,p.y,p.s*2.2,0,6.29);ctx.stroke();ctx.globalAlpha=1;continue;}
  if(THEME==='nature'){p.y+=p.sp*.55;p.x+=Math.sin(time*1.6+p.ph)*.9;p.rot+=p.vr;if(p.y>H+14){p.y=-14;p.x=Math.random()*W;}
   ctx.fillStyle=p.c;ctx.globalAlpha=.75;ctx.save();ctx.translate(p.x,p.y);ctx.rotate(p.rot);
   ctx.beginPath();ctx.ellipse(0,0,p.s*3.4,p.s*1.7,0,0,6.29);ctx.fill();ctx.restore();ctx.globalAlpha=1;continue;}
  if(THEME==='gold'){p.y+=p.sp*.7;p.rot+=p.vr*2;if(p.y>H+14){p.y=-14;p.x=Math.random()*W;}
   sparkle(p.x,p.y,(3+p.s*2.4)*(0.6+0.4*Math.sin(time*3+p.ph)),p.c,.35+.5*Math.abs(Math.sin(time*2+p.ph)));continue;}
  if(THEME==='love'){p.y-=p.sp*.6;p.x+=Math.sin(time*1.8+p.ph)*.6;if(p.y<-16){p.y=H+16;p.x=Math.random()*W;}
   heart(p.x,p.y,p.s*3.4,p.c,.75);continue;}
  if(THEME==='dark'){p.x+=p.vx*.5;p.y+=p.vy*.3;ctx.fillStyle=p.c;ctx.globalAlpha=.25+.35*Math.abs(Math.sin(time+p.ph));ctx.beginPath();ctx.arc(p.x,p.y,p.s*.8,0,6.29);ctx.fill();ctx.globalAlpha=1;continue;}
  // aurora / neon fallback drift
  p.x+=p.vx;p.y+=p.vy+Math.sin(time+p.ph)*.25;
  if(p.x<-10)p.x=W+10;if(p.x>W+10)p.x=-10;if(p.y<-10)p.y=H+10;if(p.y>H+10)p.y=-10;
  ctx.fillStyle=p.c;ctx.globalAlpha=.4+.5*Math.abs(Math.sin(time*p.sp+p.ph));ctx.beginPath();ctx.arc(p.x,p.y,p.s,0,6.29);ctx.fill();ctx.globalAlpha=1;}
 // centre burst at ~1.5s
 var bt=(time-burstT);
 if(bt>1.4&&bt<2.6){var k=(bt-1.4)/1.2;ctx.strokeStyle='rgba(255,255,255,'+(.8*(1-k))+')';ctx.lineWidth=3;
  ctx.beginPath();ctx.arc(W/2,H*.46,20+k*Math.min(W,H)*.34,0,6.29);ctx.stroke();
  for(var s2=0;s2<10;s2++){var a=s2*.628+time*.4+s2;var rr2=30+k*Math.min(W,H)*.3;
   sparkle(W/2+Math.cos(a)*rr2,H*.46+Math.sin(a)*rr2*.62,10*(1-k)+3,'#ffffff',.9*(1-k));}}
 // vignette
 var vg=ctx.createRadialGradient(W/2,H/2,Math.min(W,H)*.35,W/2,H/2,Math.max(W,H)*.75);
 vg.addColorStop(0,'rgba(0,0,0,0)');vg.addColorStop(1,'rgba(0,0,0,.42)');ctx.fillStyle=vg;ctx.fillRect(0,0,W,H);
 requestAnimationFrame(draw);}
document.getElementById('replay').addEventListener('click',function(e){e.stopPropagation();t0=performance.now();burstT=0;
 var h=document.getElementById('ttl');h.style.animation='none';void h.offsetWidth;h.style.animation='';
 var s=document.getElementById('sub');s.style.animation='none';void s.offsetWidth;s.style.animation='';});
document.getElementById('stage').addEventListener('pointerdown',function(){var now=performance.now();if(now-t0>2600){t0=now;burstT=(now)/1000-((now-t0)/1000);burstT=0;}});
addEventListener('resize',resize);resize();requestAnimationFrame(draw);
</script></body></html>
"""
}
