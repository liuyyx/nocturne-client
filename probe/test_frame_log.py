import json, os, tempfile, unittest
from score_frame_log import score

class FrameLogScoreTest(unittest.TestCase):
    def write(self,rows):
        f=tempfile.NamedTemporaryFile(mode='w',delete=False)
        for row in rows: f.write(json.dumps(row)+'\n')
        f.close();self.addCleanup(os.unlink,f.name);return f.name
    def rows(self):
        return [{"protocol":1,"world":1,"cameraFrame":i,"drawFrame":i,"viewport":[10000,1080],
                 "camera":[0,0,0,i,0],"partial":0,"targets":[
                     {"id":"v","label":"Left","visible":True,"measured":[10+i*8,20,30+i*8,60,20+i*8,4],"reference":[10+i*8,20,30+i*8,60,20+i*8,4]},
                     {"id":"h","label":"Hidden","visible":False,"measured":None,"reference":[10,20,30,60,20,4]}]}
                for i in range(650)]
    def test_accepts_correct_and_rejects_both_faults(self):
        path=self.write(self.rows())
        self.assertTrue(score(path)["pass"])
        self.assertFalse(score(path,"previous-camera")["pass"])
        self.assertFalse(score(path,"offset-8")["pass"])
    def test_worst_frame_and_sample_rate(self):
        rows = self.rows()
        for i, row in enumerate(rows):
            row["nanoTime"] = i * 10_000_000
        rows[312]["targets"][0]["measured"][4] += 4
        result = score(self.write(rows))
        self.assertEqual(312, result["worst_draw_frame"])
        self.assertEqual(100, result["logged_fps"])

    def test_rejects_offscreen_and_static_samples(self):
        rows=self.rows()
        for row in rows:
            row["camera"][3]=0
            for key in ("measured","reference"):
                row["targets"][0][key]=[20000,20,20030,60,20020,4]
        result=score(self.write(rows))
        self.assertEqual(0,result["visible_frames"])
        self.assertEqual(0,result["motion_visible_frames"])
        self.assertFalse(result["pass"])

    def test_rejects_occlusion_and_frame_mismatch(self):
        rows=self.rows();rows[0]["targets"][1]["measured"]=[1,2,3,4,2,1]
        self.assertFalse(score(self.write(rows))["pass"])
        rows=self.rows();rows[5]["cameraFrame"]=4
        self.assertFalse(score(self.write(rows))["pass"])

    def test_rejects_missing_visible_measurement(self):
        rows=self.rows();rows[100]["targets"][0]["measured"]=None
        self.assertFalse(score(self.write(rows))["pass"])

    def test_rejects_offset_and_shrunk_box(self):
        rows=self.rows();m=rows[100]["targets"][0]["measured"]
        rows[100]["targets"][0]["measured"]=[m[0]+8,m[1],m[2]+8,m[3],m[4],m[5]]
        self.assertFalse(score(self.write(rows))["pass"])
        rows=self.rows();m=rows[100]["targets"][0]["measured"]
        rows[100]["targets"][0]["measured"]=[m[0]+8,m[1],m[2]-8,m[3],m[4],m[5]]
        self.assertFalse(score(self.write(rows))["pass"])

    def test_rejects_label_position_and_size_deviation(self):
        rows=self.rows();m=rows[100]["targets"][0]["measured"]
        rows[100]["targets"][0]["measured"]=[m[0],m[1],m[2],m[3],m[4]+8,m[5]]
        self.assertFalse(score(self.write(rows))["pass"])
        rows=self.rows();m=rows[100]["targets"][0]["measured"]
        rows[100]["targets"][0]["measured"]=[m[0],m[1],m[2],m[3],m[4],m[5]+10]
        self.assertFalse(score(self.write(rows))["pass"])

    def test_normal_alignment_passes(self):
        self.assertTrue(score(self.write(self.rows()))["pass"])

if __name__=='__main__': unittest.main()
