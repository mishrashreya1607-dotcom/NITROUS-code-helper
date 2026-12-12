const {chromium}=require('playwright')
const assert=require('node:assert/strict'),http=require('node:http'),fs=require('node:fs')
const pageBytes=fs.readFileSync('index.html')
const server=http.createServer((req,res)=>{res.writeHead(200,{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'});res.end(pageBytes)})
const progressKey='cp-compass.web.1'
const key={variables:'012',conditions:'120',loops:'213',arrays:'021',strings:'021',functions:'132',sorting:'102','binary-search':'210',recursion:'120',trees:'210','tree-dfs':'012'}
;(async()=>{
await new Promise(r=>server.listen(0,'127.0.0.1',r))
let b
try{
 b=await chromium.launch({channel:'chrome',headless:true})
 const url='http://127.0.0.1:'+server.address().port+'/'
 const errors=[],ctx=await b.newContext()
 async function open(context=ctx){
  const t=await context.newPage();t.setDefaultTimeout(4000);t.on('pageerror',e=>errors.push(e.message));t.on('dialog',d=>d.accept());await t.goto(url);return t
 }
 const p=await open()
 const nav=i=>p.locator('nav button').nth(i).click()
 const check=async(label,fn)=>{try{await fn();console.log('PASS '+label)}catch(e){console.log('FAIL '+label+' '+e.message.slice(0,180));process.exitCode=1}}
 const read=()=>p.evaluate(k=>JSON.parse(localStorage.getItem(k)),progressKey)
 const fillQuiz=async(t,id,wrong=false)=>{
  await t.selectOption('select',id)
  await t.evaluate(({a,wrong})=>{for(let i=0;i<3;i++)document.querySelectorAll('[name=q'+i+']')[(Number(a[i])+Number(wrong))%4].click()}, {a:key[id],wrong})
 }
 const submit=async(t,id,wrong=false)=>{await fillQuiz(t,id,wrong);await t.click('#test button');await t.waitForSelector('#quiz h2')}
 await check('new student, incomplete quiz, no writes',async()=>{await p.click('#test button');assert.equal(await read(),null);await nav(1);assert.equal(await p.getByText(/Unassessed/).count(),11)})
 await check('correct and wrong choices for every question',async()=>{
  await nav(0)
  for(const wrong of [false,true])for(const id in key){
   await submit(p,id,wrong)
   assert.equal(await p.innerText('#quiz h2'),(wrong?0:3)+' of 3 correct',id)
   assert.equal(await p.locator('#quiz .'+(wrong?'bad':'good')).count(),3)
   await p.click('text=Try again')
  }
  const {rows}=await read()
  assert.equal(rows.length,66);assert(rows.slice(0,33).every(r=>r.ok));assert(rows.slice(33).every(r=>!r.ok))
 })
 await check('all 11 history filters and 50% weighted score',async()=>{
  await nav(1);assert.match(await p.innerText('main'),/50% accuracy/);await nav(2)
  for(const id in key){await p.selectOption('select',id);assert.equal(await p.locator('article .good').count(),3);assert.equal(await p.locator('article .bad').count(),3)}
 })
 await check('demo -> quiz -> restart -> progress and study plan',async()=>{
  await p.click('#demo');const demo=await read();assert.equal(demo.rows.length,24);assert.equal(demo.rows.filter(a=>a.ok).length,8)
  await nav(0);await submit(p,'binary-search');await p.reload();await nav(4)
  assert.match(await p.innerText('main'),/0% → 42.9%/);assert.deepEqual((await read()).rows.slice(0,24),demo.rows)
  await nav(3);assert.equal(await p.locator('.cards article').count(),3);assert.match(await p.innerText('main'),/Before Sorting/)
 })
 await check('mobile quiz navigation and widths',async()=>{
  for(const width of [320,375,768,840,1280]){
   await p.setViewportSize({width,height:680})
   for(let i=0;i<5;i++){await nav(i);assert(await p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),'Overflow '+width+' page '+i)}
  }
  await p.setViewportSize({width:375,height:680});await nav(1);await p.getByRole('button',{name:'Practice Arrays'}).click()
  assert((await p.locator('#quiz').boundingBox()).y<680,'Practice opened with quiz offscreen')
 })
 await nav(0)
 await check('keyboard access to file picker',async()=>{await p.locator('nav button').last().focus();await p.keyboard.press('Tab');assert.match(await p.evaluate(()=>document.activeElement.innerText),/Open .c/)})
 await check('open C from keyboard',async()=>{
  const [picker]=await Promise.all([p.waitForEvent('filechooser'),p.keyboard.press('Enter')])
  await picker.setFiles({name:'my.c',mimeType:'text/plain',buffer:Buffer.from('int test = 32;')})
  await p.waitForFunction(()=>document.getElementById('code').value==='int test = 32;')
 })
 await check('multi-tab draft sync',async()=>{
  const t=await open();await p.fill('#code','int current = 35;')
  try{await t.waitForFunction(()=>document.getElementById('code').value==='int current = 35;',null,{timeout:900})}finally{await t.close()}
 })
 await check('valid do-while',async()=>{
  await p.fill('#code','do {\n  ++i;\n}\nwhile (i < 3);')
  await p.click('text=Review code');assert.doesNotMatch(await p.innerText('#tips'),/empty body/)
 })
 await check('empty while loop still flagged',async()=>{
  await p.fill('#code','while (i < 3);')
  await p.click('text=Review code');assert.match(await p.innerText('#tips'),/empty body/)
 })
 await check('blocked draft storage warning survives progress save',async()=>{
  await p.evaluate(()=>{const orig=Storage.prototype.setItem;Storage.prototype.setItem=function(k,v){if(k.endsWith('.draft'))throw new Error('storage full');return orig.call(this,k,v)}})
  await p.fill('#code','int unsaved;');await p.click('#demo')
  assert(await p.isVisible('#message'),'Draft warning was hidden')
 })
 await p.reload()
 await check('malformed storage and reset recovery',async()=>{
  await p.evaluate(k=>localStorage.setItem(k,'invalid JSON'),progressKey);await p.reload();assert(await p.isVisible('#message'))
  await p.click('#reset');assert.equal((await read()).rows.length,0)
 })
 await check('capacity guard and retry',async()=>{
  await p.evaluate(k=>localStorage.setItem(k,JSON.stringify({base:0,rows:Array(997).fill({id:'arrays',title:'C: sum',ok:true})})),progressKey)
  await p.reload();await submit(p,'variables');assert.equal((await read()).rows.length,1000)
  await p.click('text=Try again');await fillQuiz(p,'arrays');await p.click('#test button');assert.equal((await read()).rows.length,1000)
 })
 await check('no page errors',async()=>assert.deepEqual(errors,[]))
}finally{if(b)await b.close();server.close()}
})()

