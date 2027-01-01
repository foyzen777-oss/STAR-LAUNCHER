'use strict';
// STAR: orthographic model, face-accurate picking and a Minecraft-format 64 x 64 texture.
const studio=(()=>{
 const view=$('model'),ctx=view.getContext('2d'),texture=document.createElement('canvas');
 texture.width=texture.height=64;
 const tex=texture.getContext('2d',{willReadFrequently:true});
 const symbols={
  draw:'M5 15 16 4q2-2 4 0t0 4L9 19l-6 2Zm9-9 4 4M5 15l4 4',
  fill:'M3 13 13 3l8 8-10 10ZM4 12h16M4 3l8 8M20 16q-4 5 0 5t0-5Z',
  pick:'M14 5l5 5m-8 9-6 1 1-6L16 4a3 3 0 0 1 4 4ZM4 21l2-2M11 8l5 5',
  erase:'M3 14 14 3l7 7-11 11H9ZM7 10l7 7M10 21h11',
  turn:'m17 6 4 3-4 3M6 17l-4-3 4-3M21 9Q11 2 3 8M2 14q10 8 19 2'
 };
 const palette=['#ffffff','#c3cee2','#8895af','#505a74','#30344c','#1d2238','#10111a','#050509',
 '#ffe2bd','#d99568','#885047','#ff565e','#ff9455','#ffca55','#fff395','#9be366',
 '#38c988','#28b6ad','#63defb','#4188fa','#6555cc','#b085ff','#f88fe0','#cc467d'];
 let yaw=-.35,pitch=-.13,slim=false,layer=0,grid=false,tool='draw',color='#ffca55';
 let changedDraft=false,activeKey='',savedImage='',loaded=false,serial=0;
 let history=[],redo=[],faces=[],drag=null,hover=null,request=0,focus=-1;
 // Local cuboid coordinates and texture origins. A positive z faces the viewer.
 function body(narrow=slim){
   const a=narrow?3:4;
   return [
    {x:0,y:-12,w:8,h:8,d:8,uv:[[0,0],[32,0]]},
    {x:0,y:-2,w:8,h:12,d:4,uv:[[16,16],[16,32]]},
    {x:-4-a/2,y:narrow?-1.5:-2,w:a,h:12,d:4,uv:[[40,16],[40,32]]},
    {x:4+a/2,y:narrow?-1.5:-2,w:a,h:12,d:4,uv:[[32,48],[48,48]]},
    {x:-2,y:10,w:4,h:12,d:4,uv:[[0,16],[0,32]]},
    {x:2,y:10,w:4,h:12,d:4,uv:[[16,48],[0,48]]}
   ];
 }
 const rects=(b,l)=>{
   const [u,v]=b.uv[l],{w,h,d}=b;
   return [[u+d,v+d,w,h],[u+d+w,v+d,d,h],[u+2*d+w,v+d,w,h],[u,v+d,d,h],[u+d,v,w,d],[u+d+w,v,w,d]];
 };
 const pix=(x,y,w,h,c)=>{tex.fillStyle=c;tex.fillRect(x,y,w,h)};
 function startSkin(blank){
   slim=false;tex.clearRect(0,0,64,64);
   const basic=['#d99568','#273653','#2b395c','#2b395c','#20263f','#20263f'];
   for(const [part,b] of body().entries()){
    for(const [face,[x,y,w,h]] of rects(b,0).entries()){
     pix(x,y,w,h,blank?'#c3cee2':basic[part]);
     if(blank)continue;
     if(part===0){
       const hair='#392636',gold='#ec9852';
       if(face===0){
         pix(x,y,8,2,hair);pix(x,y+2,2,1,hair);pix(x+4,y+2,3,1,hair);pix(x+7,y+2,1,2,hair);
         pix(x,y+1,3,1,'#60364a');pix(x+2,y,4,1,'#60364a');
         pix(x+1,y+3,2,1,hair);pix(x+5,y+3,2,1,hair);
         for(let dx of [1,5]){pix(x+dx,y+4,2,1,'#fff6e6');pix(x+dx+(dx===1?1:0),y+4,1,2,'#19213d');pix(x+dx+(dx===1?1:0),y+4,1,1,'#14667b')}
         pix(x+3,y+6,2,1,'#864039');pix(x,y+7,8,1,'#bf7154');
       }else if(face===2||face===4){
         pix(x,y,8,8,hair);pix(x+1,y+1,6,2,'#513045');pix(x+3,y+1,2,1,'#794356');
       }else if(face!==5){
         pix(x,y,8,4,hair);pix(x+(face===1?4:0),y+3,4,4,hair);
         pix(x+3,y+4,2,2,gold);pix(x+3,y+4,1,1,'#ffe89a');
       }
     }else if(part===1){
       if(face<4){
         pix(x,y,w,2,'#ffb643');pix(x,y+11,w,1,'#12162c');
         if(face===0){
          pix(x+5,y+1,2,4,'#ec802d');pix(x,y+3,1,8,'#1c2748');pix(x+7,y+3,1,8,'#1c2748');
          pix(x+3,y+4,2,5,'#ffcc58');pix(x+1,y+6,6,1,'#ffcc58');pix(x+2,y+5,4,3,'#ffcc58');pix(x+3,y+6,2,1,'#fff9d6');
          for(const d of [1,5])pix(x+d,y+9,2,1,'#486290');
         }else if(face===2){pix(x+1,y+3,6,7,'#16233e');pix(x+2,y+4,4,4,'#3b5278');pix(x+3,y+4,2,2,'#6adbeb')}
       }
     }else if(part<4){
       if(face<4){
         pix(x,y,w,1,'#58709b');pix(x,y+2,w,1,'#435a8b');
         pix(x,y+7,w,2,'#e69639');pix(x,y+7,w,1,'#ffca55');pix(x,y+10,w,2,'#d99568');
         if((part===2&&face===3)||(part===3&&face===1))pix(x+1,y+3,2,2,'#63defb');
       }
     }else if(face<4){
       pix(x,y,w,1,'#303a5c');pix(x,y+6,w,2,'#283250');
       pix(x,y+9,w,3,'#111528');pix(x,y+9,w,1,'#f8bb48');pix(x,y+11,w,1,'#d8ddf5');
     }
    }
   }
   if(!blank){
     // Scarf, cuffs and a few raised locks of hair on the accessory layer.
     pix(20,36,8,1,'#ffcf61');pix(25,36,2,4,'#ffad3f');
     pix(40,8,8,1,'#5d3942');pix(40,9,3,1,'#523044');pix(40,10,1,1,'#523044');
     pix(45,9,3,1,'#432639');pix(46,10,1,1,'#532c3e');
     for(let [x,y] of [[44,36],[52,52]])pix(x,y+7,4,1,'#ffcb5c');
   }
 }
 const snapshot=()=>({pixels:tex.getImageData(0,0,64,64),slim,layer});
 const put=s=>{slim=s.slim;layer=s.layer;tex.putImageData(s.pixels,0,0);refresh()};
 const remember=()=>{history.push(snapshot());if(history.length>50)history.shift();redo=[]};
 function undo(from,to){if(!from.length)return;to.push(snapshot());put(from.pop());mark()}
 function mark(){
   changedDraft=true;refresh();
   try{write('draft:'+activeKey,{skin:encoded(),slim})}catch{}
 }
 function setText(){
   $('skinState').textContent=changedDraft?'Черновик • нажми «Надеть в STAR», чтобы применить.':savedImage?'Этот скин надет в STAR.':'Попробуй изменить цвет куртки или загрузи свой PNG.';
 }
 function refresh(){
   $('baseLayer').classList.toggle('active',!layer);$('outerLayer').classList.toggle('active',!!layer);
   $('classicArms').classList.toggle('active',!slim);$('slimArms').classList.toggle('active',slim);
   $('backStep').disabled=!history.length;$('nextStep').disabled=!redo.length;$('restoreSkin').disabled=!savedImage;
   $('grid').setAttribute('aria-pressed',String(grid));
   setText();schedule();
 }
 function lamp(el,border){
   el.style.backgroundColor=border;
   el.setAttribute('aria-label',border.toUpperCase());el.title=border.toUpperCase();
   el.onclick=()=>setTint(border);
 }
 function setTint(c,select=true){
   color=c.toLowerCase();$('paintTint').value=c;$('hexColor').value=c.toUpperCase();
   for(const b of $('swatches').children)b.setAttribute('aria-pressed',String(b.title===c.toUpperCase()));
   if(select&&tool!=='fill')setTool('draw');
 }
 function setTool(t){
   tool=t;if(t==='erase')layer=1;
   view.style.cursor=t==='turn'?'grab':'crosshair';
   for(const b of document.querySelectorAll('[data-tool]'))b.setAttribute('aria-pressed',String(t===b.dataset.tool));
   $('paintingTip').textContent=t==='turn'?'Проведи по экрану, чтобы повернуть модель':t==='erase'?'Ластик стирает детали, сохраняя основу':t==='fill'?'Коснись области одного цвета на грани':t==='pick'?'Выбери цвет на модели':'Рисуй на модели • вращай за фон';
   refresh();
 }
 const encoded=()=>texture.toDataURL('image/png').split(',')[1];
 const thumb=data=>{
   const av=document.querySelector('.avatar');
   av.replaceChildren();if(!data){av.innerHTML='<i>'+icon('user')+'</i>';return}
   const face=document.createElement('canvas');face.width=face.height=8;face.style.cssText='width:100%;height:100%;image-rendering:pixelated;border-radius:6px';
   av.append(face);
   const im=new Image();im.onload=()=>{const c=face.getContext('2d');c.drawImage(im,8,8,8,8,0,0,8,8);c.drawImage(im,40,8,8,8,0,0,8,8)};
   im.src='data:image/png;base64,'+data;
 };
 // Convert 64x32 skins by mirroring the complete arm and leg UV islands.
 function reflectOld(){
   const src=tex.getImageData(0,0,64,64),dst=tex.getImageData(0,0,64,64);
   for(const [a,b] of [[2,3],[4,5]]){
    const from=rects(body(false)[a],0),to=rects(body(false)[b],0);
    for(let i=0;i<6;i++){
      const [x,y,w,h]=from[[0,3,2,1,4,5][i]],[u,v]=to[i];
      for(let j=0;j<h;j++)for(let k=0;k<w;k++){
       const p=((y+j)*64+x+w-k-1)*4;
       dst.data.set(src.data.subarray(p,p+4),((v+j)*64+u+k)*4);
      }
    }
   }
   tex.putImageData(dst,0,0);
 }
 function arms(narrow){
   if(slim===narrow)return;remember();
   const old=document.createElement('canvas');old.width=old.height=64;old.getContext('2d').drawImage(texture,0,0);
   tex.imageSmoothingEnabled=false;
   for(const i of [2,3])for(const l of [0,1]){
    const src=body(slim)[i],dst=body(narrow)[i];
    tex.clearRect(...src.uv[l],16,16);
    const a=rects(src,l),b=rects(dst,l);
    for(let f=0;f<6;f++)tex.drawImage(old,...a[f],...b[f]);
   }
   slim=narrow;mark();
 }
 async function load(data,narrow,imported=false){
   const version=++serial;
   const im=new Image();im.src=data;
   try{await im.decode()}catch{throw Error('Не удалось открыть PNG.')}
   if(version!==serial)return false;
   if(im.width!==64||![32,64].includes(im.height))throw Error('Нужен скин PNG 64×64 или 64×32 пикселя.');
   if(imported)remember();
   tex.clearRect(0,0,64,64);tex.drawImage(im,0,0);
   if(im.height===32)reflectOld();
   slim=im.height===64&&(narrow??(tex.getImageData(55,20,1,12).data.every((v,i)=>i%4!==3||!v)&&tex.getImageData(47,20,1,12).data.some((v,i)=>i%4===3&&v>0)));
   // The game treats the inner skin as opaque, including on legacy skins.
   for(const b of body())for(const rect of rects(b,0)){
     const image=tex.getImageData(...rect);
     for(let i=3;i<image.data.length;i+=4)image.data[i]=255;
     tex.putImageData(image,rect[0],rect[1]);
   }
   layer=1;refresh();return true;
 }
 function profile(p,key){
   const switched=key!==activeKey,image=p.skin||'';
   if(!switched&&loaded&&image===savedImage)return;
   activeKey=key;savedImage=image;loaded=true;thumb(image);
   if(!switched&&changedDraft){refresh();return}
   history=[];redo=[];serial++;
   const draft=read('draft:'+key,null);
   changedDraft=!!draft;
   const selected=draft||p;
   startSkin(false);layer=1;
   if(selected.skin)load('data:image/png;base64,'+selected.skin,!!selected.slim).catch(report);
   refresh();
 }

 // Each face is a transformed texture rectangle. Its inverse maps pointer positions to texels.
 function schedule(){if(!request)request=requestAnimationFrame(()=>{request=0;render()})}
 function render(){
   const w=view.clientWidth,h=view.clientHeight;
   if(!w||!h)return;
   const dpr=Math.min(2.5,window.devicePixelRatio||1);
   const targetW=Math.round(w*dpr),targetH=Math.round(h*dpr);
   if(view.width!==targetW||view.height!==targetH){view.width=targetW;view.height=targetH}
   ctx.setTransform(dpr,0,0,dpr,0,0);ctx.clearRect(0,0,w,h);ctx.imageSmoothingEnabled=false;
   const cy=Math.cos(yaw),sy=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch);
   const boxes=body(),chosen=boxes[focus],ox=chosen?.x||0,oy=chosen?.y||0;
   const span=chosen?(focus===0?15:16.5):35.7;
   const scale=Math.min(w/(chosen?span:24),h/span);
   function project(x,y,z){
     const x1=(x-ox)*cy+z*sy,z1=z*cy-(x-ox)*sy;
     return [w/2+x1*scale,h/2+((y-oy)*cp-z1*sp)*scale,(y-oy)*sp+z1*cp];
   }
   faces=[];
   if(!chosen){
     ctx.save();ctx.translate(w/2,h/2+scale*16.5*cp);ctx.scale(1,.17);
     const halo=ctx.createRadialGradient(0,0,0,0,0,scale*9);halo.addColorStop(0,'#0009');halo.addColorStop(1,'#0000');
     ctx.fillStyle=halo;ctx.fillRect(-scale*9,-scale*9,scale*18,scale*18);ctx.restore();
   }
   const order=boxes.map((b,i)=>({i,b,z:project(b.x,b.y,0)[2]})).sort((a,b)=>a.z-b.z);
   for(const {b,i} of order){
    if(chosen&&i!==focus)continue;
    for(let l=0;l<=layer;l++){
      const delta=l?(i===0?.48:.23):0;
      const a=b.w/2+delta,d=b.d/2+delta,e=b.h/2+delta;
      const left=b.x-a,right=b.x+a,top=b.y-e,bottom=b.y+e;
      const pt=[[left,top,d],[right,top,d],[right,bottom,d],[left,bottom,d],
                [left,top,-d],[right,top,-d],[right,bottom,-d],[left,bottom,-d]].map(p=>project(...p));
      const uv=rects(b,l);
      const corners=[[0,1,3],[1,5,2],[5,4,6],[4,0,7],[4,5,0],[3,2,7]];
      for(let f=0;f<6;f++){
       const [p,q,r]=corners[f].map(k=>pt[k]);
       const [u,v,width,height]=uv[f];
       const ax=(q[0]-p[0])/width,ay=(q[1]-p[1])/width,bx=(r[0]-p[0])/height,by=(r[1]-p[1])/height;
       const det=ax*by-ay*bx;
       if(det<.015)continue;
       const face={u,v,width,height,p,ax,ay,bx,by,det,i,f,l};
       faces.push(face);
       ctx.save();ctx.transform(ax,ay,bx,by,p[0],p[1]);
       ctx.drawImage(texture,u,v,width,height,0,0,width,height);
       if(l===0){
        const shade=[.025,.18,.11,.14,0,.24][f];
        ctx.fillStyle='rgba(0,5,17,'+shade+')';ctx.fillRect(0,0,width,height);
       }
       if(l===layer&&grid){
        ctx.beginPath();
        for(let x=0;x<=width;x++){ctx.moveTo(x,0);ctx.lineTo(x,height)}
        for(let y=0;y<=height;y++){ctx.moveTo(0,y);ctx.lineTo(width,y)}
        ctx.strokeStyle='#e7eaff4d';ctx.lineWidth=.75/scale;ctx.stroke();
       }
       if(l===layer&&hover&&hover.i===i&&hover.f===f&&tool!=='turn'){
        ctx.fillStyle='#ffffff38';ctx.fillRect(hover.x,hover.y,1,1);
        ctx.strokeStyle='#fff';ctx.lineWidth=1.6/scale;ctx.strokeRect(hover.x,hover.y,1,1);
       }
       ctx.restore();
      }
    }
   }
 }
 function hit(px,py){
   for(let j=faces.length-1;j>=0;j--){
     const f=faces[j],dx=px-f.p[0],dy=py-f.p[1];
     const x=Math.floor((dx*f.by-dy*f.bx)/f.det),y=Math.floor((dy*f.ax-dx*f.ay)/f.det);
     if(x<0||y<0||x>=f.width||y>=f.height)continue;
     if(f.l!==layer&&tool!=='pick')continue;
     return {...f,x,y,X:x+f.u,Y:y+f.v};
   }
   return null;
 }
 function fill(f){
   const image=tex.getImageData(f.u,f.v,f.width,f.height);
   const a=new Uint32Array(image.data.buffer);
   const start=f.x+f.y*f.width,original=a[start],queue=[start];
   const pigment=Uint8Array.of(...color.slice(1).match(/../g).map(s=>parseInt(s,16)),255);
   const value=new Uint32Array(pigment.buffer)[0];
   if(original===value)return;
   while(queue.length){
     const p=queue.pop();if(p<0||p>=a.length||a[p]!==original)continue;
     a[p]=value;
     if(p%f.width)queue.push(p-1);
     if(p%f.width<f.width-1)queue.push(p+1);
     queue.push(p-f.width,p+f.width);
   }
   tex.putImageData(image,f.u,f.v);
 }
 function pixel(f,prev){
   if(!f)return;
   if(tool==='pick'){
     let sample=tex.getImageData(f.X,f.Y,1,1).data;
     if(sample[3]===0&&f.l){const [u,v]=rects(body()[f.i],0)[f.f];sample=tex.getImageData(u+f.x,v+f.y,1,1).data}
     setTint('#'+[...sample.slice(0,3)].map(v=>v.toString(16).padStart(2,'0')).join(''));return;
   }
   if(tool==='fill'){fill(f);schedule();return}
   const x0=prev&&prev.i===f.i&&prev.f===f.f?prev.X:f.X;
   const y0=prev&&prev.i===f.i&&prev.f===f.f?prev.Y:f.Y;
   const steps=Math.max(1,Math.abs(f.X-x0),Math.abs(f.Y-y0));
   for(let k=1;k<=steps;k++){
     const x=Math.round(x0+(f.X-x0)*k/steps),y=Math.round(y0+(f.Y-y0)*k/steps);
     if(tool==='erase'&&layer)tex.clearRect(x,y,1,1);else pix(x,y,1,1,color);
   }
   schedule();
 }
 const position=e=>{const box=view.getBoundingClientRect();return hit(e.clientX-box.left,e.clientY-box.top)};
 view.oncontextmenu=e=>e.preventDefault();
 view.onpointerdown=e=>{
   if(drag||!e.isPrimary)return;
   const f=position(e),turn=!f||tool==='turn'||e.button===2||e.altKey;
   if(tool==='pick'&&!turn){pixel(f);return}
   view.setPointerCapture(e.pointerId);
   drag={id:e.pointerId,x:e.clientX,y:e.clientY,yaw,pitch,turn,prev:f};
   if(turn){hover=null;view.style.cursor='grabbing';return}
   remember();pixel(f);hover=f;
 };
 view.onpointermove=e=>{
   if(drag&&drag.id!==e.pointerId)return;
   if(drag?.turn){
     yaw=drag.yaw+(e.clientX-drag.x)*.014;
     pitch=Math.max(-1.56,Math.min(1.56,drag.pitch-(e.clientY-drag.y)*.014));
     schedule();return;
   }
   const f=position(e);hover=f;
   if(drag&&tool!=='fill'){pixel(f,drag.prev);drag.prev=f}
   schedule();
 };
 view.onpointerleave=()=>{hover=null;schedule()};
 view.onlostpointercapture=()=>{if(drag&&!drag.turn)mark();drag=null;hover=null;view.style.cursor=tool==='turn'?'grab':'crosshair';schedule()};
 new ResizeObserver(schedule).observe(view);
 document.querySelectorAll('[data-tool]').forEach(b=>{
   const t=b.dataset.tool;
   b.innerHTML='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="'+symbols[t]+'"/></svg>'+b.textContent;
   b.onclick=()=>setTool(t);
 });
 for(const c of palette){const b=document.createElement('button');lamp(b,c);$('swatches').append(b)}
 $('paintTint').oninput=e=>setTint(e.target.value);
 $('hexColor').onchange=e=>{const c=e.target.value.replace('#','');if(/^[0-9a-f]{6}$/i.test(c))setTint('#'+c);else e.target.value=color.toUpperCase()};
 $('part').onchange=e=>{focus=e.target.value==='all'?-1:Number(e.target.value);hover=null;schedule()};
 $('grid').onclick=()=>{grid=!grid;refresh()};
 $('backView').onclick=()=>{yaw+=Math.PI;pitch=0;schedule()};
 $('frontView').onclick=()=>{yaw=0;pitch=0;schedule()};
 $('baseLayer').onclick=()=>{layer=0;if(tool==='erase')setTool('draw');refresh()};
 $('outerLayer').onclick=()=>{layer=1;refresh()};
 $('classicArms').onclick=()=>arms(false);$('slimArms').onclick=()=>arms(true);
 $('backStep').onclick=()=>undo(history,redo);$('nextStep').onclick=()=>undo(redo,history);
 document.addEventListener('keydown',e=>{
   if(page!=='skins'||$('modal').open||e.target.tagName==='INPUT'||!e.ctrlKey)return;
   if(e.code==='KeyZ'||e.code==='KeyY'){e.preventDefault();(e.shiftKey||e.code==='KeyY'?$('nextStep'):$('backStep')).click()}
 });
 $('newSkin').onclick=()=>{
   remember();startSkin(true);layer=0;setTool('draw');mark();toast('Чистая модель. Вернуть предыдущую можно стрелкой отмены.');
 };
 listen('restoreSkin',async()=>{if(!savedImage)return;remember();await load('data:image/png;base64,'+savedImage,!!prefs.slim);changedDraft=false;write('draft:'+activeKey,null);refresh()});
 $('uploadSkin').onclick=()=>$('openSkin').click();
 listen('openSkin',async()=>{
   const file=$('openSkin').files[0];$('openSkin').value='';if(!file)return;
   const sig=new Uint8Array(await file.slice(0,24).arrayBuffer());
   if(file.size>2097152||sig.length<24||sig[0]!==137||sig[1]!==80||sig[2]!==78||sig[3]!==71)throw Error('Выбери PNG-скин размером до 2 МБ.');
   const head=new DataView(sig.buffer);
   if(head.getUint32(16)!==64||![32,64].includes(head.getUint32(20)))throw Error('Нужен PNG ровно 64×64 или 64×32 пикселя.');
   const url=URL.createObjectURL(file);
   try{if(await load(url,null,true)){mark();toast('Скин загружен. Нажми «Надеть в STAR», чтобы сохранить.')}}finally{URL.revokeObjectURL(url)}
 },'change');
 listen('useSkin',()=>{
   prefs.skin=encoded();prefs.slim=slim;savedImage=prefs.skin;changedDraft=false;
   write('draft:'+activeKey,null);thumb(savedImage);changed();setText();toast(account?'Скин сохранён в профиле STAR':'Скин сохранён на устройстве');
 });
 listen('exportSkin',async()=>{
   if(phone)await api('png',{skin:encoded()});
   else texture.toBlob(blob=>{
     const link=document.createElement('a');link.download='STAR-skin.png';link.href=URL.createObjectURL(blob);
     document.body.append(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(link.href),10000);
   },'image/png');
 });
 setTint(color,false);setTool('draw');
 return {profile,open:()=>{refresh();schedule()}};
})();
