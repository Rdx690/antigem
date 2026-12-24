package ai.antigem.data.vfx

/**
 * The game maker: one prompt becomes a complete, playable single-file HTML game (no libraries,
 * no assets to download) — runner, snake, space shooter or memory match, themed by the prompt's
 * colours and titled from the user's own words. Touch and keyboard both work.
 */
object VfxGameEngine {

    fun detect(prompt: String): String {
        val p = prompt.lowercase()
        fun has(vararg w: String) = w.any { it in p }
        return when {
            has("snake", "saanp", "sap") -> "snake"
            has("shoot", "shooter", "space war", "spaceship", "alien", "goli", "firing", "battle ship", "war plane") -> "shooter"
            has("memory", "yaad", "pairs", "match match", "card game", "puzzle cards", "concentration") -> "memory"
            has("puzzle", "quiz", "riddle") -> "memory"
            else -> "runner"
        }
    }

    fun genreLabel(genreId: String): String = when (genreId) {
        "snake" -> "Snake"
        "shooter" -> "Space Shooter"
        "memory" -> "Memory Match"
        else -> "Endless Runner"
    }

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&#39;")

    private fun colorsFor(prompt: String): Pair<String, String> = when (VfxPrompt.theme(prompt)) {
        VfxTheme.RAIN -> "#38bdf8" to "#082f49"
        VfxTheme.FIRE -> "#fb923c" to "#431407"
        VfxTheme.GALAXY -> "#a78bfa" to "#1e1b4b"
        VfxTheme.OCEAN -> "#2dd4bf" to "#083344"
        VfxTheme.NEON -> "#f472b6" to "#0f0a2e"
        VfxTheme.NATURE -> "#4ade80" to "#052e16"
        VfxTheme.GOLD -> "#fbbf24" to "#451a03"
        VfxTheme.DARK -> "#94a3b8" to "#020617"
        VfxTheme.LOVE -> "#fb7185" to "#4c0519"
        VfxTheme.AURORA -> "#34d399" to "#022c22"
    }

    fun html(prompt: String): String {
        val title = escapeHtml(VfxPrompt.title(prompt))
        val (accent, bg) = colorsFor(prompt)
        val template = when (detect(prompt)) {
            "snake" -> SNAKE
            "shooter" -> SHOOTER
            "memory" -> MEMORY
            else -> RUNNER
        }
        return template
            .replace("%%TITLE%%", title)
            .replace("%%ACCENT%%", accent)
            .replace("%%BG%%", bg)
    }

    private const val SHELL_TOP = """
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<title>%%TITLE%%</title>
<style>
 html,body{margin:0;padding:0;background:#0b1020;color:#f8fafc;font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif;text-align:center;-webkit-user-select:none;user-select:none}
 body{padding:14px 10px 28px}
 h1{font-size:24px;margin:8px 0 2px;color:%%ACCENT%%;letter-spacing:.5px}
 .sub{font-size:13px;opacity:.75;margin-bottom:12px}
 canvas{background:%%BG%%;border:2px solid %%ACCENT%%;border-radius:14px;max-width:96vw;height:auto;touch-action:none;box-shadow:0 8px 32px rgba(0,0,0,.45)}
 .hud{font-size:16px;margin:10px 0;font-weight:600}
 button{background:%%ACCENT%%;color:#0b1020;border:0;border-radius:999px;padding:12px 26px;font-size:16px;font-weight:700;margin:8px 4px;cursor:pointer}
 button:active{transform:scale(.96)}
 .pad{display:flex;justify-content:center;gap:10px;margin-top:10px;flex-wrap:wrap}
 .pad button{width:62px;height:62px;border-radius:18px;font-size:22px;padding:0;color:#0b1020}
 .hint{font-size:12px;opacity:.65;margin-top:10px}
 .overlay{position:fixed;inset:0;background:rgba(2,6,23,.82);display:flex;flex-direction:column;align-items:center;justify-content:center;z-index:5;padding:20px}
 .overlay h2{color:%%ACCENT%%}
 .hidden{display:none!important}
</style></head><body>
<h1>%%TITLE%%</h1><div class="sub">Made with VFX AI Studio</div>
"""

