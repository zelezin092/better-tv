"""Tests the installers against a pretend TV: python tests/run.py [ps1] [sh]. Nothing is downloaded and no real device is touched.

Without arguments it tests the installer of the system it runs on: the .ps1 on Windows, the .sh on Mac and Linux.
Any other word picks the cases that have it in the name: python tests/run.py sh "Fire OS"
"""
import contextlib, hashlib, json, os, random, re, shutil, subprocess, sys, tempfile, zipfile
from concurrent.futures import ThreadPoolExecutor

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
WINDOWS = os.name == 'nt'
if WINDOWS:
    import _winapi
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
LEAVES = '^C'                               # in place of an answer: the person gives up

WARNING = 'WARNING: linker: /system/lib/libtest.so has text relocations. ' + 'x' * 150 + ' the end of it'
HELPER = {'enabled_accessibility_services': 'a.b/.C', 'assistant': OLD_VOICE}
OURS = {'before': STOCK, 'home': LAUNCHER + '/.MainActivity', 'apps': [LAUNCHER, ASSISTANT, WEATHER]}

THEME = ['config.json'] + sorted('wallpapers/' + f for f in os.listdir(os.path.join(ROOT, 'theme', 'wallpapers')))
# How a talk with the TV may end about debugging: the person is told exactly one of these.
ENDS = ('Debugging is off.', 'It was left on. To turn it off: Developer options, on the TV.', 'The TV still answers. Turn debugging off on the TV, in Developer options, and restart it.',
        'It was not possible to confirm that debugging is off. Look on the TV, in Developer options.', 'Debugging may still be on. To turn it off: Developer options, on the TV.')

# The folder of the person's photos: names as they come from phones and people, and what is in the files. BAD is one that the TV cannot open.
ODD = {'IMG 0001.jpg': b'1', 'praia é açaí.JPG': b'2', '\U0001F384 natal.png': b'3', "it's 100% & [1].webp": b'4', 'trip/IMG 0001.jpg': b'5', 'trip/copy of the first.jpeg': b'1',
       'IMG_7.HEIC': b'6', 'half of it.jpg': b'BAD', 'clip.mov': b'm', '._IMG 0001.jpg': b'x', '.thumbnails/tiny.jpg': b'y'}
LINK = object()


def sums(*data):
    return sorted(hashlib.sha256(d).hexdigest() for d in data)


HERE_ALREADY = {'apps': [LAUNCHER], 'settings': HELPER}


def untouched(s, *data):
    """These are the photos on the TV, and nothing else of the home screen changed."""
    return sorted(s['photos']) == sums(*data) and not s['theme'] and {k: v for k, v in s['settings'].items() if not k.startswith('adb_')} == HELPER and s['home'] == STOCK


