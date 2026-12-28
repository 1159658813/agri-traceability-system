import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync,readdirSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
import path from 'node:path';

const src=fileURLToPath(new URL('../src/',import.meta.url));
function vueFiles(dir) {
  return readdirSync(dir,{withFileTypes:true}).flatMap(entry=>{
    const file=path.join(dir,entry.name);
    return entry.isDirectory()?vueFiles(file):entry.name.endsWith('.vue')?[file]:[];
  });
}
test('模板中使用的 Element UI 组件均按需注册，且引入对应样式',()=>{
  const main=readFileSync(path.join(src,'main.js'),'utf8');
  const imported=new Map([...main.matchAll(/import (\w+) from 'element-ui\/lib\/([\w-]+)';/g)]
    .map(match=>[match[2],match[1]]));
  const plugins=new Set(main.match(/\[([\s\w,]+)\]\.forEach\(component =>/)[1].split(',').map(s=>s.trim()));
  const tags=new Set(vueFiles(src).flatMap(file=>[...readFileSync(file,'utf8').matchAll(/<el-([\w-]+)/g)].map(m=>m[1])));
  for(const tag of tags) {
    assert.ok(imported.has(tag),'未导入 el-'+tag);
    assert.ok(plugins.has(imported.get(tag)),'未注册 el-'+tag);
    assert.ok(main.includes("element-ui/lib/theme-chalk/"+tag+".css"),'缺少样式 el-'+tag);
  }
});
