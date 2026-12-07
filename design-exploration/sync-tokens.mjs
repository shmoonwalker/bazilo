// Build-time helper only. No package install; no production web dependency.
import {readFile,writeFile} from 'node:fs/promises';
const base=new URL('.',import.meta.url);
const t=JSON.parse(await readFile(new URL('../docs/design/design-tokens.json',base),'utf8'));
const kebab=s=>s.replace(/[A-Z]/g,m=>'-'+m.toLowerCase());
const flatten=(obj,prefix='')=>Object.entries(obj).flatMap(([k,v])=>typeof v==='object'?flatten(v,prefix+kebab(k)+'-'):[[prefix+kebab(k),v]]);
let css='/* Generated from docs/design/design-tokens.json by node design-exploration/sync-tokens.mjs. */\n';
for(const mode of ['light','dark'])css+=`.character.${mode}{\n${flatten(t.color[mode]).map(([k,v])=>`  --color-${k}:${v};`).join('\n')}\n}\n`;
css+='.character{\n'+Object.entries(t.spacing).map(([k,v])=>`  --space-${k}:${v}px;`).join('\n')+'\n';
for(const [k,v] of Object.entries(t.typography))css+=`  --type-${kebab(k)}-family:'${v.family}';\n  --type-${kebab(k)}-weight:${v.weight};\n  --type-${kebab(k)}-size:${v.fontSize}px;\n  --type-${kebab(k)}-line:${v.lineHeight}px;\n  --type-${kebab(k)}-tracking:${v.letterSpacing}px;\n`;
css+='}\n';
await writeFile(new URL('brand-tokens.css',base),css);
console.log('Updated brand-tokens.css from official identity tokens.');
// Typography selectors use exactly the same family, weight, size, line and tracking as the tokens.
const map={display:'.home-intro h2',headline:'.mobile-heading h2,.settings-block h3',titleLarge:'.feature-copy h3,.detail-tagline',title:'.rules h3,.setup-game h3',titleSmall:'.section-heading h3,.card-copy strong',body:'.rules',bodySmall:'.home-intro p,.feature-copy p,.intro-copy,.rules p,.rules li,.notice,.settings-block p,.feedback,.phone-input,input,select',label:'.primary,.secondary,.setting-row b,.setting-panel label,.group-summary b,.add-player label,.player-row input',caption:'.card-copy>span,.stats>span,.stats b,.setting-row small,.fine-print,.rules small,.range-labels,.setup-game p,.offline,.category,.text-btn,.chip',eyebrow:'.eyebrow,.home-intro .eyebrow,.feature-copy .eyebrow,.mobile-heading small,.card-copy small,.section-heading>span,.mobile-scroll>.eyebrow,.settings-block .eyebrow',navigation:'.mobile-nav button'};
let typeCss='/* Generated typography from official tokens. */\n';
for(const [name,selectors] of Object.entries(map)){
 const s=t.typography[name];typeCss+=selectors.split(',').map(x=>'.character '+x).join(',')+`{font-family:'${s.family}',sans-serif;font-weight:${s.weight};font-size:calc(${s.fontSize}px * var(--text-scale));line-height:${s.lineHeight/s.fontSize};letter-spacing:calc(${s.letterSpacing}px * var(--text-scale));}\n`;
}
await writeFile(new URL('brand-type.css',base),typeCss);
