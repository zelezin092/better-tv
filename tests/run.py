"""Tests the installers against a pretend TV: python tests/run.py [ps1] [sh]. Nothing is downloaded and no real device is touched.

Without arguments it tests the installer of the system it runs on: the .ps1 on Windows, the .sh on Mac and Linux.
Any other word picks the cases that have it in the name: python tests/run.py sh "Fire OS"
"""
import json, os, random, re, shutil, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
WINDOWS = os.name == 'nt'
STOCK = 'com.google.android.apps.tv.launcherx/.home.HomeActivity'
OLD_VOICE = 'com.google.android.katniss/.X'
LAUNCHER, ASSISTANT, WEATHER = 'com.gathin.tvhome', 'br.tv.agente', 'br.tv.clima'
KEY = 'AIza' + 'Test-key_' * 4   # not a real one


def prime(bits):
    while True:
        n = random.getrandbits(bits) | 3 << bits - 2 | 1
        if n % 65537 != 1 and all(n % p for p in (3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37)) and all(pow(a, n - 1, n) == 1 for a in (2, 3, 5, 7)):
            return n


P, Q = prime(1024), prime(1024)
RSA = {'rsa_n': hex(P * Q), 'rsa_d': hex(pow(65537, -1, (P - 1) * (Q - 1)))}

CODE = ['1', '127.0.0.1:37123', '123456']   # wireless debugging
CABLE = ['2', '127.0.0.1']                  # plain network debugging

