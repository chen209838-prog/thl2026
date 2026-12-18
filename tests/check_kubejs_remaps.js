// Regression guard for the KubeJS JS-name remapping class found in the v17 acceptance.
// KubeJS remaps certain Java getters to different JavaScript names, so a script that
// calls the Java name directly throws `TypeError: Cannot find function ...` at runtime.
// See docs/pack-v17/KubeJS-mappings.txt. A remapped Java name may only appear inside a
// defensive fallback that also references its JavaScript name, e.g.
//   typeof o.getTime === 'function' ? o.getTime() : o.getGameTime()
// Any bare Java-name call is rejected. Only KubeJS scripts are mapped, so only they are scanned.
const fs = require('fs'), path = require('path');
const ROOT = path.join(__dirname, '..');
const REMAP = [
  { java: 'getGameTime', js: 'getTime' },
  { java: 'getDirectEntity', js: 'getImmediate' },
];
function walk(dir, out = []) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) walk(p, out);
    else if (e.name.endsWith('.js')) out.push(p);
  }
  return out;
}
const call = (s, name) => new RegExp('\\.' + name + '\\b\\s*\\(').test(s);
const violations = [];
for (const file of walk(path.join(ROOT, 'kubejs'))) {
  fs.readFileSync(file, 'utf8').split('\n').forEach((line, i) => {
    const code = line.replace(/\/\/.*$/, ''); // ignore trailing comments
    for (const { java, js } of REMAP) {
      if (call(code, java) && !call(code, js))
        violations.push(`${path.relative(ROOT, file)}:${i + 1} bare ${java}() call (use ${js}() or a typeof fallback)`);
    }
  });
}
if (violations.length) {
  console.error('KubeJS remap guard failed:');
  for (const v of violations) console.error('  ' + v);
  process.exit(1);
}
console.log('TLN_KUBEJS_REMAP_PASS');
