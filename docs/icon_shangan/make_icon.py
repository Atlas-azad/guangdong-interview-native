from PIL import Image, ImageDraw, ImageFont, ImageFilter
import numpy as np, os

S = 1024
FONT = '/usr/share/fonts/opentype/noto/NotoSansCJK-Black.ttc'
HERE = os.path.dirname(os.path.abspath(__file__))

def font(size):
    return ImageFont.truetype(FONT, size, index=2)

def lerp_color(c1, c2, t):
    c1 = np.array(c1, dtype=np.float32); c2 = np.array(c2, dtype=np.float32)
    return c1 * (1 - t[..., None]) + c2 * t[..., None]

def make_background(size=S):
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    # 由左上到右下的深海蓝渐变
    t = (xx * 0.55 + yy * 0.85) / (size * 1.4)
    t = np.clip((t - 0.12) / 0.82, 0, 1)
    c_top = np.array([52, 122, 255], dtype=np.float32)
    c_mid = np.array([23, 78, 226], dtype=np.float32)
    c_bot = np.array([9, 30, 104], dtype=np.float32)
    arr = np.where(t[..., None] < 0.52,
                   lerp_color(c_top, c_mid, np.clip(t / 0.52, 0, 1)),
                   lerp_color(c_mid, c_bot, np.clip((t - 0.52) / 0.48, 0, 1)))
    # 中心偏上的冰蓝柔光
    cx, cy = size * 0.46, size * 0.42
    d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / (size * 0.72)
    glow = np.clip(1 - d, 0, 1) ** 2 * 0.36
    glow_col = np.array([105, 180, 255], dtype=np.float32)
    arr = arr * (1 - glow[..., None]) + glow_col[None, None, :] * glow[..., None]
    # 右上角轻微暖光，给蓝底一点通透感
    dx, dy = size * 0.90, size * 0.06
    dw = np.sqrt((xx - dx) ** 2 + (yy - dy) ** 2) / (size * 0.58)
    warm = np.clip(1 - dw, 0, 1) ** 2.4 * 0.16
    arr = arr * (1 - warm[..., None]) + np.array([255, 194, 120], dtype=np.float32)[None, None, :] * warm[..., None]
    # 底部轻微压暗，托住文字
    vign = np.clip((yy / size - 0.62) / 0.38, 0, 1) ** 1.6 * 0.16
    arr = arr * (1 - vign[..., None])
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), 'RGB')

