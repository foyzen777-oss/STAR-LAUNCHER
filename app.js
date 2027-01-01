'use strict';
const $=id=>document.getElementById(id);
const paths={
 shirt:"M8 3Q12 8 16 3L22 7 19 12 17 11V21H7V11L5 12 2 7Z",
 home:"M3 10 12 3l9 7v10a1 1 0 0 1-1 1h-5v-8H9v8H4a1 1 0 0 1-1-1Z",
 devices:"M11 17H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h13a2 2 0 0 1 2 2v2M6 21h5M9 17v4M15 10h6a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1h-6a1 1 0 0 1-1-1v-9a1 1 0 0 1 1-1M18 18h.01",
 pad:"M7 6h10q4 0 5 11c0 3-2 4-4 2l-3-3H9l-3 3c-2 2-4 1-4-2Q3 6 7 6ZM6 11h4m-2-2v4m7-1h.05m2.5-2h.05",
 close:"M6 6l12 12M6 18 18 6",down:"m6 9 6 6 6-6",right:"m9 6 6 6-6 6",
 play:"M5 4q0-2 2-1l14 8q1 1 0 2L7 21q-2 1-2-1Z",
 user:"M16 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0M4 21v-1a6 5 0 0 1 6-5h4a6 5 0 0 1 6 5v1",
 star:"m12 2 3.1 6.4 7 1-5.1 5 1.2 7-6.2-3.3-6.2 3.3 1.2-7-5.1-5 7-1Z",
 box:"M12 2 3 7v10l9 5 9-5V7ZM3 7l9 5 9-5M12 12v10m-4.5-17.5 9 5",
 settings:"M3 7h3m5 0h10M3 17h10m5 0h3M11 7a2.5 2.5 0 1 1-5 0 2.5 2.5 0 1 1 5 0M18 17a2.5 2.5 0 1 1-5 0 2.5 2.5 0 1 1 5 0",
 mirror:"M12 2v20M8 5v14H2ZM16 5v14h6Z",undo:"M3 11a9 9 0 1 1 3 8M3 5v6h6",
 send:"M3 4l18 8-18 8 2-8ZM5 12h16",
 eye:"M2 12q10-16 20 0-10 16-20 0ZM15 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0",
 picture:"M3 3h18v18H3zM3 17l6-6 4 4 3-3 5 5M17 7h.01",
 paint:"M12 2a10 10 0 0 0 0 20c4 0 1-4 3-6 2-2 7 2 7-5 0-5-5-9-10-9ZM7 10h.1m3-4h.1m5 1h.1m3 4h.1"
};
const icon=k=>'<svg aria-hidden="true" viewBox="0 0 24 24" fill="'+(k==='play'?'currentColor':'none')+'" stroke="currentColor" stroke-width="1.85" stroke-linecap="round" stroke-linejoin="round"><path d="'+paths[k]+'"/></svg>';
document.querySelectorAll('[data-i]').forEach(i=>i.innerHTML=icon(i.dataset.i));
const javaFor={"26.4.1":25,"26.3":25,"26.2":25,"26.1":25,"1.21.11":21,"1.21.8":21,"1.21.5":21,"1.21.4":21,"1.21.1":21,"1.20.6":21,"1.20.4":17,"1.20.1":17,"1.19.4":17,"1.19.2":17,"1.18.2":17,"1.17.1":17,"1.16.5":8,"1.16.1":8,"1.14.4":8,"1.12.2":8};
const versions=Object.keys(javaFor);
const colors=[
 ['8cda56','5d9c39','865437'],['ffb2d8','ce6097','994277'],['74f4f4','2bb5ca','26698d'],['ffd856','e1992b','ac682e'],
 ['c1a0ff','915fe4','6742ae'],['bfeaff','72b4ea','5688d2'],['79ea9c','36b979','1a8262'],['ff8d51','cf4334','85253a']
];
// Procedurally shaded voxel symbols, one palette per release.
function block(n){
 let r=131+n,svg='<svg aria-hidden="true" viewBox="0 0 32 36"><defs>';
 const shade=(hex,f)=>'#'+hex.match(/../g).map(c=>Math.max(0,Math.min(255,Math.round(parseInt(c,16)*f))).toString(16).padStart(2,'0')).join('');
 for(let i=0;i<3;i++){
   const k='face'+n+'_'+i;
   svg+='<pattern id="'+k+'" width="16" height="16" patternUnits="userSpaceOnUse">';
   for(let x=0;x<8;x++)for(let y=0;y<8;y++){
     r=(r*16807)%2147483647;
     let c=i===0?0:1;
     if(i&&(n===0?y>1+r%3:r%6===0))c=2;
     if(i&&n&&r%7===1)c=0;
     const f=(.86+r%29/100)*(i===2?.77:1);
     svg+='<rect x="'+2*x+'" y="'+2*y+'" width="2.06" height="2.06" fill="'+shade(colors[n%colors.length][c],f)+'"/>';
   }
   svg+='</pattern>';
 }
 return svg+'</defs>'+['1 .56 -1 .56 16 1','1 .56 0 1 0 10','1 -.56 0 1 16 19'].map((m,i)=>'<rect width="16" height="16" transform="matrix('+m+')" fill="url(#face'+n+'_'+i+')"/>').join('')+'</svg>';
}
const cubes=versions.map((_,n)=>block(n));
const defaults=()=>({version:'26.4.1',size:13,buttons:[[1150,5510],[370,7300],[1150,7300],[1930,7300],[1150,9250],[9050,7620],[8200,5820],[9650,5270],[9300,340],[280,340],[2650,9150],[1090,340],[1900,340]]});
const keys=['W','A','S','D','Shift','↑','ЛКМ','ПКМ','E','Esc','Ctrl','T','F5'];
const hints=['Вперёд','Влево','Назад','Вправо','Присесть','Прыжок','Атака','Использовать','Инвентарь','Пауза','Бег','Чат','Камера'];
const phone=!!window.StarAndroid;
const read=(k,d)=>{try{return JSON.parse(localStorage.getItem('star.'+k))??d}catch{return d}};
const write=(k,d)=>localStorage.setItem('star.'+k,JSON.stringify(d));
let meta={ready:[]},prefs,account,slot,filter=false,create=false,page='home',dirty=false,busy=false,stamp=0,edit=false;
let toastTimer,saveTimer,seq=0;
const pending=new Map();
window.starReply=(id,s)=>{const ticket=pending.get(id);if(ticket){pending.delete(id);ticket(JSON.parse(s))}};
async function api(action,params={}){
 const data=JSON.stringify({...params,action});
 let reply;
 if(phone)reply=await new Promise(resolve=>{pending.set(++seq,resolve);StarAndroid.call(seq,data)});
 else {
   const result=await fetch('/api',{method:'POST',headers:{'X-Star':'1','Content-Type':'application/json'},body:data});
   if(!result.ok)throw Error('Соединение прервано. Открой STAR LAUNCHER заново.');
   reply=await result.json();
 }
 if(reply.error)throw Error(reply.error);
 return reply;
}
function toast(text){
 clearTimeout(toastTimer);
 $('toast').textContent=text;$('toast').hidden=false;
 toastTimer=setTimeout(()=>$('toast').hidden=true,4200);
}
function report(e){
 let msg=e.message==='Failed to fetch'?'Нет связи с лаунчером. Открой его заново.':e.message;
 if($('modal').open){$('error').hidden=false;$('error').textContent=msg}else toast(msg);
}
function listen(id,fn,event='click'){
 $(id).addEventListener(event,async e=>{
   e.preventDefault();$('error').hidden=true;
   try{await fn(e)}catch(err){report(err)}
 });
}
function go(next){
 $('modal').close();page=next;
 for(const id of ['home','skins','layout','devices'])$(id).hidden=id!==page;
 document.querySelectorAll('nav button').forEach(b=>b.classList.toggle('active',b.dataset.page===page));
 document.body.classList.toggle('editing',page==='layout');
 if(page==='layout')drawKeys();
 if(page==='skins')studio.open();
 if(page==='devices')refresh();
 window.scrollTo(0,0);
}
for(const btn of document.querySelectorAll('[data-page]'))btn.onclick=()=>go(btn.dataset.page);
window.starBack=()=>{if($('modal').open)$('modal').close();else if(page!=='home')go('home');else return false;return true};
function show(id){
 for(const s of ['auth','options','appearance'])$(s).hidden=id!==s;
 $('error').hidden=true;$('toast').hidden=true;
 if(!$('modal').open)$('modal').showModal();
}
listen('close',()=>$('modal').close());
$('modal').addEventListener('close',()=>{$('password').value='';$('password').type='password'});
$('modal').addEventListener('click',e=>{if(e.target===$('modal')){
 const r=$('modal').getBoundingClientRect();if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)$('modal').close();
}});
function draw(){
 if(!versions.includes(prefs.version))prefs.version=versions[0];
 studio.profile(prefs,slot+':'+(account?.name||'guest'));
 const fav=read('favorites',[]);
 $('current').textContent='Версия '+prefs.version;
 $('java').textContent='Java '+javaFor[prefs.version];
 $('versions').replaceChildren();
 $('all').classList.toggle('active',!filter);$('favorites').classList.toggle('active',filter);
 for(const [i,v] of versions.entries()){
  const on=fav.includes(v),selected=v===prefs.version;
  if(filter&&!on)continue;
  const item=document.createElement('div');
  item.className='version'+(selected?' chosen':'');
  item.innerHTML='<button class="choose" aria-pressed="'+selected+'">'+cubes[i]+'<span><b>'+v+'</b><small>'+(selected?'Выбрано':meta.ready.includes(v)?'Установлено':'Java '+javaFor[v])+'</small></span></button><button class="fav '+(on?'on':'')+'" aria-pressed="'+on+'" aria-label="'+(on?'Убрать из избранного ':'В избранное ')+v+'"><i>'+icon('star')+'</i></button>';
  item.firstChild.onclick=()=>{prefs.version=v;changed();draw();if(window.scrollY>120)window.scrollTo({top:0,behavior:'smooth'})};
  item.lastChild.onclick=()=>{write('favorites',on?fav.filter(x=>x!==v):[...fav,v]);draw()};
  $('versions').append(item);
 }
 $('empty').hidden=!!$('versions').children.length;
 $('nickname').textContent=account?.name||'Войти';
 $('profile').classList.toggle('signed',!!account);
 $('statusButton').classList.toggle('ok',meta.engine);
 $('engineStatus').textContent=phone?'Java встроена':meta.user?'Minecraft · '+meta.user:'Войти в Minecraft';
 $('layoutInfo').textContent=phone?'В игровом меню подтверди импорт и выбери раскладку STAR. Для точной настройки поверни телефон.':'Эта раскладка для экрана телефона. На ПК используй клавиатуру и мышь.';
 $('send').lastChild.textContent=phone?'Применить в игре':'Связать с телефоном';
 deviceText();
}
function loadLocal(){
 slot=meta.host?'shared.'+meta.host:'local';
 account=read(slot,null);
 prefs=account?.prefs||read('guest',defaults());
 dirty=!!account?.dirty;stamp++;
 draw();drawKeys();
}
function cache(){
 if(account){account.prefs=prefs;account.dirty=dirty;write(slot,account)}else write('guest',prefs);
}
function changed(){
 stamp++;dirty=!!account;cache();clearTimeout(saveTimer);
 if(dirty)saveTimer=setTimeout(sync,320);
}
async function sync(){
 if(!account||busy||edit)return;
 const a=account,version=stamp,saving=dirty;
 busy=true;
 try{
  const result=await api(saving?'save':'load',{name:a.name,token:a.token,revision:a.revision,...saving&&{prefs}});
  if(a!==account)return;
  const redraw=result.revision!==a.revision&&!saving||result.conflict;
  a.sessions=result.sessions;a.revision=result.revision;
  if(stamp===version&&!edit){
   if(redraw){prefs=result.prefs;draw();drawKeys()}
   if(result.conflict)toast('Настройки изменились на другом устройстве. Загружена свежая версия.');
   dirty=false;
  }
  cache();deviceText();
 }catch(e){
  if(a!==account)return;
  if(e.message==='SESSION'){write(slot,null);loadLocal();toast('Войди в профиль снова.')}
  else if(saving||page==='devices')toast('Нет связи. Настройки на устройстве сохранены, повторю позже.');
 }finally{busy=false}
}
listen('all',()=>{filter=false;draw()});listen('favorites',()=>{filter=true;draw()});
function place(b,n){
 const [x,y]=prefs.buttons[n],s=prefs.size;
 b.style.width=(s/2)+'%';b.style.left=(x*(100-s/2)/10000)+'%';b.style.top=(y*(100-s)/10000)+'%';
}
function drawKeys(){
 $('board').querySelectorAll('button').forEach(b=>b.remove());
 $('size').value=prefs.size;$('amount').textContent=prefs.size+'%';
 keys.forEach((key,n)=>{
  const b=document.createElement('button');b.textContent=key;b.className='key';b.title=hints[n];b.setAttribute('aria-label',hints[n]);place(b,n);
  let hold=null;
  b.onpointerdown=e=>{
    if(edit)return;edit=true;b.setPointerCapture(e.pointerId);
    hold={x:e.clientX,y:e.clientY,point:prefs.buttons[n]};
  };
  const clamp=x=>Math.round(Math.max(0,Math.min(10000,x)));
  b.onpointermove=e=>{
   if(!hold)return;
   const box=$('board').getBoundingClientRect();
   prefs.buttons[n]=[clamp(hold.point[0]+10000*(e.clientX-hold.x)/(box.width-b.offsetWidth)),clamp(hold.point[1]+10000*(e.clientY-hold.y)/(box.height-b.offsetHeight))];
   place(b,n);
  };
  b.onlostpointercapture=()=>{if(hold){hold=null;edit=false;changed()}};
  b.onkeydown=e=>{
    const d={ArrowLeft:[-100,0],ArrowRight:[100,0],ArrowUp:[0,-200],ArrowDown:[0,200]}[e.key];if(!d)return;
    e.preventDefault();prefs.buttons[n]=prefs.buttons[n].map((x,i)=>clamp(x+d[i]));place(b,n);changed();
  };
  $('board').append(b);
 });
}
listen('reset',()=>{Object.assign(prefs,defaults(),{version:prefs.version});changed();drawKeys()});
listen('mirror',()=>{prefs.buttons=prefs.buttons.map(([x,y])=>[10000-x,y]);changed();drawKeys()});
$('size').oninput=e=>{prefs.size=+e.target.value;changed();drawKeys()};
listen('send',async()=>{if(!phone)go('devices');else await api('controls',{prefs})});

