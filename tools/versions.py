"""For programmers: prints the versions.json of a release, or, with --notes v1.0.0, the text of that version in CHANGELOG.md."""
import json, os, re, sys

root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def read(*path):
    with open(os.path.join(root, *path), encoding='utf-8') as f:
        return f.read()


if sys.argv[1:2] == ['--notes']:
    version = sys.argv[2].lstrip('v')
    found = re.search(rf'^## {re.escape(version)} .*?\n(.*?)(?=^## |\Z)', read('CHANGELOG.md'), re.S | re.M)
    if not found:
        sys.exit(f'CHANGELOG.md has no "## {version} ..." section')
    sys.stdout.reconfigure(encoding='utf-8')
    print('**To install:** download **Source code (zip)** below, extract it and open `INSTALL`. The [guide](https://github.com/zelezin092/better-tv#install) shows every step.')
    print('The `.apk` files are the same ones that come inside it.\n')
    print(found[1].strip())
else:
    print(json.dumps({app: int(re.search(r'versionCode (\d+)', read(app, 'app', 'build.gradle'))[1]) for app in ('launcher', 'assistant', 'weather')}))
