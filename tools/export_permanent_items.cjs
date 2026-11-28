/* Export native pixel grids and preserved vanilla pixels.
 * Banknote source art is normalized separately; this exporter writes exact grids.
 * Larger previews are separate artifacts.
 */
const sharp = require('sharp');
const fs = require('fs');
const path = require('path');
const root = path.resolve(__dirname, '..');
const target = path.join(root, 'src/main/resources/assets/crimeadditions/textures');
const sprites = {
  sulfuride_dust: {
    palette:{A:'#D0C17D',B:'#E3D698',C:'#EBE2B0',D:'#B5A368',E:'#F8F0CF',F:'#FFFBE7',G:'#958554',H:'#776B48',I:'#62583C',J:'#AC9B6B'},
    // Same original powder family as apatite/Phyto-Gro; an independent pale chemical palette.
    rows:[
      '................','................','................','.......AA.......',
      '......ABBC......','.....ACEBCD.....','....ACFCEBAD....',
      '...ACBCECDDAG...','..ABECBBCEDADH..','..DCBCFCBDADHI..',
      '..GBCEBBDCDDHI..','...GBBDADDJHI...','....HHJDJJHI....',
      '......HIIH......','................','................'
    ]
  },
  counterfeit_money_press: {
    palette:{A:'#303233',B:'#444747',C:'#626666',D:'#767A7A',E:'#535757',F:'#222526',G:'#666C6A'},
    rows:[
      '................','..BBBBBBBBBBB...', '.BCDDCCCCCCCCBA.', '.BCDCEEEEEEEEBA.',
      '.BCCEEEEEEEEEBA.','.BCEFFFFFFFFCBA.','.BCEFFFFFFFFCBA.','.BCEFFFGGFFFCBA.',
      '.BCEFFFGGFFFCBA.','.BCEFFFFFFFFCBA.','.BCEEEEEEECCCBA.','.BCEEEEEECCCCBA.',
      '.BEEEECCCCCCDBA.','..BCCCCCCCCDBA..','...BBBBBBBBAA...','................'
    ]
  }
};

async function native(file) {
  const result = await sharp(path.join(root, file)).ensureAlpha().raw().toBuffer({resolveWithObject:true});
  if (result.info.width !== 16 || result.info.height !== 16) throw Error('Expected native 16x16 reference: ' + file);
  return result.data;
}
async function save(name, data, size=16) {
  const dest = path.join(target, name + '.png');
  fs.mkdirSync(path.dirname(dest), {recursive:true});
  await sharp(data, {raw:{width:size,height:size,channels:4}}).png().toFile(dest);
}
const rgba = hex => [parseInt(hex.slice(1,3),16),parseInt(hex.slice(3,5),16),parseInt(hex.slice(5,7),16),255];
const lum = p => p[0]*.2126+p[1]*.7152+p[2]*.0722;

async function vanillaBacked() {
  const bucket = await native('art/reference/item_water_bucket.png');
  const liquid = p => p[3] > 0 && p[2] > p[0]+25 && p[2] > p[1]+15;
  const bucketColours = ['#0C1511','#122019','#192A21','#21372B','#2B4536','#3A5844'].map(rgba);
  let lo=255, hi=0, count=0;
  for(let i=0;i<bucket.length;i+=4) if(liquid(bucket.subarray(i,i+4))) {
    const value=lum(bucket.subarray(i,i+4));lo=Math.min(lo,value);hi=Math.max(hi,value);count++;
  }
  if(count!==24) throw Error('Vanilla bucket liquid mask changed: '+count);
  for(let i=0;i<bucket.length;i+=4) if(liquid(bucket.subarray(i,i+4))) {
    const shade=Math.round((lum(bucket.subarray(i,i+4))-lo)/(hi-lo)*(bucketColours.length-1));
    bucket.set(bucketColours[shade],i);
  }
  await save('item/money_ink_bucket', bucket);

  // Exactly the existing apatite ore method: preserve vanilla substrate, colour only deposits.
  const ore = await native('art/reference/vanilla-1.21.1/diamond_ore.png');
  const mineral = p => p[1] > p[0]+12 || p[2] > p[0]+12;
  const crystals=['#547398','#84ABC8','#ABCBDC','#CBE0E6','#E7F3F0'].map(rgba);
  lo=255;hi=0;
  for(let i=0;i<ore.length;i+=4) if(mineral(ore.subarray(i,i+4))) {
    const value=lum(ore.subarray(i,i+4));lo=Math.min(lo,value);hi=Math.max(hi,value);
  }
  for(let i=0;i<ore.length;i+=4) if(mineral(ore.subarray(i,i+4))) {
    const shade=Math.round((lum(ore.subarray(i,i+4))-lo)/(hi-lo)*(crystals.length-1));
    ore.set(crystals[shade],i);
  }
  await save('block/certus_quartz_ore',ore);
  // Copy the same quartz pixels onto the supplied native deepslate substrate.
  // No scaling, filtering, blending or palette changes.
  const deep = await native('art/reference/vanilla-1.21.1/deepslate.png');
  const reference = await native('art/reference/vanilla-1.21.1/diamond_ore.png');
  for(let i=0;i<deep.length;i+=4) if(mineral(reference.subarray(i,i+4))) {
    deep.set(ore.subarray(i,i+4),i);
  }
  await save('block/deepslate_certus_quartz_ore',deep);
}

// The rejected procedural bill artwork has been removed completely.
// Banknote source grids are prepared separately.
// The four native grids share the new master silhouette.
Object.assign(sprites, JSON.parse(fs.readFileSync(path.join(root,
  'art/permanent-content/banknote-redesign/banknote-stages.json'), 'utf8')));

async function exportPermanentItems() {
  await vanillaBacked();
  for(const [name,sprite] of Object.entries(sprites)) {
    const size=sprite.size||16;
    if(sprite.rows.length!==size || sprite.rows.some(row=>row.length!==size)) throw Error(name+': expected native '+size+'x'+size+' rows');
    const pixels=Buffer.alloc(size*size*4);
    for(let y=0;y<size;y++) for(let x=0;x<size;x++) {
      const token=sprite.rows[y][x];if(token==='.')continue;
      if(!sprite.palette[token])throw Error(name+': unknown palette token '+token);
      pixels.set(rgba(sprite.palette[token]),(y*size+x)*4);
    }
    await save('item/'+name,pixels,size);
  }
  await require('./export_banknote_gui.cjs')();
  console.log('Exported native permanent textures; 24 bucket liquid pixels changed, all other vanilla pixels preserved.');
}
module.exports=exportPermanentItems;
if(require.main===module) exportPermanentItems().catch(error=>{console.error(error);process.exitCode=1;});
