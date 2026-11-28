// Preserve vanilla obsidian's actual pixels and palette, with slow liquid deformation.
const fs = require('fs');
const path = require('path');
const sharp = require('sharp');
const root = path.resolve(__dirname, '../src/main/resources/assets/crimeadditions/textures');
async function write(name, width, height, pixels) {
  await sharp(Buffer.from(pixels), {raw:{width,height,channels:4}}).png().toFile(path.join(root,name));
}
async function main() {
  const obsidian = await sharp(path.resolve(__dirname,'../art/reference/vanilla-1.21.1/obsidian.png')).ensureAlpha().raw().toBuffer();
  const sample = (x,y) => {
    const index = (((y % 16 + 16) % 16)*16 + ((x % 16 + 16) % 16))*4;
    return [...obsidian.subarray(index,index+4)];
  };
  for (const [name, size] of [['still',16],['flow',32]]) {
    const data = [];
    for (let frame=0; frame<16; frame++) for (let y=0;y<size;y++) for (let x=0;x<size;x++) {
      // A one-pixel ripple keeps the broad irregular purple patches recognizable.
      const ripple = Math.round(0.75*Math.sin(y*Math.PI/8 + frame*Math.PI/8));
      data.push(...sample(x+ripple, name==='flow' ? y-frame : y));
    }
    await write(`block/molten_obsidian_${name}.png`,size,size*16,data);
    fs.writeFileSync(path.join(root,`block/molten_obsidian_${name}.png.mcmeta`),JSON.stringify({animation:{frametime:10,interpolate:true}})+'\n');
    await sharp(Buffer.from(data.slice(0,size*size*4)), {raw:{width:size,height:size,channels:4}})
      .resize(256,256,{kernel:'nearest'}).toFile(path.resolve(__dirname,`../build/molten-obsidian-${name}-preview.png`));
  }
  const palette={A:'#353535',B:'#787878',C:'#989898',D:'#000001',E:'#06030B',F:'#100C1C',G:'#271E3D',H:'#3B2754',I:'#D8D8D8',J:'#A8A8A8',K:'#727272',L:'#969696',M:'#FFFFFF'};
  const rows=[
    '................','.....AAAAAA.....','...AABBCCCCAA...','..ABDEFGGEEDBA..',
    '..ADFHHFGHGFDA..','..AAADGFFGDAAA..','..AIJAAAAAAKLA..','..AIIIIJJLKKLA..',
    '..AIIMIJJLKKJA..','..AJIMIJJLKKJA..','..AKIMIJJLKKLA..','...AIIIJJLKLA...',
    '...AJIIJLLKLA...','....AJIJLKLA....','.....AAAAAA.....','................'
  ];
  const pixels=[];
  for(const row of rows) for(const p of row) pixels.push(...(p==='.'?[0,0,0,0]:[...palette[p].slice(1).match(/../g).map(h=>parseInt(h,16)),255]));
  await write('item/molten_obsidian_bucket.png',16,16,pixels);
  await sharp(path.join(root,'item/molten_obsidian_bucket.png')).resize(256,256,{kernel:'nearest'}).toFile(path.resolve(__dirname,'../build/molten-obsidian-bucket-preview.png'));
}
main().catch(err=>{console.error(err);process.exit(1);});