    private val RUNNER = SHELL_TOP + """
<div class="hud">Score: <span id="score">0</span> &nbsp;·&nbsp; Best: <span id="best">0</span></div>
<canvas id="game" width="800" height="420"></canvas>
<div><button id="jumpBtn">JUMP</button><button id="restartBtn">Restart</button></div>
<div class="hint">Space / ↑ / tap JUMP — stars collect karo (+10), rukavaton se bacho!</div>
<div class="overlay" id="startOv"><h2>%%TITLE%%</h2><p>Tap / Space se jump karo.<br>Stars lo, obstacles se bacho. Speed badhti jayegi!</p><button id="startBtn">▶ Start Game</button></div>
<div class="overlay hidden" id="overOv"><h2>Game Over</h2><p id="finalTxt"></p><button id="againBtn">⟳ Play Again</button></div>
<script>
var cv=document.getElementById('game'),ctx=cv.getContext('2d');
var W=800,H=420,GROUND=352,ACC='%%ACCENT%%';
var best=+(localStorage.getItem('vfx_runner_best')||0);
var player,obs,stars,score,speed,running,lastT,spawnT,starT,dist;
function reset(){player={x:110,y:GROUND-46,w:42,h:46,vy:0,grounded:true};obs=[];stars=[];score=0;speed=5.2;running=false;spawnT=0;starT=0;dist=0;show(document.getElementById('score'),0);}
function show(el,v){el.textContent=v;}
function jump(){if(player.grounded&&running){player.vy=-15.5;player.grounded=false;}}
function startGame(){document.getElementById('startOv').classList.add('hidden');document.getElementById('overOv').classList.add('hidden');reset();running=true;lastT=performance.now();requestAnimationFrame(loop);}
function gameOver(){running=false;if(score>best){best=score;localStorage.setItem('vfx_runner_best',best);}show(document.getElementById('best'),best);document.getElementById('finalTxt').textContent='Score: '+score+' · Best: '+best;document.getElementById('overOv').classList.remove('hidden');}
function loop(t){if(!running)return;var dt=Math.min(33,t-lastT);lastT=t;var step=dt/16.7;
 player.vy+=0.85*step;player.y+=player.vy*step;if(player.y>=GROUND-player.h){player.y=GROUND-player.h;player.vy=0;player.grounded=true;}
 dist+=speed*step;score=Math.floor(dist/12);
 spawnT-=dt;if(spawnT<=0){var h=30+Math.random()*46;obs.push({x:W+20,w:22+Math.random()*20,h:h});spawnT=950+Math.random()*900-speed*70;}
 starT-=dt;if(starT<=0){stars.push({x:W+20,y:GROUND-90-Math.random()*150,r:10,a:Math.random()*6.28});starT=700+Math.random()*1200;}
 speed+=0.0016*step;
 for(var i=obs.length-1;i>=0;i--){var o=obs[i];o.x-=speed*step;if(o.x+o.w<0){obs.splice(i,1);}
  if(player.x<o.x+o.w-6&&player.x+player.w>o.x+6&&player.y+player.h>GROUND-o.h+4){gameOver();return;}}
 for(var j=stars.length-1;j>=0;j--){var s=stars[j];s.x-=speed*step;s.a+=0.08*step;if(s.x<-20){stars.splice(j,1);continue;}
  var dx=(player.x+21)-s.x,dy=(player.y+23)-s.y;if(dx*dx+dy*dy<1600){stars.splice(j,1);score+=10;}}
 show(document.getElementById('score'),score);
 draw();requestAnimationFrame(loop);}
function draw(){
 var g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'%%BG%%');g.addColorStop(1,'#0b1020');ctx.fillStyle=g;ctx.fillRect(0,0,W,H);
 ctx.fillStyle=ACC;ctx.globalAlpha=0.16;for(var i=0;i<7;i++){var bx=((i*170-(dist*0.4)%1190)+W)%(W+100)-50;ctx.beginPath();ctx.arc(bx,60+((i*53)%150),26,0,6.29);ctx.fill();}
 ctx.globalAlpha=1;ctx.fillStyle='rgba(255,255,255,.08)';ctx.fillRect(0,GROUND+2,W,4);
 ctx.fillStyle=ACC;ctx.fillRect(0,GROUND+6,W,H-GROUND-6);
 ctx.save();ctx.translate(player.x+21,player.y+23);ctx.rotate(player.grounded?0:Math.max(-0.25,Math.min(0.3,player.vy*0.012)));
 ctx.fillStyle=ACC;rr(-21,-23,42,46,12);ctx.fill();ctx.fillStyle='#0b1020';ctx.beginPath();ctx.arc(8,-6,5,0,6.29);ctx.fill();ctx.restore();
 ctx.fillStyle='#f87171';for(var a=0;a<obs.length;a++){var o2=obs[a];ctx.beginPath();ctx.moveTo(o2.x,GROUND);ctx.lineTo(o2.x+o2.w/2,GROUND-o2.h);ctx.lineTo(o2.x+o2.w,GROUND);ctx.closePath();ctx.fill();}
 ctx.fillStyle='#fde68a';for(var b=0;b<stars.length;b++){var s2=stars[b];ctx.save();ctx.translate(s2.x,s2.y);ctx.rotate(s2.a);star(0,0,5,13,6);ctx.fill();ctx.restore();}}
function star(x,y,n,ro,ri){ctx.beginPath();for(var i=0;i<n*2;i++){var r=i%2===0?ro:ri,a=i*Math.PI/n-Math.PI/2;var px=x+Math.cos(a)*r,py=y+Math.sin(a)*r;if(i===0)ctx.moveTo(px,py);else ctx.lineTo(px,py);}ctx.closePath();}
function rr(x,y,w,h,r){ctx.beginPath();ctx.moveTo(x+r,y);ctx.arcTo(x+w,y,x+w,y+h,r);ctx.arcTo(x+w,y+h,x,y+h,r);ctx.arcTo(x,y+h,x,y,r);ctx.arcTo(x,y,x+w,y,r);ctx.closePath();}
document.getElementById('startBtn').onclick=startGame;document.getElementById('againBtn').onclick=startGame;
document.getElementById('restartBtn').onclick=startGame;document.getElementById('jumpBtn').onclick=jump;
document.addEventListener('keydown',function(e){if(e.code==='Space'||e.code==='ArrowUp'){e.preventDefault();if(!running)startGame();else jump();}});
cv.addEventListener('pointerdown',function(e){e.preventDefault();if(running)jump();});
reset();show(document.getElementById('best'),best);draw();
</script></body></html>
"""

