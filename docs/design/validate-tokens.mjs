// Run with Node.js. This checks the portable specification without a mobile or web dependency.
import {readFile} from 'node:fs/promises';
import assert from 'node:assert/strict';
const t=JSON.parse(await readFile(new URL('./design-tokens.json',import.meta.url),'utf8'));
const luminance=hex=>{const [r,g,b]=hex.slice(1,7).match(/../g).map(v=>parseInt(v,16)/255).map(v=>v<=.04045?v/12.92:((v+.055)/1.055)**2.4);return .2126*r+.7152*g+.0722*b;};
const contrast=(a,b)=>{const [x,y]=[luminance(a),luminance(b)].sort((a,b)=>b-a);return (x+.05)/(y+.05);};
const report=[];
for(const mode of ['light','dark']){
 const c=t.color[mode];
 const pairs=[];
 for(const role of ['text','textMuted','primary'])for(const surface of ['background','surface','surfaceRaised'])pairs.push([role+'/'+surface,c[role],c[surface],4.5]);
 for(const role of ['Primary','PrimaryContainer','Secondary','Accent'])pairs.push(['on'+role+'/'+role,c['on'+role],c[role[0].toLowerCase()+role.slice(1)],4.5]);
 for(const role of ['success','warning','error','information']){
  for(const surface of ['background','surface','surfaceRaised'])pairs.push([role+'/'+surface,c[role].foreground,c[surface],4.5]);
  pairs.push([role+'/container',c[role].onContainer,c[role].container,4.5]);
 }
 for(const role of ['outline','focus'])for(const surface of ['background','surface','surfaceRaised'])pairs.push([role+'/'+surface,c[role],c[surface],3]);
 for(const [name,fg,bg,min] of pairs){const value=contrast(fg,bg);report.push({mode,pair:name,ratio:Number(value.toFixed(2)),minimum:min});assert.ok(value>=min,`${mode} ${name}: ${value.toFixed(2)}:1 < ${min}:1`);}
}
assert.ok(t.accessibility.minimumTouchTarget>=48);
for(const s of Object.values(t.typography)){assert.ok(s.lineHeight>=s.fontSize);assert.ok(t.font[s.family==='Outfit'?'display':'body'].weights.includes(s.weight));}
assert.ok(t.motion.reducedMotion.duration===0&&t.motion.reducedMotion.pressScale===1);
if(process.argv.includes('--json'))console.log(JSON.stringify(report,null,2));
else console.log(`PASS: ${report.length} official color pairs; typography weights, line heights, 48dp touch targets and reduced-motion values valid. Lowest text contrast: ${Math.min(...report.filter(r=>r.minimum===4.5).map(r=>r.ratio)).toFixed(2)}:1. Lowest control contrast: ${Math.min(...report.filter(r=>r.minimum===3).map(r=>r.ratio)).toFixed(2)}:1.`);
