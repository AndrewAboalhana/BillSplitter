"""Turns the item pictures (items.json / bills.json, SVG) into home_catalog.json: flat absolute paths the app draws itself.
Run: pip install svgelements && python3 tools/home-catalog/build.py
Pictures: own drawings + Microsoft Fluent Emoji (MIT). Created by Andrew Abo Alhana — AA"""
import json, re, os
from svgelements import SVG, Shape, Path, Color, Use
here = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(here, '../../shared/src/commonMain/composeResources/files/home_catalog.json')
SWEET = {'#F3AD61': '#E8743B', '#D3883E': '#B9502A'}  # sweet potato = the potato in orange (it used a CSS filter)

def num(v): return ('%.2f' % v).rstrip('0').rstrip('.') or '0'

def art(svg, sweet=False):
    if sweet:
        svg = re.sub(r'<g style="[^"]*">', '<g>', svg)
        for a, b in SWEET.items(): svg = re.sub(a, b, svg, flags=re.I)
    open('/tmp/_a.svg', 'w').write(f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 0 64 64" width="64" height="64">{svg}</svg>')
    out = []
    for e in SVG.parse('/tmp/_a.svg', reify=True, ppi=96).elements():
        if not isinstance(e, Shape) or isinstance(e, (SVG, Use)): continue
        if any(getattr(e, 'values', {}).get(k) for k in ()): continue
        p = abs(Path(e))
        if not len(p): continue
        d = re.sub(r'-?\d*\.?\d+(?:e-?\d+)?', lambda m: num(float(m[0])), p.d(relative=False, smooth=False)); d = re.sub(r'\s*([A-Za-z])\s*', r'\1', d).replace(', ', ',')
        o = float(e.values.get('opacity', 1) or 1)
        f = e.fill.hexrgb if e.fill is not None and e.fill.value is not None else ''
        # ponytail: a group's own opacity isn't inherited here; none of the pictures uses one
        s = e.stroke.hexrgb if e.stroke is not None and e.stroke.value is not None else ''
        if f or s:
            row = [d, f, round(o, 2)]
            if s: row += [s, round(float(e.stroke_width), 2), 1 if e.values.get('stroke-linecap') == 'round' else 0, [float(x) for x in re.split(r'[ ,]+', e.values['stroke-dasharray'])] if e.values.get('stroke-dasharray') else []]
            if e.values.get('fill-rule') == 'evenodd': row = row + [''] * (7 - len(row)) + [1]
            out.append(row)
    return out

def slug(e): return re.sub(r'[^a-z0-9]+', '-', e.lower().replace('&', 'and')).strip('-')

items = json.load(open(os.path.join(here, 'items.json'))); bills = json.load(open(os.path.join(here, 'bills.json')))
res = dict(items=[dict(k=slug(i['e']), ar=i['k'], en=i['e'], u=i['u'], s=i['s'], p=i['p'], a=i['a'], c=i['c'], g=art(i['g'], i['k'] == 'بطاطا')) for i in items],
           bills=[dict(k=b['id'], ar=b['ar'], en=b['en'], c=b['c'], g=art(b['g'])) for b in bills])
ks = [i['k'] for i in res['items']]; assert len(set(ks)) == len(ks), [k for k in ks if ks.count(k) > 1]
os.makedirs(os.path.dirname(OUT), exist_ok=True)
json.dump(res, open(OUT, 'w'), ensure_ascii=False, separators=(',', ':'))
# names only, for the AI that places unknown words (supabase/functions/shop-understand)
open(os.path.join(here, '../../supabase/functions/_shared/home_items.ts'), 'w').write('// Made by tools/home-catalog/build.py. Do not edit.\n// Created by Andrew Abo Alhana — AA\nexport const HOME_ITEMS: [string, string][] = ' + json.dumps([[i['k'], i['ar']] for i in res['items']], ensure_ascii=False, separators=(',', ':')) + ';\n')
print(len(items), 'items', len(bills), 'bills', os.path.getsize(OUT) // 1024, 'KB')