def text_layer(size=S, scale=1.0):
    """渲染透明前景：白色的‘上岸’二字 + 一条短金线。坐标为 1024 基准缩放。"""
    ss = 2  # 2x 超采样，缩小后更锐利
    W = size * ss
    k = W / 1024.0 * scale
    layer = Image.new('RGBA', (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    f = font(int(round(286 * k)))
    chars = '上岸'
    gap = int(round(4 * k))
    boxes = [d.textbbox((0, 0), ch, font=f) for ch in chars]
    ws = [b[2] - b[0] for b in boxes]
    hs = [b[3] - b[1] for b in boxes]
    total_w = sum(ws) + gap
    x = (W - total_w) / 2
    cy = 500 * k  # 视觉中心略偏上，为下方金线留空间
    # 暖白到象牙白的轻微纵向渐变字面
    for ch, bb, w, h in zip(chars, boxes, ws, hs):
        y = cy - h / 2 - bb[1]
        d.text((x - bb[0], y), ch, font=f, fill=(255, 253, 246, 255))
        x += w + gap
    # 文字底部短金线（像一条稳稳的岸线，不添加任何其他文字或图案）
    lw = int(round(176 * k))
    lh = int(round(15 * k))
    ly = int(round(688 * k))
    d.rounded_rectangle([(W - lw) // 2, ly, (W + lw) // 2, ly + lh], radius=lh // 2, fill=(255, 200, 74, 255))
    if (W, W) != (size, size):
        layer = layer.resize((size, size), Image.LANCZOS)
    return layer

def add_shadow_and_highlight(base, fg):
    """在已合成好的背景上叠加柔和投影与高光。"""
    alpha = fg.split()[3]
    # 文字投影
    shadow = Image.new('RGBA', fg.size, (0, 0, 0, 0))
    shadow.putalpha(alpha.point(lambda v: int(v * 0.55)))
    shadow = shadow.filter(ImageFilter.GaussianBlur(fg.size[0] * 0.021))
    shadow_tinted = Image.new('RGBA', fg.size, (5, 20, 64, 0))
    shadow_tinted.putalpha(shadow.split()[3])
    base.alpha_composite(shadow_tinted, (0, int(fg.size[1] * 0.015)))
    # 轻微暖色环境光
    base.alpha_composite(fg)
    return base

def compose_square(size=1024, rounded=False):
    bg = make_background(1024).convert('RGBA')
    fg = text_layer(1024)
    out = add_shadow_and_highlight(bg, fg)
    if rounded:
        mask = Image.new('L', (1024, 1024), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, 1023, 1023], radius=228, fill=255)
        out.putalpha(mask)
    if size != 1024:
        out = out.resize((size, size), Image.LANCZOS)
    return out

def adaptive_foreground(size):
    # 透明前景：只保留文字与金线，内容在安全区中心
    return text_layer(size, scale=1.0)

if __name__ == '__main__':
    # 主图：满版方形（用于商店/展示），另存圆角版本作预览
    master = compose_square(1024).convert('RGB')
    master.save(os.path.join(HERE, '上岸_图标_母版_1024.png'))
    rounded = compose_square(1024, rounded=True)
    rounded.save(os.path.join(HERE, '上岸_图标_圆角预览_1024.png'))
    # 自适应图标两件套母版
    make_background(1024).save(os.path.join(HERE, 'ic_launcher_background_1024.png'))
    adaptive_foreground(1024).save(os.path.join(HERE, 'ic_launcher_foreground_1024.png'))
    print('masters saved')

def make_preview():
    # 展示板：大图标 + 常用尺寸 + 圆形/圆角桌面效果
    W, H = 1600, 1000
    sheet = Image.new('RGB', (W, H), (241, 244, 249))
    d = ImageDraw.Draw(sheet)
    # 顶部标题
    f_title = ImageFont.truetype(FONT, 44, index=2)
    f_sub = ImageFont.truetype('/usr/share/fonts/opentype/noto/NotoSansCJK-Medium.ttc', 24, index=2)
    f_small = ImageFont.truetype('/usr/share/fonts/opentype/noto/NotoSansCJK-Medium.ttc', 20, index=2)
    d.text((84, 58), '粤面通 · “上岸”字标图标', font=f_title, fill=(23, 32, 51))
    d.text((86, 122), '纯字标设计 / 蓝金配色 / 适配圆形与圆角方形桌面', font=f_sub, fill=(104, 115, 134))
    # 左侧主图 560 圆角 + 柔和投影
    icon = compose_square(560, rounded=True)
    sh = Image.new('RGBA', (620, 620), (0, 0, 0, 0))
    m = Image.new('L', (560, 560), 0); ImageDraw.Draw(m).rounded_rectangle([0,0,559,559], radius=126, fill=150)
    sh.paste((10, 30, 80, 255), (30, 40), m)
    sh = sh.filter(ImageFilter.GaussianBlur(26))
    sheet.paste(sh, (74, 178), sh)
    sheet.paste(icon, (104, 208), icon)
    # 左下图注
    d.text((104, 790), '主标 · 圆角方形（App 桌面效果）', font=f_small, fill=(71, 85, 105))
    # 右侧：圆形与圆角示意
    x0 = 720
    # 圆形图标 260
    bg_small = make_background(520).convert('RGBA')
    fg_small = text_layer(520)
    comp = add_shadow_and_highlight(bg_small, fg_small)
    mask = Image.new('L', (520, 520), 0); ImageDraw.Draw(mask).ellipse([0, 0, 519, 519], fill=255)
    circ = comp.copy(); circ.putalpha(mask); circ = circ.resize((260, 260), Image.LANCZOS)
    sheet.paste(circ, (x0, 210), circ)
    d.text((x0, 490), '圆形桌面', font=f_small, fill=(71, 85, 105))
    # 圆角方 260
    sq = compose_square(260, rounded=True)
    sheet.paste(sq, (x0 + 310, 210), sq)
    d.text((x0 + 310, 490), '圆角方形桌面', font=f_small, fill=(71, 85, 105))
    # 下方不同尺寸
    sizes = [128, 96, 72, 48]
    x = x0
    for s in sizes:
        ic = compose_square(s, rounded=True)
        sheet.paste(ic, (x, 610), ic)
        d.text((x, 610 + s + 12), f'{s}px', font=f_small, fill=(71, 85, 105))
        x += s + 50
    # 底部深色背景小尺寸对照
    d.rounded_rectangle([x0, 810, 1500, 930], radius=24, fill=(15, 23, 42))
    x = x0 + 34
    for s in [96, 72, 48]:
        ic = compose_square(s, rounded=True)
        sheet.paste(ic, (x, 822 + (96 - s)//2), ic)
        x += s + 48
    d.text((x + 10, 852), '深色壁纸下同样醒目', font=f_small, fill=(203, 213, 225))
    sheet.save(os.path.join(HERE, '上岸_图标_展示板.png'))

if __name__ == '__main__':
    make_preview()