# name: (script, language, what the TV is like, the answers, a text of the end, what must be true of the TV afterwards)
# "leftover" is the list of the theme's files that an earlier time left on the PC, "locked" makes it read-only, and s['listed'] is whether there is one at the end.
# A name that starts with ps1 or sh is only for that installer. s['screen'] is what the person saw, and s['kept'] whether the copy from before is still there.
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
    'the connection drops while the key is created': ('setup', 'en', {'drops': 'CHAVE'}, ['n', *CABLE, 'y', 'n', 'n', 'y', '1', KEY, 'y'], 'Debugging is off.', lambda s: s.get('key') == ['gemini', KEY]),
    'the TV sleeps while the key is created': ('setup', 'fr', {'drops': 'CHAVE', 'asleep': 99}, ['n', *CABLE, 'o', 'n', 'n', 'o', '1', KEY, '', 'o'], 'Impossible de confirmer que le débogage est désactivé',
        lambda s: 'key' not in s and "allumée, sur le même Wi-Fi" in s['screen'] and "La TV n'a pas répondu" in s['screen'] and 'Le débogage est désactivé' not in s['screen']),
    'a company whose key can start with anything': ('key', 'en', {'apps': [ASSISTANT]}, ['n', *CABLE, 'y', 'y', '6', 'k' * 32, 'y'], 'Debugging is off.', lambda s: s.get('key') == ['mistral', 'k' * 32]),
    'the assistant fails, the wallpapers are already there': ('setup', 'es', {'install_answer': 'INSTALL_FAILED_VERIFICATION_FAILURE', 'install_fails': 'assistant'}, ['n', *CABLE, 's'], 'La protección de la TV',
        lambda s: s['apps'] == [WEATHER, LAUNCHER] and 'config.json' in s['theme']),
    'the wallpapers cannot be copied': ('setup', 'en', {'push_fails': True}, ['n', *CABLE, 'y', 'n', 'n', 'n', 'y'], 'Open UNDO', lambda s: len(s['apps']) == 3 and 'The wallpapers could not be copied' in s['screen'] and 'it sends what is missing' in s['screen']),
    'the connection drops among the wallpapers, and comes back': ('setup', 'fr', {'drops': '03-moon-lake'}, ['n', *CABLE, 'o', 'n', 'n', 'n', 'o'], "Vous avez changé d'avis", lambda s: sorted(s['theme']) == THEME),
    'the connection is lost among the wallpapers': ('setup', 'en', {'drops': '03-moon-lake', 'asleep': 99}, ['n', *CABLE, 'y'], 'Debugging may still be on',
        lambda s: s['theme'] == ['config.json', 'wallpapers/01-dusk-peaks.jpg', 'wallpapers/02-golden-coast.jpg'] and 'The wallpapers could not be copied' in s['screen']),
    'the answer of the home screen is lost, nothing is erased': ('setup', 'es', {'install_unheard': 'launcher'}, ['n', *CABLE, 's'], 'Puede que la depuración siga activada', lambda s: not s['theme'] and LAUNCHER in s['apps']),
    'the answer of the home screen is lost, the look is wanted': ('setup', 'pt', {'install_unheard': 'launcher'}, ['n', *CABLE, 's'], 'A depuração pode ainda estar ligada', lambda s: not s['theme'] and LAUNCHER in s['apps']),
    'the TV goes off when debugging is turned off': ('key', 'en', {'apps': [ASSISTANT], 'dies': True}, ['n', *CABLE, 'y', 'n', 'y'], 'It was not possible to confirm that debugging is off',
        lambda s: 'Debugging is off.' not in s['screen'] and 'adb_enabled' not in s['settings']),
    'a folder that cannot be written': ('setup', 'pt', {'no_data': True}, [], 'Nada foi mudado', lambda s: not s['apps'] and 'gravar na própria pasta' in s['screen']),
    'ps1: a download that is not from Google never runs': ('setup', 'en', {'download': 'good'}, ['y'], 'not signed by Google', lambda s: not s['apps']),
    'sh: a clean download over a half one': ('setup', 'es', {'download': 'good'}, ['s', 'n', *CABLE, 's', 's', 'n', 'n', 's'], '¿Cambiaste de idea?', lambda s: len(s['apps']) == 3),
    'a login page instead of the download': ('setup', 'fr', {'download': 'bad'}, ['o'], 'Le téléchargement a échoué', lambda s: not s['apps']),
    'undo brings another home screen back': ('undo', 'en', {'before': 'other.home/.Main', 'home': LAUNCHER + '/.MainActivity', 'apps': [LAUNCHER, ASSISTANT, WEATHER], 'settings': {'assistant': ASSISTANT + '/.X'}},
        ['y', 'n', *CABLE, 'y', 'y'], 'Debugging is off.', lambda s: s['home'] == 'other.home/.Main' and not s['apps'] and not s['kept']),
    'the TV sleeps in the middle of undo': ('undo', 'pt', {'drops': 'pm path ' + LAUNCHER, 'asleep': 99, 'before': STOCK, 'home': LAUNCHER + '/.MainActivity', 'apps': [LAUNCHER, ASSISTANT, WEATHER]},
        ['s', 'n', *CABLE, 's'], 'A TV parou de responder no meio', lambda s: s['apps'] == [LAUNCHER] and s['kept'] and 'A TV voltou' not in s['screen']),
    # An error of adb is never taken for an answer of the TV: not kept, not written back, not a reason to go on.
    'the connection drops while the copy from before is made': ('setup', 'es', {'drops': 'settings get secure assistant', 'asleep': 1}, ['n', *CABLE, 's'], 'La TV dejó de responder', lambda s: not s['kept'] and not s['apps']),
    'the connection drops before the buttons are turned on': ('setup', 'en', {'settings': HELPER, 'after': 'keyevent HOME', 'drops': 'get secure enabled', 'asleep': 1}, ['n', *CABLE, 'y', 'y'], 'The TV stopped answering',
        lambda s: s['settings'] == HELPER),
    **{f'undo hears "{says}" in place of the accessibility helpers': ('undo', 'fr', {**OURS, 'settings': HELPER, 'drops': 'get secure enabled', 'asleep': 1, 'says': says}, ['o', 'n', *CABLE, 'o'], 'La TV a cessé de répondre',
        lambda s: s['settings'] == HELPER and s['kept'] and len(s['apps']) == 3)
       for says in ("error: device '127.0.0.1:5555' not found", 'error: closed', 'error: device unauthorized.', 'error: device still connecting', 'error: device still authorizing', '')},
    'the connection drops when debugging is turned off': ('key', 'en', {'apps': [ASSISTANT], 'drops': 'adb_enabled 0', 'asleep': 99, 'says': 'error: closed'}, ['n', *CABLE, 'y', 'n', 'y'], 'It was not possible to confirm that debugging is off',
        lambda s: 'Debugging is off' not in s['screen']),
    'the connection drops when debugging is turned off, and comes back': ('key', 'en', {'apps': [ASSISTANT], 'drops': 'adb_enabled 0', 'says': 'error: closed'}, ['n', *CABLE, 'y', 'n', 'y'], 'Debugging is off',
        lambda s: s['settings'].get('adb_enabled') == '0'),
    'undo cannot see whether an app is there': ('undo', 'es', {**OURS, 'drops': 'pm path ' + ASSISTANT, 'asleep': 1}, ['s', 'n', *CABLE, 's'], 'La TV dejó de responder', lambda s: len(s['apps']) == 3 and s['kept']),
    'the connection drops when looking for the launcher': ('setup', 'pt', {'apps': [LAUNCHER], 'drops': 'pm path ' + LAUNCHER, 'asleep': 1}, ['n', *CABLE, 's'], 'A TV parou de responder', lambda s: not s['theme'] and s['apps'] == [LAUNCHER]),
    'in doubt the theme is not sent': ('setup', 'en', {'apps': [LAUNCHER], 'pm_silent': True}, ['n', *CABLE, 'y', 'n', 'n', 'n', 'y'], 'Open UNDO', lambda s: not s['theme'] and ASSISTANT in s['apps']),
    'another device at the address after the connection drops': ('setup', 'fr', {'drops': 'CHAVE', 'other': 'OTHER9'}, ['n', *CABLE, 'o', 'n', 'n', 'o', '1', KEY], 'Un autre appareil a répondu', lambda s: 'key' not in s),
    'a device without a number after the connection drops': ('undo', 'en', {**OURS, 'drops': 'get secure enabled', 'other': ''}, ['y', 'n', *CABLE, 'y'], 'The TV stopped answering', lambda s: len(s['apps']) == 3 and s['kept']),
    'undo keeps the copy when an app remains': ('undo', 'pt', {**OURS, 'stuck': WEATHER}, ['s', 'n', *CABLE, 's', 's'], 'Depuração desligada', lambda s: s['apps'] == [WEATHER] and s['kept']),
    'the TV sleeps before the list of home screens': ('undo', 'es', {**OURS, 'drops': 'query-activities', 'asleep': 99}, ['s', 'n', *CABLE, 's'], 'La TV dejó de responder', lambda s: len(s['apps']) == 3 and s['kept'] and 'La pantalla original' not in s['screen']),
    'a data folder where files cannot be made': ('setup', 'es', {'no_file': True}, [], 'No se cambió nada', lambda s: 'escribir en su propia carpeta' in s['screen']),
    'a TV that warns with every answer': ('setup', 'pt', {'warns': WARNING}, ['n', *CABLE], 'não entende', lambda s: not s['apps'] and not s['kept'] and 'WARNING: linker' in s['screen'] and 'the end of it' not in s['screen']
        and 'parou de responder' not in s['screen']),
    'a TV that warns after the connection drops': ('setup', 'en', {'drops': 'CHAVE', 'then_warns': WARNING[:60]}, ['n', *CABLE, 'y', 'n', 'n', 'y', '1', KEY], 'does not understand',
        lambda s: 'key' not in s and 'WARNING: linker' in s['screen'] and 'TEST01' not in s['screen'] and '***' in s['screen'].split('does not understand')[1] and 'Another device' not in s['screen']),
    'undo on a TV that begins to warn': ('undo', 'es', {**OURS, 'settings': HELPER, 'drops': 'get secure enabled', 'then_warns': WARNING}, ['s', 'n', *CABLE, 's'], 'no entiende', lambda s: s['settings'] == HELPER and s['kept']),
    'change the key when the TV does not say if the assistant is there': ('key', 'fr', {'apps': [ASSISTANT], 'pm_silent': True}, ['n', *CABLE, 'o'], 'La TV a cessé de répondre', lambda s: 'key' not in s),
    **{f'the connection is lost while an app is installed: {says}': ('setup', 'es', {'install_lost': says}, ['n', *CABLE, 's'], 'La TV dejó de responder', lambda s: s['home'] == STOCK and 'rechazó' not in s['screen'])
       for says in ('', 'Performing Streamed Install', 'adb: failed to install weather.apk: ', "adb.exe: device '127.0.0.1:5555' not found", 'adb: device offline', 'Performing Streamed Install\nadb: connect error for write: closed')},
    **{f'the error comes before the first line of adb: {says}': ('setup', 'en', {'install_lost': says + '\nPerforming Streamed Install'}, ['n', *CABLE, 'y'], 'The TV refused the Weather app. Show this line to whoever helps you: ' + says,
        lambda s: 'stopped answering' not in s['screen'])
       for says in ('cmd: Failure calling service package: Broken pipe (32)', 'adb: failed to install weather.apk: Failure [INSTALL_FAILED_OLDER_SDK]')},
    'a list that Windows wrote': ('setup', 'pt', {'apps': [LAUNCHER], 'leftover': 'config.json\r\nwallpapers/01-dusk-peaks.jpg\r\n'}, ['n', *CABLE, 's', 'n', 'n', 'n', 's'], 'Mudou de ideia?',
        lambda s: sorted(s['theme']) == THEME[2:] and '[OK] Papéis de parede.' in s['screen'] and not s['listed']),
    'the look was not wanted last time': ('setup', 'fr', {'apps': [LAUNCHER], 'leftover': 'no config.json\nwallpapers/01-dusk-peaks.jpg\n'}, ['n', *CABLE, 'o', 'n', 'n', 'n', 'o'], "Vous avez changé d'avis",
        lambda s: sorted(s['theme']) == THEME[2:] and "Pour en voir un, choisissez-le dans « Paramètres du lanceur »" in s['screen'] and "[OK] Fonds d'écran." not in s['screen'] and not s['listed']),
    'the look is not wanted, and the pictures fail': ('setup', 'en', {'apps': [LAUNCHER], 'leftover': '', 'push_fails': True}, ['n', *CABLE, 'y', 'n', 'n', 'n', 'n', 'y'], 'Open UNDO', lambda s: not s['theme'] and s['listed']),
    'an old list that is read-only, new home screen': ('setup', 'en', {'leftover': 'config.json\n', 'locked': True}, ['n', *CABLE, 'y', 'n', 'n', 'n', 'y'], 'Open UNDO', lambda s: sorted(s['theme']) == THEME and not s['listed']),
    'a list that is read-only, home screen already there': ('setup', 'es', {'apps': [LAUNCHER], 'leftover': 'config.json\n', 'locked': True}, ['n', *CABLE, 's', 'n', 'n', 'n', 's'], '¿Cambiaste de idea?',
        lambda s: sorted(s['theme']) == THEME[1:] and not s['listed']),
    'a list that cannot be made': ('setup', 'fr', {'leftover': None}, ['n', *CABLE, 'o'], "Rien n'a été modifié", lambda s: not s['apps'] and 'écrire dans son propre dossier' in s['screen']),
    'giving up between the code and the address': ('setup', 'pt', {}, ['n', *CODE, LEAVES], 'A depuração pode ainda estar ligada', lambda s: not s['apps']),
    'giving up before the code': ('setup', 'es', {}, ['n', '1', LEAVES], 'Deja esa pantalla abierta', lambda s: not s['apps']),
    'a refusal that speaks of closed stays a refusal': ('setup', 'en', {'install_answer': 'INSTALL_FAILED_INTERNAL_ERROR: Session: closed\n'}, ['n', *CABLE, 'y'], 'The TV refused the Weather app', lambda s: 'stopped answering' not in s['screen']),
    'photos, the first time': ('photos', 'en', {**HERE_ALREADY, 'pictures': ODD}, ['n', *CABLE, 'y', 'y'], 'Debugging is off.',
        lambda s: untouched(s, b'1', b'2', b'3', b'4', b'5', b'6') and all(t in s['screen'] for t in ('Pictures in the folder: 7. Photos on the TV: 0.', 'left alone: 1', 'could not open: 1.', '[OK] Photos on the TV: 6', 'Sending 7 of 7', 'My photos'))),
    'photos, the folder is made and waits for them': ('photos', 'pt', {**HERE_ALREADY}, ['', 'n', *CABLE, 's', 's'], '[OK] Fotos na TV: 0', lambda s: untouched(s) and s['folder'] and 'Coloque uma cópia das suas imagens' in s['screen'] and 'Enviando' not in s['screen']
        and 'Minhas fotos' not in s['screen']),
    'photos, no home screen': ('photos', 'es', {'pictures': {'a.jpg': b'1'}}, ['n', *CABLE, 's'], 'La nueva pantalla de inicio todavía no está en esta TV', lambda s: not s['pushes']),
    'photos, an old home screen': ('photos', 'fr', {**HERE_ALREADY, 'pictures': {'a.jpg': b'1'}, 'photos': None}, ['n', *CABLE, 'o'], 'ne connaît pas encore les photos', lambda s: not s['pushes'] and s['settings'] == HELPER),
    'photos, some are gone from the folder': ('photos', 'es', {**HERE_ALREADY, 'pictures': {f'{i}.jpg': b'%d' % i for i in range(3)}, 'photos': sums(*(b'%d' % i for i in range(1, 25)))}, ['n', *CABLE, 's', 's', 's'], '[OK] Fotos en la TV: 3',
        lambda s: untouched(s, b'0', b'1', b'2') and 'no en esta carpeta: 22' in s['screen'] and s['pushes'] == [1]),
    'photos, the ones that are gone may stay': ('photos', 'fr', {**HERE_ALREADY, 'pictures': {'a.jpg': b'1'}, 'photos': sums(b'7', b'8')}, ['n', *CABLE, 'o', 'n', 'o'], '[OK] Photos sur la TV : 3', lambda s: untouched(s, b'1', b'7', b'8')),
    'photos, all off the TV': ('photos', 'en', {**HERE_ALREADY, 'pictures': {}, 'photos': sums(b'7', b'8')}, ['', 'n', *CABLE, 'y', 'y', 'y'], '[OK] Photos on the TV: 0', lambda s: untouched(s) and 'My photos' not in s['screen']),
    'photos, no room for all': ('photos', 'pt', {**HERE_ALREADY, 'pictures': {f'{i}.jpg': b'%d' % i for i in range(9)}, 'most': 4}, ['n', *CABLE, 's', 's'], '[OK] Fotos na TV: 4',
        lambda s: len(s['photos']) == 4 and len(s['pushes']) == 5 and 'Não cabem mais fotos na TV' in s['screen'] and 'não conseguiu abrir' not in s['screen']),
    'photos, the TV is full': ('photos', 'es', {**HERE_ALREADY, 'pictures': {'No sé.jpg': b'1'}, 'disk_full': True}, ['n', *CABLE, 's', 's'], '[OK] Fotos en la TV: 0', lambda s: untouched(s) and 'no caben más fotos' in s['screen']),
    'photos, one that is too big is not sent': ('photos', 'fr', {**HERE_ALREADY, 'pictures': {'huge.png': (40 << 20) + 1, 'a.jpg': b'1'}}, ['n', *CABLE, 'o', 'o'], '[OK] Photos sur la TV : 1', lambda s: untouched(s, b'1') and s['pushes'] == [1] and "pas pu ouvrir : 1" in s['screen']),
    'photos, one cannot be read on the computer': ('photos', 'en', {**HERE_ALREADY, 'pictures': {'taken by another app.jpg': b'7', 'a.jpg': b'1'}, 'held': 'taken by another app.jpg', 'photos': sums(b'7', b'8')}, ['n', *CABLE, 'y', 'y'], '[OK] Photos on the TV: 3',
        lambda s: untouched(s, b'1', b'7', b'8') and 'could not be read on this computer: 1' in s['screen'] and 'not in this folder' not in s['screen']),
    'photos, a folder in there is a link to another': ('photos', 'en', {**HERE_ALREADY, 'pictures': {'album': LINK, 'a.jpg': b'1'}, 'photos': sums(b'7', b'8')}, ['n', *CABLE, 'y', 'y'], '[OK] Photos on the TV: 3',
        lambda s: untouched(s, b'1', b'7', b'8') and 'could not be read on this computer: 1' in s['screen'] and 'not in this folder' not in s['screen']),
    'photos, the connection drops and comes back': ('photos', 'pt', {**HERE_ALREADY, 'pictures': {'a.jpg': b'1', 'b.jpg': b'2', 'c.jpg': b'3'}, 'drops': sums(b'2')[0]}, ['n', *CABLE, 's', 's'], '[OK] Fotos na TV: 3', lambda s: untouched(s, b'1', b'2', b'3')),
    'photos, the connection drops while one is on its way': ('photos', 'fr', {**HERE_ALREADY, 'pictures': {'a.jpg': b'1', 'b.jpg': b'2'}, 'drops': 'b.jpg'}, ['n', *CABLE, 'o', 'o'], '[OK] Photos sur la TV : 2', lambda s: untouched(s, b'1', b'2')),
    'photos, the connection is lost halfway': ('photos', 'es', {**HERE_ALREADY, 'pictures': {'a.jpg': b'1', 'b.jpg': b'2'}, 'drops': sums(b'2')[0], 'asleep': 99}, ['n', *CABLE, 's'], 'La TV dejó de responder', lambda s: 'Fotos en la TV: 2' not in s['screen'] and '[OK] Fotos' not in s['screen']),
    'photos, the TV sleeps before the last count': ('photos', 'en', {**HERE_ALREADY, 'pictures': {'a.jpg': b'1'}, 'after': 'content write', 'drops': 'content query', 'asleep': 99}, ['n', *CABLE, 'y'], 'The TV stopped answering', lambda s: '[OK] Photos' not in s['screen']),
    'photos, a folder that cannot be made': ('photos', 'pt', {'pictures': None}, [], 'gravar na própria pasta', lambda s: not s['pushes']),
    'photos, one was left on its way and there is none to send': ('photos', 'en', {**HERE_ALREADY, 'pictures': {'a.jpg': b'1'}, 'photos': sums(b'1'), 'box': 'x good'}, ['n', *CABLE, 'y', 'y'], '[OK] Photos on the TV: 1', lambda s: untouched(s, b'1') and s['box'] is None and not s['pushes']),
    'photos, one was left on its way and the home screen is gone': ('photos', 'pt', {'pictures': {'a.jpg': b'1'}, 'box': 'x good'}, ['n', *CABLE, 's'], 'nova tela inicial ainda não está nesta TV', lambda s: s['box'] is None and not s['pushes']),
    'undo takes the photos too': ('undo', 'es', {**OURS, 'no_stock': True, 'photos': sums(b'1', b'2'), 'box': 'x good'}, ['s', 'n', *CABLE, 's'], 'La pantalla original', lambda s: len(s['apps']) == 3 and not s['photos'] and s['box'] is None and 'las fotos que enviaste' in s['screen']),
    'an update while the screensaver is on': ('setup', 'en', {'apps': [LAUNCHER], 'dreams': True}, ['n', *CABLE, 'y', 'n', 'n', 'n', 'y'], 'Open UNDO', lambda s: len(s['apps']) == 3),
    'undo while the screensaver is on': ('undo', 'es', {**OURS, 'dreams': True}, ['s', 'n', *CABLE, 's', 's'], 'La TV volvió', lambda s: not s['apps']),
    'undo, no': ('undo', 'pt', {}, ['n'], 'Nada foi mudado', lambda s: True),
}
# The same installer again, on the TV as the first time left it: (what changed on the TV, the answers, a text of the end, what must be true).
AGAIN = {
    'the connection is lost among the wallpapers': ({'gone': 0}, ['n', *CABLE, 'y', 'n', 'n', 'n', 'y'], 'Open UNDO', lambda s: sorted(s['theme']) == THEME),
    'the answer of the home screen is lost, nothing is erased': ({'install_unheard': ''}, ['n', *CABLE, 's', 'n', 'n', 'n', 'n', 's'], '¿Cambiaste de idea?', lambda s: sorted(s['theme']) == THEME[1:] and 'Para ver uno, elígelo en "Ajustes del lanzador"' in s['screen'] and '[OK] Fondos de pantalla.' not in s['screen']),
    'the answer of the home screen is lost, the look is wanted': ({'install_unheard': ''}, ['n', *CABLE, 's', 's', 'n', 'n', 'n', 's'], 'Mudou de ideia?', lambda s: sorted(s['theme']) == THEME),
    'the look is not wanted, and the pictures fail': ({'push_fails': False}, ['n', *CABLE, 'y', 'n', 'n', 'n', 'y'], 'Open UNDO',   # not asked again, and not forgotten
        lambda s: sorted(s['theme']) == THEME[1:] and 'To see one, choose it in "Launcher settings"' in s['screen'] and not s['listed']),
    'photos, the first time': ({'pictures': {'other name.jpg': b'1', 'b.jpg': b'2', 'new.jpg': b'9'}, 'pushes': []}, ['n', *CABLE, 'y', 'y', 'y'], '[OK] Photos on the TV: 3',
        lambda s: untouched(s, b'1', b'2', b'9') and 'not in this folder: 4' in s['screen'] and s['pushes'] == [1]),
    'photos, the connection is lost halfway': ({'gone': 0, 'pushes': []}, ['n', *CABLE, 's', 's'], '[OK] Fotos en la TV: 2', lambda s: untouched(s, b'1', b'2')),
    'photos, the folder is made and waits for them': ({'pictures': {'a.jpg': b'1'}}, ['n', *CABLE, 's', 's'], '[OK] Fotos na TV: 1', lambda s: untouched(s, b'1')),
    'android 11, Portuguese, network debugging, no key': ({}, ['n', *CABLE, 's', 'n', 'n', 'n', 's'], 'Mudou de ideia?', lambda s: sorted(s['theme']) == THEME),   # all there: nothing is sent or asked
}
# Installs and undoes on the same TV: it must end as it began.
ROUND_TRIP = ['android 13, English', 'Fire OS 8', 'other accessibility helpers stay']


