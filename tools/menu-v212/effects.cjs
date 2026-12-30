// 仅导出用户确认的 V2.1.2 页面中纸张、火漆、断线、开庭与振翅等短拟音。
// 不调用网页背景音乐排程，游戏菜单原有的资源包曲目与播放/静音逻辑保持独立。
// node effects.cjs <原型目录> <输出目录> <ffmpeg 路径>
const fs=require('node:fs'),path=require('node:path'),cp=require('node:child_process');
const {chromium}=require('playwright');
const [root,dest,ffmpeg]=process.argv.slice(2);
if(!root||!dest||!ffmpeg)throw Error('请指定原型、临时输出目录和 ffmpeg');
const script=fs.readFileSync(path.join(root,'sound.js'),'utf8');
const a=script.indexOf('let trialOut='),b=script.indexOf('function cue(kind)');
if(a<0||b<a)throw Error('网页拟音源已变化');
(async()=>{
  fs.mkdirSync(dest,{recursive:true});
  const browser=await chromium.launch({channel:'msedge',headless:true});
  try{
    const p=await browser.newPage();
    await p.addScriptTag({content:'window.toneOf = function(ctx,bus,kind){'+script.slice(a,b)+'courtCue(kind,0.002)}'});
    for(const [kind,duration] of Object.entries({paper:.46,stamp:.5,tear:.55,clue:.31,snap:.31,bell:3.7,wings:.86})){
      const pcm=await p.evaluate(async({kind,duration})=>{
        const ctx=new OfflineAudioContext(1,Math.ceil(48000*duration),48000);
        window.toneOf(ctx,ctx.destination,kind);
        const rendered=await ctx.startRendering();
        const bytes=new Uint8Array(rendered.getChannelData(0).buffer);
        let raw='';
        for(let i=0;i<bytes.length;i+=16384)raw+=String.fromCharCode(...bytes.subarray(i,i+16384));
        return btoa(raw);
      },{kind,duration});
      const out=path.join(dest,kind+'.ogg');
      cp.execFileSync(ffmpeg,['-v','error','-y','-f','f32le','-ar','48000','-ac','1','-i','pipe:0',
        '-c:a','libvorbis','-q:a','5',out],{input:Buffer.from(pcm,'base64'),windowsHide:true});
      console.log(kind,fs.statSync(out).size);
    }
  }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