# name: (script, language, what the TV is like, the answers, a text of the end, what must be true of the TV afterwards)
CASES = {
    'android 13, English': ('setup', 'en', {'mdns': True}, ['n', *CODE, 'y', 'y', 'y', 'y', '1', KEY, 'y'], 'Changed your mind? Open UNDO.',
        lambda s: s['home'].startswith(LAUNCHER) and s['settings'].get('assistant', '').startswith(ASSISTANT) and s.get('key') == ['gemini', KEY] and len(s['apps']) == 3
        and s['settings'].get('adb_enabled') == '0' and s['settings'].get('enabled_accessibility_services', '') == f'{LAUNCHER}/{LAUNCHER}.RemoteService' and 'config.json' in s['theme'] and len(s['theme']) > 1),
    'android 11, Portuguese, network debugging, no key': ('setup', 'pt', {'sdk': 30}, ['não', *CABLE, 'sim', 's', 's', 'n', 's'], 'Mudou de ideia?',
        lambda s: len(s['apps']) == 3 and 'key' not in s),
    'android 13, Spanish, everything typed wrong once': ('setup', 'es', {}, ['quizás', 'no', '3', '1', '300.1.1.1:37123', '127.0.0.1', '127.0.0.1:37123', '12', '999999', '127.0.0.1:37123', '123456',
        '127.0.0.1:1111', '127.0.0.1:43211', 'sí', 'si', 's', 's', '0', '1', 'short', KEY, 'n'], '¿Cambiaste de idea?',
        lambda s: s.get('key') == ['gemini', KEY] and 'adb_enabled' not in s['settings']),
    'android 13, French, paid company': ('setup', 'fr', {'mdns': True}, ['non', *CODE, 'oui', 'o', 'o', 'o', '7', 'sk-or-' + 'x' * 30, 'sk-' + 'x' * 30, 'o'], "Vous avez changé d'avis",
        lambda s: s.get('key') == ['openai', 'sk-' + 'x' * 30]),
    'the TV keeps its own screen, refuses the buttons': ('setup', 'es', {'stubborn': True, 'no_accessibility': True}, ['n', *CABLE, 's', 's', 'n', 'n', 's'], '¿Cambiaste de idea?',
        lambda s: s['home'] == STOCK and s['settings'].get('assistant', '') == OLD_VOICE),
    'other accessibility helpers stay': ('setup', 'en', {'settings': {'enabled_accessibility_services': 'a.b/.C', 'assistant': OLD_VOICE}}, ['n', *CABLE, 'y', 'y', 'n', 'n', 'y'], 'Open UNDO',
        lambda s: s['settings'].get('enabled_accessibility_services', '') == f'a.b/.C:{LAUNCHER}/{LAUNCHER}.RemoteService'),
    'the theme is not sent twice': ('setup', 'en', {'apps': [LAUNCHER]}, ['n', *CABLE, 'y', 'n', 'n', 'n', 'y'], 'Open UNDO', lambda s: not s['theme']),
    'Fire OS 8': ('setup', 'fr', {'kind': 'fire', 'sdk': 30}, ['o', '127.0.0.1', 'o', 'o', 'o', 'n', 'o'], "Vous avez changé d'avis",
        lambda s: 'HomeKeyService' in s['settings'].get('enabled_accessibility_services', '') and s['settings'].get('assistant', '') == OLD_VOICE and len(s['apps']) == 3),
    'Android 8 gets no assistant': ('setup', 'pt', {'sdk': 26}, ['n', *CABLE, 's', 's', 's'], 'Mudou de ideia?', lambda s: s['apps'] == [WEATHER, LAUNCHER]),
    'Android 7 is refused': ('setup', 'en', {'sdk': 25}, ['n', *CABLE, 'y'], 'older than 8', lambda s: not s['apps']),
    'a box without the Android TV mark': ('setup', 'es', {'kind': 'box'}, ['n', *CABLE, 's', 's', 'n', 'n', 'n', 's'], '¿Cambiaste de idea?', lambda s: len(s['apps']) == 3),
    'a phone is refused': ('setup', 'fr', {'kind': 'phone'}, ['n', *CABLE], 'ne ressemble pas à une TV', lambda s: not s['apps']),
    'not my TV': ('setup', 'pt', {}, ['n', *CABLE, 'n'], 'Nada foi mudado', lambda s: not s['apps']),
    'someone else signed the app': ('setup', 'es', {'install_answer': 'INSTALL_FAILED_UPDATE_INCOMPATIBLE: x'}, ['n', *CABLE, 's'], 'Ejecuta UNDO', lambda s: s['home'] == STOCK),
    'no space on the TV': ('setup', 'en', {'install_answer': 'INSTALL_FAILED_INSUFFICIENT_STORAGE'}, ['n', *CABLE, 'y'], 'out of space', lambda s: s['home'] == STOCK),
    'change the key, not accepted yet': ('key', 'fr', {'apps': [ASSISTANT], 'key_answer': 'NAO_ACEITA'}, ['n', *CABLE, 'o', 'o', '1', KEY, 'o'], 'Le débogage est désactivé',
        lambda s: s.get('key') == ['gemini', KEY]),
    'change the key without the assistant': ('key', 'pt', {}, ['n', *CABLE, 's'], 'INSTALL', lambda s: 'key' not in s),
    'undo without a copy from before': ('undo', 'es', {'home': LAUNCHER + '/.MainActivity', 'apps': [LAUNCHER, ASSISTANT, WEATHER], 'settings': {'assistant': ASSISTANT + '/.X'}},
        ['s', 'n', *CABLE, 's', 's'], 'La depuración está desactivada', lambda s: not s['apps'] and s['settings'].get('assistant', '') == OLD_VOICE),
    'undo keeps the screen when there is no other': ('undo', 'fr', {'no_stock': True, 'home': LAUNCHER + '/.MainActivity', 'apps': [LAUNCHER]}, ['o', 'n', *CABLE, 'o'], "L'écran d'origine", lambda s: s['apps'] == [LAUNCHER]),
    'undo, no': ('undo', 'pt', {}, ['n'], 'Nada foi mudado', lambda s: True),
}
# Installs and undoes on the same TV: it must end as it began.
ROUND_TRIP = ['android 13, English', 'Fire OS 8', 'other accessibility helpers stay']


