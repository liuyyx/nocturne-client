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
    '26.1': ('8053d0fce381ae313d060059b4d8f891ca1259f7', '0.155.5+26.1.2'),
    '26.1.1': ('5192ffb948879e2906cab5b21ee676eae43b3820', '0.155.5+26.1.2'),
    '26.1.2': ('9a11b900cff5fa17b1d3bbfc982ad6566d072362', '0.155.5+26.1.2'),
    '26.2': ('f0928807c1b2ea03b0ed52f8a0f3d45d68ced825', '0.161.2+26.2'),
    '26.3': ('a49f7d618fe9028d0a983d6dc24c8194b0e5dfb7', '0.169.0+26.3'),
    '26.4': ('bd4b52d05a8ff49bef228d21b9ea5f60fda1d70a', '0.169.4+26.4'),
    '1.20.6': ('2a132a0c00dba735ae8a4f09e4544879ba2110f9', '0.100.8+1.20.6'),
    '1.14': ('0fd01dd81eaa451d3130b1cf025a10f129585b10', '0.2.7+build.127'),
    '1.14.1': ('183e49ba0fabb5ef8a304f8f5907fa887f40c466', '0.3.0-pre+build.157a'),
    '1.14.2': ('83299b3bf3139ebd9ae5547b3144dcf68d4cb1fd', '0.3.0+build.185'),
    '1.14.3': ('e21618620e02be5a14543d1d17ffdba941d09aa8', '0.3.0+build.198'),
    '1.14.4': ('be146d5f66a3627ed0a87c234c4d8dde8ab35098', '0.28.5+1.14'),
    '1.15': ('833322370ab320e77717097082effe1d124d48bd', '0.4.24+build.279-1.15'),
    '1.15.1': ('18c3063de87ae126b4e017121219ba802be0755b', '0.4.27+build.286-1.15'),
    '1.15.2': ('e9d0adb8f642abe422909ede50f651b2b58a3573', '0.28.5+1.15'),
    '1.16': ('e9d21d375f9c961f0e9731d4e463306d76e77c48', '0.13.1+build.370-1.16'),
    '1.16.1': ('54fa3af57d041d2771e66d390197b2c0288e697c', '0.18.0+build.387-1.16.1'),
    '1.16.2': ('998d9ef5770d05c20d760dc16cf85151f35009f2', '0.20.1+build.401-1.16'),
    '1.16.3': ('6485dd131ef68c968041a9f6fd73094b027e42e1', '0.25.0+build.415-1.16'),
    '1.16.4': ('596ad61fda7612d9edf8881cf81869276bdb7f82', '0.29.3+1.16'),
    '1.18': ('ec767156930dbb04a5aa5444e3a97b33c8a6ca41', '0.44.0+1.18'),
    '1.18.1': ('2acae2f1f84120846115c6e24810791cafa791d1', '0.46.6+1.18'),
    '1.19': ('a78840abb2308ea20e02f1092dffc410b771379c', '0.58.0+1.19'),
    '1.18.2': ('1a561f13f2d007d968f01636e726bbb5aabbf01f', '0.77.0+1.18.2'),
    '1.20.4': ('f8d6a9a3ee5271b62b1247a1c9e066375893ab97', '0.97.3+1.20.4'),
    '1.20.2': ('b089464ce45344e2387b7b9807c57eae5bf022f6', '0.91.6+1.20.2'),
    '1.19.4': ('7301eefbcb1377c24bb2a4010d8fc53a2d8dc2e8', '0.87.2+1.19.4'),
    '1.17.1': ('e0e7ab5ed6f55bbd874ef95be3c9356d67e64b57', '0.46.1+1.17'),
    '1.17': ('0d9ace8a2ecfd1f4c782786f4b985a499240ff12', '0.36.0+1.17'),
    '1.20.1': ('2d138e76355915681e98482e9364f659acecc2d8', '0.92.13+1.20.1'),
    '1.20': ('c33b674198f689329ba09496c8bef2c4ac4d9c8b', '0.83.0+1.20'),
    '1.20.3': ('1c55c8d43eed910e4fa1f90373fed27d2fdfa12a', '0.91.1+1.20.3'),
    '1.20.5': ('97592dc5b4d24c345d33e374c6e21fafec8305f1', '0.97.8+1.20.5'),
    '1.19.2': ('9ffd2bd611f007a11d9f1429f74b3d01bb8e84eb', '0.77.0+1.19.2'),
    '1.19.3': ('05563905f413dca6086ae482bdf8766705e6f474', '0.76.1+1.19.3'),
    '1.19.1': ('68a9d61fb59bdff45833070b0bd0cbf2aabb39a4', '0.58.5+1.19.1'),
    '1.21.1': ('eafaa9495030e6a333c5e815cd0973fefc9fd849', '0.116.19+1.21.1'),
    '1.21': ('5aeef753c1373824fa51195c0e4674b1a477f24d', '0.102.0+1.21'),
    '1.21.2': ('d84fb14fa4088845745c121a9a9d0cf19dc9013a', '0.106.1+1.21.2'),
    '1.21.3': ('3be5eeecc9ae4c8c978cf64e417d6db42801ea50', '0.114.1+1.21.3'),
    '1.21.4': ('2958974f33d6ff67aa01a91ccf7a965d5339a3a1', '0.119.4+1.21.4'),
    '1.21.5': ('c44dc29c956619f5afc507f8d6e5f4409ebb74f8', '0.128.2+1.21.5'),
    '1.21.6': ('e552ad1736ab22bbc2ae5e11ad57c08a2773afba', '0.128.2+1.21.6'),
    '1.21.7': ('b56f154235f9217e1081620fe6e83fac7f111963', '0.129.0+1.21.7'),
    '1.21.8': ('cdcbf40bca55683dac993111d28f8e9d5f703323', '0.136.1+1.21.8'),
    '1.21.9': ('185c49eeb207c2a5c037254df2070c3936a4f8d8', '0.134.1+1.21.9'),
    '1.21.10': ('28baad3763bb84a4d3da3a22a753b503cf5e1428', '0.138.4+1.21.10'),
}
# Fabric Maven's 1.18.1 fabric-api artifact is a 2 KB shell; Modrinth hosts
# the bundled module jar published for players.
FABRIC_API_OVERRIDES = {
    '1.14': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.2.7%2Bbuild.127/fabric-0.2.7%2Bbuild.127.jar',
        '554edd4ffb7c05585acc8b7700f523e4b1fc0cde',
    ),
    '1.14.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.3.0-pre%2Bbuild.157a/fabric-api-0.3.0-pre%2Bbuild.157a.jar',
        'cb82d9938671906d54e584fe16aeef52c3f373fe',
    ),
    '1.14.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.3.0%2Bbuild.185/fabric-api-0.3.0%2Bbuild.185.jar',
        '43ceca71cab0c61ccc32fd8cda94b12eae9d49df',
    ),
    '1.14.3': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.3.0%2Bbuild.198/fabric-api-0.3.0%2Bbuild.198.jar',
        '62d6b2f1baf0c165ff5cfdf0a21b4ba8bf40dc48',
    ),
    '1.14.4': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.28.5%2B1.14/fabric-api-0.28.5%2B1.14.jar',
        'c8fd8dfd6980778c4f1d420f148eac7231fe9a03',
    ),
    '1.15': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.4.24%2Bbuild.279-1.15/fabric-api-0.4.24%2Bbuild.279-1.15.jar',
        'db3e28c0b84b4e1c792692891b0315cbeb5a4818',
    ),
    '1.15.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.4.27%2Bbuild.286-1.15/fabric-api-0.4.27%2Bbuild.286-1.15.jar',
        'b29fa5c45c02619c50cbd3cb51b637c1f7790a72',
    ),
    '1.15.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.28.5%2B1.15/fabric-api-0.28.5%2B1.15.jar',
        '83c53b84472e29c776ddf7d74518b2ea57d329ec',
    ),
    '1.16': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.13.1%2Bbuild.370-1.16/fabric-api-0.13.1%2Bbuild.370-1.16.jar',
        '8e4c7cea3f78c83feb6d1e202c22de75f6d3622d',
    ),
    '1.16.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.18.0%2Bbuild.387-1.16.1/fabric-api-0.18.0%2Bbuild.387-1.16.1.jar',
        'f1213e4a181192dafbcd201c9f3989fe173e6548',
    ),
    '1.16.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.20.1%2Bbuild.401-1.16/fabric-api-0.20.1%2Bbuild.401-1.16.jar',
        '1ece8c2c619bef71a32f5932e32288659536647f',
    ),
    '1.16.3': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.25.0%2Bbuild.415-1.16/fabric-api-0.25.0%2Bbuild.415-1.16.jar',
        'a38d71e251d949697cc2475c43cc9d9ccf501d24',
    ),
    '1.16.4': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.29.3%2B1.16/fabric-api-0.29.3%2B1.16.jar',
        '9d823744956282c6877bdfa033e3eab4a50cccff',
    ),
    '1.18': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.44.0%2B1.18/fabric-api-0.44.0%2B1.18.jar',
        '3bd3ad0e60c7f58761fdac6512b45ab3102d6eae',
    ),
    '26.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/eWibLX0f/fabric-api-0.155.5%2B26.1.2.jar',
        'c4ff5bd0bd135074b5618cb3845f0f3c6e94bd86',
    ),
    '26.1.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/eWibLX0f/fabric-api-0.155.5%2B26.1.2.jar',
        'c4ff5bd0bd135074b5618cb3845f0f3c6e94bd86',
    ),
    '26.1.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/eWibLX0f/fabric-api-0.155.5%2B26.1.2.jar',
        'c4ff5bd0bd135074b5618cb3845f0f3c6e94bd86',
    ),
    '26.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/DObWGuFb/fabric-api-0.161.2%2B26.2.jar',
        '8f9e9b7263127296ff1c607b3944138599ce9919',
    ),
    '1.18.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.46.6%2B1.18/fabric-api-0.46.6%2B1.18.jar',
        'c73a64983ee850cda3b98e6bff9831fa6e9260b6',
    ),
    '1.19': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.58.0%2B1.19/fabric-api-0.58.0%2B1.19.jar',
        '6d29acc99b293b2be7060df6d7c887812bd54e46',
    ),
    '1.18.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/qk28POfr/fabric-api-0.77.0%2B1.18.2.jar',
        'd312b2846af795ee5a99b1ec290f0e023fa48338',
    ),
    '1.20.4': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/BPX6fK06/fabric-api-0.97.3%2B1.20.4.jar',
        'a21f3c7e700b9fc3a28e896979a07ec489507143',
    ),
    '1.20.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/8GVp7wDk/fabric-api-0.91.6%2B1.20.2.jar',
        '7647a59c2b37c673948b0a35961eabac3a5eda96',
    ),
    '1.19.4': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/nyAmoHlr/fabric-api-0.87.2%2B1.19.4.jar',
        '586ac174c831da9fd35edce1e36eb14c7f878ce3',
    ),
    '1.17.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.46.1%2B1.17/fabric-api-0.46.1%2B1.17.jar',
        'a7d86f36c5b27bdb0008a84c3ce91e2b095a2834',
    ),
    '1.17': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.36.0%2B1.17/fabric-api-0.36.0%2B1.17.jar',
        'f94fe86f10cdd6d846e1739c268ac1c12ab95b0b',
    ),
    '1.20.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/yrEIcolH/fabric-api-0.92.13%2B1.20.1.jar',
        '075a98bb7ad393f2965f10a129302074e1d61074',
    ),
    '1.20': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/n2c5lxAo/fabric-api-0.83.0%2B1.20.jar',
        '3b0bcacbb175ae6adbbb2af203fce3a37189e494',
    ),
    '1.20.3': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/Yolngp3s/fabric-api-0.91.1%2B1.20.3.jar',
        'f5441238d7e0a8ed39f2153a15b85c0112910867',
    ),
    '1.20.5': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/GCdY4I8I/fabric-api-0.97.8%2B1.20.5.jar',
        'cbfa74cd136f0391e8713651a80fdc9f7358c0e0',
    ),
    '1.19.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/6g95K303/fabric-api-0.77.0%2B1.19.2.jar',
        '558cd912d95c9dec513eb87cc813d3a68aa93fa5',
    ),
    '1.19.3': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/jyKnHEDY/fabric-api-0.76.1%2B1.19.3.jar',
        'cede93b4316b47b58c9697788de9bde5373a7beb',
    ),
    '1.19.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/0.58.5%2B1.19.1/fabric-api-0.58.5%2B1.19.1.jar',
        'c758f5dfadf35a9ab4f7f688094d599e30b2cbdb',
    ),
    '1.21.1': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/xAFIszFy/fabric-api-0.116.19%2B1.21.1.jar',
        '4f99f687dd94ef664b6c43f7ad038f1cf861e8cf',
    ),
    '1.21': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/oGwyXeEI/fabric-api-0.102.0%2B1.21.jar',
        '43035a1c6f506285a9910bc8038d1b1b925f8dd1',
    ),
    '1.21.2': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/UEjZZNue/fabric-api-0.106.1%2B1.21.2.jar',
        '4ad6afcfb5353bf9b8ee84d744963fbe31762a93',
    ),
    '1.21.3': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/wLq4rGsB/fabric-api-0.114.1%2B1.21.3.jar',
        'd1ffd05bd3bea0949ada538fa3b1aead57053330',
    ),
    '1.21.4': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/p96k10UR/fabric-api-0.119.4%2B1.21.4.jar',
        '1c7871b6af04edc8b8f0dbad12606d67f6118a11',
    ),
    '1.21.5': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/kKEGlsne/fabric-api-0.128.2%2B1.21.5.jar',
        '920dea0ac4ff08f539099215eace9fda3e3fb2e3',
    ),
    '1.21.6': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/F5TVHWcE/fabric-api-0.128.2%2B1.21.6.jar',
        'b273a883a3864108453a5d5f0b9e4f0a870c9579',
    ),
    '1.21.7': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/JntuF9Ul/fabric-api-0.129.0%2B1.21.7.jar',
        '60bb50ad1f7d316be9ba662e84089e1affdd44e6',
    ),
    '1.21.8': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/g58ofrov/fabric-api-0.136.1%2B1.21.8.jar',
        '56a377bdbf4d83a90d6863ca91b4776f7f09a46b',
    ),
    '1.21.9': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/vczmWJBj/fabric-api-0.134.1%2B1.21.9.jar',
        'c1ccbf0f5d3aca7d86963677da71e700498c3c9b',
    ),
    '1.21.10': (
        'https://cdn.modrinth.com/data/P7dR8mSH/versions/tV4Gc0Zo/fabric-api-0.138.4%2B1.21.10.jar',
        '0345c20b71007521a25b393091adeb45328d7c57',
    ),
}