function deviceText(){
 $('accountTitle').textContent=account?account.name:'Профиль STAR';
 $('accountText').textContent=account?'Активных сеансов: '+account.sessions+'. '+(dirty?'Изменения ожидают синхронизации.':meta.host?'Подключено к ПК.':'Настройки сохранены.'):'Создай профиль на ПК и войди с телефона с тем же ником и паролем.';
 $('manage').textContent=account?'Управление профилем':'Войти в профиль';
}
async function refresh(){
 meta=await api('info');draw();
 $('windows').hidden=phone;$('android').hidden=!phone;
 if(!phone){
  const host=meta.share.host;
  $('shareHelp').textContent=host?'На телефоне открой «Устройства». Введи этот адрес и код, затем войди в профиль ПК. Оставь STAR открытым.':'Подключи оба устройства к одной домашней сети. Выбери адрес ПК и включи синхронизацию.';
  $('address').replaceChildren(...meta.addresses.map(ip=>new Option(ip,ip)));
  if(host)$('address').value=host;
  $('address').disabled=!!host;
  $('share').textContent=host?'Выключить синхронизацию':'Включить синхронизацию';
  $('codeBox').hidden=!host;
  $('code').textContent=host?meta.share.pin.toUpperCase().match(/.{4}/g).join(' '):'';
 }else{
  $('shareTitle').textContent=meta.host?'ПК подключён':'Подключиться к ПК';
  $('shareHelp').textContent=meta.host?'Войди с ником и паролем профиля на компьютере.':'На ПК открой «Устройства» и включи синхронизацию. Оба устройства должны быть в одной сети Wi-Fi. Профиль телефона сохранится отдельно.';
  $('connection').hidden=!!meta.host;$('linked').hidden=!meta.host;$('pcName').textContent=meta.host;
 }
}
listen('share',async()=>{
 if(!meta.share.host&&!$('address').value)throw Error('Не найден адрес домашней сети.');
 $('share').disabled=true;
 try{await api('share',{host:meta.share.host?'':$('address').value});await refresh()}finally{$('share').disabled=false}
});
listen('connection',async()=>{
 if(dirty)await sync();
 meta=await api('pair',{host:$('ip').value.trim(),pin:$('pin').value.replace(/[ -]/g,'').toLowerCase()});
 $('pin').value='';loadLocal();await refresh();auth();
},'submit');
listen('disconnect',async()=>{
 if(account)try{await api('logout',{name:account.name,token:account.token})}catch{}
 write(slot,null);meta=await api('unpair');loadLocal();await refresh();
});
function mode(reg){
 create=reg;
 $('login').classList.toggle('active',!reg);$('register').classList.toggle('active',reg);
 $('register').hidden=!!meta.host;
 $('password').autocomplete=reg?'new-password':'current-password';
 $('submit').textContent=reg?'Создать профиль':'Войти';
}
function auth(){
 mode(false);
 $('authTitle').textContent=account?.name||'Профиль STAR';
 $('authHint').textContent=account?$('accountText').textContent:
 (meta.host?'Введи данные профиля с ПК.':phone?'Этот профиль останется на телефоне. Для общего входа сначала подключи ПК в «Устройствах».':'Для входа с телефона используй этот же профиль. Для игры понадобится отдельный аккаунт Minecraft.');
 $('authForm').hidden=!!account;$('logout').hidden=!account;
 $('toDevices').hidden=!account&&!phone;show('auth');
}
listen('profile',auth);listen('manage',auth);
listen('login',()=>mode(false));listen('register',()=>mode(true));
listen('eye',()=>{$('password').type=$('password').type==='text'?'password':'text'});
listen('toDevices',()=>go('devices'));
listen('credentials',async()=>{
 $('submit').disabled=true;
 try{
  account=await api(create?'register':'login',{name:$('name').value.trim(),password:$('password').value,prefs});
  dirty=false;prefs=account.prefs;stamp++;cache();draw();drawKeys();$('modal').close();
  toast('Профиль '+account.name+' подключён');
 }finally{$('submit').disabled=false}
},'submit');
listen('logout',async()=>{
 try{await api('logout',{name:account.name,token:account.token})}catch{}
 write(slot,null);loadLocal();$('modal').close();toast('Вы вышли из профиля на этом устройстве.');
});
function options(){
 $('launchTitle').textContent='Minecraft '+prefs.version;
 $('launchHint').textContent=phone?'Java встроена. Вход Microsoft требует Client ID разработчика при сборке APK. Для первого запуска подтверди установку выбранной версии в игровом меню. Если версия уже есть, открой её там.':
 meta.user?'Игрок '+meta.user+'. STAR проверит игровые файлы и запустит выбранную версию.':'Для игры нужен вход в Microsoft с лицензией Java Edition. В этой сборке для Microsoft нужен Client ID разработчика. Файлы игры можно скачать заранее.';
 $('launchAction').textContent=phone?'Установить '+prefs.version:meta.user?'Играть':'Войти через Microsoft';
 $('engineAction').textContent=phone?'Открыть игровое меню':'Папка этой версии';
 $('install').hidden=phone;$('msBox').hidden=true;$('msout').hidden=phone||!meta.user;
 $('importButtons').hidden=!phone;show('options');
}
async function launch(action='play'){
 $('play').disabled=true;
 try{meta=await api(action,{version:prefs.version,prefs});draw();$('modal').close();if(!phone)progress()}
 finally{$('play').disabled=!!meta.working}
}
function progress(){
 $('progress').hidden=!meta.status;$('progress').textContent=meta.status||'';$('play').disabled=!!meta.working;
 $('msStatus').textContent=meta.authStatus||'';$('ms').disabled=!!meta.pending;
 if(!meta.pending){$('msCode').hidden=true;$('msopen').hidden=true}
}
listen('play',async()=>{if(phone||!meta.user)options();else await launch()});
listen('settings',options);listen('statusButton',options);
listen('launchAction',async()=>{if(!phone&&!meta.user){$('msBox').hidden=false;$('client').value=read('client','');$('client').focus()}else await launch()});
listen('install',()=>launch('install'));
listen('ms',async()=>{const client=$('client').value.trim();if(!/^[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}$/i.test(client))throw Error('Проверь Client ID.');
 const reply=await api('ms',{client});write('client',client);$('msCode').hidden=false;$('msCode').textContent=reply.code;$('msopen').hidden=false;meta.pending=true;progress()});