def bash():
    # On Windows, plain "bash" may be the one of WSL.
    return r'C:\Program Files\Git\bin\bash.exe' if WINDOWS else os.environ.get('TEST_BASH', 'bash')


def prepare(place, tv):
    """A copy of the installer with empty apps, and the pretend TV beside it."""
    repo = os.path.join(place, 'a folder with é & spaces')
    os.makedirs(os.path.join(repo, 'apks'))
    shutil.copytree(os.path.join(ROOT, 'tools'), os.path.join(repo, 'tools'))
    for app in ('assistant', 'launcher', 'weather'):
        open(os.path.join(repo, 'apks', app + '.apk'), 'w').close()
    for folder, _, files in os.walk(os.path.join(ROOT, 'theme')):
        target = os.path.join(repo, os.path.relpath(folder, ROOT))
        os.makedirs(target)
        for f in files:
            open(os.path.join(target, f), 'w').close()
    state = {'kind': 'tv', 'sdk': 33, 'home': STOCK, 'apps': [], 'theme': [], 'unknown': [], 'settings': {'assistant': OLD_VOICE}, **RSA, **tv}
    with open(os.path.join(place, 'tv.json'), 'w', encoding='utf-8') as f:
        json.dump(state, f)
    fake = os.path.join(HERE, 'fake_tv.py')
    with open(os.path.join(place, 'adb.cmd'), 'w') as f:
        f.write(f'@"{sys.executable}" "{fake}" %*\n')
    with open(os.path.join(place, 'adb'), 'w', newline='\n') as f:
        f.write(f'#!/bin/sh\nexec "{sys.executable}" "{fake}" "$@"\n'.replace('\\', '/'))
    os.chmod(os.path.join(place, 'adb'), 0o755)
    return repo


def play(kind, place, repo, script, language, answers):
    env = {**os.environ, 'FAKE_TV': os.path.join(place, 'tv.json'), 'PYTHONIOENCODING': 'utf-8'}
    text = '\n'.join(answers) + '\n'
    if kind == 'sh':
        env.update(BETTER_TV_ADB=place.replace('\\', '/') + '/adb', MSYS2_ARG_CONV_EXCL='/data/local;content;am ;cmd ;settings ;rm ', LC_ALL='C.UTF-8' if sys.platform != 'darwin' else 'en_US.UTF-8')
        name = 'undo' if script == 'undo' else 'setup'
        command = [bash(), f'{repo}/tools/{name}.sh'.replace('\\', '/'), '--language=' + language] + (['--key-only'] if script == 'key' else [])
        r = subprocess.run(command, input=text.encode(), capture_output=True, env=env, timeout=150)
    else:
        file = os.path.join(place, 'answers.txt')
        with open(file, 'w', encoding='utf-8') as f:
            f.write(text)
        name = 'undo' if script == 'undo' else 'setup'
        command = ['powershell', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', os.path.join(HERE, 'read_host.ps1'), '-Script', os.path.join(repo, 'tools', name + '.ps1'),
                   '-Answers', file, '-Adb', os.path.join(place, 'adb.cmd'), '-Language', language] + (['-KeyOnly'] if script == 'key' else [])
        r = subprocess.run(command, capture_output=True, env=env, timeout=150)
    with open(os.path.join(place, 'tv.json'), encoding='utf-8') as f:
        return (r.stdout + r.stderr).decode('utf-8', 'replace'), json.load(f)


def texts(language):
    with open(os.path.join(ROOT, 'tools', language + '.txt'), encoding='utf-8-sig') as f:
        lines = [line.strip() for line in f if line.strip()]
    assert len(lines) % 2 == 0, language
    return dict(zip(lines[::2], lines[1::2]))


