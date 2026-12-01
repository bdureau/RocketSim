#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Génère les fichiers de traduction Java (ResourceBundle) à partir des tables
core_texts.py et ui_texts.py, puis vérifie :
  - que chaque clé utilisée dans le code (tr("...")) existe ;
  - que les marqueurs String.format (%s, %.2f, ...) sont identiques dans les 5 langues.

Usage : python3 tools/i18n/generate_bundles.py
Sortie : rocket-core/src/main/resources/fr/rocketsim/core/i18n/messages[_xx].properties
Pour ajouter une langue : ajouter une colonne aux tables et à LANGS, puis à I18n.SUPPORTED.
"""
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
sys.path.insert(0, HERE)
import core_texts  # noqa: E402
import ui_texts  # noqa: E402

LANGS = ['en', 'fr', 'es', 'de', 'it']
OUT = os.path.join(ROOT, 'rocket-core', 'src', 'main', 'resources', 'fr', 'rocketsim', 'core', 'i18n')
FMT = re.compile(r'%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[a-zA-Z%]')


def escape(v):
    out = []
    for ch in v:
        if ch == '\\':
            out.append('\\\\')
        elif ch == '\n':
            out.append('\\n')
        elif ord(ch) > 126:
            out.append('\\u%04x' % ord(ch))
        else:
            out.append(ch)
    s = ''.join(out)
    if s.startswith(' '):
        s = '\\' + s  # espace initial significatif
    return s


def main():
    table = {}
    table.update(core_texts.T)
    table.update(ui_texts.T)
    usage = core_texts.USAGE
    errors = []
    for k, v in table.items():
        if len(v) != len(LANGS):
            errors.append(f'{k}: {len(v)} langues au lieu de {len(LANGS)}')
            continue
        ref = [m for m in FMT.findall(v[0]) if m not in ('%n', '%%')]
        for lang, txt in zip(LANGS, v):
            got = [m for m in FMT.findall(txt) if m not in ('%n', '%%')]
            if got != ref:
                errors.append(f'{k} [{lang}]: marqueurs {got} != {ref}')

    # Clés utilisées dans le code Java
    used = set()
    for base in ('rocket-core/src/main/java', 'rocket-desktop/src/main/java'):
        for d, _, files in os.walk(os.path.join(ROOT, base)):
            for f in files:
                if f.endswith('.java'):
                    src = open(os.path.join(d, f), encoding='utf-8').read()
                    used.update(re.findall(r'\btr\("([^"]+)"', src))
    prefixes = {'mode.': ['NONE', 'TVC', 'FINS', 'HYBRID'], 'method.': ['LQR', 'POLE_PLACEMENT'],
                'profile.': ['FLAT_PLATE', 'SYMMETRIC_AIRFOIL', 'DOUBLE_WEDGE'],
                'event.': ['IGNITION', 'LIFTOFF', 'RAIL_EXIT', 'MAX_Q', 'BURNOUT', 'INSTABILITY', 'APOGEE', 'GROUND_HIT', 'TIMEOUT']}
    for p, names in prefixes.items():
        used.discard(p)
        used.update(p + n for n in names)
    missing = sorted(k for k in used if k not in table and k != 'cli.usage')
    for k in missing:
        errors.append(f'clé absente des tables : {k}')
    unused = sorted(k for k in table if k not in used and not k.startswith('kind.') and k != 'cli.usage')
    if errors:
        print('ERREURS :')
        for e in errors:
            print('  ' + e)
        sys.exit(1)

    os.makedirs(OUT, exist_ok=True)
    for i, lang in enumerate(LANGS):
        name = 'messages.properties' if lang == 'en' else f'messages_{lang}.properties'
        with open(os.path.join(OUT, name), 'w', encoding='ascii', newline='\n') as fh:
            fh.write(f'# RocketSim 6-DOF - {lang} - fichier GENERE par tools/i18n/generate_bundles.py, ne pas editer\n')
            for k in sorted(list(table) + ['cli.usage']):
                if k == 'cli.usage':
                    fh.write(f'cli.usage={escape(usage[lang])}\n')
                else:
                    fh.write(f'{k}={escape(table[k][i])}\n')
    print(f'{len(table)} clés x {len(LANGS)} langues écrites dans {OUT}')
    if unused:
        print('Clés non utilisées par le code :', ', '.join(unused))


if __name__ == '__main__':
    main()
