const {chromium}=require('playwright'),assert=require('node:assert')
;(async()=>{
const b=await chromium.launch({channel:'chrome',headless:true})
try{
const p=await b.newPage();p.setDefaultTimeout(2500);p.on('pageerror',console.error);p.on('dialog',d=>d.accept())
await p.goto(require('url').pathToFileURL(require('path').resolve('index.html')).href)
await p.fill('#code','if(x=3){}')
await p.click('text=Review code');assert((await p.innerText('#tips')).includes('assignment'))
await p.click('#demo');assert((await p.innerText('main')).includes('33.3%'))
for(let i=0;i<11;i++){
await p.click('nav button:first-child');await p.selectOption('select',{index:i});for(let j=0;j<3;j++)await p.locator('[name=q'+j+']').first().check()
await p.click('text=Check answers');await p.waitForSelector('#quiz h2')
}
await p.reload();assert.equal(await p.inputValue('#code'),'if(x=3){}')
await p.click('nav >> text=Dashboard');assert((await p.innerText('main')).includes('57 attempts'))
await p.setViewportSize({width:375,height:800})
for(let i=0;i<5;i++){await p.locator('nav button').nth(i).click();assert(await p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth))}
await p.click('#reset');assert((await p.innerText('main')).includes('0 attempts'));console.log('Chrome passed: tips, demo, 11 quizzes, history count, draft restore, mobile widths, reset')
}finally{await b.close()}
})()