def get(url):
    return subprocess.check_output(['curl', '-fsSL', '--retry', '5', '--retry-all-errors',
                                    '--retry-delay', '1', '--max-time', '120', url])


def checksum(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha1').hexdigest()


def prepare(version, cache, source, skip_optional_assets=False):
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
    seen = set()
    for asset_name, item in sorted(assets.items()):
        key = item['hash']
        if key in seen:
            continue
        if skip_optional_assets:
            if (asset_name.endswith('.ogg') or asset_name.startswith(('realms/', 'icons/'))
                    or (asset_name.startswith('minecraft/lang/')
                        and asset_name != 'minecraft/lang/en_us.json')):
                continue
        seen.add(key)
        part = f'{key[:2]}/{key}'
        jobs.append(('assets/objects/' + part, 'https://resources.download.minecraft.net/' + part, key))
    client = game['downloads']['client']
    jars = ['client.jar']
    jobs.append(('client.jar', client['url'], client['sha1']))
    profile = json.loads(get(f'https://meta.fabricmc.net/v2/versions/loader/{version}/0.20.1/profile/json'))
    profile_keys = {':'.join(lib['name'].split(':')[:2]) for lib in profile['libraries']}
    def allowed(lib):
        rules = lib.get('rules')
        if not rules:
            return True
        result = False
        for rule in rules:
            os_name = rule.get('os', {}).get('name')
            if os_name is None or os_name == 'linux':
                result = rule['action'] == 'allow'
        return result

    for lib in game['libraries']:
        if not allowed(lib):
            continue
        if ':'.join(lib['name'].split(':')[:2]) in profile_keys:
            continue
        if lib['name'].endswith('linux-aarch_64'):
            continue
        artifact = lib['downloads']['artifact']
        if artifact['path'].endswith('linux-aarch_64.jar'):
            continue
        jars.append('libraries/' + artifact['path'])
        jobs.append((jars[-1], artifact['url'], artifact['sha1']))
        classifier = lib.get('natives', {}).get('linux')
        natives = lib.get('downloads', {}).get('classifiers', {})
        if classifier and classifier in natives:
            native = natives[classifier]
            jars.append('libraries/' + native['path'])
            jobs.append((jars[-1], native['url'], native['sha1']))
    for lib in profile['libraries']:
        group, name, v = lib['name'].split(':')
        part = f"{group.replace('.', '/')}/{name}/{v}/{name}-{v}.jar"
        url = lib['url'] + part
        jars.append('libraries/' + part)
        jobs.append((jars[-1], url, get(url + '.sha1').decode().strip()))
    if version in FABRIC_API_OVERRIDES:
        url, digest = FABRIC_API_OVERRIDES[version]
        jobs.append(('fabric-api.jar', url, digest))
    else:
        url = f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api}/fabric-api-{api}.jar'
        jobs.append(('fabric-api.jar', url, get(url + '.sha1').decode().strip()))
    with ThreadPoolExecutor(max_workers=8) as pool:
        for _ in pool.map(fetch, jobs):
            pass
    (root / 'classpath').write_text(':'.join(str(root / jar) for jar in jars))
    print(version, len(jobs), 'verified; Java', game['javaVersion']['majorVersion'],
          'assets', index['id'], 'optional_skipped', skip_optional_assets)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('version', choices=VERSIONS)
    parser.add_argument('cache', type=Path)
    parser.add_argument('source', type=Path)
    parser.add_argument('--skip-optional-assets', action='store_true')
    args = parser.parse_args()
    prepare(args.version, args.cache.resolve(), args.source.resolve(), args.skip_optional_assets)