def bash():
    # On Windows, plain "bash" may be the one of WSL.
    return r'C:\Program Files\Git\bin\bash.exe' if WINDOWS else os.environ.get('TEST_BASH', 'bash')


def fill(kind, repo, pictures):
    """Puts these in the folder of the person's photos, in place of what was there; a number is a file with nothing but that size, and LINK a link to a folder outside."""
    folder = os.path.join(repo, 'photos')
    if pictures is None:
        open(folder, 'w').close()   # a file where the folder should be
        return
    shutil.rmtree(folder, ignore_errors=True)
    os.makedirs(folder)
    for name, data in pictures.items():
        if kind == 'sh' and WINDOWS:
            name = re.sub(r"['\[\]]", '', name)   # as in prepare
        file = os.path.join(folder, *name.split('/'))
        os.makedirs(os.path.dirname(file), exist_ok=True)
        if data is LINK:
            away = os.path.join(os.path.dirname(repo), 'pictures elsewhere')
            os.makedirs(away, exist_ok=True)
            with open(os.path.join(away, 'c.jpg'), 'wb') as f:
                f.write(b'7')
            _winapi.CreateJunction(away, file) if WINDOWS else os.symlink(away, file)
            continue
        with open(file, 'wb') as f:
            f.truncate(data) if isinstance(data, int) else f.write(data)


