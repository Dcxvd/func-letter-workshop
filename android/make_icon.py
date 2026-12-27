#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
程序化生成全部安卓图标资源（深蓝底 + 青色正弦曲线 + 琥珀描点）：
  res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png          圆角方形（传统图标，48dp）
  res/mipmap-*/ic_launcher_round.png                                    圆形（传统图标，48dp）
  res/mipmap-*/ic_launcher_foreground.png                               自适应图标前景（108dp 透明画布 + 发光曲线）
  res/drawable-nodpi/splash_logo.png                                    启动画面 Logo（288px 圆角方形）
  ../icon.png                                                           README 用的 512px 图标预览
依赖：Pillow（pip install pillow）
用法：python3 make_icon.py
"""
import math
import os
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, 'res')
PREVIEW = os.path.join(HERE, '..', 'icon.png')


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))


def draw_wave_layer(size, box, amp, cycles, phase, lw_scale, dot=True, axes=False, grid=False):
    """在透明图层上绘制发光正弦波；box=(x0,x1) 为归一化横向范围"""
    S = size
    layer = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    x0, x1 = box[0] * S, box[1] * S
    cy = 0.50 * S + 0.03 * S
    a = amp * S
    N = 240

    def wave_pts():
        pts = []
        for i in range(N + 1):
            t = i / N
            x = x0 + (x1 - x0) * t
            y = cy - a * math.sin(2 * math.pi * cycles * t + phase)
            pts.append((x, y))
        return pts

    if grid:
        g = Image.new('RGBA', (S, S), (0, 0, 0, 0))
        gd = ImageDraw.Draw(g)
        n = 6
        for i in range(1, n):
            p = S * i / n
            gd.line([(p, 0), (p, S)], fill=(148, 163, 184, 26), width=max(1, int(S * 0.006)))
            gd.line([(0, p), (S, p)], fill=(148, 163, 184, 26), width=max(1, int(S * 0.006)))
        layer = Image.alpha_composite(layer, g)
        d = ImageDraw.Draw(layer)
    if axes:
        ax = Image.new('RGBA', (S, S), (0, 0, 0, 0))
        ad = ImageDraw.Draw(ax)
        w = max(1, int(S * 0.011))
        ad.line([(0, cy), (S, cy)], fill=(203, 213, 225, 105), width=w)
        ad.line([(S * 0.5, 0), (S * 0.5, S)], fill=(203, 213, 225, 105), width=w)
        layer = Image.alpha_composite(layer, ax)
        d = ImageDraw.Draw(layer)

    pts = wave_pts()
    # 1) 外发光（两层高斯模糊）
    glow = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gw = max(2, int(S * lw_scale * 1.25))
    gd.line(pts, fill=(56, 189, 248, 190), width=gw, joint='curve')
    glow = glow.filter(ImageFilter.GaussianBlur(radius=S * 0.035))
    layer = Image.alpha_composite(layer, glow)
    glow2 = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    gd2 = ImageDraw.Draw(glow2)
    gd2.line(pts, fill=(56, 189, 248, 150), width=gw, joint='curve')
    glow2 = glow2.filter(ImageFilter.GaussianBlur(radius=S * 0.014))
    layer = Image.alpha_composite(layer, glow2)
    d = ImageDraw.Draw(layer)
    # 2) 亮芯
    cw = max(2, int(S * lw_scale))
    d.line(pts, fill=(56, 189, 248, 255), width=cw, joint='curve')
    for p in (pts[0], pts[-1]):
        r = cw * 0.5
        d.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=(56, 189, 248, 255))
    # 3) 高光芯
    hw = max(1, int(cw * 0.42))
    offs = [(x, y - cw * 0.18) for (x, y) in pts]
    d.line(offs, fill=(186, 230, 253, 235), width=hw, joint='curve')
    # 4) 琥珀色描点（第一个波峰）
    if dot:
        t_peak = (math.pi / 2 - phase) / (2 * math.pi * cycles)
        t_peak = t_peak % 1.0
        px = x0 + (x1 - x0) * t_peak
        py = cy - a
        dr = S * lw_scale * 0.78
        dg = Image.new('RGBA', (S, S), (0, 0, 0, 0))
        dd = ImageDraw.Draw(dg)
        dd.ellipse([px - dr * 1.5, py - dr * 1.5, px + dr * 1.5, py + dr * 1.5], fill=(251, 191, 36, 170))
        dg = dg.filter(ImageFilter.GaussianBlur(radius=S * 0.018))
        layer = Image.alpha_composite(layer, dg)
        d = ImageDraw.Draw(layer)
        d.ellipse([px - dr, py - dr, px + dr, py + dr], fill=(251, 191, 36, 255))
        d.ellipse([px - dr * 0.62, py - dr * 0.72, px - dr * 0.10, py - dr * 0.20], fill=(255, 247, 205, 235))
    return layer


def background(size, radius_frac):
    S = size
    bg = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(bg)
    top = (18, 30, 62)
    bot = (8, 14, 30)
    for y in range(S):
        d.line([(0, y), (S, y)], fill=lerp(top, bot, y / (S - 1)) + (255,))
    # 青色柔光
    glow = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([S * 0.12, S * 0.30, S * 0.88, S * 1.06], fill=(56, 189, 248, 46))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=S * 0.10))
    bg = Image.alpha_composite(bg, glow)
    # 圆角蒙版
    mask = Image.new('L', (S, S), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle([0, 0, S - 1, S - 1], radius=int(S * radius_frac), fill=255)
    bg.putalpha(mask)
    return bg


def circle_mask(img):
    S = img.size[0]
    m = Image.new('L', (S, S), 0)
    ImageDraw.Draw(m).ellipse([0, 0, S - 1, S - 1], fill=255)
    out = img.copy()
    out.putalpha(m)
    return out


def make_legacy(S):
    SS = 1024
    bg = background(SS, 0.225)
    wave = draw_wave_layer(SS, (0.13, 0.87), amp=0.155, cycles=1.0, phase=0.0,
                           lw_scale=0.052, dot=True, axes=True, grid=True)
    img = Image.alpha_composite(bg, wave)
    return img.resize((S, S), Image.LANCZOS)


def make_fg(S):
    SS = 1024
    wave = draw_wave_layer(SS, (0.275, 0.725), amp=0.095, cycles=1.0, phase=0.0,
                           lw_scale=0.046, dot=True, axes=False, grid=False)
    return wave.resize((S, S), Image.LANCZOS)


def main():
    dens = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
    for name, k in dens.items():
        folder = os.path.join(RES, 'mipmap-' + name)
        os.makedirs(folder, exist_ok=True)
        legacy = make_legacy(int(48 * k))
        legacy.save(os.path.join(folder, 'ic_launcher.png'))
        circle_mask(legacy).save(os.path.join(folder, 'ic_launcher_round.png'))
        make_fg(int(108 * k)).save(os.path.join(folder, 'ic_launcher_foreground.png'))
    splash = os.path.join(RES, 'drawable-nodpi')
    os.makedirs(splash, exist_ok=True)
    make_legacy(288).save(os.path.join(splash, 'splash_logo.png'))
    if os.path.isdir(os.path.dirname(PREVIEW)):
        make_legacy(512).save(PREVIEW)
    print('icons ok')


if __name__ == '__main__':
    main()