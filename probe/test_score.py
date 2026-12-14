import unittest
from score import score


def frames():
    for i in range(600):
        points = [(i, 2), (i-1, 3), (i+1, 3), (i+1, 7), (i-1, 7)]
        yield dict(present=i, draw=i, camera=i, world=1, sample_world=1,
                   render_time=i, sample_time=i, height=1080, visible=True,
                   moving=i < 120, reference=points, actual=points.copy())


class ScoreTest(unittest.TestCase):
    def test_faults(self):
        for fault, message in [({'camera': 9}, 'frame mismatch'), ({'sample_world': 0}, 'stale sample'),
                               ({'sample_time': 9}, 'stale sample'), ({'visible': False}, 'hidden marker'),
                               ({'height': 0}, 'invalid viewport'), ({'moving': False}, 'insufficient moving')]:
            with self.subTest(fault=fault), self.assertRaisesRegex(ValueError, message):
                rows = list(frames())
                rows[10].update(fault)
                score(rows)
        rows = list(frames())
        rows[10]['actual'][4] = (17, 7)
        with self.assertRaisesRegex(ValueError, 'visible geometry.*8.0'):
            score(rows)
        rows[10]['actual'][4] = (9, 7)
        self.assertEqual(score(rows)['visible']['maximum'], 0)

    def test_motion_percentile(self):
        rows = list(frames())
        for row in rows[:7]:
            row['height'] = 720
            row['actual'][0] = (row['present'], 4)
        with self.assertRaisesRegex(ValueError, 'moving geometry'):
            score(rows)
        rows[6]['height'] = 1080
        self.assertEqual(score(rows)['moving']['p95'], 2)
        with self.assertRaisesRegex(ValueError, 'insufficient visible'):
            score(rows[:-1])
