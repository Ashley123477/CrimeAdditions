/* Native 16x16 pixel maps. Venom preserves Minecraft's standard bucket pixels with green liquid. */
const sharp = require('sharp');
const sprites = {
 venom_bucket: {
  palette:{A:'#353535',B:'#787878',C:'#989898',D:'#4A781B',E:'#608F21',F:'#80C52A',G:'#6CA625',H:'#A0DE46',I:'#D8D8D8',J:'#A8A8A8',K:'#727272',L:'#969696',M:'#FFFFFF'},
  rows:[
   '................','.....AAAAAA.....','...AABBCCCCAA...','..ABDEFGGEEDBA..',
   '..ADFHHFGHGFDA..','..AAADGFFGDAAA..','..AIJAAAAAAKLA..','..AIIIIJJLKKLA..',
   '..AIIMIJJLKKJA..','..AJIMIJJLKKJA..','..AKIMIJJLKKLA..','...AIIIJJLKLA...',
   '...AJIIJLLKLA...','....AJIJLKLA....','.....AAAAAA.....','................'
  ]
 },
 apatite: {
  palette:{A:'#185F96',B:'#30C5D0',C:'#A0FAF5',D:'#2482AB',E:'#29ACBD',F:'#104573',G:'#418FAA',H:'#0B285F'},
  rows:[
   '................','................','................','.....AAAA.......',
   '....ABCCCAAAA...','...ABCCCBDDEEA..','..ABBCCBDEEEDAF.',
   '.ABEBEBCCBDAGGF.','.ADBEBCCCBAAGGF.','.FAAAAADDDDGFF..',
   '..FAGDEEEEDGH...','...FDEEEEDGHH...','....FAGGGHH.....',
   '.....FFHHH......','................','................'
  ]
 },
 apatite_dust:{
  palette:{A:'#29ACBD',B:'#30C5D0',C:'#59E0E4',D:'#2482AB',E:'#A0FAF5',F:'#EEFFF9',G:'#185F96',H:'#104573',I:'#0B285F',J:'#418FAA'},
  rows:[
   '................','................','................','.......AA.......',
   '......ABBC......','.....ACEBCD.....','....ACFCEBAD....',
   '...ACBCECDDAG...','..ABECBBCEDADH..','..DCBCFCBDADHI..',
   '..GBCEBBDCDDHI..','...GBBDADDJHI...','....HHJDJJHI....',
   '......HIIH......','................','................'
  ]
 },
 phytogro:{
  palette:{A:'#118A73',B:'#30AE84',C:'#49CE8E',D:'#75E9A7',E:'#087368',F:'#105849',G:'#06353B'},
  rows:[
   '................','................','................','.......AA.......',
   '......ABCA......','.....ACDCBF.....','....ACDBCDCE....',
   '...ACCBCCDAEF...','..ABDCBACBECFG..','..ACBCDCCEEAFG..',
   '..FECBCBDCEEFG..','...FECBEAEEFG...','....GFFEEFAG....',
   '......GGGG......','................','................'
  ]
 }
};
async function exportRefinedItems(){
 sprites.molten_redstone_bucket = {
  rows: sprites.venom_bucket.rows,
  palette: {...sprites.venom_bucket.palette,
   D:'#720B0B', E:'#AF1410', F:'#FF2414', G:'#DC1B10', H:'#FF7850'}
 };
 // Preserve the standard bucket outline/metal; recolor only its liquid pixels.
 sprites.latex_bucket = {
  rows: sprites.venom_bucket.rows,
  palette: {...sprites.venom_bucket.palette,
   D:'#ABA89E', E:'#D6D2C5', F:'#F5F1E5', G:'#E5E1D4', H:'#FFFFFF'}
 };
 for(const [name,sprite] of Object.entries(sprites)){
  const pixels=Buffer.alloc(16*16*4);
  if(sprite.rows.length!==16)throw Error(`${name}: expected 16 rows`);
  for(let y=0;y<16;y++){
   if(sprite.rows[y].length!==16)throw Error(`${name}: row ${y} must contain 16 pixels`);
   for(let x=0;x<16;x++){
    const token=sprite.rows[y][x];if(token==='.')continue;
    const hex=sprite.palette[token];if(!hex)throw Error(`${name}: unknown pixel ${token}`);
    const offset=(y*16+x)*4;
    pixels[offset]=parseInt(hex.slice(1,3),16);pixels[offset+1]=parseInt(hex.slice(3,5),16);
    pixels[offset+2]=parseInt(hex.slice(5,7),16);pixels[offset+3]=255;
   }
  }
  await sharp(pixels,{raw:{width:16,height:16,channels:4}}).png().toFile(`src/main/resources/assets/crimeadditions/textures/item/${name}.png`);
 }
}
module.exports=exportRefinedItems;
if(require.main===module)exportRefinedItems().catch(error=>{console.error(error);process.exitCode=1;});