    private val SNAKE = SHELL_TOP + """
<div class="hud">Score: <span id="score">0</span> &nbsp;·&nbsp; Best: <span id="best">0</span></div>
<canvas id="game" width="640" height="640"></canvas>
<div class="pad"><button data-d="up">▲</button></div>
<div class="pad"><button data-d="left">◀</button><button data-d="down">▼</button><button data-d="right">▶</button></div>
<div class="hint">Arrow keys / WASD / buttons — khana khao, bada hote jao!</div>
<div class="overlay" id="startOv"><h2>%%TITLE%%</h2><p>Saanp ko ghumao, khana khao.<br>Deewar ya khud se takrao toh khel khatam!</p><button id="startBtn">▶ Start Game</button></div>
<div class="overlay hidden" id="overOv"><h2>Game Over</h2><p id="finalTxt"></p><button id="againBtn">⟳ Play Again</button></div>
<script>
var cv=document.getElementById('game'),ctx=cv.getContext('2d');
var N=20,CELL=32,ACC='%%ACCENT%%';
var best=+(localStorage.getItem('vfx_snake_best')||0);
var snake,dir,nextDir,food,score,run,acc,lastT,stepMs;
function reset(){snake=[{x:9,y:10},{x:8,y:10},{x:7,y:10}];dir={x:1,y:0};nextDir=dir;score=0;stepMs=165;acc=0;placeFood();document.getElementById('score').textContent=0;}
function placeFood(){while(true){var f={x:(Math.random()*N)|0,y:(Math.random()*N)|0};var ok=true;for(var i=0;i<snake.length;i++){if(snake[i].x===f.x&&snake[i].y===f.y)ok=false;}if(ok){food=f;return;}}}
function startGame(){document.getElementById('startOv').classList.add('hidden');document.getElementById('overOv').classList.add('hidden');reset();run=true;lastT=performance.now();requestAnimationFrame(loop);}
function gameOver(){run=false;if(score>best){best=score;localStorage.setItem('vfx_snake_best',best);}document.getElementById('best').textContent=best;document.getElementById('finalTxt').textContent='Score: '+score+' · Best: '+best;document.getElementById('overOv').classList.remove('hidden');}
function turn(dx,dy){if(dir.x===-dx&&dir.y===-dy)return;if(dir.x===dx&&dir.y===dy)return;nextDir={x:dx,y:dy};}
function loop(t){if(!run)return;var dt=t-lastT;lastT=t;acc+=dt;
 while(acc>=stepMs){acc-=stepMs;dir=nextDir;var head={x:snake[0].x+dir.x,y:snake[0].y+dir.y};
  if(head.x<0||head.y<0||head.x>=N||head.y>=N){gameOver();return;}
  var hit=false;for(var i=0;i<snake.length;i++){if(snake[i].x===head.x&&snake[i].y===head.y)hit=true;}
  if(hit){gameOver();return;}
  snake.unshift(head);
  if(head.x===food.x&&head.y===food.y){score+=10;document.getElementById('score').textContent=score;stepMs=Math.max(75,stepMs-3);placeFood();}
  else snake.pop();}
 draw();requestAnimationFrame(loop);}
function rr(x,y,w,h,r){ctx.beginPath();ctx.moveTo(x+r,y);ctx.arcTo(x+w,y,x+w,y+h,r);ctx.arcTo(x+w,y+h,x,y+h,r);ctx.arcTo(x,y+h,x,y,r);ctx.arcTo(x,y,x+w,y,r);ctx.closePath();}
function draw(){ctx.fillStyle='%%BG%%';ctx.fillRect(0,0,640,640);
 ctx.strokeStyle='rgba(255,255,255,.05)';ctx.lineWidth=1;for(var i=1;i<N;i++){ctx.beginPath();ctx.moveTo(i*CELL,0);ctx.lineTo(i*CELL,640);ctx.moveTo(0,i*CELL);ctx.lineTo(640,i*CELL);ctx.stroke();}
 ctx.fillStyle='#fde68a';ctx.beginPath();ctx.arc(food.x*CELL+16,food.y*CELL+16,10,0,6.29);ctx.fill();
 ctx.fillStyle=ACC;for(var j=snake.length-1;j>=0;j--){var s=snake[j];ctx.globalAlpha=j===0?1:Math.max(.35,1-j*0.02);rr(s.x*CELL+2,s.y*CELL+2,CELL-4,CELL-4,9);ctx.fill();}
 ctx.globalAlpha=1;ctx.fillStyle='#0b1020';var h0=snake[0];ctx.beginPath();ctx.arc(h0.x*CELL+11,h0.y*CELL+13,3,0,6.29);ctx.arc(h0.x*CELL+21,h0.y*CELL+13,3,0,6.29);ctx.fill();}
document.getElementById('startBtn').onclick=startGame;document.getElementById('againBtn').onclick=startGame;
var dirs={up:[0,-1],down:[0,1],left:[-1,0],right:[1,0]};
var btns=document.querySelectorAll('.pad button');for(var b=0;b<btns.length;b++){(function(btn){btn.addEventListener('pointerdown',function(e){e.preventDefault();var d=dirs[btn.getAttribute('data-d')];turn(d[0],d[1]);});})(btns[b]);}
document.addEventListener('keydown',function(e){var k=e.key;
 if(k==='ArrowUp'||k==='w'||k==='W'){turn(0,-1);e.preventDefault();}
 else if(k==='ArrowDown'||k==='s'||k==='S'){turn(0,1);e.preventDefault();}
 else if(k==='ArrowLeft'||k==='a'||k==='A'){turn(-1,0);e.preventDefault();}
 else if(k==='ArrowRight'||k==='d'||k==='D'){turn(1,0);e.preventDefault();}
 else if(k===' '&&!run){startGame();e.preventDefault();}});
var tx=0,ty=0;cv.addEventListener('touchstart',function(e){tx=e.touches[0].clientX;ty=e.touches[0].clientY;},{passive:true});
cv.addEventListener('touchend',function(e){var dx=e.changedTouches[0].clientX-tx,dy=e.changedTouches[0].clientY-ty;if(dx*dx+dy*dy<400)return;if(Math.abs(dx)>Math.abs(dy))turn(dx>0?1:-1,0);else turn(0,dy>0?1:-1);},{passive:true});
reset();document.getElementById('best').textContent=best;draw();
</script></body></html>
"""

