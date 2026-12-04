from PIL import Image
import os

# 1. Original logo lo
src = Image.open('orig.png').convert('RGBA')
print(f"Orig: {src.size}")

# 2. Foreground banao - 432x432, logo beech me 66dp safe zone me
# Adaptive me logo ko 72dp ke beech me rakhna hota hai, isliye 66% size
for app in ['StudyFlowStore','StudyFlowAdmin']:
    # Background - pura black
    os.makedirs(f"{app}/app/src/main/res/mipmap-anydpi-v26", exist_ok=True)
    os.makedirs(f"{app}/app/src/main/res/drawable", exist_ok=True)
    os.makedirs(f"{app}/app/src/main/res/mipmap-xxxhdpi", exist_ok=True)

    # Background xml
    with open(f"{app}/app/src/main/res/drawable/ic_launcher_background.xml","w") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?><shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><solid android:color="#000000"/></shape>')

    # Foreground png - 432 size
    fg = Image.new('RGBA',(432,432),(0,0,0,0))
    # Logo ko 288x288 karo (432 ka 66%) - ye safe zone hai, katenga nahi
    logo = src.resize((288,288), Image.LANCZOS)
    fg.paste(logo, (72,72), logo if logo.mode=='RGBA' else None)
    # Saare density me foreground daalo
    for folder,size in [('mipmap-mdpi',108),('mipmap-hdpi',162),('mipmap-xhdpi',216),('mipmap-xxhdpi',324),('mipmap-xxxhdpi',432)]:
        fg_resized = fg.resize((size,size), Image.LANCZOS)
        fg_resized.save(f"{app}/app/src/main/res/{folder}/ic_launcher_foreground.png")
    print(f"Done {app} foreground")

    # Adaptive xml
    xml = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background"/>
    <foreground android:drawable="@mipmap/ic_launcher_foreground"/>
</adaptive-icon>'''
    with open(f"{app}/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml","w") as f:
        f.write(xml)
    with open(f"{app}/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml","w") as f:
        f.write(xml)
    print(f"Done {app} adaptive xml")

print("ADAPTIVE HO GAYA!")
