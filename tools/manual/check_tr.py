import json, re, sys, importlib.util
lang=sys.argv[1]
spec=importlib.util.spec_from_file_location('m', f'/tmp/manual/tr_{lang}.py'); m=importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
EN=json.load(open('/tmp/manual/strings_en.json',encoding='utf-8')); S=m.S
print(lang, 'entries', len(S), '/', len(EN))
assert len(S)==len(EN), 'nombre différent'
bad=0
for i,(e,t) in enumerate(zip(EN,S)):
    te=re.findall(r'⟦[^⟧]+⟧',e); tt=re.findall(r'⟦[^⟧]+⟧',t)
    if not set(te)<=set(tt): print(i,'TOKENS',te,tt); bad+=1
    if e.count('**')!=t.count('**') or e.count('`')!=t.count('`'): print(i,'FORMAT',e[:50],'|',t[:50]); bad+=1
    # key figures: decimal punctuation varies, so integers are compared
    ne=set(re.findall(r'\d+',e)); nt=set(re.findall(r'\d+',t))
    miss=ne-nt
    if miss and not (len(e)<4): print(i,'NUMBERS missing',miss,'|',e[:70],'|',t[:70])
json.dump(dict(zip(EN,S)), open(f'/tmp/manual/manual_{lang}.json','w',encoding='utf-8'), ensure_ascii=False)
print('erreurs bloquantes:', bad)
