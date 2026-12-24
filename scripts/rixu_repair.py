#!/usr/bin/env python3
"""日序数据修复工具（Python）：修复导出备份常见问题，输出新文件不覆盖原文件。
用法: python3 rixu_repair.py backup.json [out.json] | --selftest
修复：任务缺 id 补 id、重复 id 按 updatedAt 留新、缺 title 丢弃并计数、剥离密钥字段。
同时作为 Rust 合并引擎的规则镜像（id+updatedAt 逐条合并、软删除记录保留）。"""
import json, sys, pathlib, hashlib
SECRET_KEYS={'apiKey','secret','password','token','webdavPassword'}
def repair(d):
    stats={'dropped':0,'deduped':0,'id_added':0,'secrets_stripped':0}
    def strip(o):
        if isinstance(o,dict):
            for k in list(o):
                if k in SECRET_KEYS: del o[k]; stats['secrets_stripped']+=1
                else: strip(o[k])
        elif isinstance(o,list):
            for x in o: strip(x)
    strip(d)
    tasks=d.get('tasks') or []
    by={}
    for t in tasks:
        if not isinstance(t,dict) or not t.get('title'): stats['dropped']+=1; continue
        if not t.get('id'):
            t['id']='fix'+hashlib.sha1((t['title']+str(t.get('date',''))).encode()).hexdigest()[:10]; stats['id_added']+=1
        old=by.get(t['id'])
        if old is None or str(t.get('updatedAt',''))>=str(old.get('updatedAt','')):
            if old is not None: stats['deduped']+=1
            by[t['id']]=t
        else: stats['deduped']+=1
    d['tasks']=list(by.values())
    return d,stats
def selftest():
    d={'schema':7,'tasks':[{'id':'a','title':'旧','updatedAt':'2026-01-01'},{'id':'a','title':'新','updatedAt':'2026-02-01'},
        {'title':'无id','date':'2026-01-01'},{'id':'b'}],'ai':{'apiKey':'x'}}
    out,st=repair(json.loads(json.dumps(d)))
    assert len(out['tasks'])==2 and out['tasks'][0]['title']=='新', out
    assert st=={'dropped':1,'deduped':1,'id_added':1,'secrets_stripped':1}, st
    print('selftest OK',st)
if __name__=='__main__':
    if '--selftest' in sys.argv: selftest(); sys.exit(0)
    if len(sys.argv)<2: print(__doc__); sys.exit(2)
    src=pathlib.Path(sys.argv[1]); d=json.loads(src.read_text(encoding='utf-8'))
    out,st=repair(d)
    dst=pathlib.Path(sys.argv[2]) if len(sys.argv)>2 else src.with_suffix('.repaired.json')
    dst.write_text(json.dumps(out,ensure_ascii=False),encoding='utf-8')
    print('written',dst,st)