def problems(output, state, language, end, right):
    if end not in output:
        yield f'the text "{end}" is missing'
    if not right(state):
        yield 'the TV did not end as expected: ' + json.dumps({k: v for k, v in state.items() if not k.startswith('rsa')})
    if state['unknown']:
        yield f'commands the TV does not know: {state["unknown"]}'
    if 'NO ANSWER' in output or re.search('LEFT:[1-9]', output):
        yield 'questions and answers do not match'
    if KEY in output:
        yield 'the key appears on the screen'
    if re.search(r'line \d+:|unexpected|command not found', output):
        yield 'a script error'
    if language != 'en':
        yield from (f'left in English: {k}' for k in texts('portuguese') if len(k) > 14 and '{' not in k and k in output)


def check(kind, name):
    script, language, tv, answers, end, right = CASES[name]
    with tempfile.TemporaryDirectory() as place:
        repo = prepare(place, tv)
        output, state = play(kind, place, repo, script, language, answers)
        found = list(problems(output, state, language, end, right))
        if name in ROUND_TRIP and not found:
            state['settings'].pop('adb_enabled', None)
            with open(os.path.join(place, 'tv.json'), 'w', encoding='utf-8') as f:
                json.dump(state, f)
            yes = {'en': 'y', 'fr': 'o'}[language]
            back = [yes, yes, '127.0.0.1', yes, yes] if state['kind'] == 'fire' else [yes, 'n', *CABLE, yes, yes]
            output, state = play(kind, place, repo, 'undo', language, back)
            before = tv.get('settings', {}).get('enabled_accessibility_services')
            found = list(problems(output, state, language, '', lambda s: not s['apps'] and s['home'] == STOCK and s['settings'].get('assistant', '') == OLD_VOICE
                                  and s['settings'].get('enabled_accessibility_services') == before))
    return kind, name, found, output


def check_texts():
    """Every sentence of both installers exists in every translation, with the same blanks."""
    used = set()
    for f in ('common.ps1', 'setup.ps1', 'undo.ps1', 'common.sh', 'setup.sh', 'undo.sh'):
        with open(os.path.join(ROOT, 'tools', f), encoding='utf-8-sig') as file:
            code = ''.join(line for line in file if not line.lstrip().startswith('#'))
        if f.endswith('.ps1'):
            used |= {m.replace("''", "'").strip() for m in re.findall(r"\b(?:Say|Title|Ok|Warn|Stop-Here|Ask|Yes|T|Read-Address) '((?:''|[^'])+)'", code)}
        else:
            for one, two in re.findall(r"""\b(?:say|title|ok|warn|stop_here|ask|yes|t|read_address) (?:'([^']+)'|"((?:\\"|[^"$])+)")""", code):
                used.add((one or two.replace('\\"', '"')).strip())
    used = {u for u in used if not u.startswith('https://')}
    found = []
    for language in ('portuguese', 'spanish', 'french'):
        known = texts(language)
        found += [f'{language}.txt lacks: {u}' for u in sorted(used - set(known))]
        found += [f'{language}.txt, blanks differ: {k}' for k, v in known.items() if sorted(re.findall(r'\{\d\}', k)) != sorted(re.findall(r'\{\d\}', v))]
    print(f'{len(used)} sentences in 3 translations')
    return 'texts', 'translations', found, ''


if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf-8')
    kinds = [a for a in sys.argv[1:] if a in ('ps1', 'sh')] or (['ps1'] if WINDOWS else ['sh'])
    words = [a for a in sys.argv[1:] if a not in ('ps1', 'sh')]
    with ThreadPoolExecutor(max(4, os.cpu_count() or 4)) as pool:
        results = [check_texts()] + list(pool.map(lambda x: check(*x), [(k, n) for k in kinds for n in CASES if not words or any(w in n for w in words)]))
    bad = 0
    for kind, name, found, output in results:
        print('ok  ' if not found else 'FAIL', kind, '-', name)
        for f in found:
            print('      ', f)
        if found:
            bad += 1
            print('\n'.join('       | ' + line for line in output.splitlines()[-25:]))
    print(f'{len(results) - bad} of {len(results)} passed')
    sys.exit(1 if bad else 0)
