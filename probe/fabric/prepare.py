"""Prepare Linux x86-64 test assets. Never write into an existing launcher instance."""
import argparse
import hashlib
import json
import shutil
import subprocess
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

VERSIONS = {
    '1.21.11': ('0cf08675e8ca56593f47d784776cb6cd39d1fde6', '0.141.7+1.21.11'),
    '26.3': ('a49f7d618fe9028d0a983d6dc24c8194b0e5dfb7', '0.169.0+26.3'),
    '26.4': ('bd4b52d05a8ff49bef228d21b9ea5f60fda1d70a', '0.169.4+26.4'),
}


def get(url):
    return subprocess.check_output(['curl', '-fsSL', '--max-time', '120', url])


def checksum(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha1').hexdigest()


def prepare(version, cache, source):
    digest, api = VERSIONS[version]
    root = cache / version
    if root.is_relative_to(source):
        raise ValueError('Use a separate cache')
    root.mkdir(parents=True, exist_ok=True)

    def fetch(job):
        rel, url, expected = job
        target = root / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        if target.is_file() and checksum(target) == expected:
            return
        existing = source / rel
        if existing.is_file() and checksum(existing) == expected:
            shutil.copyfile(existing, target)
            return
        data = get(url)
        if hashlib.sha1(data).hexdigest() != expected:
            raise ValueError(f'Checksum mismatch: {rel}')
        target.write_bytes(data)

    fetch(('game.json', f'https://piston-meta.mojang.com/v1/packages/{digest}/{version}.json', digest))
    game = json.loads((root / 'game.json').read_bytes())
    index = game['assetIndex']
    path = f"assets/indexes/{index['id']}.json"
    fetch((path, index['url'], index['sha1']))
    assets = json.loads((root / path).read_bytes())['objects']
    jobs = []
    for key in sorted({item['hash'] for item in assets.values()}):
        part = f'{key[:2]}/{key}'
        jobs.append(('assets/objects/' + part, 'https://resources.download.minecraft.net/' + part, key))
    client = game['downloads']['client']
    jars = ['client.jar']
    jobs.append(('client.jar', client['url'], client['sha1']))
    for lib in game['libraries']:
        if any(rule.get('os', {}).get('name', 'linux') != 'linux' for rule in lib.get('rules', [])):
            continue
        if lib['name'].endswith('linux-aarch_64'):
            continue
        artifact = lib['downloads']['artifact']
        jars.append('libraries/' + artifact['path'])
        jobs.append((jars[-1], artifact['url'], artifact['sha1']))
    profile = json.loads(get(f'https://meta.fabricmc.net/v2/versions/loader/{version}/0.20.1/profile/json'))
    for lib in profile['libraries']:
        group, name, v = lib['name'].split(':')
        part = f"{group.replace('.', '/')}/{name}/{v}/{name}-{v}.jar"
        url = lib['url'] + part
        jars.append('libraries/' + part)
        jobs.append((jars[-1], url, get(url + '.sha1').decode().strip()))
    url = f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api}/fabric-api-{api}.jar'
    jobs.append(('fabric-api.jar', url, get(url + '.sha1').decode().strip()))
    with ThreadPoolExecutor(max_workers=8) as pool:
        for _ in pool.map(fetch, jobs):
            pass
    (root / 'classpath').write_text(':'.join(str(root / jar) for jar in jars))
    print(version, len(jobs), 'verified; Java', game['javaVersion']['majorVersion'], 'assets', index['id'])


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('version', choices=VERSIONS)
    parser.add_argument('cache', type=Path)
    parser.add_argument('source', type=Path)
    args = parser.parse_args()
    prepare(args.version, args.cache.resolve(), args.source.resolve())
