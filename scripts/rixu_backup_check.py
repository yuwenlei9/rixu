#!/usr/bin/env python3
"""日序备份校验工具（Python）：导入前离线校验导出 JSON/ICS 完整性。
用法: python3 rixu_backup_check.py backup.json|calendar.ics [--strict]
3.6.18 深化：schema/版本、集合类型与条数、任务必填字段、重复 id、密钥泄漏检查、ICS 事件配对。
选型理由：离线校验不依赖应用本体，Python 标准库零依赖，跨平台。退出码 0=通过 1=有问题。"""
import json, sys, pathlib
SECRET_KEYS = ('apiKey','secret','password','token','webdavPassword')
def check_json(p, strict=False):
    raw = pathlib.Path(p).read_text(encoding='utf-8')
    d = json.loads(raw); problems = []
    print(f"version={d.get('appVersion')} schema={d.get('schema')} build={d.get('build')}")
    if not d.get('schema'): problems.append('无 schema 字段')
    for k in ('tasks','habits','journal','countdowns','systemEvents','notes','diary'):
        if k in d:
            v = d[k]; print(k, len(v) if isinstance(v,(list,dict)) else type(v).__name__)
            if not isinstance(v,(list,dict)): problems.append(f'{k} 类型异常')
    tasks = d.get('tasks') or []
    if isinstance(tasks, list):
        ids = [t.get('id') for t in tasks if isinstance(t,dict)]
        if len(ids) != len(set(ids)): problems.append(f'任务 id 重复 {len(ids)-len(set(ids))} 个')
        bad = sum(1 for t in tasks if not isinstance(t,dict) or not t.get('id') or 'title' not in t)
        if bad: problems.append(f'{bad} 条任务缺 id/title')
    leaked = [k for k in SECRET_KEYS if f'"{k}"' in raw and strict]
    if leaked: problems.append('疑似含密钥字段: ' + ','.join(leaked) + '（导出应剥离）')
    for x in problems: print('FAIL' if strict else 'WARN', x)
    print('OK' if not problems else f'{len(problems)} 个问题')
    return 1 if problems and strict else 0
def check_ics(p, strict=False):
    t = pathlib.Path(p).read_text(encoding='utf-8',errors='replace'); problems=[]
    print('VEVENT',t.count('BEGIN:VEVENT'),'VTODO',t.count('BEGIN:VTODO'))
    if 'BEGIN:VCALENDAR' not in t: problems.append('非 ICS')
    if t.count('BEGIN:VEVENT') != t.count('END:VEVENT'): problems.append('VEVENT 未配对')
    if t.count('BEGIN:VTODO') != t.count('END:VTODO'): problems.append('VTODO 未配对')
    for x in problems: print('FAIL',x)
    print('OK' if not problems else f'{len(problems)} 个问题')
    return 1 if problems else 0
if __name__=='__main__':
    args=[a for a in sys.argv[1:] if a!='--strict']; strict='--strict' in sys.argv
    if not args or args[0] in ('-h','--help'): print(__doc__); sys.exit(2)
    p=args[0]; sys.exit(check_ics(p,strict) if p.endswith('.ics') else check_json(p,strict))
