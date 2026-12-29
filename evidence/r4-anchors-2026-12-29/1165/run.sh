#!/bin/bash
for i in $(seq 1 80); do
  d=$(ls -dt /tmp/niri-cua-* 2>/dev/null | head -1)
  [ -n "$d" ] && [ -f "$d/Xauthority" ] && break
  sleep 0.1
done
cd /tmp/r4-1165/work || exit 1
exec env -u WAYLAND_DISPLAY -u NOCTURNE_FRAMES -u NOCTURNE_FIXTURE DISPLAY=:3 XAUTHORITY="$d/Xauthority" NOCTURNE_STATE=/tmp/r4-1165/state /usr/lib/jvm/java-8-openjdk/bin/java -Xmx2G -cp "$(< /home/liuyyx/.cache/nocturne-fabric-p00/1.16.5/classpath)" net.fabricmc.loader.impl.launch.knot.KnotClient --username NocturneTest --version 1.16.5 --gameDir /tmp/r4-1165/work --assetsDir /home/liuyyx/.cache/nocturne-fabric-p00/1.16.5/assets --assetIndex 1.16 --uuid 00000000000030008000000000000001 --accessToken 0 --versionType release --width 960 --height 600 >> /home/liuyyx/项目/nocturne-client/evidence/r4-anchors-2026-12-29/1165/launch.log 2>&1
