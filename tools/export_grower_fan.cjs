/* Rotate only the existing side texture's blade pixels. Keep its grille and hub stationary. */
const sharp = require('sharp');
const size = 16, frames = 8;
async function exportFan() {
 const {data:side,info}=await sharp('src/main/resources/assets/crimeadditions/textures/block/grower_side.png').ensureAlpha().raw().toBuffer({resolveWithObject:true});
 if(info.width!==32||info.height!==32) throw Error('Expected the existing 32x32 machine side');
 const source=Buffer.alloc(size*size*4);
 for(let y=0;y<size;y++)for(let x=0;x<size;x++)source.set(side.subarray(((y+8)*32+x+8)*4,((y+8)*32+x+8)*4+4),(y*size+x)*4);
 // Masks follow the four existing swept blades; horizontal grille bars are not rotated.
 const rows=[
  '................','................','.....###........','....####........',
  '...####.........','....###....#....','.....##..#####..','.........#####..',
  '..####..........','..#####..##.....','..####...####...','...###...####...',
  '....#....####...','.........###....','................','................'
 ];
 const mask=(x,y)=>x>=0&&x<size&&y>=0&&y<size&&rows[y][x]==='#';
 const background=Buffer.from(source);
 for(let y=0;y<size;y++)for(let x=0;x<size;x++)if(mask(x,y)) {
  let left=x-1,right=x+1;
  while(left>=0&&mask(left,y))left--;
  while(right<size&&mask(right,y))right++;
  // Reconstruct the grille behind each blade from uncovered pixels in the same row.
  for(let channel=0;channel<3;channel++) {
   const a=source[(y*size+Math.max(1,left))*4+channel];
   const b=source[(y*size+Math.min(size-2,right))*4+channel];
   background[(y*size+x)*4+channel]=Math.round((a+b)/2);
  }
 }
 const pixels = Buffer.alloc(size * size * frames * 4);
 for (let frame=0;frame<frames;frame++) {
  const rotation=frame*Math.PI/4,cos=Math.cos(rotation),sin=Math.sin(rotation);
  for (let y=0;y<size;y++) for(let x=0;x<size;x++) {
   const px=x-7.5,py=y-7.5;
   const sx=Math.round(px*cos+py*sin+7.5),sy=Math.round(-px*sin+py*cos+7.5);
   const index=(y*size+x)*4;
   let image=background,offset=index;
   if(mask(sx,sy)){image=source;offset=(sy*size+sx)*4;}
   // Exact original idle frame, with the same center hub on every animation frame.
   if(frame===0||(x>=7&&x<=8&&y>=7&&y<=8)){image=source;offset=index;}
   pixels.set(image.subarray(offset,offset+4),((frame*size+y)*size+x)*4);
  }
 }
 const output='src/main/resources/assets/crimeadditions/textures/block/grower_fan.png';
 await sharp(pixels,{raw:{width:size,height:size*frames,channels:4}}).png().toFile(output);
 const strip=[];
 for(let frame=0;frame<frames;frame++) strip.push({input:await sharp(output).extract({left:0,top:frame*size,width:size,height:size}).png().toBuffer(),left:frame*size,top:0});
 await sharp({create:{width:size*frames,height:size,channels:4,background:'#182023'}}).composite(strip).png().toFile('art/grower-fan-frames.png');
 console.log('Exported eight 16x16 frames from the existing side fan, with a fixed grille and hub.');
}
module.exports=exportFan;
if(require.main===module)exportFan().catch(error=>{console.error(error);process.exitCode=1;});