@contextlib.contextmanager
def held(file):
    """Another program has the file, and nobody else can read it."""
    if not WINDOWS:
        os.chmod(file, 0)
        yield
        return
    import ctypes
    from ctypes import wintypes
    kernel = ctypes.WinDLL('kernel32')
    kernel.CreateFileW.restype, kernel.CreateFileW.argtypes = wintypes.HANDLE, [wintypes.LPCWSTR, wintypes.DWORD, wintypes.DWORD, wintypes.LPVOID, wintypes.DWORD, wintypes.DWORD, wintypes.HANDLE]
    kernel.CloseHandle.argtypes = [wintypes.HANDLE]
    handle = kernel.CreateFileW(file, 0x80000000, 0, None, 3, 0, None)   # to read, shared with nobody, only if it is there
    assert handle not in (None, wintypes.HANDLE(-1).value)
    try:
        yield
    finally:
        kernel.CloseHandle(handle)


def prepare(kind, place, tv):
    """A copy of the installer with empty apps, and the pretend TV beside it."""
    # Git Bash does not translate a path with ' or [ for the Windows programs behind the pretend TV: there, the .sh gets an easier one.
    repo = os.path.join(place, 'a folder with é & spaces' if kind == 'sh' and WINDOWS else "it's a folder with é & spaces [1]")
    os.makedirs(os.path.join(repo, 'apks'))
    shutil.copytree(os.path.join(ROOT, 'tools'), os.path.join(repo, 'tools'))
    for app in ('assistant', 'launcher', 'weather'):
        open(os.path.join(repo, 'apks', app + '.apk'), 'w').close()
    for folder, _, files in os.walk(os.path.join(ROOT, 'theme')):
        target = os.path.join(repo, os.path.relpath(folder, ROOT))
        os.makedirs(target)
        for f in files:
            open(os.path.join(target, f), 'w').close()
    state = {'kind': 'tv', 'sdk': 33, 'home': STOCK, 'apps': [], 'theme': [], 'photos': [], 'box': None, 'pushes': [], 'unknown': [], 'settings': {'assistant': OLD_VOICE}, **RSA, **{k: v for k, v in tv.items() if k != 'pictures'}}
    if 'pictures' in tv:
        fill(kind, repo, tv['pictures'])
    with open(os.path.join(place, 'tv.json'), 'w', encoding='utf-8') as f:
        json.dump(state, f)
    fake = os.path.join(HERE, 'fake_tv.py')
    with open(os.path.join(place, 'adb.cmd'), 'w') as f:
        f.write(f'@"{sys.executable}" "{fake}" %*\n')
    with open(os.path.join(place, 'adb'), 'w', newline='\n') as f:
        f.write(f'#!/bin/sh\nexec "{sys.executable}" "{fake}" "$@"\n'.replace('\\', '/'))
    os.chmod(os.path.join(place, 'adb'), 0o755)
    data = os.path.join(repo, 'data')
    if tv.get('no_data'):
        open(data, 'w').close()   # a file where the folder should be
    if tv.get('no_file'):
        os.makedirs(os.path.join(data, 'platform-tools.zip'))   # a folder where a file should be
    if tv.get('before'):
        os.makedirs(data)
        with open(os.path.join(data, 'before-TEST01.json'), 'w') as f:
            json.dump({'homeScreen': tv['before'], 'assistant': OLD_VOICE, 'screensaver': 'null'}, f)
        with open(os.path.join(data, 'before-TEST01.txt'), 'w', newline='\n') as f:
            f.write(f'homeScreen={tv["before"]}\nassistant={OLD_VOICE}\nscreensaver=null\n')
    if 'leftover' in tv:
        os.makedirs(data)
        file = os.path.join(data, 'theme-TEST01.txt')
        if tv['leftover'] is None:
            os.makedirs(os.path.join(file, 'x'))   # a folder where the list should be
        else:
            with open(file, 'w', newline='') as f:
                f.write(tv['leftover'])
        if tv.get('locked'):
            os.chmod(file, 0o444)
    if tv.get('download'):
        # What an interrupted extraction leaves behind, and the file that arrives in place of Google's.
        for half in ('new/platform-tools', 'platform-tools'):
            os.makedirs(os.path.join(data, half))
            open(os.path.join(data, half, 'half'), 'w').close()
        with open(os.path.join(place, 'download.zip'), 'w') as f:
            f.write('<html>Log in to the hotel Wi-Fi</html>')
        if tv['download'] == 'good':
            with zipfile.ZipFile(os.path.join(place, 'download.zip'), 'w') as z:
                z.writestr('platform-tools/adb.exe', 'not a program')
                with open(os.path.join(place, 'adb')) as f:
                    z.writestr(zipfile.ZipInfo('platform-tools/adb'), f.read())
                z.getinfo('platform-tools/adb').external_attr = 0o755 << 16
        # The only adb on the PATH is too old to be used, and curl gives the file above.
        os.makedirs(os.path.join(place, 'bin'))
        tools = {'adb': 'echo Version 29.0.0', 'curl': 'while [ "$1" != -o ]; do shift; done; cp "$DOWNLOAD" "$2"'}
        if WINDOWS:   # not every Git Bash has unzip
            tools['unzip'] = f'exec "{sys.executable}" -c "import sys, zipfile; zipfile.ZipFile(sys.argv[2]).extractall(sys.argv[4])" "$@" 2>/dev/null'.replace('\\', '/')
        for name, code in tools.items():
            with open(os.path.join(place, 'bin', name), 'w', newline='\n') as f:
                f.write(f'#!/bin/sh\n{code}\n')
            os.chmod(os.path.join(place, 'bin', name), 0o755)
        with open(os.path.join(place, 'path.sh'), 'w', newline='\n') as f:
            f.write('PATH=$(cd "$(dirname "$DOWNLOAD")/bin" && pwd):$PATH\n')
    return repo


