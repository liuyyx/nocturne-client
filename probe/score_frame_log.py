#!/usr/bin/env python3
import argparse, json, math, sys

CORNERS=((0,1),(2,1),(2,3),(0,3),(4,5))
def error(a,b):
    if a is None or b is None: return None
    return max(math.hypot(a[x]-b[x],a[y]-b[y]) for x,y in CORNERS)

def score(path,fault=None):
    rows=[]; previous={}; last_camera=None; last_time=None; speeds=[]; motion=0; visible_frames=0; occluded=0; mismatch=0; bad_world=0; missing_measurements=0
    id_world={}
    first_time = worst_frame = None
    worst_error = -1
    with open(path) as f:
        for line in f:
            if not line.strip(): continue
            try: r=json.loads(line)
            except json.JSONDecodeError:
                if not line.endswith('\n'): break
                raise
            scale=1080/r["viewport"][1]
            mismatch += r["cameraFrame"] != r["drawFrame"]
            cam=r["camera"]
            if last_camera is not None and last_time is not None and "nanoTime" in r:
                dt=(r["nanoTime"]-last_time)/1e9
                if dt>0:
                    dyaw=(cam[3]-last_camera[3]+180)%360-180
                    speeds.append(math.hypot(dyaw,cam[4]-last_camera[4])/dt)
            last_time=r.get("nanoTime")
            if first_time is None:
                first_time = last_time
            moved=last_camera is not None and cam!=last_camera
            if moved: motion+=1
            last_camera=cam
            any_visible=False; maximum=0
            for t in r["targets"]:
                key=(r["world"],t["id"])
                if t["id"] in id_world and id_world[t["id"]]!=r["world"]: bad_world+=1
                id_world[t["id"]]=r["world"]
                if not t["visible"]:
                    occluded += t["measured"] is not None
                    continue
                measured=t["measured"]; truth=t["reference"]
                if measured is None:
                    missing_measurements += 1
                    continue
                if fault=="previous-camera": measured=previous.get(key,measured)
                elif fault=="offset-8" and measured is not None:
                    measured=measured.copy();measured[0]+=8;measured[2]+=8;measured[4]+=8
                e=error(measured,truth)
                if e is None: continue
                previous[key]=t["reference"]
                on_screen=(measured[2]>=0 and measured[0]<=r["viewport"][0]
                           and measured[3]>=0 and measured[1]<=r["viewport"][1])
                if on_screen:
                    any_visible=True
                    maximum=max(maximum,e*scale)
            if any_visible and maximum > worst_error:
                worst_error = maximum
                worst_frame = r["drawFrame"]
            visible_frames+=any_visible
            rows.append((any_visible,maximum,moved))
    values=[e for visible,e,moved in rows if visible]
    moving=[e for visible,e,moved in rows if visible and moved]
    p95=lambda a: sorted(a)[min(len(a)-1,int(math.ceil(.95*len(a)))-1)] if a else None
    result={            "frames":len(rows),"visible_frames":visible_frames,"motion_frames":motion,
            "motion_visible_frames":len(moving),
            "camera_frame_mismatch":mismatch,"cross_world_id_errors":bad_world,"occluded_false_positives":occluded,
            "missing_measurements":missing_measurements,
            "p95_1080":p95(values),"max_1080":max(values) if values else None,
            "motion_p95_1080":p95(moving),
            "angular_speed_p95":p95(speeds),"angular_speed_max":max(speeds) if speeds else None,"fault":fault}
    result["worst_draw_frame"] = worst_frame
    if first_time is not None and last_time is not None and last_time > first_time:
        result["logged_fps"] = (len(rows) - 1) * 1e9 / (last_time - first_time)
    result["pass"]=(visible_frames>=600 and len(moving)>=120 and not mismatch and not bad_world and not occluded
                    and missing_measurements==0
                    and p95(values) is not None and p95(values)<=2 and max(values)<=5 and p95(moving)<=2
                    and (not speeds or max(speeds)>=300))
    return result

if __name__=="__main__":
    p=argparse.ArgumentParser();p.add_argument("log");p.add_argument("--fault",choices=["previous-camera","offset-8"])
    a=p.parse_args();result=score(a.log,a.fault);print(json.dumps(result,indent=2))
    expected_fault=a.fault is not None
    sys.exit(0 if (not result["pass"] if expected_fault else result["pass"]) else 1)
