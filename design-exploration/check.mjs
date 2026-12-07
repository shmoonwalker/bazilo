// Dependency-free checks for the review artifact; browser verification is documented separately.
import {readFile,access} from 'node:fs/promises';
import vm from 'node:vm';
import assert from 'node:assert/strict';
const base=new URL('.',import.meta.url);
const source=await readFile(new URL('app.js',base),'utf8');
const data=vm.runInNewContext(source.slice(0,source.search(/const games\s*=/))+'; concepts');
const luminance=hex=>{const [r,g,b]=hex.slice(1).match(/../g).map(v=>parseInt(v,16)/255).map(v=>v<=.04045?v/12.92:((v+.055)/1.055)**2.4);return .2126*r+.7152*g+.0722*b;};
const ratio=(a,b)=>{const [x,y]=[luminance(a),luminance(b)].sort((a,b)=>b-a);return (x+.05)/(y+.05);};
let count=0,min=Infinity;
for(const c of data)for(const mode of ['light','dark']){
 const p=c[mode];
 const semantic=mode==='light'?['#216448','#805000','#a32949']:['#a7e8ba','#f2d394','#ffb1c2'];
 for(const [name,a,b] of [['body',p[2],p[0]],['muted',p[3],p[1]],['button',p[5],p[4]],...semantic.map((v,i)=>['semantic '+i,v,p[0]])]){
  const value=ratio(a,b);assert.ok(value>=4.5,`${c.name} ${mode} ${name}: ${value.toFixed(2)}:1`);min=Math.min(min,value);count++;
 }
}
const css=await readFile(new URL('assets/fonts/fonts.css',base),'utf8');
for(const [,path] of css.matchAll(/url\(\.\/(.*?)\)/g))await access(new URL('assets/fonts/'+path,base));
for(const font of ['DM-Sans','Outfit','Space-Grotesk','Fraunces','Syne'])assert.match(await readFile(new URL('assets/fonts/'+font+'-OFL.txt',base),'utf8'),/SIL OPEN FONT LICENSE/);
for(const file of ['index.html','app.js','style.css'])assert.doesNotMatch(await readFile(new URL(file,base),'utf8'),/https?:\/\//,'Runtime must not fetch external assets');
console.log(`PASS: ${count} text/background pairs meet 4.5:1 (minimum ${min.toFixed(2)}:1). Bundled fonts and licenses present. No external runtime requests.`);
