/* Inspection images only: production assets remain 16x16. */
const sharp = require('sharp');
const names = ['apatite', 'apatite_dust', 'phytogro'];
async function preview() {
 const comparison = [], updated = [];
 for (const [i, name] of names.entries()) {
  const file = `src/main/resources/assets/crimeadditions/textures/item/${name}.png`;
  const {data, info} = await sharp(file).raw().toBuffer({resolveWithObject:true});
  if (info.width !== 16 || info.height !== 16 || info.channels !== 4) throw Error(`${name}: expected 16x16 RGBA`);
  for (let pixel=3;pixel<data.length;pixel+=4) if(data[pixel]!==0 && data[pixel]!==255) throw Error(`${name}: translucent pixel`);
  const item = await sharp(file).resize(128,128,{kernel:'nearest'}).toBuffer();
  updated.push({input:item,left:16+i*160,top:16});
  let reference = sharp(`art/reference/thermal-1.18.2/${name}-1.20.png`);
  // Thermal's Phyto-Gro is a 16x48 animation; compare its green frame without squashing the strip.
  if (name==='phytogro') reference=reference.extract({left:0,top:16,width:16,height:16});
  comparison.push({input:await reference.resize(128,128,{kernel:'nearest'}).toBuffer(),left:128+i*152,top:16});
  comparison.push({input:item,left:128+i*152,top:176});
 }
 comparison.push({input:Buffer.from('<svg width="600" height="320"><text x="12" y="82" fill="white" font-size="18" font-family="Arial">Thermal</text><text x="12" y="242" fill="white" font-size="18" font-family="Arial">Updated</text></svg>'),left:0,top:0});
 await sharp({create:{width:600,height:320,channels:4,background:'#30353c'}}).composite(comparison).png().toFile('docs/validation/thermal-item-comparison.png');
 await sharp({create:{width:480,height:160,channels:4,background:'#30353c'}}).composite(updated).png().toFile('docs/validation/refined-item-sprites.png');
 console.log('All production sprites verified: native 16x16, alpha 0/255 only.');
}
preview().catch(error=>{console.error(error);process.exitCode=1;});
