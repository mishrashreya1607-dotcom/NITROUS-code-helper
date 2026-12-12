const fs=require('fs'),read=f=>fs.readFileSync(''+f+'.java','utf8')
let questions=[... (read('PracticeQuiz')+'\n'+read('Course')).matchAll(/\bq\((".*")\)/g)].map(m=>JSON.parse('['+m[1]+']'))
let titles=[...read('PracticeHistory').matchAll(/"(C: [^"]+)"/g)].map(m=>m[1])
console.log(questions.length,titles.length)
if(questions.length!==33||titles.length!==24)throw Error()
fs.writeFileSync('index.html',fs.readFileSync('web/site.html','utf8').replace('BANK_DATA',JSON.stringify(questions)).replace('DEMO_DATA',JSON.stringify(titles)))

