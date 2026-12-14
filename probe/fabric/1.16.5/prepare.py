"""Stage the Linux x86-64 Java 8 baseline from verified local files or upstream."""
import hashlib
import json
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path


VERSION = '1.16.5'
META = 'fba9f7833e858a1257d810d21a3a9e3c967f9077'
MAVEN = 'https://maven.fabricmc.net/'


def prepare(cache, sources):
    root = cache / VERSION
    root.mkdir(parents=True, exist_ok=True)

    def fetch(job):
        name, url, digest = job
        target = root / name
        target.parent.mkdir(parents=True, exist_ok=True)
        for directory in [root, *sources]:
            path = directory / name
            if not path.is_file():
                continue
            with path.open('rb') as stream:
                if hashlib.file_digest(stream, 'sha1').hexdigest() == digest:
                    if path != target:
                        shutil.copyfile(path, target)
                    return
        data = subprocess.check_output(['curl', '-fsSL', '--retry', '2', '--max-time', '120', url])
        if hashlib.sha1(data).hexdigest() != digest:
            raise ValueError(name)
        target.write_bytes(data)

    fetch(('game.json', f'https://launchermeta.mojang.com/v1/packages/{META}/{VERSION}.json', META))
    game = json.loads((root / 'game.json').read_bytes())
    index = game['assetIndex']
    index_name = 'assets/indexes/1.16.json'
    fetch((index_name, index['url'], index['sha1']))
    objects = json.loads((root / index_name).read_bytes())['objects']
    client = game['downloads']['client']
    jobs = [('client.jar', client['url'], client['sha1'])]
    jars = ['client.jar']
    for lib in game['libraries']:
        if 'rules' in lib and not any(r['action'] == 'allow' and r.get('os', {}).get('name', 'linux') == 'linux'
                                      for r in lib['rules']):
            continue
        files = lib['downloads']
        for artifact in (files['artifact'], files.get('classifiers', {}).get('natives-linux')):
            if artifact:
                jars.append('libraries/' + artifact['path'])
                jobs.append((jars[-1], artifact['url'], artifact['sha1']))
    for line in Path(__file__).with_name('fabric.sha1').read_text().splitlines():
        digest, path = line.split()
        name = 'libraries/' + path
        if '/fabric-api/' in path:
            name = 'mods/' + Path(path).name
        else:
            jars.append(name)
        jobs.append((name, MAVEN + path, digest))
    for digest in sorted({item['hash'] for item in objects.values()}):
        part = digest[:2] + '/' + digest
        jobs.append(('assets/objects/' + part, 'https://resources.download.minecraft.net/' + part, digest))
    with ThreadPoolExecutor(max_workers=8) as pool:
        for _ in pool.map(fetch, jobs):
            pass
    (root / 'classpath').write_text(':'.join(str(root / path) for path in jars))
    print(VERSION, len(jobs), 'verified')


if __name__ == '__main__':
    cache, *sources = [Path(arg).resolve() for arg in sys.argv[1:]]
    prepare(cache, sources)
