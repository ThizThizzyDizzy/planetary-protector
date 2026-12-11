#!/usr/bin/env python3
"""Summarize independent, unrecorded runs and render a self-contained evidence chart."""
import csv,json,statistics,pathlib
ROOT=pathlib.Path(__file__).resolve().parents[1]/'artifacts/bake-benchmark'
names=['before','before-repeat','after-final','final-confirmed','direct']
def quantile(v,p):
    v=sorted(v);return v[int(p*(len(v)-1))]
data={};summary={}
for name in names:
    rows=[{k:float(v) for k,v in r.items()} for r in csv.DictReader(open(ROOT/name/'frames.csv'))]
    data[name]=rows
    last=[r for r in rows if 10<=r['seconds']<=16.5]
    first=next((r['seconds'] for r in rows if r['net_saved_percent']>=99),None)
    summary[name]={'first99_seconds':first,'final_net_draw_savings_percent':rows[-1]['net_saved_percent'],
        'frames_16s':len(rows),'last6s_median_ms':statistics.median(r['frame_ms'] for r in last),
        'last6s_p95_ms':quantile([r['frame_ms'] for r in last],.95),
        'max_bakes_per_frame':max(r['bakes'] for r in rows),'total_bakes':sum(r['bakes'] for r in rows),
        'final_second_median_savings':statistics.median(r['net_saved_percent'] for r in rows if r['seconds']>=15)}
(ROOT/'summary.json').write_text(json.dumps(summary,indent=2)+'\n')
print(json.dumps(summary,indent=2))
# Representative final build vs original. All raw samples preserved in CSV.
series=[('before','Original','var(--chart-2)'),('after-final','Revised','var(--chart-1)')]
def plot(key,label,max_y,ticks,aggregation=False):
    parts=[f'<h3>{label}</h3><svg viewBox="0 0 700 230" role="img" aria-label="{label}" style="width:100%;height:230px">']
    for y in ticks:
        yy=195-y/max_y*170
        parts.append(f'<path d="M50 {yy} H685" stroke="var(--border)"/><text x="42" y="{yy+4}" text-anchor="end">{y}</text>')
    for t in range(0,17,2):
        xx=50+t/16*635
        parts.append(f'<text x="{xx}" y="218" text-anchor="middle">{t}s</text>')
    for name,title,color in series:
        rows=data[name]
        if aggregation:
            points=[]
            for t in range(16):
                vs=[r[key] for r in rows if t<=r['seconds']<t+1 and r['frame']>1]
                if vs:points.append((t+.5,statistics.median(vs)))
        else:points=[(r['seconds'],r[key]) for r in rows]
        path=' '.join(('M' if i==0 else 'L')+f'{50+min(t,16)/16*635:.2f},{195-min(v,max_y)/max_y*170:.2f}' for i,(t,v) in enumerate(points))
        parts.append(f'<path d="{path}" fill="none" stroke="{color}" stroke-width="2.5"><title>{title}</title></path>')
    parts.append('</svg>');return ''.join(parts)
html='''<!doctype html><html><head><meta charset="utf-8"><style>
:root{font-family:var(--font-sans,system-ui);color:var(--foreground);font-size:14px}
body{margin:0} h3{margin:10px 0 2px;font-size:15px} p{line-height:1.5;margin:8px 0}
svg text{fill:var(--muted-foreground,var(--foreground));font-size:12px} .legend{display:flex;gap:22px}
</style></head><body><div class="legend"><span style="color:var(--chart-2)">━ Original</span><span style="color:var(--chart-1)">━ Revised</span></div>'''
html+=plot('net_saved_percent','Net composite draw savings (including bake draws)',100,[0,25,50,75,99])
html+=plot('frame_ms','Frame time: median in each elapsed second (ms, lower is faster)',450,[0,100,200,300,400],True)
html+='''<p>Seed 78123 · fresh 1200×800 Grid world · 1280×720 · real game ticks at 20 Hz · two skyscrapers triggered to collapse at 2, 5 and 8 seconds. Default 64 MiB cache, 500 ms quiet period, 60 Hz target and 20% allowance.</p><p>llvmpipe software OpenGL; these are local CPU/software-renderer results, not hardware-GPU FPS claims. Benchmark runs exclude video capture. 99% refers to draw submissions avoided, not runtime eliminated. Raw per-frame CSV and repeated-run summaries accompany this chart.</p></body></html>'''
(ROOT/'comparison.html').write_text(html)
