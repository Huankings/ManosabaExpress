/*
 * 从已确认的 V2.2.1 工程离线提取卷宗纸张及两种封皮，和六个短拟音。
 * 只对原型脚本的内存副本开放画笔。画面位置、透视、翻页、运行时名称和星环留给客户端。
 * 运行时无浏览器依赖。沿用 tools/menu-v212 的主标题艺术字、列车零件和庭审素材。
 * 用法：node export.cjs <原型目录> <临时产物目录> <ffmpeg 路径>
 */
'use strict';
const fs=require('node:fs'),path=require('node:path'),cp=require('node:child_process');
const {chromium}=require('playwright');
const [root,dest,ffmpeg]=process.argv.slice(2);
if(!root||!dest||!ffmpeg||path.resolve(root)===path.resolve(dest))throw Error('请指定原型、独立的输出目录和 ffmpeg');
const read=name=>fs.readFileSync(path.join(root,name+'.js'),'utf8').replaceAll('\r','');
(async()=>{
  fs.mkdirSync(dest,{recursive:true});
  const browser=await chromium.launch({channel:'msedge',headless:true,args:['--no-first-run']});
  try{
    const p=await browser.newPage();
    for(const name of ['art','bloodwing','orrery','transition','return']){
      let source=read(name);
      if(name==='return'){
        const at=source.lastIndexOf('})();');
        if(at<0)throw Error('卷宗闭包已变化');
        source=source.slice(0,at)+'Object.assign(window.MX,{caseSide,paper});})();';
      }
      await p.addScriptTag({content:source});
    }
    const sheet=await p.evaluate(()=>{
      // 每个矩形预留四像素隔离带。没有任何用户输入、存档或服务器信息烘进图集。
      const c=document.createElement('canvas');
      c.width=1064;c.height=1384;
      const g=c.getContext('2d');
      for(let i=0;i<4;i++){
        g.save();
        g.translate(266+532*(i%2),346+692*(i>>1));
        g.scale(2,2);
        if(i<2)MX.caseSide(g,i===1);else MX.paper(g,i===2);
        g.restore();
      }
      return c.toDataURL('image/png').split(',')[1];
    });
    fs.writeFileSync(path.join(dest,'archive.png'),Buffer.from(sheet,'base64'));
    // 首启在游戏字库装好之前就要显示读数。只取这 11 个固定符号和加载提示，游戏就绪后交回 TextRenderer。
    const font=name=>fs.readFileSync(path.join(root,'fonts',name+'.otf')).toString('base64');
    const intro=await p.evaluate(async([latin,han])=>{
      for(const [name,data] of [['latin',latin],['han',han]]){
        const face=new FontFace(name,'url(data:font/otf;base64,'+data+')');
        document.fonts.add(await face.load());
      }
      const c=document.createElement('canvas');c.width=792;c.height=180;
      const g=c.getContext('2d');
      g.fillStyle='white';g.textBaseline='middle';g.textAlign='center';
      g.font='78px latin';
      [...'0123456789'].forEach((n,i)=>g.fillText(n,36+i*72,54));
      g.font='64px latin';g.fillText('%',756,54);
      g.font='44px han, latin';g.fillText('正在加载中…',198,142);
      g.font='44px latin';g.fillText('Loading…',594,142);
      return c.toDataURL('image/png').split(',')[1];
    },[font('inter-frozen-medium'),font('source-han-sans-cn-medium')]);
    fs.writeFileSync(path.join(dest,'progress.png'),Buffer.from(intro,'base64'));
    // 只渲染纸面摩擦、收拢气流、金属轻击和合册声。没有菜单音乐或旋律排程。
    const script=read('sound'),a=script.indexOf('let trialOut='),b=script.indexOf('function cue(kind)');
    if(a<0||b<a)throw Error('短拟音入口已变化');
    await p.addScriptTag({content:'window.effect=function(ctx,bus,kind){'+script.slice(a,b)+'courtCue(kind,.002)}'});
    for(const [kind,duration] of Object.entries({ring:1,tick:.14,sheet:.42,leaf:.56,gather:.47,closeBook:.40})){
      const pcm=await p.evaluate(async({kind,duration})=>{
        const ctx=new OfflineAudioContext(1,Math.ceil(48000*duration),48000);
        window.effect(ctx,ctx.destination,kind);
        const bytes=new Uint8Array((await ctx.startRendering()).getChannelData(0).buffer);
        let s='';
        for(let i=0;i<bytes.length;i+=16384)s+=String.fromCharCode(...bytes.subarray(i,i+16384));
        return btoa(s);
      },{kind,duration});
      const file=path.join(dest,kind.toLowerCase()+'.ogg');
      cp.execFileSync(ffmpeg,['-v','error','-y','-f','f32le','-ar','48000','-ac','1','-i','pipe:0',
        '-c:a','libvorbis','-q:a','5',file],{input:Buffer.from(pcm,'base64'),windowsHide:true});
      console.log(kind,fs.statSync(file).size);
    }
  }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
