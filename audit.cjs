const {chromium}=require('playwright'),assert=require('node:assert/strict')
;(async()=>{
const b=await chromium.launch({channel:'chrome',headless:true})
try{
const c=await b.newContext(),p=await c.newPage(), url=require('url').pathToFileURL(require('path').resolve(process.argv[2]||'index.html')).href
const errors=[]
function setup(t){t.setDefaultTimeout(4000);t.on('pageerror',e=>errors.push(e.message));t.on('dialog',d=>d.accept())}
setup(p);await p.goto(url)
const nav=async i=>p.locator('nav button').nth(i).click()
const test=async(label,fn)=>{try{await fn();console.log('PASS',label)}catch(e){console.log('FAIL',label,e.message.slice(0,140));process.exitCode=1}}
const tips=async s=>{await p.fill('#code',s);await p.click('text=Review code');return p.innerText('#tips')}
await test('valid loops and comparisons',async()=>assert.match(await tips('for(int i=0;i<5;i++) printf("%d",i);\nif(x==3) f();'),/No matching/))
await test('ignore character literals',async()=>assert.match(await tips("if(c == '=') f();"),/No matching/))
await test('clear stale feedback',async()=>{await tips('gets(s);');await p.fill('#code','int x;');assert.doesNotMatch(await p.innerText('#tips'),/fgets/)})
await test('upload cancel and reopen same file',async()=>{let file={name:'sum.c',mimeType:'text/plain',buffer:Buffer.from('int main(void) {return 0;}')};await p.setInputFiles('#upload',file);await p.waitForFunction(()=>document.querySelector('#code').value.startsWith('int main'));assert.equal(await p.inputValue('#upload'),'')})
await test('download draft',async()=>{const [d]=await Promise.all([p.waitForEvent('download'),p.click('text=Download')]);assert.equal(require('fs').readFileSync(await d.path(),'utf8'),await p.inputValue('#code'))})
await p.click('#demo');await nav(2);await p.selectOption('select','arrays')
await test('array filter',async()=>assert.equal(await p.locator('article hr').count(),4))
await nav(0);await p.selectOption('select','arrays')
await p.click('#test button');assert.equal(await p.locator('#test').count(),1)
for(const [i,a] of [0,2,1].entries())await p.locator('[name=q'+i+']').nth(a).check()
await p.click('#test button')
await test('arrays perfect quiz, baseline after refresh',async()=>{assert.match(await p.innerText('#quiz h2'),/3 of 3/);await p.reload();await nav(4);assert.match(await p.innerText('main'),/25% → 57.1%/)})
const other=await c.newPage();setup(other);await other.goto(url)
await p.click('#reset')
await other.locator('input[type=radio]').first().check()
for(let i=1;i<3;i++)await other.locator('[name=q'+i+']').first().check()
await other.click('#test button')
await test('second tab cannot revive erased history',async()=>assert.equal(await other.evaluate(()=>JSON.parse(localStorage.getItem('cp-compass.web.1')).rows.length),3))
await test('no browser errors',async()=>assert.deepEqual(errors,[]))
}finally{await b.close()}
})()

