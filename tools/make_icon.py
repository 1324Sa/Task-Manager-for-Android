import os
from PIL import Image, ImageDraw
S=576; im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
d.rounded_rectangle((0,0,S-1,S-1),130,fill=(22,27,34,255))
for i,y in enumerate((150,288,426)):
    d.rounded_rectangle((100,y-45,190,y+45),22,fill=(79,156,249))
    d.line([(120,y),(139,y+19),(171,y-19)],fill=(6,16,31),width=16,joint='curve')
    d.rounded_rectangle((230,y-18,[476,430,460][i],y+18),18,fill=(230,234,240))
im.resize((192,192),Image.LANCZOS).save(os.path.join(os.path.dirname(__file__),'..','app/res/drawable-xxhdpi/icon.png'))
