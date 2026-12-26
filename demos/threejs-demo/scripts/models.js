import { createHash } from 'node:crypto';
import { createReadStream } from 'node:fs';
import { copyFile, mkdir, readdir, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

// 只复制验收目录的模型，避免将整个 Java 项目（包括 .env）挂到静态服务器。
const source = fileURLToPath(new URL('../../../agents-flex-3d/target/verified/', import.meta.url));
const destination = fileURLToPath(new URL('../public/models/', import.meta.url));

/** 只接收普通文件，忽略符号链接、子目录和非模型文件。 */
async function models(directory) {
    const entries = await readdir(directory, { withFileTypes: true });
    return entries
        .filter((entry) => entry.isFile() && /\.(glb|stl)$/i.test(entry.name))
        .map((entry) => entry.name);
}

await mkdir(destination, { recursive: true });
const files = await models(source).catch((error) => {
    // 首次克隆或执行 mvn clean 后，继续使用示例目录里已经保存的文件。
    if (error.code === 'ENOENT') return [];
    throw error;
});
for (const file of files) {
    await copyFile(join(source, file), join(destination, file));
}

const sample = 'Hunyuan3D-2.texture.glb';
if (!(await models(destination)).includes(sample)) {
    await copyFile(new URL('../sample/' + sample, import.meta.url), join(destination, sample));
}
// 同一平台的后续任务可能覆盖同名文件，仅在内容匹配时使用随示例提供的缩略图和标注。
const samples = {
    'Hunyuan3D-2.texture.glb': [
        '319dfb5a8a225d0bbb1e1b663bcb752979c3ff942242057339a36a42693deecd',
        'Hunyuan3D-2',
        '图生 3D · 纹理',
        'Gitee AI',
    ],
    'Hunyuan3D-2.glb': [
        '13c958102e7142d6afa345dae29f768bed71f2f57cead4f3361c771bf6a7c72b',
        'Hunyuan3D-2',
        '图生 3D · 几何',
        'Gitee AI',
    ],
    'Hi3DGen.glb': [
        '8dd94467c7b996c8c2b44997fce73e4868c65670b8cda88ce8868381594b2237',
        'Hi3DGen',
        '图生 3D · 几何',
        'Gitee AI',
    ],
    'Hi3DGen.stl': [
        '01ec0525707c13897e664483e2a548fedea5699941f4cc088d1b24f51b254316',
        'Hi3DGen',
        '图生 3D · 几何',
        'Gitee AI',
    ],
    'Tencent-HY-3D-3.6.glb': [
        'b16e87cccba5dec096d2d520f04b0a03edc1427c493a84c4dc507c22a630d564',
        'HY 3D 3.6',
        '文生 3D · 几何',
        '腾讯 TokenHub',
    ],
};

const names = new Set((await models(destination)).sort());
const catalog = [];
for (const [name, [expected, title, description, provider]] of Object.entries(samples)) {
    if (!names.delete(name)) continue;
    const hash = createHash('sha256');
    for await (const chunk of createReadStream(join(destination, name))) hash.update(chunk);
    const verified = hash.digest('hex') === expected;
    catalog.push({ name, sample: verified ? { title, description, provider } : undefined });
}
for (const name of names) catalog.push({ name });
await writeFile(join(destination, 'index.json'), JSON.stringify(catalog, null, 2));
console.log('已准备 ' + catalog.length + ' 个模型');
