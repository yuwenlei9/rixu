// 防溢出自动验收：多尺寸 × 多字号 × 全页面，检测横向溢出/元素出屏/同行重叠/nowrap 文字溢出。
// 打包流程必须先跑本脚本，退出码非 0 禁止打包。用法: node overflow-check.mjs [html路径] [--shots]
import {createRequire} from 'module';
const puppeteer=createRequire('/home/hatch/workspace/proactivity/rixu-exp-v1-build/accept/package.json')('puppeteer-core');
import http from 'http'; import fs from 'fs';
const HOME=process.env.HOME,BASE=HOME+'/workspace/proactivity/rixu-perfect-v8-build';
const htmlPath=process.argv.find(a=>a.endsWith('.html'))||BASE+'/日序.html';
const shots=process.argv.includes('--shots')?HOME+'/workspace/your_files/日序-GPT版完善/验收截图':null;
const html=fs.readFileSync(htmlPath,'utf8');
const srv=http.createServer((q,r)=>{r.setHeader('content-type','text/html;charset=utf-8');r.end(html)}).listen(18855,'127.0.0.1');
const browser=await puppeteer.launch({executablePath:HOME+'/workspace/proactivity/rixu-exp-v1-build/accept/browsers/chrome-headless-shell/linux-159.0.8154.112/chrome-headless-shell-linux64/chrome-headless-shell',args:['--no-sandbox','--disable-gpu']});
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
const SIZES=[320,360,390,768,1280],FONTS=['0.92','1','1.16'];
const PAGES=[
 ['今日',async p=>{}],
 ['清单',async p=>p.evaluate(()=>document.querySelector('#bottom [data-do="page35"][data-id="all"]')?.click())],
 ['日记',async p=>p.evaluate(()=>document.querySelector('#bottom [data-do="page35"][data-id="journal"]')?.click())],
 ['习惯',async p=>p.evaluate(()=>document.querySelector('#bottom [data-do="page35"][data-id="habit"]')?.click())],
 ['设置',async p=>p.evaluate(()=>document.querySelector('#bottom [data-do="page35"][data-id="settings"]')?.click())],
 ['倒计时',async p=>p.evaluate(()=>window.openCount42Page&&openCount42Page())],
 ['日历',async p=>p.evaluate(()=>{const b=[...document.querySelectorAll('[data-do="calendar"]')].find(e=>e.offsetParent);b&&b.click()})],
 ['AI助手',async p=>p.evaluate(()=>window.openAi54&&openAi54())],
];
const CHECK=`()=>{
 const W=innerWidth,out=[];
 const clipped=el=>{let a=el.parentElement;while(a&&a!==document.body){const o=getComputedStyle(a).overflowX;
   if(o==='auto'||o==='scroll'||o==='hidden'||o==='clip')return true;a=a.parentElement}return false};
 if(document.documentElement.scrollWidth>W+1)out.push('文档横向溢出 '+(document.documentElement.scrollWidth-W)+'px');
 for(const el of document.querySelectorAll('body *')){
  const r=el.getBoundingClientRect();if(!r.width||!r.height)continue;
  const cs=getComputedStyle(el);if(cs.display==='none'||cs.visibility==='hidden')continue;
  if((r.right>W+1||r.left<-1)&&!clipped(el))
   out.push('出屏 <'+el.tagName.toLowerCase()+' class="'+(el.className||'').toString().slice(0,40)+'"> right='+Math.round(r.right)+' left='+Math.round(r.left)+' W='+W+' 文='+(el.textContent||'').trim().slice(0,24));
  if(cs.whiteSpace==='nowrap'&&cs.overflowX==='visible'&&cs.textOverflow!=='ellipsis'
     &&el.scrollWidth>el.clientWidth+1&&el.children.length===0&&el.textContent.trim())
   out.push('nowrap文字溢出 <'+el.tagName.toLowerCase()+' class="'+(el.className||'').toString().slice(0,40)+'"> 超'+(el.scrollWidth-el.clientWidth)+'px 文='+el.textContent.trim().slice(0,24));
 }
 // 同行重叠：flex 容器静态子项矩形相交
 for(const box of document.querySelectorAll('.lunar45strip,.fest45row,.zrow,.zhead,.mod43row,.hrow35,.size43row,.primary45head,.fold45bar,.dm43row,.opt39,.sheet39-head')){
  const kids=[...box.children].filter(k=>{const r=k.getBoundingClientRect();
   return r.width&&r.height&&getComputedStyle(k).position==='static'});
  for(let i=0;i<kids.length;i++)for(let j=i+1;j<kids.length;j++){
   const a=kids[i].getBoundingClientRect(),b=kids[j].getBoundingClientRect();
   const ox=Math.min(a.right,b.right)-Math.max(a.left,b.left),oy=Math.min(a.bottom,b.bottom)-Math.max(a.top,b.top);
   if(ox>2&&oy>2)out.push('同行重叠 '+box.className.toString().slice(0,30)+' :: "'+kids[i].textContent.trim().slice(0,16)+'" × "'+kids[j].textContent.trim().slice(0,16)+'" '+Math.round(ox)+'x'+Math.round(oy));
  }
 }
 return [...new Set(out)].slice(0,12);
}`;
let fail=0,total=0;
for(const w of SIZES)for(const fs of FONTS){
 const ctx=await browser.createBrowserContext();const page=await ctx.newPage();const errors=[];
 page.on('pageerror',e=>errors.push(e.message));
 page.on('console',m=>{if(m.type()==='error')errors.push(m.text())});
 await page.evaluateOnNewDocument(f=>{try{localStorage.setItem('rixu.planner.v1.fontScale43',f);
  localStorage.setItem('rixu.planner.v1.density43','loose');localStorage.setItem('rixu.planner.v1.dmNum43','1.5')}catch(e){}},fs);
 await page.setViewport({width:w,height:844,isMobile:w<600,hasTouch:w<600});
 await page.goto('http://127.0.0.1:18855/',{waitUntil:'networkidle0'});await sleep(1400);
 for(const [name,go] of PAGES){
  total++;
  try{await go(page)}catch(e){}
  await sleep(450);
  const issues=await page.evaluate(`(${CHECK})()`);
  if(issues.length){fail++;console.log(`FAIL ${w}px 字号${fs} ${name}:`);issues.forEach(i=>console.log('  '+i))}
  if(shots&&w===390&&fs==='1.16'&&(name==='今日'||name==='倒计时')){
   if(name==='今日'){const el=await page.$('#c45Today');if(el)await el.screenshot({path:shots+'/手机-55-农历条-特大字号.png'})}
   if(name==='倒计时'){const el=await page.$('#c45Fest');if(el){await el.scrollIntoViewIfNeeded();await sleep(300);await el.screenshot({path:shots+'/手机-55-节假日倒计时-特大字号.png'})}}
  }
 }
 if(errors.length){fail++;console.log(`FAIL ${w}px 字号${fs} 控制台错误:`,errors.slice(0,5))}
 await ctx.close();
}
console.log(`溢出验收: ${total} 个页面状态, ${fail} 组失败`);
await browser.close();srv.close();
process.exit(fail?1:0);