def play(kind, place, repo, script, language, answers):
    env = {**os.environ, 'FAKE_TV': os.path.join(place, 'tv.json'), 'PYTHONIOENCODING': 'utf-8'}
    text = ''.join(a + '\n' for a in answers if kind == 'ps1' or a != LEAVES)   # the .sh finds the end of the answers
    download = os.path.join(place, 'download.zip')
    download = download if os.path.exists(download) else ''
    if kind == 'sh':
        env.update(BETTER_TV_ADB=place.replace('\\', '/') + '/adb', MSYS2_ARG_CONV_EXCL='/data/local;content;am ;cmd ;settings ;rm ;mkdir;pm ;getprop;input;true;echo', LC_ALL='C.UTF-8' if sys.platform != 'darwin' else 'en_US.UTF-8')
        if download:
            del env['BETTER_TV_ADB']
            env.update(DOWNLOAD=download.replace('\\', '/'), BASH_ENV=place.replace('\\', '/') + '/path.sh')
        name = script if script in ('undo', 'photos') else 'setup'
        command = [bash(), f'{repo}/tools/{name}.sh'.replace('\\', '/'), '--language=' + language] + (['--key-only'] if script == 'key' else [])
        r = subprocess.run(command, input=text.encode(), capture_output=True, env=env, timeout=150)
    else:
        file = os.path.join(place, 'answers.txt')
        with open(file, 'w', encoding='utf-8') as f:
            f.write(text)
        name = script if script in ('undo', 'photos') else 'setup'
        command = ['powershell', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', os.path.join(HERE, 'read_host.ps1'), '-Script', os.path.join(repo, 'tools', name + '.ps1'),
                   '-Answers', file, '-Language', language] + (['-Download', download] if download else ['-Adb', os.path.join(place, 'adb.cmd')]) + (['-KeyOnly'] if script == 'key' else []) + (['-Dead'] if json.load(open(env['FAKE_TV'], encoding='utf-8')).get('dies') else [])
        r = subprocess.run(command, capture_output=True, env=env, timeout=150)
    output = (r.stdout + r.stderr).decode('utf-8', 'replace')
    if kind == 'ps1' and 'LEFT:' not in output:
        output += '\nunexpected end of the script'
    with open(os.path.join(place, 'tv.json'), encoding='utf-8') as f:
        state = json.load(f)
    state['screen'] = output
    state['folder'] = os.path.isdir(os.path.join(repo, 'photos'))
    state['listed'] = os.path.exists(os.path.join(repo, 'data', 'theme-TEST01.txt'))
    state['kept'] = os.path.isfile(os.path.join(repo, 'data', 'before-TEST01.' + ('txt' if kind == 'sh' else 'json')))
    return output, state


