"""Review enlargements only. Never an input to texture generation."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
NAMES=['sulfuride_dust','money_ink_bucket','wet_bill','dry_unpressed_bill',
       'counterfeit_money_press','pressed_bill','counterfeit_money','certus_quartz_ore']

def preview():
    canvas=Image.new('RGB',(800,400),'#30353C')
    draw=ImageDraw.Draw(canvas)
    for i,name in enumerate(NAMES):
        kind='block' if name=='certus_quartz_ore' else 'item'
        image=Image.open(ROOT/f'src/main/resources/assets/crimeadditions/textures/{kind}/{name}.png').convert('RGBA')
        assert image.size in [(16,16),(32,32)]
        assert set(image.getchannel('A').tobytes()).issubset({0,255})
        image=image.resize((128,128),Image.Resampling.NEAREST)
        x,y=(i%4)*200,(i//4)*200
        canvas.paste(image,(x+36,y+16),image)
        draw.text((x+6,y+157),name,fill='white')
    dest=ROOT/'art/permanent-content/native-texture-review.png'
    dest.parent.mkdir(parents=True,exist_ok=True)
    canvas.save(dest)
    stages=['wet_bill','dry_unpressed_bill','pressed_bill','counterfeit_money']
    strip=Image.new('RGB',(2048,600),'#30353C')
    native=Image.new('RGB',(256,80),'#30353C')
    draw=ImageDraw.Draw(strip)
    small=ImageDraw.Draw(native)
    labels=['Wet / blank','Dry / blank','Pressed / printed','Finished / green']
    masks=[]
    for i,(name,label) in enumerate(zip(stages,labels)):
        sprite=Image.open(ROOT/f'src/main/resources/assets/crimeadditions/textures/item/{name}.png').convert('RGBA')
        assert sprite.size==(32,32)
        box=sprite.getbbox()
        assert box == (2, 6, 30, 30)
        masks.append(sprite.getchannel('A').tobytes())
        large=sprite.resize((512,512),Image.Resampling.NEAREST)
        large.save(dest.with_name(name+'-512-preview.png'))
        strip.paste(large,(i*512,0),large)
        draw.text((i*512+20,520),label,fill='white')
        strip.paste(sprite,(i*512+240,548),sprite)
        native.paste(sprite,(i*64+16,8),sprite)
        small.text((i*64+4,48),['Wet','Dry','Pressed','Finished'][i],fill='white')
    assert all(mask==masks[0] for mask in masks), 'Bill silhouettes must match'
    draw.text((20,585),'Native 32x32 below; 16x nearest-neighbor review enlargements above.',fill='#B9C2CC')
    strip.save(dest.with_name('banknote-stage-progression.png'))
    native.save(dest.with_name('banknote-native-review.png'))

if __name__=='__main__': preview()