listen('msopen',()=>api('msopen'));
listen('msout',async()=>{meta=await api('msout');draw();options()});
listen('engineAction',async()=>{await api(phone?'engine':'folder',{version:prefs.version});$('modal').close()});
listen('importButtons',async()=>{await api('controls',{prefs});$('modal').close()});
function appearance(){
 const theme=read('theme','sky'),bg=read('image','');
 document.body.dataset.color=theme;
 document.querySelectorAll('[data-theme]').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.theme===theme)));
 $('clear').hidden=!bg;
 document.body.classList.toggle('custom',!!bg);
 document.body.style.setProperty('--image',bg?'url("'+bg+'")':'url("sky.png")');
}
listen('paint',()=>show('appearance'));
document.querySelectorAll('[data-theme]').forEach(b=>b.onclick=()=>{write('theme',b.dataset.theme);appearance()});
listen('photo',()=>$('file').click());
listen('clear',()=>{write('image','');appearance()});
listen('file',async()=>{
 const file=$('file').files[0];$('file').value='';if(!file)return;
 if(!['image/jpeg','image/webp','image/png'].includes(file.type)||file.size>25165824)throw Error('Выбери PNG, JPEG или WebP до 24 МБ.');
 const url=URL.createObjectURL(file);
 try{
  const img=new Image();img.src=url;await img.decode();
  const scale=Math.min(1,1920/Math.max(img.naturalWidth,img.naturalHeight));
  const canvas=document.createElement('canvas');
  canvas.width=Math.max(1,Math.round(img.naturalWidth*scale));canvas.height=Math.max(1,Math.round(img.naturalHeight*scale));
  canvas.getContext('2d').drawImage(img,0,0,canvas.width,canvas.height);
  write('image',canvas.toDataURL('image/jpeg',.84));appearance();$('modal').close();
 }catch{throw Error('Не получилось сохранить изображение. Попробуй файл поменьше.')}
 finally{URL.revokeObjectURL(url)}
},'change');
async function boot(){
 appearance();$('notice').hidden=!phone;
 meta=await api('info');loadLocal();await refresh();sync();
 setInterval(()=>{if(!document.hidden)sync()},8500);
 if(!phone){progress();setInterval(async()=>{try{
  const was=meta.working,old=meta.user;meta=await api('info');progress();
  if((was&&!meta.working)||old!==meta.user){draw();if(old!==meta.user&&$('modal').open&&!$('options').hidden)options()}
 }catch{}},1600)}
 document.addEventListener('visibilitychange',()=>{if(!document.hidden){refresh().catch(report);sync()}});
}
window.addEventListener('DOMContentLoaded',()=>boot().catch(report));
