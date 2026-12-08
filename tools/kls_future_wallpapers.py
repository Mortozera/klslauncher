from PIL import Image, ImageDraw, ImageFilter
import math, os
import numpy as np
themes = [["cyber-blue","4CC9FF"],["black-gold-elite","E8BE65"],["carbon-racing-x","FF453A"],["cyberpunk-future","FF4FCE"],["white-titanium","426B99"],["jeep-tactical","B5D477"],["space-infinity","7BE8FF"],["solar-fusion","FF9F0A"],["matrix-hud","30D158"],["quantum-glass","B7A7FF"]]
os.makedirs("out", exist_ok=True)
W,H=3840,2160
y,x=np.ogrid[:H,:W]
for i,(name,color) in enumerate(themes):
    rgb=np.array(tuple(bytes.fromhex(color)),dtype=np.float32)
    for day in (False,True):
        glow=np.exp(-((x-W*(.18+.07*(i%5)))/(W*.48))**2-((y-H*.85)/(H*.65))**2)
        wave=(np.sin(x/W*math.pi*(3+i%4)+y/H*math.pi*2)+1)*.5
        base=np.array([185,192,202] if day else [5,9,16],dtype=np.float32)
        arr=np.clip(base[None,None,:]+glow[:,:,None]*rgb[None,None,:]*(.16 if day else .30)+wave[:,:,None]*8,0,255).astype(np.uint8)
        im=Image.fromarray(arr)
        layer=Image.new("RGB",(W,H)); draw=ImageDraw.Draw(layer)
        for j in range(9):
            yy=H*(.65+j*.045)
            pts=[(k,int(yy+H*.10*math.sin(k/W*math.pi*(1+i%3)+j*.19+i))) for k in range(0,W+1,24)]
            draw.line(pts,fill=tuple(int(v*.65) for v in rgb),width=3+j%3)
        from PIL import ImageChops
        im=ImageChops.add(im,layer.filter(ImageFilter.GaussianBlur(12)),scale=1.0)
        im=ImageChops.add(im,layer,scale=1.0)
        stem=f"out/kls-{name}-{'day' if day else 'night'}-hd"
        im.save(stem+".webp",quality=86)
        im.resize((320,180),Image.Resampling.LANCZOS).save(stem+"-thumb.webp",quality=85)