def texts(language):
    with open(os.path.join(ROOT, 'tools', language + '.txt'), encoding='utf-8-sig') as f:
        lines = [line.strip() for line in f if line.strip()]
    assert len(lines) % 2 == 0, language
    return dict(zip(lines[::2], lines[1::2]))


def problems(output, state, language, end, right, pictures=None):
    if end not in output:
        yield f'the text "{end}" is missing'
    if not right(state):
        yield 'the TV did not end as expected: ' + json.dumps({k: v for k, v in state.items() if not k.startswith('rsa') and k != 'screen'})
    known = {} if language == 'en' else texts({'pt': 'portuguese', 'es': 'spanish', 'fr': 'french'}[language])
    told = sum(output.count(known.get(e, e)) for e in ENDS)
    if told != bool(state.get('reached')):
        yield f'how debugging was left is said {told} times'
    if state['unknown']:
        yield f'commands the TV does not know: {state["unknown"]}'
    if 'NO ANSWER' in output or re.search('LEFT:[1-9]', output):
        yield 'questions and answers do not match'
    if KEY in output:
        yield 'the key appears on the screen'
    if state['box'] is not None and not state.get('gone'):
        yield 'a photo stayed on its way'
    for name in {part for file in pictures or {} for part in re.split('[/.]', file) if len(part) > 3}:
        if name in output:
            yield f'the name of a photo appears on the screen: {name}'
    if re.search(r'line \d+:|unexpected|command not found', output):
        yield 'a script error'
    if language != 'en':
        yield from (f'left in English: {k}' for k in texts('portuguese') if len(k) > 14 and '{' not in k and k in output)


