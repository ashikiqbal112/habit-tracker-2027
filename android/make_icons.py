"""Draws the app icon (a calendar page with a tick) at every screen density."""
import os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
BRAND, GOLD, WHITE = (15, 74, 66, 255), (240, 182, 58, 255), (255, 255, 255, 255)
DENSITIES = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
S = 1080  # drawing size; 10 units = 1dp of the 108dp adaptive icon


def calendar():
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([290, 310, 790, 790], radius=70, fill=WHITE)
    d.rounded_rectangle([290, 310, 790, 450], radius=70, fill=GOLD)
    d.rectangle([290, 390, 790, 450], fill=GOLD)
    for x in (400, 680):
        d.rounded_rectangle([x - 26, 260, x + 26, 370], radius=26, fill=WHITE)
    points = [(400, 610), (500, 700), (680, 530)]
    d.line(points, fill=BRAND, width=62, joint='curve')
    for x, y in (points[0], points[-1]):
        d.ellipse([x - 31, y - 31, x + 31, y + 31], fill=BRAND)
    return img


def legacy():
    """Square icon for places that do not use adaptive icons."""
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(img).rounded_rectangle([180, 180, 900, 900], radius=150, fill=BRAND)
    img.alpha_composite(calendar())
    return img.crop((180, 180, 900, 900))


for name, scale in DENSITIES.items():
    folder = os.path.join(HERE, 'res', 'mipmap-' + name)
    os.makedirs(folder, exist_ok=True)
    legacy().resize((int(48 * scale),) * 2, Image.LANCZOS).save(os.path.join(folder, 'ic_launcher.png'))
    calendar().resize((int(108 * scale),) * 2, Image.LANCZOS).save(os.path.join(folder, 'ic_foreground.png'))
