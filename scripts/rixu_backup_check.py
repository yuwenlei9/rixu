#!/usr/bin/env python3
"""日序备份校验工具（Python）：校验导出 JSON/ICS 完整性，导入前先验。
用法: python3 rixu_backup_check.py backup.json|calendar.ics
选型理由：离线校验不依赖应用本体，Python 标准库零依赖，跨平台。"""
import json, sys, pathlib
def check_json(p):
    d=json.loads(pathlib.Path(p).read_text(encoding='utf-8'))
    print(f"version={d.get('appVersion')} schema={d.get('schema')} build={d.get('build')}")
    for k in ('tasks','habits','journal','countdowns','systemEvents'):
        if k in d: print(k, len(d[k]) if isinstance(d[k],(list,dict)) else type(d[k]).__name__)
    print('OK' if d.get('schema') else 'WARN: 无 schema 字段')
def check_ics(p):
    t=pathlib.Path(p).read_text(encoding='utf-8',errors='replace')
    print('VEVENT',t.count('BEGIN:VEVENT'),'VTODO',t.count('BEGIN:VTODO'))
    print('OK' if 'BEGIN:VCALENDAR' in t else 'FAIL: 非 ICS')
if __name__=='__main__':
    if len(sys.argv)<2 or sys.argv[1] in ('-h','--help'): print(__doc__); sys.exit(2)
    p=sys.argv[1]
    check_ics(p) if p.endswith('.ics') else check_json(p)