def check(kind, name):
    script, language, tv, answers, end, right = CASES[name]
    with tempfile.TemporaryDirectory() as place:
        repo = prepare(kind, place, tv)
        with held(os.path.join(repo, 'photos', tv['held'])) if 'held' in tv else contextlib.nullcontext():
            output, state = play(kind, place, repo, script, language, answers)
        found = list(problems(output, state, language, end, right, tv.get('pictures')))
        if name in AGAIN and not found:
            changes, answers, end, right = AGAIN[name]
            pictures = changes.get('pictures', tv.get('pictures'))
            if pictures is not None:
                fill(kind, repo, pictures)
            state['settings'].pop('adb_enabled', None)
            with open(os.path.join(place, 'tv.json'), 'w', encoding='utf-8') as f:
                json.dump({**state, 'on': None, **changes, 'pictures': None}, f)
            output, state = play(kind, place, repo, script, language, answers)
            found = [f'the second time: {f}' for f in problems(output, state, language, end, right, pictures)]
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
    for f in ('common.ps1', 'setup.ps1', 'undo.ps1', 'photos.ps1', 'common.sh', 'setup.sh', 'undo.sh', 'photos.sh'):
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
        results = [check_texts()] + list(pool.map(lambda x: check(*x), [(k, n) for k in kinds for n in CASES if n.split(':')[0] not in {'ps1', 'sh'} - {k} and (not words or any(w in n for w in words))]))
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
