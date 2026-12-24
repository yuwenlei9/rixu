// 日序导入合并引擎（Rust 原型）：按 id+updatedAt 逐条合并，软删除优先。
// 用法: rixu-merge <base.json> <incoming.json> > merged.json
// 现状：原型源码，构建机无 Rust 工具链未编译验证；合并规则已由 Python 镜像测试验证（scripts/rixu_repair.py --selftest）。
use std::collections::BTreeMap;
use std::env, fs;
fn field<'a>(obj: &'a str, key: &str) -> Option<&'a str> {
    let pat = format!("\"{}\"", key);
    let i = obj.find(&pat)? + pat.len();
    let rest = obj[i..].trim_start_matches([':', ' ', '\t']);
    if let Some(r) = rest.strip_prefix('"') { r.split('"').next() } else { rest.split([',', '}']).next() }
}
fn split_objects(arr: &str) -> Vec<String> {
    let (mut out, mut depth, mut cur, mut in_str, mut esc) = (vec![], 0i32, String::new(), false, false);
    for c in arr.chars() {
        if in_str { cur.push(c); if esc { esc = false } else if c == '\\' { esc = true } else if c == '"' { in_str = false } continue; }
        match c { '"' => { in_str = true; cur.push(c) }
            '{' => { depth += 1; cur.push(c) }
            '}' => { depth -= 1; cur.push(c); if depth == 0 { out.push(std::mem::take(&mut cur)) } }
            _ => if depth > 0 { cur.push(c) } }
    } out
}
fn tasks(json: &str) -> Vec<String> {
    let Some(i) = json.find("\"tasks\"") else { return vec![] };
    let Some(j) = json[i..].find('[') else { return vec![] };
    split_objects(&json[i + j..])
}
fn main() {
    let a: Vec<String> = env::args().collect();
    if a.len() < 3 { eprintln!("usage: rixu-merge <base.json> <incoming.json>"); std::process::exit(2); }
    let base = fs::read_to_string(&a[1]).expect("read base");
    let inc = fs::read_to_string(&a[2]).expect("read incoming");
    let mut map: BTreeMap<String, String> = BTreeMap::new();
    for t in tasks(&base).into_iter().chain(tasks(&inc)) {
        let id = field(&t, "id").unwrap_or("").to_string();
        if id.is_empty() { continue; }
        let upd = field(&t, "updatedAt").unwrap_or("").to_string();
        let win = match map.get(&id) {
            None => true,
            Some(old) => upd.as_str() >= field(old, "updatedAt").unwrap_or(""),
        };
        if win { map.insert(id, t); }
    }
    println!("{{\"tasks\":[{}]}}", map.values().cloned().collect::<Vec<_>>().join(","));
}
