"""Score one target per presentation frame. Points: head, TL, TR, BR, BL in physical pixels."""
import json
import math
import sys


def score(rows):
    visible, moving = [], []
    last = -1
    for row in rows:
        frame = row['present']
        if frame <= last or frame != row['camera'] or frame != row['draw']:
            raise ValueError(f'frame mismatch at {frame}')
        last = frame
        if row['world'] != row['sample_world'] or row['render_time'] != row['sample_time']:
            raise ValueError(f'stale sample at {frame}')
        if type(row['visible']) is not bool or type(row['moving']) is not bool:
            raise ValueError(f'invalid flags at {frame}')
        if not row['visible']:
            if row['actual'] is not None:
                raise ValueError(f'hidden marker at {frame}')
            continue
        h = row['height']
        if h <= 0 or not math.isfinite(h):
            raise ValueError(f'invalid viewport at {frame}')
        for points in (row['reference'], row['actual']):
            if not points or len(points) != 5 or any(
                    not isinstance(p, (tuple, list)) or len(p) != 2
                    or not all(isinstance(v, (int, float)) and math.isfinite(v) for v in p)
                    for p in points):
                raise ValueError(f'invalid geometry at {frame}')
        error = max(map(math.dist, row['reference'], row['actual'])) * 1080 / h
        visible.append((error, frame))
        if row['moving']:
            moving.append((error, frame))
    result = {}
    for group, samples, minimum in [('visible', visible, 600), ('moving', moving, 120)]:
        if len(samples) < minimum:
            raise ValueError(f'insufficient {group} frames: {len(samples)}')
        samples.sort()
        p95 = samples[math.ceil(len(samples)*0.95)-1][0]
        maximum, worst = samples[-1]
        result[group] = dict(count=len(samples), p95=p95, maximum=maximum, worst_frame=worst)
        if p95 > 2 or maximum > 5:
            raise ValueError(f'{group} geometry: {result[group]}')
    return result


if __name__ == '__main__':
    with open(sys.argv[1], encoding='utf8') as stream:
        print(json.dumps(score(map(json.loads, stream))))
