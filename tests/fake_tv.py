"""A pretend adb with a pretend TV behind it, for the installer's tests. Its state is the JSON file named in FAKE_TV; every call goes to a .log beside it."""
import base64, hashlib, json, os, re, sys

APPS = {'assistant': 'br.tv.agente', 'weather': 'br.tv.clima', 'launcher': 'com.gathin.tvhome'}
STOCK = 'com.google.android.apps.tv.launcherx/.home.HomeActivity'
s = {}


def oaep_open(box):
    """Undoes RSA-OAEP with SHA-1, as the assistant does on the TV."""
    n, d = int(s['rsa_n'], 16), int(s['rsa_d'], 16)
    em = pow(int.from_bytes(box, 'big'), d, n).to_bytes(256, 'big')

    def mask(seed, size):
        out = b''.join(hashlib.sha1(seed + i.to_bytes(4, 'big')).digest() for i in range(size // 20 + 1))
        return out[:size]
    seed = bytes(a ^ b for a, b in zip(em[1:21], mask(em[21:], 20)))
    block = bytes(a ^ b for a, b in zip(em[21:], mask(seed, 235)))
    assert em[0] == 0 and block[:20] == hashlib.sha1(b'').digest(), 'not OAEP'
    return block[20:].lstrip(b'\0')[1:].decode()


PHOTOS = 'content://com.gathin.tvhome.theme/photos'
BOX = '/data/local/tmp/better-tv'


def photos(c):
    """The person's own photos, which the home screen keeps by the sum of the file that came. s['photos'] is None in a home screen that does not know them."""
    known = 'com.gathin.tvhome' in s['apps'] and s['photos'] is not None
    if c == f'rm -rf {BOX}':
        s['box'] = None
        return ''
    if c == f'mkdir {BOX} && chmod 700 {BOX} && echo made':
        if s['box'] is not None:
            return f"mkdir: '{BOX}': File exists"
        s['box'] = ''
        return 'made'
    if c == f'rm -f {BOX}/photo':
        s['box'] = '' if s['box'] is not None else None
        return ''
    if c == f'content query --uri {PHOTOS}':
        return '\n'.join(f'Row: {i} photo={p}' for i, p in enumerate(['ready'] + s['photos'])) if known else 'No result found.'
    if m := re.match(rf'content delete --uri {PHOTOS}(?:/([0-9a-f]{{64}}))?$', c):
        if known:
            s['photos'] = [p for p in s['photos'] if m[1] and p != m[1]]
        return ''
    if m := re.match(rf'content write --uri {PHOTOS}/([0-9a-f]{{64}}) < {BOX}/photo$', c):
        if not s['box']:
            return f"/system/bin/sh: can't open {BOX}/photo: No such file or directory"
        if len(s['photos']) >= s.get('most', 200):
            return 'Error while accessing provider:com.gathin.tvhome.theme\njava.io.FileNotFoundException: no more room for photos\n\tat android.database.DatabaseUtils.readException'
        # What did not arrive whole, or does not open, is dropped without a word: whoever sent it asks afterwards.
        came, opens = s['box'].split()
        if came == m[1] and opens == 'good':
            s['photos'].append(came)
        return ''


def one(c):
    """One command inside the TV."""
    if c == 'true':
        return ''
    if (answer := photos(c)) is not None:
        return answer
    if c.startswith('echo '):
        return c[5:]
    if c.startswith('getprop'):
        return str(s['sdk']) if 'sdk' in c else 'Test & Stick' if 'model' in c else s.get('serial', 'TEST01') if 'serialno' in c else '13'
    if c == 'pm list features':
        return 'feature:' + {'tv': 'android.software.leanback', 'fire': 'amazon.hardware.fire_tv', 'box': 'android.hardware.wifi', 'phone': 'android.hardware.telephony'}[s['kind']]
    if m := re.match(r'settings get secure (\S+)$', c):
        return s['settings'].get(m[1], 'null')
    if m := re.match(r"settings put (?:secure|global) (\S+) '?([^']+)'?$", c):
        if not (s.get('no_accessibility') and m[1].startswith('enabled_acc')):
            s['settings'][m[1]] = m[2]
        return ''
    if m := re.match(r'settings delete secure (\S+)$', c):
        s['settings'].pop(m[1], None)
        return 'Deleted 1 rows'
    if c.startswith('cmd package resolve-activity'):
        return 'priority=0 isDefault=true\n' + s['home']
    if m := re.match(r'cmd package set-home-activity --user 0 (\S+)$', c):
        if not s.get('stubborn'):
            s['home'] = m[1]
        return 'Success'
    if c.startswith('cmd package query-activities'):
        return '2 activities found:\n  priority=0\n  com.gathin.tvhome/.MainActivity\n  com.android.tv.settings/.system.FallbackHome' + ('' if s.get('no_stock') else '\n  ' + STOCK)
    if m := re.match(r'cmd role add-role-holder --user 0 android.app.role.ASSISTANT (\S+)$', c):
        s['settings']['assistant'] = m[1] + '/.X'
        return ''
    if m := re.match(r'pm path (\S+)( \|\| \(pm path android > /dev/null && echo none\))?$', c):
        return 'package:/data/app/x.apk' if m[1] in s['apps'] and not s.get('pm_silent') else 'none' if m[2] and not s.get('pm_silent') else ''
    if m := re.match(r'content write --uri content://com\.gathin\.tvhome\.theme/(\S+) < /data/local/tmp/theme\.tmp$', c):
        if s.get('push_fails') or not s.get('pushed'):
            return "/system/bin/sh: can't open /data/local/tmp/theme.tmp: No such file or directory"
        s['theme'].append(m[1])
        return ''
    if 'PUBLICA' in c:
        n = base64.b64encode(int(s['rsa_n'], 16).to_bytes(256, 'big')).decode()
        return f'Broadcast completed: result=0, data="{n}:AQAB"'
    if m := re.search(r"CHAVE --es empresa ([a-z]+) --es dados '([^']+)'$", c):
        s['key'] = [m[1], oaep_open(base64.b64decode(m[2]))]
        return f'Broadcast completed: result=0, data="GUARDADA {s.get("key_answer", "ACEITA")}"'
    if c == 'rm -f /data/local/tmp/theme.tmp':
        s['pushed'] = False
        return ''
    if c == 'input keyevent WAKEUP':
        s['dreams'] = False
        return ''
    if re.match(r'(am force-stop|am start|input keyevent HOME)', c):
        return ''
    s['unknown'].append(c)
    return 'sh: not found'


def run(a):
    if a[0] in ('--one-device', 'kill-server', 'disconnect'):
        return ''
    if a[0] == 'pair':
        good = a[1].endswith(':37123') and a[2] == '123456'
        s['reached'] = s.get('reached') or good
        return f'Successfully paired to {a[1]} [guid=adb-X]' if good else 'Failed: Unable to start pairing client.'
    if a[0] == 'mdns':
        return 'List of discovered mdns services' + ('\nadb-X\t_adb-tls-connect._tcp\t127.0.0.1:43211' if s.get('mdns') else '')
    if a[0] == 'connect':
        if s.get('gone'):
            s['gone'] -= 1
            return f'failed to connect to {a[1]}'
        if s['settings'].get('adb_enabled') == '0' or a[1] not in ('127.0.0.1:43211', '127.0.0.1:5555'):
            return f'cannot connect to {a[1]}: refused'
        s['on'] = a[1]
        return 'connected to ' + a[1]
    if a[0] != '-s':
        s['unknown'].append(' '.join(a))
        return 'adb: unknown command'
    if a[2] == 'shell' and s.get('after', '') in a[3]:
        s.pop('after', None)
    if a[2] in ('shell', 'push') and 'after' not in s and s.get('drops', '\0') in a[3]:
        # The connection falls once, before this command. "asleep" is how many times the TV then refuses to connect, "says" what adb answers
        # meanwhile, "other" the number of the device found at the address afterwards, "then_warns" a line that comes with every answer from then on, and "after" a command that must come first.
        del s['drops']
        s['on'], s['gone'] = None, s.get('asleep', 0)
        s['serial'] = s.get('other', 'TEST01')
        s['warns'] = s.get('then_warns', '')
    if a[2] == 'shell' and s.get('on') is None and 'says' in s:
        return s['says']
    if a[1] != s.get('on'):
        return f"error: device '{a[1]}' not found"
    if s.get('dies') and a[2] == 'shell' and 'adb_enabled 0' in a[3]:
        # The TV goes off right after its first word, before obeying the rest.
        s['on'], s['gone'] = None, 99
        return one(a[3].split(';')[0])
    if a[2] == 'get-state':
        s['reached'] = True
        return 'device'
    if a[2] == 'push' and s.get('push_fails'):
        return 'adb: failed to copy: No space left on device'
    if a[2] == 'push' and a[4] == BOX + '/photo':
        if s['box'] is None or not os.path.isfile(a[3]):
            return f"adb: error: cannot stat '{a[3]}': No such file or directory"
        if s.get('disk_full'):
            return f"adb: error: failed to copy '{a[3]}' to '{a[4]}': remote couldn't create file: No space left on device"
        with open(a[3], 'rb') as f:
            data = f.read()
        s['pushes'].append(len(data))
        s['box'] = hashlib.sha256(data).hexdigest() + (' bad' if data.startswith(b'BAD') else ' good')
        return a[3] + ': 1 file pushed, 0 skipped.'
    if a[2] == 'push':
        s['pushed'] = os.path.isfile(a[3]) and a[4] == '/data/local/tmp/theme.tmp'
        return a[3] + ': 1 file pushed, 0 skipped.' if s['pushed'] else 'error: no such file'
    if a[2] == 'install':
        for option in a[3:-1]:
            if option != '-r' and not (option == '--force-queryable' and s['sdk'] >= 30):
                return 'Error: Unknown option ' + option
        if 'install_lost' in s:
            return s['install_lost']
        if s.get('install_answer') and s.get('install_fails', '') in a[-1]:
            return 'adb: failed to install: Failure [' + s['install_answer'] + ']'
        if not os.path.isfile(a[-1]):
            return 'error: no such file'
        app = os.path.splitext(os.path.basename(a[-1]))[0]
        if s.get('dreams') and app == 'launcher':   # its screensaver ends with it, and the TV goes to sleep
            s['on'], s['gone'] = None, 99
        if APPS[app] not in s['apps']:
            s['apps'].append(APPS[app])
        if s.get('install_unheard') == app:   # it is installed, but the answer is lost on the way
            return ''
        return 'Performing Streamed Install\nSuccess'
    if a[2] == 'uninstall':
        if a[3] == s.get('stuck'):
            return 'Failure [DELETE_FAILED_INTERNAL_ERROR]'
        s['apps'].remove(a[3])
        if s.get('dreams') and a[3] == APPS['launcher']:
            s['on'], s['gone'] = None, 99
        return 'Success'
    if a[2] == 'shell':
        return '\n'.join(filter(None, [s.get('warns')] + [one(c.strip()) for c in a[3].split(';')]))
    s['unknown'].append(' '.join(a))
    return 'adb: unknown command'


if __name__ == '__main__':
    file = os.environ['FAKE_TV']
    with open(file, encoding='utf-8') as f:
        s = json.load(f)
    assert sys.argv[1] == '-P' and sys.argv[2] == '5138', sys.argv
    with open(file + '.log', 'a', encoding='utf-8') as f:
        f.write(' | '.join(sys.argv[3:]) + '\n')
    answer = run(sys.argv[3:])
    with open(file, 'w', encoding='utf-8') as f:
        json.dump(s, f)
    print(answer)
