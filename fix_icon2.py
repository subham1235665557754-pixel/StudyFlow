from PIL import Image
import os

# Backup branch se original nikalo - yahi folder me
os.system("git show backup-before-icon-fix:StudyFlowStore/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png > orig.png")
src = Image.open('orig.png').convert('RGB')
w,h = src.size
print(f"Original: {w}x{h}")

def is_logo_row(y):
    cnt=0
    for x in range(0,w,10):
        r,g,b = src.getpixel((x,y))
        if r<240 or g<240 or b<240:
            cnt+=1
    return cnt > (w//10*0.15)

def is_logo_col(x):
    cnt=0
    for y in range(0,h,10):
        r,g,b = src.getpixel((x,y))
        if r<240 or g<240 or b<240:
            cnt+=1
    return cnt > (h//10*0.15)

top=0
while top<h and not is_logo_row(top):
    top+=4
bottom=h-1
while bottom>0 and not is_logo_row(bottom):
    bottom-=4
left=0
while left<w and not is_logo_col(left):
    left+=4
right=w-1
while right>0 and not is_logo_col(right):
    right-=4

print(f"White kaat diya: left={left} top={top} right={right} bottom={bottom}")
logo = src.crop((left, top, right+1, bottom+1))
print(f"Logo size ab: {logo.size}")
logo.save("logo_only.png")

sizes = {'mipmap-mdpi':48,'mipmap-hdpi':72,'mipmap-xhdpi':96,'mipmap-xxhdpi':144,'mipmap-xxxhdpi':192}
for app in ['StudyFlowStore','StudyFlowAdmin']:
    for folder,size in sizes.items():
        out = Image.new('RGB',(size,size),(0,0,0))
        lw,lh = logo.size
        scale = min(size*0.98/lw, size*0.98/lh)
        nw,nh = int(lw*scale), int(lh*scale)
        resized = logo.resize((nw,nh), Image.LANCZOS)
        out.paste(resized, ((size-nw)//2,(size-nh)//2))
        out.save(f"{app}/app/src/main/res/{folder}/ic_launcher.png")
        print(f"Done {app} {size}")

chk = Image.open('StudyFlowStore/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png')
print("Ab corner:", chk.getpixel((0,0)), chk.getpixel((191,0)), chk.getpixel((0,191)), chk.getpixel((191,191)))
print("Ab corner black hone chahiye")
