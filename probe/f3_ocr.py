#!/usr/bin/env python3
import cv2, io, json, sys, zipfile
import numpy as np
from PIL import Image

CHARS = "0123456789.-/ )"

def alphabet(jar):
    with zipfile.ZipFile(jar) as z:
        atlas = np.array(Image.open(io.BytesIO(z.read("assets/minecraft/textures/font/ascii.png"))).convert("L"))
    return {c: cv2.resize((atlas[ord(c)//16*8:ord(c)//16*8+7, ord(c)%16*8:ord(c)%16*8+5] > 127).astype(np.uint8),
                          (10,14), interpolation=cv2.INTER_NEAREST)
            for c in CHARS + "("}

def angles(image, font):
    # Debug text is unscaled in the native 1248x743 captures.
    line = (np.min(image[275:300,:1100], axis=2) > 210).astype(np.float32)
    match = cv2.matchTemplate(line, font["("].astype(np.float32), cv2.TM_CCORR_NORMED)
    ys, xs = np.where(match > .65)
    choices = [(x,y) for x,y in zip(xs,ys) if x > 200]
    if not choices: return None
    x,y = max(choices, key=lambda p: match[p[1],p[0]])
    text = ""
    for i in range(24):
        roi = line[y:y+14, x+12*(i+1):x+12*(i+1)+10]
        if roi.shape != (14,10): break
        scores = {}
        for c,t in font.items():
            if c == "(": continue
            score = (np.logical_and(t,roi).sum() - .4*np.logical_and(~t.astype(bool),roi).sum()) / max(1,t.sum())
            scores[c] = score
        c = max(scores, key=scores.get)
        if scores[c] < .20: break
        text += c
        if c == ")": break
    try:
        left,right = text.split("/")
        yaw = float(left.strip())
        pitch = float(right.rstrip(")").strip())
        return yaw,pitch,text
    except (ValueError,AttributeError):
        return None

if __name__ == "__main__":
    font = alphabet(sys.argv[1])
    for path in sys.argv[2:]:
        print(json.dumps({"file":path,"angles":angles(cv2.imread(path),font)}))
