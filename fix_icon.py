from PIL import Image
import os

src = Image.open('StudyFlowStore/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png').convert('RGB')
pixels = src.load()
w, h = src.size
min_x, min_y, max_x, max_y = w, h, 0, 0
for y in range(0, h, 4):
    for x in range(0, w, 4):
        r,g,b = pixels[x,y]
        if r < 240 or g < 240 or b < 240:
            if x < min_x: min_x = x
            if x > max_x: max_x = x
            if y < min_y: min_y = y
            if y > max_y: max_y = y

print(f"Logo mila: {min_x},{min_y} to {max_x},{max_y}")
logo = src.crop((min_x, min_y, max_x+1, max_y+1))

sizes = {
    'mipmap-mdpi': 48,
    'mipmap-hdpi': 72,
    'mipmap-xhdpi': 96,
    'mipmap-xxhdpi': 144,
    'mipmap-xxxhdpi': 192,
}

for app in ['StudyFlowStore', 'StudyFlowAdmin']:
    for folder, size in sizes.items():
        out = Image.new('RGB', (size, size), (0,0,0))
        logo_size = int(size * 0.96)
        resized = logo.resize((logo_size, logo_size), Image.LANCZOS)
        out.paste(resized, ((size-logo_size)//2, (size-logo_size)//2))
        path = f"{app}/app/src/main/res/{folder}/ic_launcher.png"
        out.save(path)
        print(f"Done: {path} -> {size}x{size}")
print("HO GAYA! Ab white khatam, full black icon hai.")