    private val SHOOTER = SHELL_TOP + """
<div class="hud">Score: <span id="score">0</span> · Lives: <span id="lives">3</span> · Best: <span id="best">0</span></div>
<canvas id="game" width="720" height="560"></canvas>
<div><button id="fireBtn">FIRE</button><button id="restartBtn">Restart</button></div>
<div class="hint">← → / A D ya drag karke ship ghumao — dushmanon ko uda do!</div>
<div class="overlay" id="startOv"><h2>%%TITLE%%</h2><p>Ship bachao, 3 lives hain.<br>Har wave pe dushman tez honge!</p><button id="startBtn">▶ Start Game</button></div>
<div class="overlay hidden" id="overOv"><h2>Game Over</h2><p id="finalTxt"></p><button id="againBtn">⟳ Play Again</button></div>
<script>
var cv=document.getElementById('game'),ctx=cv.getContext('2d');
var W=720,H=560,ACC='%%ACCENT%%';
var best=+(localStorage.getItem('vfx_shooter_best')||0);
var ship,bullets,enemies,parts,score,lives,run,keys,spawnT,fireT,speedMul,lastT,waveT;
function reset(){ship={x:W/2-26,y:H-64,w:52,h:34};bullets=[];enemies=[];parts=[];score=0;lives=3;keys={};spawnT=0;fireT=0;speedMul=1;waveT=0;syncHud();}
function syncHud(){document.getElementById('score').textContent=score;document.getElementById('lives').textContent=lives;document.getElementById('best').textContent=best;}
function startGame(){document.getElementById('startOv').classList.add('hidden');document.getElementById('overOv').classList.add('hidden');reset();run=true;lastT=performance.now();requestAnimationFrame(loop);}
function explode(x,y,n,col){for(var i=0;i<n;i++){var a=Math.random()*6.283,s=1+Math.random()*3.4;parts.push({x:x,y:y,vx:Math.cos(a)*s,vy:Math.sin(a)*s,life:26+Math.random()*20,col:col});}}
function hit(){lives--;explode(ship.x+26,ship.y+12,26,'#f87171');syncHud();if(lives<=0){if(score>best){best=score;localStorage.setItem('vfx_shooter_best',best);}syncHud();run=false;document.getElementById('finalTxt').textContent='Score: '+score+' · Best: '+best;document.getElementById('overOv').classList.remove('hidden');}}
function loop(t){if(!run)return;var dt=Math.min(33,t-lastT);lastT=t;var st=dt/16.7;
 if(keys.left)ship.x-=7*st;if(keys.right)ship.x+=7*st;ship.x=Math.max(4,Math.min(W-56,ship.x));
 fireT-=dt;if(fireT<=0){bullets.push({x:ship.x+24,y:ship.y-8});fireT=170;}
 waveT+=dt;if(waveT>14000){waveT=0;speedMul+=0.25;}
 spawnT-=dt;if(spawnT<=0){enemies.push({x:20+Math.random()*(W-60),y:-24,vy:(1.3+Math.random()*1.4)*speedMul,ph:Math.random()*6.28,w:38,h:26});spawnT=Math.max(420,1050-speedMul*140);}
 for(var i=bullets.length-1;i>=0;i--){var b=bullets[i];b.y-=11*st;if(b.y<-12){bullets.splice(i,1);continue;}
  for(var j=enemies.length-1;j>=0;j--){var e=enemies[j];
   if(b.x>e.x&&b.x<e.x+e.w&&b.y>e.y&&b.y<e.y+e.h){explode(e.x+e.w/2,e.y+e.h/2,20,ACC);enemies.splice(j,1);bullets.splice(i,1);score+=15;syncHud();break;}}}
 for(var k=enemies.length-1;k>=0;k--){var e2=enemies[k];e2.y+=e2.vy*st;e2.ph+=0.03*st;var ex=e2.x+Math.sin(e2.ph)*14;
  if(e2.y>H-40){enemies.splice(k,1);hit();if(!run)return;continue;}
  if(ex<ship.x+48&&ex+e2.w>ship.x+4&&e2.y+e2.h>ship.y+6&&e2.y<ship.y+30){enemies.splice(k,1);explode(ex+19,e2.y+13,22,'#f87171');hit();if(!run)return;}}
 for(var p=parts.length-1;p>=0;p--){var pt=parts[p];pt.x+=pt.vx*st;pt.y+=pt.vy*st;pt.vy+=0.05*st;pt.life--;if(pt.life<=0)parts.splice(p,1);}
 draw();requestAnimationFrame(loop);}
function drawShip(x,y){ctx.fillStyle=ACC;ctx.beginPath();ctx.moveTo(x+26,y);ctx.lineTo(x+52,y+34);ctx.lineTo(x+36,y+30);ctx.lineTo(x+16,y+30);ctx.lineTo(x,y+34);ctx.closePath();ctx.fill();
 ctx.fillStyle='#f8fafc';ctx.beginPath();ctx.arc(x+26,y+16,7,0,6.29);ctx.fill();}
function drawEnemy(x,y){ctx.fillStyle='#f87171';ctx.beginPath();ctx.moveTo(x+19,y+26);ctx.lineTo(x+38,y);ctx.lineTo(x+30,y);ctx.lineTo(x+19,y+8);ctx.lineTo(x+8,y);ctx.lineTo(x,y);ctx.closePath();ctx.fill();
 ctx.fillStyle='#0b1020';ctx.beginPath();ctx.arc(x+19,y+13,4,0,6.29);ctx.fill();}
function draw(){var g=ctx.createLinearGradient(0,0,0,H);g.addColorStop(0,'%%BG%%');g.addColorStop(1,'#0b1020');ctx.fillStyle=g;ctx.fillRect(0,0,W,H);
 ctx.fillStyle='rgba(255,255,255,.7)';for(var i=0;i<40;i++){var sx=(i*173)%W,sy=((i*97)+(performance.now()*0.02*(1+i%3)))%H;ctx.globalAlpha=.25+.05*i% .5;ctx.fillRect(sx,sy,2,2);}ctx.globalAlpha=1;
 ctx.fillStyle='#fde68a';for(var b=0;b<bullets.length;b++){ctx.fillRect(bullets[b].x-2,bullets[b].y,4,12);}
 for(var e=0;e<enemies.length;e++){drawEnemy(enemies[e].x+Math.sin(enemies[e].ph)*14,enemies[e].y);}
 for(var p=0;p<parts.length;p++){var pt=parts[p];ctx.globalAlpha=Math.max(0,pt.life/40);ctx.fillStyle=pt.col;ctx.beginPath();ctx.arc(pt.x,pt.y,3,0,6.29);ctx.fill();}
 ctx.globalAlpha=1;drawShip(ship.x,ship.y);}
document.getElementById('startBtn').onclick=startGame;document.getElementById('againBtn').onclick=startGame;document.getElementById('restartBtn').onclick=startGame;
document.getElementById('fireBtn').addEventListener('pointerdown',function(e){e.preventDefault();fireT=0;});
function setKey(code,on){if(code==='ArrowLeft'||code==='KeyA')keys.left=on;if(code==='ArrowRight'||code==='KeyD')keys.right=on;}
document.addEventListener('keydown',function(e){setKey(e.code,true);if(e.code==='Space'){e.preventDefault();fireT=0;}if(e.code==='Space'&&!run)startGame();});
document.addEventListener('keyup',function(e){setKey(e.code,false);});
cv.addEventListener('pointermove',function(e){if(!run)return;var r=cv.getBoundingClientRect();var x=(e.clientX-r.left)*(W/r.width);ship.x=Math.max(4,Math.min(W-56,x-26));});
reset();draw();
</script></body></html>
"""

