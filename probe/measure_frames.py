#!/usr/bin/env python3
"""Measure native Minecraft frames against the vanilla pixels under translucent markers."""
import cv2, glob, json, os, sys
import numpy as np

folder = sys.argv[1]
paths = sorted(glob.glob(os.path.join(folder, "*.png")))
rows = []
for index, path in enumerate(paths):
    image = cv2.imread(path)
    if image is None:
        rows.append({"frame": index, "file": os.path.basename(path), "valid": False, "error": "decode"})
        continue
    b,g,r = cv2.split(image)
    cyan = ((g>160)&(b>160)&(r<100)&(g.astype(int)-r>70)&(b.astype(int)-r>60)).astype(np.uint8)
    reference = ((np.min(image,axis=2)>245)&((np.max(image,axis=2)-np.min(image,axis=2))<8)).astype(np.uint8)
    n,groups,stats,centers = cv2.connectedComponentsWithStats(cv2.dilate(cyan,np.ones((3,3),np.uint8)))
    reference[max(0,image.shape[0]//2-12):image.shape[0]//2+12,
              max(0,image.shape[1]//2-12):image.shape[1]//2+12] = 0
    targets = []
    rejected = []
    for group in range(1,n):
        x,y,w,h,area = stats[group]
        if y < 300 or not 8 <= h <= 30 or not 6 <= w <= 100 or area < 12: continue
        pixels = cyan[y:y+h,x:x+w] & (groups[y:y+h,x:x+w] == group)
        ys,xs = np.where(pixels)
        if not len(xs): continue
        left,right = x+xs.min(),x+xs.max()
        top,bottom = y+ys.min(),y+ys.max()
        width = right-left+1
        if width < 20: continue  # Debug text occludes the label; no invented measurement.
        if width > 55:
            rejected.append({"reason":"hidden_or_unknown_wide_label","bounds":[int(left),int(top),int(right),int(bottom)]})
            continue
        label_x = (left+right)/2
        x0,x1 = max(0,int(label_x-90)),min(image.shape[1],int(label_x+91))
        y0,y1 = top+18,min(image.shape[0],top+220)
        yy,xx = np.where(reference[y0:y1,x0:x1])
        if len(xx) < 20:
            rejected.append({"reason":"no_vanilla_box","bounds":[int(left),int(top),int(right),int(bottom)]})
            continue
        rx,ry = int(xx.min()+x0),int(yy.min()+y0)
        rw,rh = int(xx.max()-xx.min()+1),int(yy.max()-yy.min()+1)
        area = len(xx)
        targets.append({
            "label_width":int(width),
            "label_layout_offset":int(ry-top),
            "label_dx":float(rx+(rw-1)/2-label_x),
            "reference_pixels":int(area),
            "vanilla_bounds":[int(rx),int(ry),int(rw),int(rh)],
        })
    rows.append({"frame":index,"file":os.path.basename(path),"valid":not rejected,
                 "targets":targets,"rejected":rejected})

measurable = [t for row in rows for t in row["targets"]]
# Static raster/font bearings are calibrated once; movement is measured as a deviation.
gap0 = float(np.median([t["label_layout_offset"] for t in measurable])) if measurable else 28
bearings = {width:float(np.median([t["label_dx"] for t in measurable if t["label_width"] == width]))
            for width in set(t["label_width"] for t in measurable)}
for row in rows:
    kept = []
    for t in row["targets"]:
        x0 = bearings[t["label_width"]]
        if abs(t["label_dx"]-x0) > 4:
            row["rejected"].append({"reason":"inconsistent_vanilla_reference","target":t})
            row["valid"] = False
            continue
        t["label_gap_error"] = t["label_layout_offset"]-gap0
        t["label_x_error"] = int(round(t["label_dx"]-x0))
        t["box_error"] = (t["label_gap_error"]**2+t["label_x_error"]**2)**.5
        kept.append(t)
    row["targets"] = kept
with open(os.path.join(folder,"measurements.jsonl"),"w") as f:
    for row in rows: f.write(json.dumps(row)+"\n")
def p95(key, selected=rows):
    values=[abs(t[key]) for row in selected for t in row["targets"]]
    return float(np.percentile(values,95)) if values else None
scale = 1080/image.shape[0]
def scaled(value): return None if value is None else value*scale
motion = [row for row in rows if row["frame"] >= 3]
def maximum(key):
    values=[abs(t[key]) for row in rows for t in row["targets"]]
    return max(values)*scale if values else None
summary={"frames":len(rows),"valid_frames":sum(r["valid"] for r in rows),
         "valid_visible_frames":sum(r["valid"] and bool(r["targets"]) for r in rows),
         "motion_visible_frames":sum(r["valid"] and bool(r["targets"]) for r in motion),
         "viewport_height":image.shape[0],"normalization_scale":scale,
         "label_x_p95_1080":scaled(p95("label_x_error")),"label_gap_p95_1080":scaled(p95("label_gap_error")),
         "box_p95_1080":scaled(p95("box_error")),"box_max_1080":maximum("box_error"),
         "motion_box_p95_1080":scaled(p95("box_error",motion)),
         "measured_targets":len(measurable),"rejected":sum(len(r["rejected"]) for r in rows),
         "label_layout_baseline":gap0,"label_x_bearings":bearings,
         "label_x_p95":p95("label_x_error"),"label_gap_p95":p95("label_gap_error"),"box_p95":p95("box_error"),
         "speed":{"degrees_per_pixel":.15,"pixels_per_sweep":400,"sweeps":30,"seconds":5,"degrees_per_second":360},
         "failures":[r for r in rows if not r["valid"]][:30]}
with open(os.path.join(folder,"summary.json"),"w") as f: json.dump(summary,f,indent=2)
print(json.dumps(summary,indent=2))
