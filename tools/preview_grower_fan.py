"""Preview the native frame sheet on the existing side texture; never edits production art."""
from PIL import Image

root = "src/main/resources/assets/crimeadditions/textures/block/"
side = Image.open(root + "grower_side.png").convert("RGBA")
sheet = Image.open(root + "grower_fan.png").convert("RGBA")
frames = []
for frame in range(8):
    image = side.copy()
    image.paste(sheet.crop((0, frame * 16, 16, (frame + 1) * 16)), (8, 8))
    frames.append(image.resize((256, 256), Image.Resampling.NEAREST))
frames[0].save("docs/validation/grower-fan-animation.gif", save_all=True,
               append_images=frames[1:], duration=100, loop=0, disposal=2, optimize=False)
