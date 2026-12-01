import sys, os
from PIL import Image, ImageDraw, ImageFont
src, O = sys.argv[1], sys.argv[2]
os.makedirs(O, exist_ok=True)
f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 22)
im = Image.open(f'{src}/06_3d_powered.png').convert('RGB')
d = ImageDraw.Draw(im)
marks = [(1, 330, 440), (2, 760, 18), (3, 850, 420), (4, 700, 70), (5, 1330, 250), (6, 660, 148),
         (7, 950, 873), (8, 362, 898), (9, 475, 904), (10, 368, 20)]
for n, x, y in marks:
    r = 17
    d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 193, 7), outline=(0, 0, 0), width=3)
    tw = d.textlength(str(n), font=f)
    d.text((x - tw / 2, y - 13), str(n), fill=(0, 0, 0), font=f)
im.save(O + '/overview_annotated.png')
Image.open(f'{src}/01_startup.png').crop((0, 0, 372, 560)).save(O + '/panel_rocket_motor.png')
Image.open(f'{src}/02_actuators_hybrid.png').crop((0, 92, 372, 664)).save(O + '/panel_actuators.png')
Image.open(f'{src}/03_env_tuner.png').crop((0, 120, 372, 822)).save(O + '/panel_env_tuner.png')
Image.open(f'{src}/02_actuators_hybrid.png').crop((0, 724, 372, 832)).save(O + '/buttons_zoom.png')
Image.open(f'{src}/01_startup.png').crop((0, 0, 372, 40)).save(O + '/language_zoom.png')
for n in ['05_gains', '06_3d_powered', '07_3d_instability', '08_telemetry', '09_report', '10_3d_hybrid', '11_telemetry_hybrid']:
    Image.open(f'{src}/{n}.png').crop((378, 0, 1500, 920)).save(f'{O}/{n}.png')
Image.open(f'{src}/07_3d_instability.png').crop((378, 20, 880, 125)).save(O + '/hud_zoom.png')
Image.open(f'{src}/07_3d_instability.png').crop((378, 856, 1500, 916)).save(O + '/playback_zoom.png')
print('images ->', O)
