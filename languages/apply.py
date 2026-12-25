"""Puts languages/*.txt into the three apps. Every [section] is checked line by line against the English or Portuguese text."""
import re, glob, os, sys
sys.stdout.reconfigure(encoding='utf-8')
R = re.compile(r'<string name="([^"]+)"([^>]*)>(.*?)</string>', re.S)
DIR = {'zh': 'zh-rCN'}
OURS = 'zz_languages.xml'
bad = 0
def fail(*a):
    global bad; bad += 1; print('ERROR', *a)
def strings(d, ours=True):
    k = {}
    for f in sorted(glob.glob(d + '/*.xml')):
        if not ours and f.endswith(OURS): continue
        for n, a, v in R.findall(open(f, encoding='utf-8').read()):
            if 'translatable="false"' not in a: k[n] = v
    return k
def marks(s): return sorted(re.findall(r'%\d\$[-+0-9.]*[a-z]|%%', s))
def order(app):  # what six of the older translations all lack, in the file's order
    b = f'{app}/app/src/main/res/values'
    base = strings(b)
    langs = ['es', 'it', 'ko', 'ru', 'tr']
    have = [strings(b + '-' + l, False) for l in langs]
    core = [k for k in base if not any(k in h for h in have)]
    if app == 'launcher':
        # Written in this order in the files: the language and the topics close the list.
        core = [k for k in core if not k.startswith(('language_', 'lunar_', 'wallpaper_names', 'saver_window'))] + ['language_label', 'language_help', 'language_tv', 'saver_window']
    return base, core
def xml(s):
    s = re.sub(r"(?<!\\)'", r"\\'", s)
    s = s.replace('&', '&amp;').replace('<', '&lt;')
    return s
L = {a: order(a) for a in ('launcher', 'weather')}
pt = open('assistant/app/src/main/assets/lingua/pt.txt', encoding='utf-8').read().split('\n')[:-1]
JOBS = 'up down mute unmute pause play next prev tomorrow nextweek week today time date weather forecast rain rainnext coin dice off warn left cancel notes wipe remove note quiz story luck youtube settings open yes fresh known later mine sum plus minus times over remind doubt reminder scene saver fireworks fish snake wallpaper surprise named please'.split()
for f in sorted(glob.glob('languages/*.txt')):
    lang = os.path.basename(f)[:-4]
    sec, cur = {}, None
    for n, line in enumerate(open(f, encoding='utf-8').read().split('\n'), 1):
        if re.fullmatch(r'\[[A-Z]+\]', line): cur = sec.setdefault(line[1:-1], [])
        elif re.fullmatch(r'@\d+', line):
            if len(cur) != int(line[1:]): fail(lang, f'line {n}: {line} but there are {len(cur)}'); break
        elif line: cur.append(line)
    a = sec['A']
    if len(a) != len(pt): fail(lang, 'assistant', len(a), 'of', len(pt))
    for i, (p, t) in enumerate(zip(pt, a), 1):
        if marks(p) != marks(t): fail(lang, 'assistant', i, p, '=>', t)
        if p.startswith(' ') != t.startswith(' ') and i != 5: fail(lang, 'space', i, t)
    jobs = [l.split('|')[0] for l in sec['F']]
    if jobs != JOBS: fail(lang, 'phrases', set(JOBS) ^ set(jobs) or 'order')
    ch = [c for l in sec['N'] for c in l.split('|')]
    if len(ch) != 60 or [len(l.split('|')) for l in sec['N']] != [15] * 4: fail(lang, 'channels', [len(l.split('|')) for l in sec['N']])
    q = 'assistant/app/src/main/assets/lingua/' + lang
    for end, lines in (('', a), ('-frases', sec['F']), ('-canais', ch)):
        open(q + end + '.txt', 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')
    if lang == 'en': continue
    for app, s, x in (('launcher', 'L', 'X'), ('weather', 'C', 'CX')):
        base, core = L[app]
        lines = sec[s]
        extra = dict(l.split('=', 1) for l in sec.get(x, []))
        out = {}
        topics = []
        if app == 'launcher': topics = lines[-1].split('|'); lines = lines[:-1]
        if len(lines) != len(core): fail(lang, app, len(lines), 'of', len(core))
        d = f'{app}/app/src/main/res/values-{DIR.get(lang, lang)}'
        have = strings(d, False) if os.path.isdir(d) else {}
        for k, t in list(zip(core, lines)) + list(extra.items()):
            if k not in base: fail(lang, 'name', k); continue
            if marks(base[k]) != marks(t): fail(lang, app, k, base[k], '=>', t)
            if k not in have: out[k] = t
        if app == 'launcher' and len(topics) != 10: fail(lang, 'topics', len(topics))
        os.makedirs(d, exist_ok=True)
        body = ''.join(f'    <string name="{k}">{xml(v)}</string>\n' for k, v in out.items())
        if topics: body += '    <string-array name="panel_topics">\n' + ''.join(f'        <item>{xml(t)}</item>\n' for t in topics) + '    </string-array>\n'
        open(f'{d}/{OURS}', 'w', encoding='utf-8', newline='\n').write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + body + '</resources>\n')
        left = [k for k in base if k not in out and k not in have and not k.startswith(('race_', 'shamsi_', 'lunar_', 'festival_', 'storage_'))]
        print(lang, app, len(out), 'texts;', 'still in English:', ' '.join(left) or '-')
print('errors:', bad); sys.exit(bad > 0)
