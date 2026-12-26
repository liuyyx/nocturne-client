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

    def test_visible_missing_measurement_fails(self):
        rows = list(frames())
        rows[10]['actual'] = None
        with self.assertRaisesRegex(ValueError, 'invalid geometry'):
            score(rows)
        rows = list(frames())
        rows[10]['actual'][2] = None
        with self.assertRaisesRegex(ValueError, 'invalid geometry'):
            score(rows)
        rows = list(frames())
        del rows[10]['actual']
        with self.assertRaises(KeyError):
            score(rows)

    def test_offset_and_shrink_over_threshold_fail(self):
        rows = list(frames())
        rows[10]['actual'] = [(x + 8, y) for x, y in rows[10]['actual']]
        with self.assertRaisesRegex(ValueError, 'visible geometry.*8.0'):
            score(rows)
        rows = list(frames())
        reference = [(100.0, 100.0), (100.0, 200.0), (200.0, 200.0),
                     (200.0, 100.0), (150.0, 90.0)]
        shrunk = [(110.0, 110.0), (110.0, 190.0), (190.0, 190.0),
                  (190.0, 110.0), (150.0, 90.0)]
        rows[10]['reference'] = reference
        rows[10]['actual'] = shrunk
        with self.assertRaisesRegex(ValueError, 'visible geometry'):
            score(rows)

    def test_normal_alignment_passes(self):
        result = score(list(frames()))
        self.assertEqual(result['visible']['p95'], 0)
        self.assertEqual(result['visible']['maximum'], 0)
        self.assertEqual(result['moving']['p95'], 0)
