"""Makes the letter pictures the native game draws text with: signed distance fields, which stay sharp at any size.
   pip install pillow scipy numpy fonttools && python3 tools/bake-fonts.py
"""
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt as edt
from fontTools.ttLib import TTFont
import numpy as np, struct, os, unicodedata
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'native'); EM, UP, PAD, W = 56, 4, 6, 1024
CH = [chr(c) for c in list(range(33, 127)) + [0xab, 0xb7, 0xbb, 0xd7, 0x60c, 0x61b, 0x61f, 0x640] + list(range(0x64b, 0x653)) + list(range(0xfe80, 0xfefd))]
for name in ('lalezar', 'cairo-bold'):
    f = ImageFont.truetype(f'{D}/fonts/{name}.ttf', EM * UP, layout_engine=ImageFont.Layout.BASIC); out = np.zeros((W, W), np.uint8); x = y = row = 0; rec = [(32, 0, 0, 0, 0, 0, 0, f.getlength(' ') / UP / EM)]
    cap = -f.getbbox('ا', anchor='ls')[1]
    has = TTFont(f'{D}/fonts/{name}.ttf').getBestCmap()
    for code in CH:
        c = code if ord(code) in has else unicodedata.normalize('NFKC', code) # letters standing alone are often stored only under their plain name
        assert all(ord(k) in has for k in c) and len(c) == 1 or c in 'ًٌٍَُِّْ', hex(ord(code))
        l, t, r, b = f.getbbox(c, anchor='ls')
        if r <= l: rec.append((ord(code), 0, 0, 0, 0, 0, 0, f.getlength(c) / UP / EM)); continue
        P = PAD * UP; w, h = -(-(r - l + 2 * P) // UP), -(-(b - t + 2 * P) // UP); im = Image.new('L', (w * UP, h * UP)); ImageDraw.Draw(im).text((P - l, P - t), c, font=f, fill=255, anchor='ls'); a = np.asarray(im) > 127
        d = (edt(a) - edt(~a)) / UP; d = d.reshape(h, UP, w, UP).mean((1, 3)); g = np.clip(127.5 + d / PAD * 127.5, 0, 255).astype(np.uint8)
        if 0x64b <= ord(code) <= 0x652: h = min(h, int(np.nonzero((g > 127).any(1))[0][-1]) + 1 + PAD); g = g[:h] # the box of a mark (shadda) reaches down to the line of writing: only the mark itself, or it stands far above its letter
        if x + w > W: x, y, row = 0, y + row, 0
        assert y + h <= W, 'letters do not fit'; out[y:y + h, x:x + w] = g; rec.append((ord(code), x, y, w, h, (l - P) / UP / EM, (t - P) / UP / EM, f.getlength(c) / UP / EM)); x += w; row = max(row, h)
    H = 1 << (y + row - 1).bit_length()
    with open(f'{D}/assets/{name}.sdf', 'wb') as o:
        o.write(struct.pack('>iiiiff', W, H, len(rec), EM, PAD, cap / UP / EM))
        for q in rec: o.write(struct.pack('>iiiiifff', *q))
        o.write(out[:H].tobytes())
    print(name, len(rec), 'letters', W, H, os.path.getsize(f'{D}/assets/{name}.sdf'))
