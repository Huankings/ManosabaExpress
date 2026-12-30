/*
 * 将已经确认的 Manosaba Express V2.1.2 原型导出为可独立运动的零件。仅制作资源时使用。
 * 用法：node export.cjs "<原型目录>" "<临时输出目录>"，本机需要 Playwright、Sharp 和 Edge。
 * 仅读取原型，不修改它。导出目录中的 PNG 和 regions.inc 分别对应游戏纹理与 ExpressSprite 枚举。
 * 不把浏览器、网页脚本、整屏动画或预览服数据放进模组。游戏内的按钮、文字和运动均由客户端驱动。
 */
'use strict';
const fs=require('node:fs'),path=require('node:path'),{chromium}=require('playwright');
const [source,target]=process.argv.slice(2);
if(!target||!source||path.resolve(source)===path.resolve(target))throw Error('请指定原型和独立的输出目录');
fs.mkdirSync(target,{recursive:true});
const expose={
  bloodwing:'membrane,sealSheet,upper,lower',
  railway:'livery,stack',
  orrery:'dialSheet,dial,beam,pan,sword,pearl,rose',
  tribunal:'backdrop,desks,drape,candle,lantern,chain',
  journey:'letterSheet,typography,desk,evidenceStrip'
};
function adapt(file,script){
  // 用内存中的副本分离关节。修改导出锚点时必须先核实，避免错把已叠加的组件再画一次。
  function change(before,after){
    if(!script.includes(before))throw Error(file+' 找不到锚点 '+before);
    script=script.replace(before,()=>after);
  }
  if(file==='orrery'){
    change('g.rotate(-angle*s);pan(g,t,s,lit);','g.rotate(-angle*s);');
    change('g.save();g.rotate(sin(t*1.09+side)*.033);','g.save();');
    change('g.drawImage(sheets.a,-350,-350,700,700);','');
    change('g.drawImage(sheets.b,-350,-350,700,700);','');
    change('const a=t*.31+k*TAU/3;','break; const a=t*.31+k*TAU/3;');
  }
  if(file==='journey'){
    change('const tx=typography[language],cn=language===\'zh\';\n    M.stock(g,840,496,511);',
      'const tx={title:"",line:""},cn=true;\n    M.stock(g,840,496,511);');
    change('text(g,label,left+tagWidth/2,0,cn?', 'text(g,"",left+tagWidth/2,0,cn?');
  }
  if(file==='tribunal')change('if(light>.001){','if(light>.001){g.clearRect(-130,-160,260,300);');
  if(expose[file]){
    const end=script.lastIndexOf('})();');
    if(end<0)throw Error('缺少闭包 '+file);
    script=script.slice(0,end)+'Object.assign(window.parts,{'+expose[file]+'});\n})();';
  }
  return script;
}
(async()=>{
  const browser=await chromium.launch({channel:'msedge',headless:true,args:['--no-first-run']});
  try{
    const p=await browser.newPage({viewport:{width:1600,height:1000}});
    await p.evaluate(()=>{window.parts={}});
    for(const f of ['art','bloodwing','railway','orrery','tribunal','journey']){
      const script=fs.readFileSync(path.join(source,f+'.js'),'utf8').replaceAll('\r','');
      await p.addScriptTag({content:adapt(f,script)});
    }
    const result=await p.evaluate(async()=>{
      await document.fonts.ready;
      const M=window.MX,P=window.parts,art=[];
      const {layer,gem,glow,line,star,path,disc,gradient,ellipse,roman,serif,italic}=M;
      function add(group,name,image,w=image.width,h=image.height,x=-w/2,y=-h/2){
        art.push({group,name,image,w,h,x,y});
      }
      function canvas(group,name,x,y,w,h,scale,draw){
        const g=layer(w*scale,h*scale);
        g.scale(g.canvas.width/w,g.canvas.height/h);g.translate(-x,-y);
        draw(g);add(group,name,g.canvas,w,h,x,y);
      }
      const fixed=(name,image,w,h,x,y)=>add(name.toLowerCase(),name,image,w,h,x,y);
      // 夜景只含远处建筑、星座和倒影。近景闪星、流星、双轨都在游戏端按秒更新。
      fixed('NIGHT',M.night(1600,1000,1.28,false),1600,1000,0,0);
      fixed('WALL',P.backdrop(.83),2440,1100,-1220,-42);
      fixed('DESKS',P.desks(1.16),1720,625,-860,254);
      canvas('desk','WRITING_DESK',0,0,1900,1000,.9,g=>P.desk(g,1900,1000,1.46,1,null,false,true,0,0));
      add('letter','LETTER',P.letterSheet('zh'),840,496);
      // 三个同心层、半幅横梁、左右独立的秤盘；吊索和悬点分别旋转。
      add('dial','DIAL_OUTER',P.dialSheet(true,1.45),700,700);
      add('dial','DIAL_INNER',P.dialSheet(false,1.45),700,700);
      canvas('dial','DIAL_MARKS',-333,-333,666,666,1.48,g=>P.dial(g,0,1,true,1));
      canvas('dial','BEAM',-2,-60,502,158,1.94,g=>{g.translate(0,163);P.beam(g,0,1,0)});
      canvas('dial','BLADE',-121,-305,242,497,1.9,g=>P.sword(g,0,0));
      for(let side of [-1,1]){
        canvas('dial',side===1?'STAR_PAN':'MOON_PAN',-78,-3,156,222,1.95,g=>P.pan(g,0,side,0));
      }
      // 生成单字而非整行截图，记录原型字体的字距、斜体边界与基线，游戏内逐字漂浮。
      for(const [tag,word,font,size,width,tracking,colors] of [
        ['MAIN','Manosaba','normal 146px '+roman,146,552,-3.5,P.pearl],
        ['SUB','Express','italic 124px '+italic,124,333,-2,P.rose],
        ['ZH_TOP','魔法少女的','600 44px '+serif,44,302,18,P.rose],
        ['ZH_TITLE','魔女岛谋杀案','700 97px '+serif,97,642,9,P.pearl],
        ['EN_TOP','Magical Girl','normal 62px '+roman,62,300,6,P.rose],
        ['EN_TITLE','Witch Island Murder','normal 92px '+roman,92,672,-.5,P.pearl]
      ]){
        const g=layer(32,32);g.font=font;g.textBaseline='alphabetic';
        let left=0;
        const positions=Array.from(word).map((ch,i)=>{
          if(i>0)left+=tracking;
          if(i===1)left-=tag==='MAIN'?4:tag==='SUB'?5:0;
          const advance=g.measureText(ch).width;
          left+=advance;return {ch,advance,x:left-advance};
        });
        const box=g.measureText(word),base=(box.actualBoundingBoxAscent-box.actualBoundingBoxDescent)/2,k=width/left;
        for(let [i,a] of positions.entries()){
          const pad=Math.ceil(size*.2+6);
          canvas('type',tag+'_'+i,(a.x-left/2-pad)*k,-size*.88*k,(a.advance+2*pad)*k,1.76*size*k,2.1,b=>{
            b.translate((a.x-left/2)*k,0);b.scale(k,k);
            b.font=font;b.textAlign='left';b.textBaseline='alphabetic';
            b.shadowColor='rgba(15,4,22,.88)';b.shadowBlur=7*k*2.1;
            b.fillStyle=gradient(b,0,-base*1.26,0,base*1.6,...colors);
            b.fillText(a.ch,0,base);
          });
        }
      }
      canvas('type','SIGNATURE',-200,-16,400,32,2.4,g=>{
        M.text(g,'M A N O S A B A    E X P R E S S',0,0,'18px '+roman,'#f3c69f');
      });
      // 蝶翼分别保存母版和小图。折叠、翻飞、两片翅的相位差由同一副关节驱动。
      for(let i=0;i<2;i++){
        const full=P.membrane(!!i,2.25);
        const name=i?'FORE':'HIND';
        add('wing',name,full,290,384,-7,-194);
        canvas('effect',name+'_SMALL',-7,-194,290,384,.48,g=>{
          g.imageSmoothingQuality='high';g.drawImage(full,-7,-194,290,384);
        });
        canvas('effect',name+'_SHADE',-7,-194,290,384,.51,g=>path(g,i?P.upper:P.lower,'white'));
      }
      canvas('effect','BODY',-65,-91,130,182,1,g=>{
        g.lineCap='round';
        path(g,'M-3 -15 C-22 -81 -60 -59 -53 -82 M3 -15 C22 -81 60 -59 53 -82',null,'#ffd9af',1.48);
        disc(g,-53,-82,2.1,'#ffe6bb');disc(g,53,-82,2.1,'#ffe6bb');
        path(g,'M0 -26 C-16 -13 -8 46 0 76 C8 46 16 -13 0 -26Z','#190b19','#efb488',1.75);
        disc(g,0,-24,7.5,'#180b1c');gem(g,0,-1,8,21,'#f34047');
        for(let j=1;j<=4;j++)line(g,-5+j,16+j*10,5-j,16+j*10,'#ffac75',1.7);
      });
      canvas('effect','SMALL_WING',-1,-22,27,44,4,g=>{
        path(g,'M1 0 Q4 -14 23 -19 C23 -13 26 -10 21 -8 C24 -4 18 0 12 1 Q17 2 16 7 Q18 12 11 12 L8 17 7 12 Q0 12 1 0Z',
          gradient(g,1,-10,22,-2,'#460f32','#d53e6b','#7c1a42'),'#ffaf9199',.9);
        path(g,'M1 -1 Q6 -5 22 -17 M1 1 Q7 -5 21 -5 M1 1 Q7 4 11 11 M1 0 Q4 0 14 2',null,'#401124',.82);
        for(let j=0;j<3;j++)disc(g,18-2*j,-12+4*j,1,'#ffd0b5');
      });
      canvas('effect','CORNER',-11,-11,118,118,2.5,g=>M.frame(g,1000,860,0));
      canvas('effect','GLOW',-64,-64,128,128,1,g=>glow(g,0,0,64,'#ffffff',1));
      canvas('effect','SPARK',-32,-32,64,64,1,g=>star(g,0,0,22,'white'));
      canvas('effect','POINT',-14,-14,28,28,1,g=>disc(g,0,0,13,'white'));
      canvas('effect','GEM',-14,-14,28,28,1,g=>gem(g,0,0,13,13,'white'));
      canvas('effect','PIXEL',0,0,12,12,1,g=>{g.fillStyle='white';g.fillRect(0,0,12,12)});
      canvas('effect','MIST',0,0,16,128,1,g=>{
        g.fillStyle=gradient(g,0,0,0,128,'#0604148c',[.15,'#0b051100'],[.676,'#0d071400'],[.85,'#0a061369'],'#090512e9');g.fillRect(0,0,16,128);
      });
      // 列车只保存漆面和金属零件，不导出朝向帧表。绕弯的投影、遮挡、曲柄和车钩逐帧求解。
      for(let [key,face] of Object.entries(P.livery())){
        add('train','TRAIN_'+key.replace(/[A-Z]/g,c=>'_'+c).toUpperCase(),face.image,face.w,face.h);
      }
      for(let type of [0,1,2]){
        canvas('train','STACK_'+type,-10,-21,20,27,5,g=>{
          P.stack(g,{x:0,y:0,ax:0,ay:0,bx:0,by:0,up:0,k:1},0,type);
        });
      }
      for(let end of [0,1]){
        canvas('train',end?'SMOKEBOX':'BOILER',-4,-10,8,20,5,g=>{
          g.fillStyle=gradient(g,0,-10,0,10,...(end?['#130f20',[.78,'#664658'],'#21152b']:
              ['#301329',[.48,'#81203c'],[.78,'#cf5255'],[.89,'#ec8762'],'#4e1830']));
          g.fillRect(-5,-11,10,22);
        });
      }
      // 卷宗未烘焙服务器名称、物证或连接状态。游戏端根据本地语言、当前选中的入口绘制文字。
      add('court','WAX',P.sealSheet(),177.5,177.5);
      for(let i=0;i<2;i++){
        add('court',i?'EVIDENCE':'TESTIMONY',P.evidenceStrip(i,'zh'),680,160);
      }
      canvas('court','CANDLE',-15,-49,30,53,3.4,g=>P.candle(g,0,0,1,0,0));
      canvas('court','FIRE',-88,-96,176,192,2,g=>P.candle(g,0,45,1,1,0));
      canvas('court','DRAPE',-99,0,316,1000,1.22,g=>P.drape(g,0,0,1));
      canvas('court','LAMP',-140,-143,280,286,1.6,g=>P.lantern(g,0,0,1,1));
      canvas('court','CHAIN',0,-43,990,171,1.3,g=>{
        P.chain(g,984,34,6,-24,69,.87);P.chain(g,974,-34,26,-22,113,1.32);
      });
      // 同类素材装进相同纹理，四周留 3 像素安全距离。按高度排序，超出单页宽高自动另起一页。
      const pages=[];
      for(let group of new Set(art.map(a=>a.group))){
        const pieces=art.filter(a=>a.group===group).sort((a,b)=>b.image.height-a.image.height);
        if(pieces.length===1){
          const r=pieces[0];
          pages.push({sheet:group,canvas:r.image,parts:[{...r,u:0,v:0}]});continue;
        }
        const limit=group==='train'?640:group==='effect'?1024:2048;
        let n=0,page,rows=[];
        for(let p of pieces){
          const w=p.image.width+6,h=p.image.height+6;
          if(!w||!h||w>limit||h>2048)throw Error('零件尺寸异常 '+p.name);
          let row=rows.find(r=>r.left+w<=limit && r.h>=h);
          if(!row){
            if(!page||page.height+h>2048){
              page={sheet:group+(++n>1?'_'+n:''),parts:[],width:0,height:0};
              pages.push(page);rows=[];
            }
            row={left:0,y:page.height,h};page.height+=h;rows.push(row);
          }
          page.parts.push({...p,u:row.left+3,v:row.y+3});
          row.left+=w;page.width=Math.max(row.left,page.width);
        }
      }
      const result={};
      for(let page of pages){
        if(!page.canvas){
          const g=layer(page.width,page.height);
          for(let f of page.parts)g.drawImage(f.image,f.u,f.v);
          page.canvas=g.canvas;
        }
        const {width,height}=page.canvas;
        const list=page.parts.map(({name,u,v,image,x,y,w,h})=>({name,u,v,width:image.width,height:image.height,x,y,w,h}));
        if(width>2048||height>2048)throw Error('纹理越界 '+page.sheet);
        result[page.sheet]={list,width,height,data:page.canvas.toDataURL('image/png').split(',')[1]};
      }
      return result;
    });
    const lines=[];
    for(const [sheet,{list,width,height,data}] of Object.entries(result)){
      // 无损重封装，去掉浏览器画布导出时的冗余数据。透明区域保留完整 alpha 供游戏着色器混合。
      const bytes=await require('sharp')(Buffer.from(data,'base64'))
        .png({compressionLevel:9,adaptiveFiltering:true}).toBuffer();
      console.log(sheet,width,height,list.length,bytes.length);
      fs.writeFileSync(path.join(target,sheet+'.png'),bytes);
      const num=f=>+f.toFixed(4)+'F';
      for(let p of list){
        const args=[width,height,p.u,p.v,p.width,p.height,...[p.x,p.y,p.w,p.h].map(num)];
        lines.push('    '+p.name+'("'+sheet+'", '+args.join(', ')+')');
      }
    }
    fs.writeFileSync(path.join(target,'regions.inc'),lines.sort().join(',\n')+';\n');
  } finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