    private val MEMORY = SHELL_TOP + """
<style>.grid{display:grid;grid-template-columns:repeat(4,74px);gap:10px;justify-content:center;margin:14px auto}
.card{width:74px;height:92px;border-radius:14px;background:#1e293b;border:2px solid %%ACCENT%%;color:transparent;font-size:34px;cursor:pointer;display:flex;align-items:center;justify-content:center;transition:transform .18s}
.card.open{background:%%ACCENT%%;color:#0b1020;transform:scale(1.04)}
.card.done{background:#14532d;border-color:#4ade80;color:#bbf7d0;cursor:default}</style>
<div class="hud">Moves: <span id="score">0</span> · Pairs: <span id="pairs">0</span>/8 · Best moves: <span id="best">–</span></div>
<div class="grid" id="grid"></div>
<div><button id="restartBtn">New Game</button></div>
<div class="hint">Do cards flip karo — ek-jaise symbols milaao. Kam moves = zyada star!</div>
<div class="overlay hidden" id="overOv"><h2>Jeet gaye! ★</h2><p id="finalTxt"></p><button id="againBtn">⟳ Play Again</button></div>
<script>
var SYMS=['★','●','▲','◆','♥','✚','☾','♞'];
var first=null,lock=false,moves=0,found=0,best=+(localStorage.getItem('vfx_memory_best')||0);
function startGame(){var deck=SYMS.concat(SYMS);for(var i=deck.length-1;i>0;i--){var j=(Math.random()*(i+1))|0;var t=deck[i];deck[i]=deck[j];deck[j]=t;}
 first=null;lock=false;moves=0;found=0;document.getElementById('overOv').classList.add('hidden');
 document.getElementById('score').textContent=0;document.getElementById('pairs').textContent=0;
 document.getElementById('best').textContent=best?best:'–';
 var grid=document.getElementById('grid');grid.innerHTML='';
 for(var k=0;k<deck.length;k++){(function(sym){var el=document.createElement('div');el.className='card';el.textContent=sym;
  el.addEventListener('click',function(){flip(el,sym);});grid.appendChild(el);})(deck[k]);}}
function flip(el,sym){if(lock||el.classList.contains('open')||el.classList.contains('done'))return;
 el.classList.add('open');
 if(!first){first={el:el,sym:sym};return;}
 moves++;document.getElementById('score').textContent=moves;
 if(first.sym===sym){first.el.classList.add('done');el.classList.add('done');found++;document.getElementById('pairs').textContent=found;first=null;
  if(found===8){var star=moves<=14?'★★★':(moves<=22?'★★☆':'★☆☆');
   if(!best||moves<best){best=moves;localStorage.setItem('vfx_memory_best',best);}
   document.getElementById('finalTxt').textContent='Moves: '+moves+' · Rating: '+star+' · Best: '+best;
   setTimeout(function(){document.getElementById('overOv').classList.remove('hidden');},450);}}
 else{lock=true;var a=first.el;first=null;setTimeout(function(){a.classList.remove('open');el.classList.remove('open');lock=false;},650);}}
document.getElementById('restartBtn').onclick=startGame;document.getElementById('againBtn').onclick=startGame;
startGame();
</script></body></html>
"""
}
