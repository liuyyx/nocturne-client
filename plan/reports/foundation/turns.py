"""Check actual round-trip yaw instead of inferring it from synthetic input."""
import json
import sys
from pathlib import Path


def turns(path):
    previous = None
    angle = 0
    start = None
    with path.open() as stream:
        for line in stream:
            row = json.loads(line)
            now = row['nanoTime']
            if start is None:
                start = now
            if now - start < 15_000_000_000:
                continue
            if previous is not None:
                delta = (row['camera'][3] - previous['camera'][3] + 180) % 360 - 180
                if delta * angle < 0 or previous.get('cameraView') != row.get('cameraView'):
                    yield previous['drawFrame'], angle
                    angle = 0
                if previous.get('cameraView') == row.get('cameraView'):
                    angle += delta
            previous = row


def check(path):
    samples = [(frame, round(angle, 3)) for frame, angle in turns(path)
               if 80 <= abs(angle) <= 100]
    left = sum(angle < 0 for _, angle in samples)
    right = len(samples) - left
    return {'round': path.parent.name, 'left': left, 'right': right,
            'pass': min(left, right) >= 10, 'frame_degrees': samples}


if __name__ == '__main__':
    results = [check(Path(arg)) for arg in sys.argv[1:]]
    print(json.dumps(results, indent=2))
    sys.exit(0 if results and all(row['pass'] for row in results) else 1)
